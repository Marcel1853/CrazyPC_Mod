"""Entwurf: Chunk-Anker – sehr teurer Chunkloader, nicht herstellbar, nur in einer CrazyPC-Struktur zu finden.

Aufruf: python3 design_chunkloader.py <src/main/resources>
Erzeugt models/block/chunkloader_v2/anchor[_on].json und Texturen chunkloader_v2_*:
Alter Hightech-Fund – dunkler Stahlrahmen mit Messingbeschlägen und Nieten, vier Säulen mit Kühlrippen, in der Mitte
ein türkis leuchtender Kern hinter Glas, darüber schwebt ein 3 × 3-Raster als Hologramm (die geladenen Chunks).
Vorn eine Anzeige mit 3 × 3 Lämpchen. Im Betrieb glühen Kern, Raster und Lämpchen.
"""
import math
import random
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/chunkloader_v2_"
STEEL = [(10, 12, 15), (20, 23, 28), (32, 37, 44), (48, 55, 64), (72, 82, 94), (118, 130, 146)]
BRASS = [(64, 40, 12), (110, 74, 24), (158, 112, 40), (204, 156, 64), (236, 198, 108), (255, 240, 190)]
TEAL = [(4, 40, 44), (8, 74, 80), (16, 120, 126), (40, 190, 190), (130, 240, 230), (220, 255, 250)]
PATINA = (70, 150, 120)
YELLOW, BLACK = (226, 178, 40), (20, 20, 22)


def ramp_at(ramp, t):
    """Wert 0..1 entlang der Farbrampe (weich gemischt)."""
    t = max(0.0, min(1.0, t)) * (len(ramp) - 1)
    i = min(int(t), len(ramp) - 2)
    return mix(ramp[i], ramp[i + 1], t - i)


def metal(ramp, seed, lo=0.25, hi=0.62):
    """Metallfläche: oben heller, schräger Glanzstreifen, gebürstete Striche, feine Kratzer, unten Schmutz."""
    rnd = random.Random(seed)
    img = new()
    rows = [rnd.uniform(-0.04, 0.04) for _ in range(32)]
    for y in range(32):
        for x in range(32):
            t = hi - (hi - lo) * y / 31 + rows[y] + rnd.uniform(-0.025, 0.025)
            d = (x + y * 0.8) / 32                                   # Glanzstreifen schräg
            if 0.45 < d < 0.75:
                t += 0.16 * math.sin((d - 0.45) / 0.3 * math.pi)
            px(img, x, y, ramp_at(ramp, t))
    for _ in range(7):                                               # Kratzer
        x, y, n = rnd.randrange(2, 28), rnd.randrange(2, 28), rnd.randrange(2, 5)
        dx = rnd.choice((1, -1))
        for i in range(n):
            shade(img, x + i * dx, y + i // 2, 0.28)
    for x in range(32):                                              # Schmutz unten
        for y in range(27, 32):
            if rnd.random() < 0.35:
                shade(img, x, y, -0.18)
    return img


def rivet(img, x, y, ramp=BRASS):
    px(img, x, y, ramp[5]); px(img, x + 1, y, ramp[3])
    px(img, x, y + 1, ramp[2]); px(img, x + 1, y + 1, ramp[0])


def worn(img, seed):
    """Abgenutzte Kanten: hier und da blankes Metall am Rand."""
    rnd = random.Random(seed)
    for i in range(32):
        for x, y in ((i, 0), (i, 31), (0, i), (31, i)):
            if rnd.random() < 0.18:
                shade(img, x, y, 0.35)


def seam(img, x0, y0, x1, y1, ramp):
    """Eingelassene Fuge: dunkle Linie, darunter/rechts ein heller Grat."""
    rect(img, x0, y0, x1, y1, ramp[0])
    if y0 == y1:
        rect(img, x0, y0 + 1, x1, y1 + 1, ramp[4])
    else:
        rect(img, x0 + 1, y0, x1 + 1, y1, ramp[4])


def steel():
    img = metal(STEEL, 301)
    seam(img, 0, 15, 31, 15, STEEL)
    seam(img, 15, 0, 15, 31, STEEL)
    bevel(img, 0, 0, 31, 31, STEEL, hi=5)
    worn(img, 311)
    for x, y in ((2, 2), (28, 2), (2, 28), (28, 28), (12, 2), (18, 28)):
        rivet(img, x, y)
    return img


def steel_side():
    """Seiten des Sockels: Lüftungsgitter, Typenschild und Warnstreifen."""
    img = metal(STEEL, 303)
    rect(img, 4, 4, 19, 17, STEEL[1])
    vent_slots(img, 5, 5, 18, 16, STEEL, step=3)
    bevel(img, 4, 4, 19, 17, STEEL, inset=True)
    rect(img, 22, 5, 28, 12, BRASS[3])                                # Typenschild
    bevel(img, 22, 5, 28, 12, BRASS)
    for y in (7, 9):
        rect(img, 23, y, 27, y, BRASS[1])
    rect(img, 23, 11, 25, 11, BRASS[1])
    for x in range(1, 31):                                            # Warnstreifen
        for y in range(22, 27):
            px(img, x, y, YELLOW if ((x + y) // 3) % 2 == 0 else BLACK)
    rect(img, 1, 21, 30, 21, STEEL[0])
    rect(img, 1, 27, 30, 27, STEEL[4])
    bevel(img, 0, 0, 31, 31, STEEL, hi=5)
    worn(img, 313)
    for x, y in ((1, 1), (29, 1), (1, 29), (29, 29)):
        rivet(img, x, y)
    return img


def top():
    """Deckel oben: Emitterring aus Messing mit Speichen, Ecken verschraubt."""
    img = metal(STEEL, 305, 0.3, 0.55)
    for y in range(32):
        for x in range(32):
            r = math.hypot(x - 15.5, y - 15.5)
            if 10 <= r < 12.5:
                px(img, x, y, ramp_at(BRASS, 0.45 + 0.3 * math.cos(math.atan2(y - 15.5, x - 15.5) - 2.3)))
            elif 12.5 <= r < 13.3 or 9.3 <= r < 10:
                px(img, x, y, STEEL[0])
            elif r < 9.3 and (abs(x - 15.5) < 0.6 or abs(y - 15.5) < 0.6):
                px(img, x, y, STEEL[4])
    bevel(img, 0, 0, 31, 31, STEEL, hi=5)
    for x, y in ((2, 2), (28, 2), (2, 28), (28, 28)):
        rivet(img, x, y)
    return img


def brass():
    """Poliertes Messing mit eingravierten Leiterbahnen und etwas Grünspan."""
    rnd = random.Random(302)
    img = metal(BRASS, 302, 0.35, 0.72)
    for y0 in (5, 13, 21, 27):                                       # Gravur
        x = rnd.randrange(0, 6)
        while x < 31:
            n = rnd.randrange(3, 8)
            rect(img, x, y0, min(31, x + n), y0, BRASS[1])
            px(img, min(31, x + n), y0, BRASS[0])
            if rnd.random() < 0.5:
                rect(img, min(31, x + n), y0 - 2, min(31, x + n), y0, BRASS[1])
            x += n + rnd.randrange(2, 5)
    for _ in range(26):                                              # Grünspan
        x, y = rnd.randrange(32), rnd.randrange(32)
        px(img, x, y, mix(get(img, x, y), PATINA, 0.55))
    bevel(img, 0, 0, 31, 31, BRASS, hi=5)
    return img


def front(on):
    """Vorderseite: Messingrahmen, 3 × 3 Lämpchen mit Fassung (Mitte = eigener Chunk), Gravur und Schrauben."""
    img = steel_side()
    rect(img, 5, 2, 26, 29, STEEL[2])
    for y in range(3, 26):
        for x in range(6, 26):
            px(img, x, y, ramp_at(BRASS, 0.75 - 0.4 * (y - 3) / 23))
    bevel(img, 6, 3, 25, 25, BRASS, hi=5)
    rect(img, 8, 5, 23, 22, STEEL[0])
    bevel(img, 8, 5, 23, 22, STEEL, inset=True)
    for gy in range(3):
        for gx in range(3):
            x, y = 9 + gx * 5, 6 + gy * 5
            middle = gx == 1 and gy == 1
            ramp = (BRASS if middle else TEAL) if on else GRAPHITE
            rect(img, x, y, x + 3, y + 3, STEEL[3])                 # Fassung
            rect(img, x + 1, y + 1, x + 2, y + 2, ramp[3])
            px(img, x + 1, y + 1, ramp[5] if on else ramp[4])        # Glanzpunkt
    for x in range(8, 24, 2):                                        # Gravur unter der Anzeige
        px(img, x, 24, BRASS[1])
    rect(img, 6, 27, 25, 28, STEEL[1])
    for x in range(7, 25):
        if x % 3:
            px(img, x, 27, TEAL[3] if on else STEEL[3])
    for x, y in ((6, 3), (24, 3), (6, 24), (24, 24)):
        rivet(img, x, y, STEEL)
    return img


def fins():
    """Säulen: runde Wirkung (in der Mitte hell), Kühlrippen mit Glanz oben und Schatten unten."""
    img = new()
    for y in range(32):
        for x in range(32):
            t = 0.6 - 0.45 * abs(x - 11) / 20
            if y % 4 == 0:
                t += 0.18
            elif y % 4 == 3:
                t -= 0.28
            px(img, x, y, ramp_at(STEEL, t))
    return img


def core(on):
    """Kern: heller Mittelpunkt, Raster, Funken; aus = dunkles Türkis mit schwachem Raster."""
    rnd = random.Random(304)
    img = new()
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5) / 22
            c = ramp_at(TEAL, (1 - d) * (1.0 if on else 0.45))
            if x % 8 in (0, 7) or y % 8 in (0, 7):
                c = mix(c, TEAL[5] if on else TEAL[2], 0.35)
            px(img, x, y, c)
    if on:
        for _ in range(14):
            px(img, rnd.randrange(32), rnd.randrange(32), (255, 255, 255))
    return img


def shell():
    """Glas um den Kern: fast durchsichtig, mit Lichtkante."""
    img = new()
    for y in range(32):
        for x in range(32):
            edge = x in (0, 31) or y in (0, 31)
            glare = 3 <= x - y + 10 <= 5
            px(img, x, y, (200, 240, 240), 150 if edge else 70 if glare else 22)
    return img


def holo():
    """Hologramm (nur im Betrieb): 3 × 3 Chunks mit Rahmen, jedes Feld leicht gefüllt, die Mitte (eigener Chunk)
    heller, in den Feldern kleine Eckmarken."""
    img = new()
    for gy in range(3):
        for gx in range(3):
            x0, y0 = 2 + gx * 10, 2 + gy * 10
            mid = gx == 1 and gy == 1
            for y in range(y0, y0 + 8):
                for x in range(x0, x0 + 8):
                    px(img, x, y, TEAL[4] if mid else TEAL[3], 120 if mid else 45)
            for dx, dy in ((0, 0), (7, 0), (0, 7), (7, 7)):
                px(img, x0 + dx, y0 + dy, TEAL[5], 230)
    for i in (0, 1, 10, 11, 20, 21, 30, 31):
        for j in range(32):
            px(img, i, j, TEAL[4], 220)
            px(img, j, i, TEAL[4], 220)
    return img


def model(on):
    s = "_on" if on else ""
    t = {"steel": B + "steel", "side": B + "side", "top": B + "top", "brass": B + "brass", "front": B + "front" + s, "fins": B + "fins",
         "core": B + "core" + s, "shell": B + "shell"}
    if on:
        t["holo"] = B + "holo"
    e = [
        with_face(box((0, 0, 0), (16, 4, 16), {"*": "#side", "up": "#steel", "down": "#steel"}, uv=(0, 4, 16, 8)),
                  "north", "#front", uv=(0, 4, 16, 12)),                                   # Sockel mit Anzeige
        box((0.5, 4, 0.5), (15.5, 5, 15.5), "#brass"),                                     # Messingkante
        box((2, 5, 2), (14, 6, 14), "#steel"),                                             # Stufe
        box((1, 12, 1), (15, 13, 15), "#brass"),                                           # Deckelkante
        with_face(box((2.5, 13, 2.5), (13.5, 14.5, 13.5), "#steel"), "up", "#top"),        # Deckel
        box((5, 14.5, 5), (11, 14.75, 11), "#brass"),                                      # Emitterplatte
        box((6, 14.5, 6), (10, 15, 10), "#brass"),                                         # Halter Hologramm
        box((7, 15, 7), (9, 15.5, 9), "#core", glow=on),                                    # Projektor
    ]
    for x in (1.5, 12.5):                                                                  # vier Säulen
        for z in (1.5, 12.5):
            e += [box((x, 6, z), (x + 2, 12, z + 2), "#fins"),
                  box((x - 0.25, 10, z - 0.25), (x + 2.25, 10.75, z + 2.25), "#brass")]     # Messingband
    for x0, z0, x1, z1 in ((3.5, 2, 12.5, 2.75), (3.5, 13.25, 12.5, 14), (2, 3.5, 2.75, 12.5), (13.25, 3.5, 14, 12.5)):
        e.append(box((x0, 6, z0), (x1, 6.75, z1), "#brass"))                               # Leitungsringe unten
    for x in (3, 12.25):                                                                   # Stäbe an den Deckelecken
        for z in (3, 12.25):
            e += [box((x, 14.5, z), (x + 0.75, 16, z + 0.75), "#brass"),
                  box((x - 0.125, 16, z - 0.125), (x + 0.875, 16.75, z + 0.875), "#core", glow=on)]
    e += [box((4.5, 6, 4.5), (11.5, 12, 11.5), "#shell"),                                 # Glas
          box((5.5, 6.5, 5.5), (10.5, 11.5, 10.5), "#core", glow=on)]                      # leuchtender Kern
    if on:                                                                                 # Energiestrahlen
        e += [box((3.5, 8.75, 7.6), (4.5, 9.25, 8.4), "#core", glow=True),
              box((11.5, 8.75, 7.6), (12.5, 9.25, 8.4), "#core", glow=True),
              box((7.6, 8.75, 3.5), (8.4, 9.25, 4.5), "#core", glow=True),
              box((7.6, 8.75, 11.5), (8.4, 9.25, 12.5), "#core", glow=True)]
    if on:
        e.append(box((1, 17.5, 1), (15, 17.51, 15), "#holo", uv=(0, 0, 16, 16), only=("up", "down"), glow=True))  # schwebendes Raster
    write_model(RES, "chunkloader_v2/anchor" + s, t, e, particle=B + "steel")


save_tex(RES, steel(), "chunkloader_v2_steel")
save_tex(RES, steel_side(), "chunkloader_v2_side")
save_tex(RES, top(), "chunkloader_v2_top")
save_tex(RES, brass(), "chunkloader_v2_brass")
save_tex(RES, fins(), "chunkloader_v2_fins")
save_tex(RES, shell(), "chunkloader_v2_shell")
save_tex(RES, holo(), "chunkloader_v2_holo")
for on in (False, True):
    s = "_on" if on else ""
    save_tex(RES, front(on), "chunkloader_v2_front" + s)
    save_tex(RES, core(on), "chunkloader_v2_core" + s)
    model(on)
print("Chunk-Anker fertig")
