"""Erzeugt die CrazyPC-Sounds als WAV (mono, 44,1 kHz) – nur Standardbibliothek."""
import math, random, struct, sys, wave, os

RATE = 44100
OUT = sys.argv[1]
os.makedirs(OUT, exist_ok=True)
random.seed(1853)


def env(t, attack, decay_total):
    """Weiche Hüllkurve: kurzer Anstieg, exponentieller Abfall."""
    if t < attack:
        return math.sin(t / attack * math.pi / 2)
    return math.exp(-(t - attack) / decay_total * 4)


def tone(freq, t):
    # Sinus mit etwas Oberton – klingt weicher als reiner Sinus, „modern“
    return math.sin(2 * math.pi * freq * t) + 0.25 * math.sin(4 * math.pi * freq * t) + 0.08 * math.sin(6 * math.pi * freq * t)


def render(name, dur, fn):
    n = int(dur * RATE)
    data = [fn(i / RATE) for i in range(n)]
    peak = max(1e-9, max(abs(x) for x in data))
    fade = int(0.01 * RATE)
    with wave.open(os.path.join(OUT, name + ".wav"), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        frames = bytearray()
        for i, x in enumerate(data):
            g = min(1.0, (n - i) / fade)  # kein Knacken am Ende
            frames += struct.pack("<h", int(x / peak * 0.85 * g * 32767))
        w.writeframes(bytes(frames))


class Noise:
    """Gefiltertes Rauschen (einfacher Tiefpass)."""

    def __init__(self, cutoff):
        self.a = 1 - math.exp(-2 * math.pi * cutoff / RATE)
        self.y = 0.0

    def __call__(self):
        self.y += self.a * (random.uniform(-1, 1) - self.y)
        return self.y


# --- Computer startet: ruhiger, aufsteigender Zweiklang + leises Lüfter-Anlaufen
fan = Noise(400)


def start(t):
    s = 0.0
    for f, t0 in ((659.25, 0.0), (987.77, 0.14), (1318.5, 0.28)):
        if t >= t0:
            s += 0.5 * tone(f, t - t0) * env(t - t0, 0.02, 0.9)
    s += 0.6 * fan() * min(1, t / 0.8) * math.exp(-max(0, t - 0.9) * 3)
    return s


render("computer_start", 1.4, start)


# --- Computer fährt herunter: absteigend, Lüfter läuft aus
fan2 = Noise(350)


def shutdown(t):
    s = 0.0
    for f, t0 in ((987.77, 0.0), (659.25, 0.16)):
        if t >= t0:
            s += 0.5 * tone(f, t - t0) * env(t - t0, 0.02, 0.7)
    s += 0.5 * fan2() * math.exp(-t * 3)
    return s


render("computer_shutdown", 1.0, shutdown)


# --- Diskette rein: Klick + kurzes Laufwerksschnurren
click = Noise(6000)
motor = Noise(900)


def disk_insert(t):
    s = 0.0
    if t < 0.03:
        s += click() * math.exp(-t * 200)
    if 0.12 < t < 0.5:
        u = t - 0.12
        s += 0.5 * motor() * math.sin(math.pi * u / 0.38) * (1 + 0.3 * math.sin(2 * math.pi * 30 * t))
    return s


render("disk_insert", 0.55, disk_insert)

# --- Diskette raus: Klick + Federgeräusch
click2 = Noise(5000)


def disk_eject(t):
    s = 0.0
    if t < 0.04:
        s += click2() * math.exp(-t * 150)
    if t > 0.06:
        u = t - 0.06
        s += 0.3 * math.sin(2 * math.pi * (300 + 900 * u) * u) * math.exp(-u * 18)
    return s


render("disk_eject", 0.35, disk_eject)

# --- Piepton: kurz, sauber
render("beep", 0.16, lambda t: tone(880, t) * env(t, 0.005, 0.25))


# --- Überhitzungswarnung: pulsierender Zweiton
def warning(t):
    f = 1046.5 if int(t / 0.18) % 2 == 0 else 784.0
    pulse = 1.0 if (t % 0.18) < 0.14 else 0.0
    return 0.7 * tone(f, t) * pulse * min(1, (t % 0.18) / 0.005)


render("overheat_warning", 1.08, warning)

# --- Teil brennt durch: Funkenknistern + dumpfer Knall
crack = Noise(7000)
thump = Noise(150)


def burnout(t):
    s = 1.2 * thump() * math.exp(-t * 12)
    if random.random() < 0.02 * math.exp(-t * 3):
        burnout.spark = 1.0
    burnout.spark *= 0.993
    s += crack() * burnout.spark * 1.5
    s += 0.3 * math.sin(2 * math.pi * 100 * t) * math.exp(-t * 6) * (random.random() < 0.5)
    return s


burnout.spark = 0.0
render("part_burnout", 0.9, burnout)
print("WAV fertig:", sorted(os.listdir(OUT)))
