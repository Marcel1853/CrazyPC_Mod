#!/usr/bin/env python3
"""CrazyPC live: kleiner Server zwischen Browser und Minecraft. Braucht nur Python ab 3.9.

  python3 server.py            Seite auf http://localhost:8137, Zugang für Minecraft auf Port 8138
  python3 server.py --tunnel   macht Port 8138 dazu über localhost.run aus dem Internet erreichbar (braucht ssh)

Nach außen gehört nur Port 8138, und zwar hinter https. Er nimmt nur Verbindungen mit dem Schlüssel aus key.txt an.
"""
import argparse, base64, hashlib, hmac, json, os, re, secrets, struct, subprocess, sys, threading, time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from queue import Empty, Full, Queue

HERE = os.path.dirname(os.path.abspath(__file__))
PAGE_PORT, GAME_PORT, MAX = 8137, 8138, 16 * 1024
lock = threading.Lock()
browsers, games = set(), set()   # Browser: Queue, Minecraft: Game


def key():
    path = os.path.join(HERE, "key.txt")
    if not os.path.exists(path):
        with os.fdopen(os.open(path, os.O_WRONLY | os.O_CREAT, 0o600), "w") as f:
            f.write(secrets.token_urlsafe(24))
    with open(path) as f:
        return f.read().strip()


def to_browsers(message):
    with lock:
        for q in browsers:
            try:
                q.put_nowait(message)
            except Full:
                pass


def to_games(message):
    with lock:
        now = list(games)
    for g in now:
        g.send(json.dumps(message, ensure_ascii=False))


def clean(m):
    """Nur bekannte Nachrichten aus dem Browser, mit Grenzen; alles andere wird verworfen."""
    kind, out = m.get("type"), {"type": m.get("type")}
    if kind in ("hello", "clear", "protect"):
        return out
    if kind == "ping" and isinstance(m.get("at"), (int, float)):
        return {**out, "at": m["at"]}
    if kind == "light":
        return {**out, "on": m.get("on") is True}
    if kind == "color" and m.get("color") in ("blue", "red", "green", "purple", "orange"):
        return {**out, "color": m["color"]}
    if kind == "tab" and m.get("tab") in ("start", "draw", "piano", "weather", "stats"):
        return {**out, "tab": m["tab"]}
    if kind == "text" and isinstance(m.get("text"), str):
        return {**out, "text": m["text"][:200]}
    if kind == "weather" and isinstance(m.get("place"), str):
        return {**out, "place": m["place"][:60]}
    if kind == "note" and isinstance(m.get("note"), int):
        return {**out, "note": max(0, min(24, m["note"]))}
    if kind == "draw" and isinstance(m.get("cells"), list):
        ok = [c for c in m["cells"][:400] if isinstance(c, list) and len(c) == 3 and isinstance(c[0], int) and isinstance(c[1], int) and re.fullmatch("[0-9a-f]", str(c[2]))]
        return {**out, "cells": ok}
    return None


class Base(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, *a):
        pass

    def reply(self, code, body=b"", kind="application/json"):
        self.send_response(code)
        self.send_header("Content-Type", kind + "; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        if code >= 400:
            self.send_header("Connection", "close")
            self.close_connection = True
        self.end_headers()
        self.wfile.write(body)


class Page(Base):
    """Die Seite. Nur für diesen Rechner: Andere Internetseiten im selben Browser dürfen hier nichts schicken."""
    HOSTS = (f"localhost:{PAGE_PORT}", f"127.0.0.1:{PAGE_PORT}")

    def do_GET(self):
        if self.headers.get("Host") not in self.HOSTS:
            return self.reply(403)
        if self.path == "/":
            with open(os.path.join(HERE, "index.html"), "rb") as f:
                return self.reply(200, f.read(), "text/html")
        if self.path != "/events":
            return self.reply(404)
        self.send_response(200)
        self.send_header("Content-Type", "text/event-stream")
        self.send_header("Connection", "close")
        self.end_headers()
        q = Queue(200)
        with lock:
            browsers.add(q)
            q.put({"type": "game", "connected": len(games) > 0})
        try:
            while True:
                try:
                    text = "data: " + json.dumps(q.get(timeout=15), ensure_ascii=False) + "\n\n"
                except Empty:
                    text = ": still here\n\n"
                self.wfile.write(text.encode())
                self.wfile.flush()
        except OSError:
            pass
        finally:
            with lock:
                browsers.discard(q)
            self.close_connection = True

    def do_POST(self):
        size = int(self.headers.get("Content-Length") or 0)
        origin = (self.headers.get("Origin") or "").removeprefix("http://")
        if self.path != "/send" or self.headers.get("Host") not in self.HOSTS or origin not in self.HOSTS or size > MAX:
            return self.reply(403)
        try:
            m = clean(json.loads(self.rfile.read(size)))
        except (ValueError, AttributeError):
            m = None
        if m is None:
            return self.reply(400)
        to_games(m)
        self.reply(200, b"{}")


class Game(Base):
    """Dauerverbindung (WebSocket) von einem CrazyPC-Computer."""

    def do_GET(self):
        if not hmac.compare_digest((self.headers.get("X-Key") or "").encode(), KEY.encode()):
            return self.reply(403)
        token = self.headers.get("Sec-WebSocket-Key")
        if self.path != "/minecraft" or not token:
            return self.reply(404)
        self.send_response(101)
        self.send_header("Upgrade", "websocket")
        self.send_header("Connection", "Upgrade")
        self.send_header("Sec-WebSocket-Accept", base64.b64encode(hashlib.sha1((token + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").encode()).digest()).decode())
        self.end_headers()
        self.close_connection = True
        self.out = threading.Lock()
        self.connection.settimeout(60)
        with lock:
            games.add(self)
        to_browsers({"type": "game", "connected": True})
        print(time.strftime("%H:%M:%S"), "Minecraft verbunden / connected", flush=True)
        try:
            self.listen()
        except (OSError, ValueError, struct.error):
            pass
        finally:
            with lock:
                games.discard(self)
                left = len(games) > 0
            to_browsers({"type": "game", "connected": left})
            print(time.strftime("%H:%M:%S"), "Minecraft getrennt / disconnected", flush=True)

    def read(self, n):
        data = self.rfile.read(n)
        if len(data) < n:
            raise OSError("zu")
        return data

    def listen(self):
        text = b""
        while True:
            a, b = self.read(2)
            size = b & 127
            if size == 126:
                size = struct.unpack(">H", self.read(2))[0]
            elif size == 127:
                size = struct.unpack(">Q", self.read(8))[0]
            if not b & 128 or size + len(text) > MAX:
                return
            mask, data = self.read(4), self.read(size)
            data = bytes(c ^ mask[i & 3] for i, c in enumerate(data))
            kind = a & 15
            if kind == 8:
                return
            if kind == 9:
                self.frame(10, data)
            elif kind in (0, 1):
                text += data
                if a & 128:
                    m = json.loads(text)
                    text = b""
                    if isinstance(m, dict):
                        to_browsers(m)

    def frame(self, kind, data):
        head = bytes([128 | kind]) + (bytes([len(data)]) if len(data) < 126 else b"\x7e" + struct.pack(">H", len(data)))
        with self.out:
            self.wfile.write(head + data)
            self.wfile.flush()

    def send(self, text):
        try:
            self.frame(1, text.encode())
        except OSError:
            pass


def tunnel():
    """Ohne Konto und ohne eigenen ssh-Schlüssel. Wechselt die Adresse, steht der neue Befehl wieder da."""
    cmd = ["ssh", "-T", "-F", os.devnull, "-o", "PubkeyAuthentication=no", "-o", "IdentityAgent=none", "-o", "StrictHostKeyChecking=accept-new", "-o", "ServerAliveInterval=30",
           "-o", "ExitOnForwardFailure=yes", "-R", f"80:127.0.0.1:{GAME_PORT}", "nokey@localhost.run", "--", "--output", "json"]
    last = None
    while True:
        p = subprocess.Popen(cmd, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
        try:
            for line in p.stdout:
                for found in re.findall(r"[a-z0-9]+\.(?:app\.)?lhr\.life", line):
                    if found != last:
                        last = found
                        command(found)
        finally:
            p.terminate()
        time.sleep(5)


def command(address):
    print(f"\nIn Minecraft eingeben / type in Minecraft:\n\n  live {address} {KEY}\n", flush=True)


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--tunnel", action="store_true", help="Port 8138 über localhost.run ins Internet stellen / expose port 8138 through localhost.run")
    args = ap.parse_args()
    KEY = key()
    for port, handler in ((PAGE_PORT, Page), (GAME_PORT, Game)):
        s = ThreadingHTTPServer(("127.0.0.1", port), handler)
        s.daemon_threads = True
        threading.Thread(target=s.serve_forever, daemon=True).start()
    print(f"Browser: http://localhost:{PAGE_PORT}", flush=True)
    try:
        if args.tunnel:
            tunnel()
        command("<adresse/address>")
        threading.Event().wait()
    except KeyboardInterrupt:
        sys.exit()
