"""Bausteine für design_boxes.py: Membranen, Metallringe und Gehäuse mit echter Tiefe."""
import json
import math
import os
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
T = "crazypc:block/boxen/"
WOOD = [(46, 28, 19), (71, 44, 29), (96, 61, 40), (121, 79, 52), (150, 102, 70)]
COPPER = [(66, 42, 32), (104, 68, 50), (142, 96, 70), (176, 126, 94), (212, 166, 130)]
GOLD = [(98, 74, 18), (150, 116, 30), (196, 156, 46), (226, 188, 74), (246, 220, 130)]
GRAPHITE_HELL = GRAPHITE[2:] + [GRAPHITE[5]]
HORN = [(58, 62, 66), (96, 102, 106), (134, 140, 144), (168, 174, 178), (200, 206, 210)]
STOFF = [(62, 52, 38), (104, 88, 64), (142, 122, 90), (172, 150, 114), (198, 178, 142)]
LEDER = [(22, 18, 17), (36, 29, 27), (52, 42, 38), (70, 57, 51), (94, 78, 70)]
STAGE = [(30, 34, 43), (50, 56, 70), (76, 84, 102), (108, 118, 138), (150, 160, 180)]
WHITE = [(150, 154, 160), (184, 188, 194), (212, 215, 220), (230, 232, 236), (246, 247, 249)]
P = 4                                    # Pixel je Einheit auf den Vorderseiten


def driver(img, cx, cy, r, cone, cap, trim=None):
    """Membran mit Licht von oben links, Sicke und Staubkappe; Angaben in Einheiten ab der linken oberen Ecke.
    trim: Metallring außen herum, mit Schrauben, liegt noch innerhalb von r."""
    if trim:
        metal_ring(img, cx, cy, r, trim)
        r -= 0.45
    cx, cy, r = cx * P, cy * P, r * P
    for y in range(int(cy - r) - 1, int(cy + r) + 2):
        for x in range(int(cx - r) - 1, int(cx + r) + 2):
            dx, dy = (x + 0.5 - cx) / r, (y + 0.5 - cy) / r
            d = math.hypot(dx, dy)
            if d > 1:
                continue
            light = (-dx - dy) / 2                       # -1 … 1
            if d > 0.9:
                c = GRAPHITE[0]
            elif d > 0.74:                               # Gummisicke: gewölbt
                w = 1 - abs((d - 0.82) / 0.08)
                c = mix(GRAPHITE[0], GRAPHITE[3], max(0, min(1, w * (0.55 + light * 0.6))))
            elif d > 0.3:                                # Membran geht nach innen: Licht liegt gegenüber
                c = mix(cone[1], cone[3], max(0, min(1, 0.45 - light * 0.75 + (d - 0.5) * 0.4)))
            else:                                        # Staubkappe wölbt sich heraus
                c = mix(cap[1], cap[4], max(0, min(1, 0.5 + light * 1.3 + (0.15 - d))))
            px(img, x, y, c)


def metal_ring(img, cx, cy, r, ramp):
    """Gedrehter Metallring: oben links hell, unten rechts dunkel, mit Schattenkante zur Schallwand und vier Schrauben."""
    cx, cy, r = cx * P, cy * P, r * P
    for y in range(int(cy - r) - 2, int(cy + r) + 3):
        for x in range(int(cx - r) - 2, int(cx + r) + 3):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            if d <= r:
                px(img, x, y, mix(ramp[1], ramp[4], max(0, min(1, 0.45 - (dx + dy) / d * 0.38 if d else 0))))
            elif d <= r + 1 and dx + dy > 0:
                px(img, x, y, GRAPHITE[0])
    if r > 11:
        for a in (45, 135, 225, 315):
            px(img, int(cx + math.cos(math.radians(a)) * (r - 0.9)), int(cy + math.sin(math.radians(a)) * (r - 0.9)), ramp[0])


def baffle(w, h, ramp, seed):
    """Schallwand von w × h Einheiten; der Rest des Bildes wiederholt nur den Grund."""
    img = new(64)
    material(img, 0, 0, 63, 63, ramp, base=1, seed=seed, streak=False)
    bevel(img, 0, 0, int(w * P) - 1, int(h * P) - 1, ramp, hi=3)
    return img


def slot(img, x0, y0, x1, y1):
    """Bassreflex-Öffnung mit heller Unterkante."""
    x0, y0, x1, y1 = (int(v * P) for v in (x0, y0, x1, y1))
    rect(img, x0, y0, x1 - 1, y1 - 1, GRAPHITE[0])
    rect(img, x0, y1, x1 - 1, y1, GRAPHITE[4])


def wood(seed=4):
    """Furnier mit senkrechter Maserung."""
    import random
    rnd, img = random.Random(seed), new()
    for x in range(32):
        base = 0.45 + 0.28 * math.sin(x * 0.9 + rnd.random()) + rnd.uniform(-0.12, 0.12)
        for y in range(32):
            t = base - 0.18 + 0.12 * math.sin(y * 0.22 + x * 0.6) + rnd.uniform(-0.05, 0.05)
            px(img, x, y, mix(WOOD[1], WOOD[3], max(0, min(1, t))))
    return img


def plain(ramp, seed, base=2):
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=base, seed=seed)
    bevel(img, 0, 0, 31, 31, ramp)
    return img


def flat(ramp, seed, base=2):
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=base, seed=seed, streak=False)
    return img


def grille(img, x0, y0, x1, y1, dark=0.5):
    """Lochblech über einen Bereich (Einheiten): abgedunkelt mit versetzten Löchern, dahinter bleibt alles zu ahnen."""
    for y in range(int(y0 * P), int(y1 * P)):
        for x in range(int(x0 * P), int(x1 * P)):
            hole = (x + (y // 2 % 2) * 2) % 4 < 2 and y % 2 == 0
            c = get(img, x, y)[:3]
            px(img, x, y, mix(c, (0, 0, 0), dark) if hole else mix(c, GRAPHITE[4], 0.3))


def front(x0, y0, x1, y1, z, holes, depth=1.0, side="#side", rand=0, stufe=True):
    """Front mit echter Tiefe: vorn eine Platte mit runden Löchern, dahinter die Rückwand mit den Membranen. holes: (u, v, r)
    in Einheiten ab der linken oberen Ecke, wie bei driver(). Beide Flächen zeigen dieselbe Textur, so passt alles zusammen."""
    w, h = x1 - x0, y1 - y0
    out = platte(x0, x1, y1, z, z + depth, w, h, holes, (0, h))
    if stufe:                                            # Sicke als Zwischenstufe, die Membran liegt noch tiefer
        for u, v, r in holes:
            if r >= 2.2:
                out += platte(x0, x1, y1, z + depth * 0.5, z + depth, w, h, [(u, v, r * 0.8)], (v - r, v + r), (u - r, u + r))
    return out


def platte(x0, x1, y1, z0, z1, w, h, holes, rows, cols=None):
    """Streifen einer Platte rund um die Löcher; gleiche Nachbarstreifen werden zusammengefasst."""
    cols = cols or (0, w)
    cuts = {rows[0], rows[1]}
    for u, v, r in holes:
        n = max(6, round(r * (2 if r > 5 else 3.4)))
        cuts |= {round(v - r + 2 * r * i / n, 3) for i in range(n + 1)}
    cuts = sorted(c for c in cuts if rows[0] <= c <= rows[1])
    spans = []
    for a, b in zip(cuts, cuts[1:]):
        free, m = [cols], (a + b) / 2
        for u, v, r in holes:
            if abs(m - v) < r:
                d = math.sqrt(r * r - (m - v) ** 2)
                free = [p for f, t in free for p in ((f, min(t, u - d)), (max(f, u + d), t)) if p[1] - p[0] > 0.05]
        if spans and spans[-1][2] == free:
            spans[-1][1] = b
        else:
            spans.append([a, b, free])
    out = []
    for a, b, free in spans:
        for f, t in free:
            e = box((x1 - t, y1 - b, z0), (x1 - f, y1 - a, z1), "#tief", only=("east", "west", "up", "down"))
            out.append(rounded(with_face(e, "north", "#front", [round(q, 3) for q in (f, a, t, b)])))
    return out


def rounded(e):
    e["from"] = [round(c, 3) for c in e["from"]]
    e["to"] = [round(c, 3) for c in e["to"]]
    return e


def cap(u, v, r, z0, z1, tex="#cap"):
    x = 16 - u
    return [box((x - r, v - r * 0.6, z0), (x + r, v + r * 0.6, z1), tex), box((x - r * 0.6, v - r, z0), (x + r * 0.6, v + r, z1), tex)]


def feet(x0, x1, z0, z1, h=0.5, s=1.5):
    return [box((x, 0, z), (x + s, h, z + s), "#foot") for x in (x0, x1 - s) for z in (z0, z1 - s)]


def front_box(x0, y0, z0, x1, y1, z1, side="#side", front="#front"):
    """Gehäuse, Vorderseite im 4-Pixel-Maßstab."""
    return with_face(box((x0, y0, z0), (x1, y1, z1), side), "north", front, (0, 0, x1 - x0, y1 - y0))


TEX = {"tief": T + "gummi", "ring": T + "alu", "cap": T + "alu_dunkel", "foot": T + "gummi", "led": T + "led"}


def tex(front, side, **more):
    return {"side": T + side, "front": T + front, **TEX, **{k: T + v for k, v in more.items()}}


MEMBRAN, KAPPEN, TEILE = [], [], {}


def schreibe(name, t, e):
    """Modell schreiben und die Membranen, die seit dem letzten Modell dazugekommen sind, als bewegliche Teile daneben:
    <name> sind die großen, <name>_hoch die Hochtöner."""
    TEILE[name] = (t, json.loads(json.dumps(e)))
    write_model(RES, "boxen/" + name, t, e)
    if not MEMBRAN:
        return
    echt = [m for m in MEMBRAN if m[6] >= 1 or name == "horn"]    # kleinere Löcher sind Bassreflexrohre
    gross = [m for m in echt if m[6] >= 2]
    membranen(name, t, gross or echt)
    if gross and len(gross) < len(echt):
        membranen(name + "_hoch", t, [m for m in echt if m[6] < 2])
    MEMBRAN.clear()
    KAPPEN.clear()


def membranen(name, t, liste):
    out = []
    for x1, y1, z, tiefe, u, v, rad, stufe in liste:
        rr = rad * 0.8 if stufe and rad >= 2.2 else rad
        n = max(6, round(rr * (2 if rr > 5 else 3)))
        for i in range(n):
            a, b = v - rr + 2 * rr * i / n, v - rr + 2 * rr * (i + 1) / n
            h = math.sqrt(rr * rr - ((a + b) / 2 - v) ** 2)
            q = box((x1 - u - h, y1 - b, z + tiefe), (x1 - u + h, y1 - a, z + tiefe + 0.05), "#front", only=("north",))
            out.append(rounded(with_face(q, "north", "#front", [round(w, 3) for w in (u - h, a, u + h, b)])))
        out += [k for ku, kv, teile in KAPPEN if (ku, kv) == (u, v) for k in teile]
    write_model(RES, "boxen/bewegt/" + name, t, json.loads(json.dumps(out)))


def ganz(name, t, *teile):
    """Alle Teile zusammen: so sieht der Gegenstand im Inventar aus."""
    write_model(RES, f"boxen/{name}_ganz", t, [e for n in teile for e in json.loads(json.dumps(TEILE[f"{name}_{n}"][1]))])


def korpus(x0, y0, x1, y1, z, z1, holes, depth=1.0, side="#side", stufe=True):
    """Gehäuse mit vertiefter Front; hinter der Platte liegt der Körper, dessen Vorderseite die Membranen zeigt."""
    MEMBRAN.extend((x1, y1, z, depth, u, v, r, stufe) for u, v, r in holes)
    b = with_face(box((x0, y0, z + depth), (x1, y1, z1), side), "north", "#front", (0, 0, x1 - x0, y1 - y0))
    rahmen = [box((x0, y0, z + 0.02), (x0 + 0.02, y1, z + depth), side, only=("west",)), box((x1 - 0.02, y0, z + 0.02), (x1, y1, z + depth), side, only=("east",)),
              box((x0, y1 - 0.02, z + 0.02), (x1, y1, z + depth), side, only=("up",)), box((x0, y0, z + 0.02), (x1, y0 + 0.02, z + depth), side, only=("down",))]
    return [b] + rahmen + front(x0, y0, x1, y1, z, holes, depth, side, stufe=stufe)


def kappe(x1, y1, z, u, v, r, depth=1.0, h=0.45, t="#cap"):
    teile = [rounded(e) for e in cap(16 - (x1 - u), y1 - v, r, z + depth - h, z + depth, t)]
    KAPPEN.append((u, v, json.loads(json.dumps(teile))))
    return teile
