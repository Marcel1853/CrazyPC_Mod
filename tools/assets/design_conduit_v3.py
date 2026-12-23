"""Drei Entwürfe für Wasserleitung und Netzwerkkabel (Auswahl für Marcel, noch nicht in der Mod).

Aufruf: python3 design_conduit_v3.py <zielordner>   (ein eigener Ordner, nicht src/main/resources)

  a  Werkstatt   Kupferrohr mit Lötmuffen, rundes Patchkabel mit Netzwerkstecker
  b  Gaming-PC   schwarzer Gewebeschlauch mit Chromanschlüssen, ummanteltes Kabel mit Kabelkamm
  c  Leuchtlinie Stahlrohr mit Sichtfenstern aufs Wasser, dunkles Kabel mit Lichtstreifen

Plätze wie bisher (design_conduit.py). Flächen mit "tintindex" bekommen im Spiel die Kabelfarbe.
Texturen 64 × 64, also vier Bildpunkte je Einheit. Teile: models/block/conduit_v3<x>/<art>_slot<N>_<teil>.json
"""
import os
import random
import sys

from PIL import Image

from model_kit import write_model, save_tex

RES = sys.argv[1]
O = 1.25
SLOTS = [(8 + O, 8 + O, 8 + O), (8 + O, 8 - O, 8 - O), (8 - O, 8 + O, 8 - O), (8 - O, 8 - O, 8 + O)]
DIRS = {"north": (2, -1), "south": (2, 1), "west": (0, -1), "east": (0, 1), "down": (1, -1), "up": (1, 1)}
FACE_AXES = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
NORMAL = {"north": 2, "south": 2, "east": 0, "west": 0, "up": 1, "down": 1}
AXES = {"x": 0, "y": 1, "z": 2}


# ---------------- Texturen ----------------
def shade(c, k):
    return tuple(max(0, min(255, round(v * k))) for v in c)


def strip(name, fn):
    """fn(x, r) → Farbe; x läuft entlang der Leitung (0–63), r quer (0 = Mitte, in Bildpunkten)."""
    img = Image.new("RGBA", (64, 64))
    for y in range(64):
        for x in range(64):
            c = fn(x, y - 31.5)
            img.putpixel((x, y), tuple(c) if len(c) == 4 else (*c, 255))
    save_tex(RES, img, name + "_h")
    save_tex(RES, img.transpose(Image.Transpose.ROTATE_90), name + "_v")


def metal(base, half, seed, streak=0.05):
    rnd = random.Random(seed)
    rows = [1 + rnd.uniform(-streak, streak) for _ in range(64)]

    def fn(x, r):
        k = 1.28 if -0.6 * half < r < -0.15 * half else 1.0 - 0.28 * max(0, r / half)
        return shade(base, k * rows[int(r + 31.5)])
    return fn


def braid(dark, light, accent=None):
    """Gewebe im Fischgrätmuster: feine Fäden laufen zur Mitte zusammen (nahtlos über Blockgrenzen)."""
    def fn(x, r):
        k = (x + int(abs(r))) % 16
        if accent and k in (0, 1):
            return accent
        return light if k % 4 < 2 else dark
    return fn


def window(x, r):
    """Stahlmantel mit länglichen Fenstern, durch die das Wasser zu sehen ist."""
    u = x % 32
    if 6 <= u < 26 and abs(r) < 2:
        return (0, 0, 0, 0)
    if 5 <= u < 27 and abs(r) < 3:
        return (58, 66, 78)
    return shade((150, 160, 174), 1.2 if r < -2 else 0.95)


def water(x, r):
    return (120, 215, 255) if (x + int(r)) % 16 in (0, 1, 2) else (40, 150, 240)


def plug(x, r):
    """Netzwerkstecker: heller Kunststoff, goldene Kontakte."""
    if x % 8 < 3 and int(r + 32) % 2 == 0:
        return (232, 190, 80)
    return (205, 213, 222)


# ---------------- Formen ----------------
def bar(p, axis, lo, hi, wa, wb, tex, tint=False, glow=False):
    """Quader entlang axis von lo bis hi, halbe Breiten wa/wb in den beiden anderen Achsen."""
    f, t = [0, 0, 0], [0, 0, 0]
    others = [i for i in range(3) if i != axis]
    f[axis], t[axis] = lo, hi
    for i, w in zip(others, (wa, wb)):
        f[i], t[i] = p[i] - w, p[i] + w
    e = {"from": [round(v, 3) for v in f], "to": [round(v, 3) for v in t], "faces": {}}
    for side, (ua, va) in FACE_AXES.items():
        hu, hv = (t[ua] - f[ua]) / 2, (t[va] - f[va]) / 2
        if ua == axis:
            face = {"texture": f"#{tex}_h", "uv": [lo % 16, 8 - hv, lo % 16 + 2 * hu, 8 + hv]}
        elif va == axis:
            face = {"texture": f"#{tex}_v", "uv": [8 - hu, lo % 16, 8 + hu, lo % 16 + 2 * hv]}
        else:
            face = {"texture": f"#{tex}_h", "uv": [8 - hu, 8 - hv, 8 + hu, 8 + hv]}
        face["uv"] = [round(max(0, min(16, v)), 3) for v in face["uv"]]
        if tint:
            face["tintindex"] = 0
        e["faces"][side] = face
    if glow:
        e["light_emission"] = 15
        e["shade"] = False
    return e


def rounded(p, axis, lo, hi, w, tex, **kw):
    """Rund wirkendes Rohr: zwei gekreuzte Quader (achteckiger Querschnitt)."""
    k = w * 0.62
    return [bar(p, axis, lo, hi, w, k, tex, **kw), bar(p, axis, lo, hi, k, w, tex, **kw)]


def ball(p, w, tex, **kw):
    """Knoten so dick wie das Rohr, Kanten gebrochen."""
    k = w * 0.62
    return [bar(p, 0, p[0] - w, p[0] + w, w, k, tex, **kw), bar(p, 0, p[0] - w, p[0] + w, k, w, tex, **kw),
            bar(p, 0, p[0] - k, p[0] + k, w, w, tex, **kw)]


def span(p, axis, sign, a, b):
    """Abschnitt eines Arms: a und b gemessen von der Blockkante nach innen."""
    return (16 - b, 16 - a) if sign > 0 else (a, b)


def reach(p, axis, sign, w):
    return (p[axis] + w, 16) if sign > 0 else (0, p[axis] - w)


def make(style, kind, t, body, w, node, ring, plate):
    """Schreibt alle Teile einer Leitungsart: body(p, achse, von, bis), node(p), ring/plate(p, achse, richtung)."""
    tex = {f"{n}_{s}": f"crazypc:block/conduit_v3{style}_{n}_{s}" for n in t for s in "hv"}
    for i, p in enumerate(SLOTS):
        base = f"conduit_v3{style}/{kind}_slot{i}_"
        write_model(RES, base + "node", tex, node(p))
        for n, a in AXES.items():
            write_model(RES, base + "core_" + n, tex, body(p, a, p[a] - w, p[a] + w))
        for side, (a, s) in DIRS.items():
            write_model(RES, base + "arm_" + side, tex, body(p, a, *reach(p, a, s, w)))
            write_model(RES, base + "ring_" + side, tex, ring(p, a, s))
            write_model(RES, base + "plate_" + side, tex, plate(p, a, s))


def tex(style, name, fn):
    os.makedirs(os.path.join(RES, "assets/crazypc/textures/block"), exist_ok=True)
    strip(f"conduit_v3{style}_{name}", fn)


def rj45(p, a, s, w):
    """Stecker am Gerät: farbige Knickschutztülle, davor der helle Stecker."""
    return [bar(p, a, *span(p, a, s, 0, 1.6), 1.1, 0.9, "plug"),
            *rounded(p, a, *span(p, a, s, 1.6, 3.0), w + 0.2, "cable", tint=True)]


# ---------------- a: Werkstatt ----------------
tex("a", "copper", metal((196, 112, 66), 4, 1))
tex("a", "solder", metal((226, 150, 98), 5, 2))
tex("a", "brass", metal((214, 176, 88), 5, 3))
tex("a", "cable", lambda x, r: shade((225, 225, 225), 1.13 if -2 < r < 0 else 0.95))
tex("a", "plug", plug)
make("a", "water", ["copper", "solder", "brass"], lambda p, a, lo, hi: rounded(p, a, lo, hi, 0.95, "copper"), 0.95,
     lambda p: ball(p, 1.1, "solder"),
     lambda p, a, s: rounded(p, a, *span(p, a, s, 0, 0.75), 1.12, "solder"),
     lambda p, a, s: [bar(p, a, *span(p, a, s, 0, 0.6), 1.24, 1.24, "brass"),
                      *rounded(p, a, *span(p, a, s, 0.6, 2.2), 1.2, "brass")])
make("a", "network", ["cable", "plug"], lambda p, a, lo, hi: rounded(p, a, lo, hi, 0.6, "cable", tint=True), 0.6,
     lambda p: ball(p, 0.6, "cable", tint=True), lambda p, a, s: [], lambda p, a, s: rj45(p, a, s, 0.6))

# ---------------- b: Gaming-PC ----------------
tex("b", "hose", braid((26, 28, 34), (52, 56, 66), (40, 150, 240)))
tex("b", "chrome", metal((196, 204, 216), 5, 4, 0.03))
tex("b", "cable", braid((190, 190, 190), (245, 245, 245)))
tex("b", "comb", metal((34, 37, 44), 5, 5))
make("b", "water", ["hose", "chrome"], lambda p, a, lo, hi: rounded(p, a, lo, hi, 1.0, "hose"), 1.0,
     lambda p: ball(p, 1.12, "chrome"), lambda p, a, s: [],
     lambda p, a, s: [*rounded(p, a, *span(p, a, s, 0, 1.0), 1.24, "chrome"),
                      *rounded(p, a, *span(p, a, s, 1.0, 1.4), 1.05, "chrome"),
                      *rounded(p, a, *span(p, a, s, 1.4, 2.8), 1.2, "chrome")])
make("b", "network", ["cable", "comb"], lambda p, a, lo, hi: rounded(p, a, lo, hi, 0.7, "cable", tint=True), 0.7,
     lambda p: ball(p, 0.7, "cable", tint=True),
     lambda p, a, s: [bar(p, a, *span(p, a, s, 0, 0.4), 1.0, 1.0, "comb")],
     lambda p, a, s: [bar(p, a, *span(p, a, s, 0, 2.2), 1.1, 1.1, "comb")])

# ---------------- c: Leuchtlinie ----------------
tex("c", "steel", window)
tex("c", "rim", metal((112, 122, 138), 5, 6))
tex("c", "water", water)
tex("c", "dark", metal((40, 44, 54), 3, 7))
tex("c", "light", lambda x, r: (255, 255, 255) if x % 32 < 24 else (190, 190, 190))


def lit_cable(p, a, lo, hi):
    return [bar(p, a, lo, hi, 0.7, 0.7, "dark"), bar(p, a, lo, hi, 0.76, 0.24, "light", tint=True, glow=True),
            bar(p, a, lo, hi, 0.24, 0.76, "light", tint=True, glow=True)]


make("c", "water", ["steel", "rim", "water"],
     lambda p, a, lo, hi: [bar(p, a, lo, hi, 1.0, 1.0, "steel"), bar(p, a, lo, hi, 0.8, 0.8, "water", glow=True)], 1.0,
     lambda p: ball(p, 1.15, "rim"), lambda p, a, s: [bar(p, a, *span(p, a, s, 0, 0.4), 1.12, 1.12, "rim")],
     lambda p, a, s: [bar(p, a, *span(p, a, s, 0, 1.2), 1.24, 1.24, "rim")])
make("c", "network", ["dark", "light"], lit_cable, 0.7,
     lambda p: [bar(p, 0, p[0] - 0.7, p[0] + 0.7, 0.7, 0.7, "dark"),
                bar(p, 0, p[0] - 0.76, p[0] + 0.76, 0.24, 0.24, "light", tint=True, glow=True),
                bar(p, 1, p[1] - 0.76, p[1] + 0.76, 0.24, 0.24, "light", tint=True, glow=True),
                bar(p, 2, p[2] - 0.76, p[2] + 0.76, 0.24, 0.24, "light", tint=True, glow=True)],
     lambda p, a, s: [],
     lambda p, a, s: [bar(p, a, *span(p, a, s, 0, 1.4), 1.05, 1.05, "dark"),
                      bar(p, a, *span(p, a, s, 1.0, 1.25), 1.1, 1.1, "light", tint=True, glow=True)])
print("Drei Entwürfe fertig")
