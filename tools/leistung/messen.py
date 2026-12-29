"""Misst eine Minute lang Tickdauer, Prozessor, Speicher und Grafik.

  messen.py spiel NAME ERGEBNIS.jsonl [SEKUNDEN]    Einzelspieler auf diesem PC (tools/spiel/spiel.py tippt /tick query)
  messen.py server NAME ERGEBNIS.jsonl [SEKUNDEN]   Server auf dem Panel, braucht tools/server/panel.py (nur lokal vorhanden)
"""
import glob, json, os, re, subprocess, sys, time

HIER = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HIER + "/../server"); sys.dont_write_bytecode = True
ART, NAME, DATEI = sys.argv[1:4]; DAUER = int(sys.argv[4]) if len(sys.argv) > 4 else 60
TAKT = os.sysconf("SC_CLK_TCK")


def zahlen(text):
    """Mittel, P50, P95, P99 je Abfrage; die Sprache des Spiels ist egal."""
    mittel = [float(m.replace(",", ".")) for m in re.findall(r"(?:Average time per tick|Durchschnitt[^:]*): *([\d.,]+) ?ms", text)]
    p = [[float(x.replace(",", ".")) for x in m] for m in re.findall(r"P50: *([\d.,]+) ?ms.*?P95: *([\d.,]+) ?ms.*?P99: *([\d.,]+) ?ms", text)]
    return mittel, p


def ergebnis(text, mehr):
    mittel, p = zahlen(text)
    if not mittel or not p: sys.exit("Keine Messwerte gefunden:\n" + text[-1500:])
    r = dict(name=NAME, art=ART, abfragen=len(mittel), mittel=round(sum(mittel) / len(mittel), 2), p50=round(sum(x[0] for x in p) / len(p), 2),
             p95=round(sum(x[1] for x in p) / len(p), 2), p99=round(max(x[2] for x in p), 2), **mehr)
    r["tps"] = round(min(20, 1000 / max(50, r["mittel"])), 1)
    print(json.dumps(r, ensure_ascii=False)); open(DATEI, "a", encoding="utf-8").write(json.dumps(r, ensure_ascii=False) + "\n")


def spiel():
    pid = next(p for p in subprocess.run(["pgrep", "java"], capture_output=True, text=True).stdout.split() if "minecraft" in os.readlink(f"/proc/{p}/cwd"))
    log = os.readlink(f"/proc/{pid}/cwd") + "/logs/latest.log"
    cpu = lambda: sum(int(x) for x in open(f"/proc/{pid}/stat").read().rsplit(")", 1)[1].split()[11:13]) / TAKT
    rss = lambda: int(re.search(r"VmRSS:\s+(\d+)", open(f"/proc/{pid}/status").read())[1]) / 1024
    gpu = glob.glob("/sys/class/drm/card*/device/gpu_busy_percent")[:1]
    ab, t0, c0, last, ram = os.path.getsize(log), time.time(), cpu(), [], 0
    while time.time() - t0 < DAUER:
        n = time.time() + 5
        subprocess.run([sys.executable, HIER + "/../spiel/spiel.py", "cmd", "/tick query"], capture_output=True, timeout=30)
        while time.time() < n:
            if gpu: last.append(int(open(gpu[0]).read()))
            time.sleep(.25)
        ram = max(ram, rss())
    kerne = (cpu() - c0) / (time.time() - t0)
    with open(log, "rb") as f:
        f.seek(ab); text = f.read().decode("utf-8", "replace")
    text = "\n".join(z for z in text.split("\n") if "[CHAT]" in z)      # jede Antwort steht zweimal im Log
    ergebnis(text, dict(kerne=round(kerne, 2), ram_mb=round(ram), gpu=round(sum(last) / len(last)) if last else None))


def server():
    import panel
    zeilen = lambda: panel.cat("last", "/logs/latest.log")
    vorher, t0, cpu, ram = len(zeilen()), time.time(), [], 0
    while time.time() - t0 < DAUER:
        n = time.time() + 5
        panel.api("last", "/command", {"command": "tick query"}, raw=True)
        u = panel.api("last", "/resources")["attributes"]["resources"]
        cpu.append(u["cpu_absolute"] / 100); ram = max(ram, u["memory_bytes"] / 2 ** 20)
        time.sleep(max(0, n - time.time()))
    ergebnis(zeilen()[vorher:], dict(kerne=round(sum(cpu) / len(cpu), 2), ram_mb=round(ram), gpu=None))


spiel() if ART == "spiel" else server()
