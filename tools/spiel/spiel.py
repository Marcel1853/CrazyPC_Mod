"""Steuert ein laufendes Minecraft unter Linux/X11: Befehle, Tasten, Maus und Bildschirmfotos.

Gesendet wird nur, wenn das Minecraft-Fenster wirklich vorne ist. Braucht wmctrl, xprop, xclip und import (ImageMagick).

  spiel.py cmd "/time set noon" …    Befehle oder Chat (höchstens 256 Zeichen), zeigt die Antworten
  spiel.py key Escape F1 …           Tasten nacheinander (Namen wie in X11)
  spiel.py text "print(1)"           Text einfügen
  spiel.py move X Y                 nur zeigen, ohne Klick (Bildschirmkoordinaten)
  spiel.py click X Y [Taste]         Klick, 1 = links, 3 = rechts; X und Y zählen auf dem ganzen Bildschirm, nicht im Fenster
  spiel.py use                       Rechtsklick auf das, was man gerade ansieht
  spiel.py shot bild.png             Foto vom Spielfenster
  spiel.py foto bild.png X Y Z DREHUNG NEIGUNG   hinstellen, HUD aus, Foto, HUD an
"""
import ctypes as C
import os
import subprocess as P
import sys
import time

os.environ.setdefault("DISPLAY", ":0")
X, T = C.CDLL("libX11.so.6"), C.CDLL("libXtst.so.6")
X.XOpenDisplay.restype = C.c_void_p
X.XStringToKeysym.restype = C.c_ulong
X.XStringToKeysym.argtypes = [C.c_char_p]
X.XKeysymToKeycode.argtypes = [C.c_void_p, C.c_ulong]
D = C.c_void_p(X.XOpenDisplay(None))


def out(*a):
    return P.run(a, capture_output=True, text=True).stdout


def window():
    """Fenster an der Art erkennen: Modpacks ändern den Titel."""
    for line in out("wmctrl", "-lx").splitlines():
        t = line.split(None, 2)
        if len(t) > 2 and t[2].startswith(("Minecraft", "java.com.mojang.minecraft")):   # zweiter Name: Start mit gradlew runClient
            return t[0]
    sys.exit("Kein Minecraft-Fenster gefunden")


def front():
    w = window()
    active = lambda: int(out("xprop", "-root", "_NET_ACTIVE_WINDOW").split()[-1], 16) == int(w, 16)
    if not active():
        P.run(["wmctrl", "-ia", w])
        time.sleep(.6)
        if not active():
            sys.exit("Minecraft ist nicht vorne, nichts gesendet")
    return w


def log():
    """Protokoll des laufenden Spiels, über seinen Arbeitsordner."""
    for p in out("pgrep", "-f", "java.*(minecraft|PrismLauncher|ModrinthApp)").split():
        try:
            f = os.path.join(os.readlink(f"/proc/{p}/cwd"), "logs/latest.log")
            if os.path.exists(f):
                return f
        except OSError:
            pass


def press(name, down):
    T.XTestFakeKeyEvent(D, X.XKeysymToKeycode(D, X.XStringToKeysym(name.encode())), down, 0)
    X.XFlush(D)
    time.sleep(.04)


def key(name, hold=0.0):
    front()
    press(name, 1)
    time.sleep(hold)
    press(name, 0)


def text(s):
    # Ausgabe schließen, sonst hält xclip eine Pipe für immer offen
    P.run(["xclip", "-selection", "clipboard"], input=s.encode(), stdout=P.DEVNULL, stderr=P.DEVNULL)
    front()
    for k, d in (("Control_L", 1), ("v", 1), ("v", 0), ("Control_L", 0)):
        press(k, d)
    time.sleep(.08)


def move(x, y):
    front()
    T.XTestFakeMotionEvent(D, -1, int(x), int(y), 0)
    X.XFlush(D)


def click(x=None, y=None, button=1):
    front()
    if x is not None:
        T.XTestFakeMotionEvent(D, -1, int(x), int(y), 0)
        X.XFlush(D)
        time.sleep(.15)
    for d in (1, 0):
        T.XTestFakeButtonEvent(D, int(button), d, 0)
        X.XFlush(D)
        time.sleep(.07)


def cmd(*lines):
    f = log()
    start = os.path.getsize(f) if f else 0
    for s in lines:
        if len(s) > 256:
            sys.exit("Zu lang für den Chat: " + s)
        key("t")
        time.sleep(.2)
        key("BackSpace")   # 1.21.1 schreibt das t mit ins Feld
        text(s)
        key("Return")
        time.sleep(.15)
    time.sleep(.5)
    if f:
        with open(f, encoding="utf-8", errors="replace") as i:
            i.seek(start)
            return [z.split("[CHAT] ", 1)[1].rstrip() for z in i if "[CHAT] " in z]
    return []


def shot(path):
    P.run(["import", "-window", front(), path], check=True)


def foto(path, x, y, z, yaw, pitch, wait=2.5):
    cmd(f"/tp @s {x} {y} {z} {yaw} {pitch}")
    key("F1")
    time.sleep(float(wait))
    shot(path)
    key("F1")


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    a, r = sys.argv[1], sys.argv[2:]
    if a == "cmd":
        print("\n".join(cmd(*r)))
    elif a == "key":
        for k in r:
            key(k)
    elif a == "use":
        click(button=3)
    elif a in ("text", "click", "move", "shot", "foto"):
        globals()[a](*r)
    else:
        sys.exit(__doc__)
