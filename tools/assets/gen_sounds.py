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
# --- Einschalten: Taste klickt, Netzteil und Lüfter laufen an
click3, fan3 = Noise(4000), Noise(500)


def power(t):
    s = 1.6 * click3() * (math.exp(-t * 180) + (0.6 * math.exp(-(t - 0.09) * 200) if t > 0.09 else 0))
    up = min(1, t / 0.9)
    s += 0.9 * fan3() * up * math.exp(-max(0, t - 1.0) * 4)
    s += 0.05 * math.sin(2 * math.pi * (60 * t + 45 * t * t)) * up * math.exp(-max(0, t - 1.0) * 4)
    return s


render("computer_power", 1.6, power)

# --- Festplatte läuft an: Motor wird schneller, dann lösen sich die Köpfe
air, head = Noise(1200), Noise(5000)


def spinup(t):
    f = 120 * (1 - math.exp(-t * 2.2))
    spinup.phase += 2 * math.pi * f / RATE
    p, g = spinup.phase, min(1, t / 0.5) * min(1, (2.1 - t) / 0.3)
    s = g * (0.35 * math.sin(p) + 0.2 * math.sin(6 * p) + 0.12 * math.sin(12 * p) + 0.5 * air() * f / 120)
    n = head()
    for t0 in (1.55, 1.68):
        if t >= t0:
            s += 1.1 * n * math.exp(-(t - t0) * 120)
    return s


spinup.phase = 0.0
render("hdd_spinup", 2.1, spinup)


def seek(times):
    """Festplatte sucht: Köpfe rattern über dem Laufgeräusch."""
    hum, tick = Noise(1200), Noise(5000)

    def fn(t):
        g = min(1, t / 0.08) * min(1, (1.05 - t) / 0.08)
        s = g * (0.12 * math.sin(2 * math.pi * 120 * t) + 0.06 * math.sin(2 * math.pi * 720 * t) + 0.3 * hum())
        n = tick()
        for t0, v in times:
            if t0 <= t < t0 + 0.06:
                u = t - t0
                s += v * (1.3 * n + 0.35 * math.sin(2 * math.pi * 1500 * u)) * math.exp(-u * 160)
        return s
    return fn


for nr in (1, 2, 3):
    times, t0 = [], 0.06
    while t0 < 0.95:
        for _ in range(random.randint(2, 6)):
            times.append((t0, random.uniform(0.5, 1.0)))
            t0 += random.uniform(0.022, 0.05)
        t0 += random.uniform(0.05, 0.16)
    render(f"hdd_seek{nr}", 1.05, seek([x for x in times if x[0] < 0.97]))


def floppy(steps):
    """Diskettenlaufwerk: Schrittmotor brummt Spur für Spur, die Scheibe schleift."""
    rub, knock = Noise(1500), Noise(2500)

    def fn(t):
        g = min(1, t / 0.08) * min(1, (1.05 - t) / 0.08)
        s = g * 0.45 * rub() * (1 + 0.5 * math.sin(2 * math.pi * 5 * t))
        n = knock()
        for t0, f in steps:
            if t0 <= t < t0 + 0.11:
                u = t - t0
                buzz = sum(math.sin(2 * math.pi * f * k * u) / k for k in (1, 3, 5))
                s += (0.4 * buzz + 0.5 * n) * math.sin(math.pi * u / 0.11)
        return s
    return fn


render("floppy_read1", 1.05, floppy([(0.05, 110), (0.2, 110), (0.35, 147), (0.62, 110), (0.77, 131)]))
render("floppy_read2", 1.05, floppy([(0.05, 131), (0.3, 98), (0.45, 98), (0.6, 98), (0.85, 147)]))

# --- Festplatte stürzt ab: Kreischen, dreimal klackt der Kopf, der Motor läuft aus
scrape, clack, spin = Noise(6000), Noise(3500), Noise(900)


def crash(t):
    s = 0.0
    if t < 0.35:
        s += (0.7 * scrape() + 0.25 * math.sin(2 * math.pi * (2300 - 1500 * t) * t)) * math.sin(math.pi * t / 0.35)
    n = clack()
    for t0 in (0.5, 0.95, 1.4):
        if t0 <= t < t0 + 0.12:
            u = t - t0
            s += (1.6 * n + 0.5 * math.sin(2 * math.pi * 420 * u)) * math.exp(-u * 55)
    crash.phase += 2 * math.pi * 120 * max(0.0, 1 - t / 2.2) / RATE
    s += (0.16 * math.sin(crash.phase) + 0.1 * math.sin(6 * crash.phase) + 0.3 * spin()) * max(0.0, 1 - t / 2.2)
    return s


crash.phase = 0.0
render("hdd_crash", 2.2, crash)

print("WAV fertig:", sorted(os.listdir(OUT)))
