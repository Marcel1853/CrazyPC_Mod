"""Schmelzofen (2 × 2 × 2 Blöcke) in drei Stufen: voller, glatter Würfel wie ein Ofen, dazu Gehäuse, Leuchtstreifen und Anzeige der Computer.

Stufe 1 Ofen, Stufe 2 Schmelzofen, Stufe 3 PC-Gehäuse; je Stufe eine Ofenwand, ein Ofenkern und ein Anschluss für alle vier Leitungen.

Aufruf: python3 design_smelter.py <src/main/resources>. Schreibt Bilder, Modelle, Blockzustände, Items und Beute.
Steht der Ofen, zeigt jeder der acht Blöcke sein Achtel des großen Modells (cell 1–8, 0 = einzelner Block).
Jede Seite ist ein Bild aus 64 × 64 Pixeln. Stein, Metall und Glut sind in 2 × 2 großen Kästchen gezeichnet (Raster 32 × 32), nur Anzeige und Gitter sind feiner.
"""
import copy
import json
import math
import os
import random
import sys

from model_kit import auto_uv, box, write_model
from pixel import BLUE, GRAPHITE, VIOLET, mix, new, px, rect

RES = sys.argv[1]
B = "crazypc:block/smelter_v1/"
STONE = [(44, 44, 47), (70, 70, 73), (96, 96, 99), (120, 120, 123), (144, 144, 146), (170, 170, 172)]
CASE = [(13, 15, 20), (24, 27, 35), (33, 37, 47), (43, 48, 61), (58, 65, 82), (84, 94, 116)]
METAL = [(74, 76, 82), (110, 112, 118), (140, 142, 148), (168, 170, 175), (196, 198, 202), (224, 226, 229)]
FIRE = [(122, 30, 10), (196, 68, 14), (240, 124, 20), (255, 176, 40), (255, 222, 90), (255, 250, 205)]


def cell(img, x, y, c):
    rect(img, x * 2, y * 2, x * 2 + 1, y * 2 + 1, c)


def cells(img, x0, y0, x1, y1, c):
    rect(img, x0 * 2, y0 * 2, x1 * 2 + 1, y1 * 2 + 1, c)


def cobble(img, x0, y0, x1, y1, seed):
    """Feldsteine: unregelmäßige Steine mit heller Oberseite und dunklen Fugen."""
    rnd = random.Random(seed)
    pts = [(gx * 7 + rnd.uniform(0, 3) + (gy % 2) * 3.5, gy * 5 + rnd.uniform(0, 1.6), rnd.choice((2, 3, 3))) for gx in range(-1, 6) for gy in range(-1, 8)]

    def near(x, y):
        return sorted((abs(x - p[0]) * .8 + abs(y - p[1]), i) for i, p in enumerate(pts))[:2]
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            (d0, i), (d1, _) = near(x, y)
            tone = pts[i][2]
            if d1 - d0 < .8:
                c = STONE[1]
            elif near(x, y - 1)[0][1] != i:
                c = STONE[tone + 1]
            else:
                c = mix(STONE[tone], STONE[tone - 1], .35) if rnd.random() < .12 else STONE[tone]
            cell(img, x, y, c)


def slab(img, x0, y0, x1, y1, ramp, base, seed, streak=False):
    """Glatte Fläche mit wenigen leicht anderen Kästchen; streak = liegende Striche."""
    rnd = random.Random(seed)
    for y in range(y0, y1 + 1):
        x = x0
        while x <= x1:
            n = rnd.randint(2, 6) if streak else 1
            r = rnd.random()
            c = ramp[base] if r < .62 else mix(ramp[base], ramp[base - 1], .55) if r < .84 else mix(ramp[base], ramp[base + 1], .45)
            cells(img, x, y, min(x1, x + n - 1), y, c)
            x += n


def border(img, ramp):
    """Gehäusekante rundum, ein Kästchen breit: oben und links heller."""
    cells(img, 0, 0, 31, 0, ramp[4]); cells(img, 0, 0, 0, 31, ramp[3]); cells(img, 31, 0, 31, 31, ramp[1]); cells(img, 0, 31, 31, 31, ramp[0])


def strip(img, x0, x1, y, on):
    """Leuchtstreifen der Computer, blau nach violett."""
    for x in range(x0, x1 + 1):
        c = mix(BLUE[3], VIOLET[3], (x - x0) / max(1, x1 - x0))
        cell(img, x, y, c if on else mix(c, CASE[0], .8))


def mesh(img, x0, y0, x1, y1):
    """Lochgitter der Computer."""
    for y in range(y0, y1 + 1, 3):
        for x in range(x0 + (y // 3 % 2), x1 + 1, 3):
            rect(img, x, y, x + 1, y + 1, CASE[0]); px(img, x + 1, y + 1, CASE[4])


def display(img, x0, y0, x1, y1, on, rows):
    """Anzeige in feinen Pixeln: links ein Balken je Reihe, rechts die Temperaturkurve."""
    for y in range(y0, y1 + 1):
        rect(img, x0, y, x1, y, mix((20, 24, 48), (40, 24, 70), (y - y0) / (y1 - y0)) if on else CASE[0])
    if not on:
        for i in range(5):
            rect(img, x0 + 2 + i, y0 + 6 - i, x0 + 3 + i, y0 + 6 - i, CASE[2])
        return
    step = 4 if rows <= 4 else 3
    for i, h in enumerate((7, 4, 8, 5, 7, 3)[:rows]):
        x = x0 + 3 + i * step
        rect(img, x, y1 - 2 - h, x + step - 2, y1 - 2, FIRE[3]); rect(img, x, y1 - 2 - h, x + step - 2, y1 - 2 - h, FIRE[4])
    left = x0 + 5 + rows * step
    w = x1 - left - 2
    for i in range(w):
        y = y1 - 3 - round((y1 - y0 - 6) * (1 - math.exp(-i / (w / 3))))
        rect(img, left + i, y, left + i, y + 1, (130, 205, 255))


ARCH = ((10, 21), (8, 23), (7, 24))


def arch(y0, y1, x0=6, x1=25):
    """Bogenöffnung: je Zeile von–bis."""
    for i, y in enumerate(range(y0, y1 + 1)):
        yield (y, *(ARCH[i] if i < 3 else (x0, x1)))


LINES = ((60, 150, 134), (196, 126, 44), (206, 34, 24), (126, 132, 142))     # Items, Strom, Redstone, Netzwerk wie bei den Leitungen


def socket(img, cx, cy):
    """Bündige Buchse um eine Blockmitte für ein ganzes Bündel: Metallrand und vier farbige Plätze."""
    cells(img, cx - 5, cy - 5, cx + 4, cy + 4, METAL[2]); cells(img, cx - 5, cy - 5, cx + 4, cy - 5, METAL[4]); cells(img, cx - 5, cy - 5, cx - 5, cy + 4, METAL[3])
    cells(img, cx - 5, cy + 4, cx + 4, cy + 4, METAL[0]); cells(img, cx + 4, cy - 4, cx + 4, cy + 4, METAL[0]); cells(img, cx - 4, cy - 4, cx + 3, cy + 3, CASE[0])
    for i, c in enumerate(LINES):
        x, y = cx - 3 + 4 * (i % 2), cy - 3 + 4 * (i // 2)
        cells(img, x - (i % 2), y - (i // 2), x + 2 - (i % 2), y + 2 - (i // 2), c); cells(img, x - (i % 2), y - (i // 2), x + 2 - (i % 2), y - (i // 2), mix(c, (255, 255, 255), .25))
        cell(img, x + 1 - (i % 2), y + 1 - (i // 2), CASE[0])


def glow(on):
    """Feuerraum: Flammen aus Kästchen, oben dunkel; aus: schwarz mit grauem Rost."""
    img, rnd = new(64), random.Random(12)
    cells(img, 0, 0, 31, 31, (17, 15, 17))
    for x in range(6, 26):
        h = 4 + round(2.2 * math.sin(x * .9) + 1.6 * math.sin(x * 2.3 + 1)) + rnd.choice((0, 1))
        for y in range(h + 1):
            k = min(5, max(0, round(5 - y * 5 / max(3, h + 1) + rnd.choice((-.6, 0, .5)))))
            if on:
                cell(img, x, 30 - y, FIRE[k])
    if not on:
        cells(img, 6, 29, 25, 30, CASE[2]); cells(img, 6, 29, 25, 29, CASE[4])
    return img


# ---- Seiten je Variante ----
def furnace(side, on):
    """1: Feldstein und heller Steinsockel wie ein Ofen, gefasst vom Computergehäuse."""
    img = new(64)
    if side == "top":
        cobble(img, 0, 0, 31, 31, 5); frame(img)
        cells(img, 9, 9, 22, 22, CASE[3]); cells(img, 10, 10, 21, 21, CASE[2]); mesh(img, 21, 21, 42, 42)
        return img
    cobble(img, 0, 0, 31, 31, {"front": 3, "left": 4, "right": 6, "back": 8}[side])
    slab(img, 2, 17, 29, 29, STONE, 4, 9); cells(img, 2, 16, 29, 16, STONE[5]); cells(img, 2, 17, 29, 17, mix(STONE[5], STONE[4], .5)); cells(img, 2, 29, 29, 29, STONE[2])
    frame(img)
    if side == "front":
        for y, a, b in arch(5, 12):
            cells(img, a, y, b, y, CASE[0])
        display(img, 15, 15, 48, 25, on, 2); cells(img, 5, 13, 26, 13, STONE[5]); cells(img, 5, 14, 26, 14, STONE[3])
        strip(img, 3, 28, 1, on)
    return img


def frame(img):
    """Gehäuserahmen, zwei Kästchen breit."""
    for a, b, c, d in ((0, 0, 31, 1), (0, 30, 31, 31), (0, 0, 1, 31), (30, 0, 31, 31)):
        cells(img, a, b, c, d, CASE[2])
    border(img, CASE)


def grille(img, x0, y0, slots, h, on, right=3):
    """Metallplatte mit glühenden Schlitzen, 3 · slots + right + 1 breit und h + 6 hoch."""
    x1, y1 = x0 + slots * 3 + right, y0 + h + 5
    cells(img, x0, y0, x1, y1, METAL[1]); cells(img, x0, y0, x1, y0, METAL[5]); cells(img, x0, y0, x0, y1, METAL[4]); cells(img, x0, y1, x1, y1, METAL[0]); cells(img, x1, y0 + 1, x1, y1, METAL[0])
    cells(img, x0 + 1, y0 + 1, x1 - 1, y1 - 1, METAL[3]); cells(img, x0 + 1, y0 + 1, x1 - 1, y0 + 1, METAL[4])
    for i in range(slots):
        x = x0 + 2 + i * 3
        for y in range(h):
            cells(img, x, y0 + 3 + y, x + 1, y0 + 3 + y, FIRE[min(4, (y + 1) * 5 // h)] if on else CASE[0])
        cells(img, x, y0 + 3 + h, x + 1, y0 + 3 + h, METAL[5])


def blast(side, on):
    """2: oben dunkles Gehäuse mit Metallecken, unten heller glatter Stein wie ein Schmelzofen, in der Mitte das Glutgitter."""
    img = new(64)
    slab(img, 0, 0, 31, 31, CASE, 2, 21, True)
    if side == "top":
        border(img, CASE); cells(img, 7, 7, 24, 24, CASE[1]); mesh(img, 16, 16, 47, 47)
    else:
        slab(img, 0, 18, 31, 31, STONE, 4, 22); cells(img, 0, 18, 31, 18, STONE[5]); cells(img, 0, 31, 31, 31, STONE[2]); cells(img, 0, 18, 0, 31, STONE[3]); cells(img, 31, 18, 31, 31, STONE[2])
        cells(img, 0, 0, 31, 0, CASE[4]); cells(img, 0, 0, 0, 16, CASE[3]); cells(img, 31, 0, 31, 16, CASE[1]); strip(img, 0, 31, 17, on)
    for cx in (0, 28):                      # Metallecken
        for cy in (0, 28) if side == "top" else (0,):
            cells(img, cx, cy, cx + 3, cy + 3, METAL[3]); cells(img, cx, cy, cx + 3, cy, METAL[5]); cells(img, cx, cy + 3, cx + 3, cy + 3, METAL[1]); cells(img, cx + 1, cy + 1, cx + 2, cy + 2, METAL[1])
    if side == "front":
        cells(img, 7, 3, 24, 10, CASE[0]); cells(img, 7, 10, 24, 10, CASE[4]); display(img, 16, 7, 47, 19, on, 4)
        grille(img, 5, 13, 6, 10, on)
    return img


def computer(side, on):
    """3: ganz im Gehäuse der Computer, vorn oben der Bildschirm im Ofenbogen, unten das Glutgitter aus Stufe 2."""
    img = new(64)
    slab(img, 0, 0, 31, 31, CASE, 2, 31, True); border(img, CASE)
    if side == "top":
        mesh(img, 10, 10, 53, 53)
    elif side == "front":
        for y, a, b in arch(3, 13):
            cells(img, a - 1, y, b + 1, y, METAL[2])
        cells(img, 9, 2, 22, 2, METAL[4])
        for y, a, b in arch(3, 12):
            cells(img, a, y, b, y, CASE[0])
        display(img, 14, 12, 49, 24, on, 6); strip(img, 2, 29, 15, on); grille(img, 5, 17, 6, 7, on)
    else:
        mesh(img, 10, 8, 53, 27); strip(img, 2, 29, 15, on)
    return img


# ---- Einzelne Blöcke, 16 × 16 Kästchen ----
def frame16(img):
    for a, b, c, d in ((0, 0, 15, 0), (0, 15, 15, 15), (0, 0, 0, 15), (15, 0, 15, 15)):
        cells(img, a, b, c, d, CASE[2])
    cells(img, 0, 0, 15, 0, CASE[4]); cells(img, 0, 0, 0, 15, CASE[3]); cells(img, 0, 15, 15, 15, CASE[0]); cells(img, 15, 1, 15, 15, CASE[1])


def wall(tier):
    img = new(32)
    if tier == 1:
        cobble(img, 0, 0, 15, 15, 3); frame16(img)
    elif tier == 2:
        slab(img, 0, 0, 15, 15, STONE, 4, 22); frame16(img)
        for x in (0, 13):
            for y in (0, 13):
                cells(img, x, y, x + 2, y + 2, METAL[3]); cells(img, x, y, x + 2, y, METAL[5]); cells(img, x, y + 2, x + 2, y + 2, METAL[1]); cell(img, x + 1, y + 1, METAL[1])
    else:
        slab(img, 0, 0, 15, 15, CASE, 2, 31, True); frame16(img); mesh(img, 7, 7, 24, 24)
    return img


def core(tier, on):
    """Vorderseite des Ofenkerns: kleine Ausgabe der fertigen Front."""
    img = wall(tier)
    if tier == 1:
        rnd = random.Random(2)
        cells(img, 2, 3, 13, 3, STONE[5])
        for i, (a, b) in enumerate(((5, 10), (4, 11), *((3, 12),) * 7)):
            cells(img, a, 5 + i, b, 5 + i, CASE[0])
            for x in range(a, b + 1):
                if on and 13 - (5 + i) <= 3 + rnd.choice((0, 1, 2)) + x % 2:
                    cell(img, x, 5 + i, FIRE[min(5, max(0, i - 3))])
    else:
        if tier == 3:
            slab(img, 1, 1, 14, 14, CASE, 2, 31, True); strip(img, 2, 13, 2, on)
        grille(img, 2, 2, 3, 6, on, 2) if tier == 2 else grille(img, 2, 4, 3, 5, on, 2)
    return img


def port(tier):
    img = wall(tier)
    if tier == 3:
        slab(img, 1, 1, 14, 14, CASE, 2, 31, True)
    socket(img, 8, 8)
    return img


def part(f, t, tex, only=None, light=False):
    e = box(f, t, tex, only=only, glow=light)
    for s, face in e["faces"].items():
        face["uv"] = [min(16, max(0, v)) for v in auto_uv(s, [v / 2 for v in f], [v / 2 for v in t])]
    return e


def cube(mouth, on):
    """Würfel 32 × 32 × 32; mit mouth ist das Feuerloch vier Einheiten tief."""
    skin = {"south": "#back", "east": "#left", "west": "#right", "up": "#top", "down": "#top", "north": "#front"}
    if not mouth:
        return [part((0, 0, 0), (32, 32, 32), skin)]
    y0, y1 = mouth                          # Zeilen im Raster
    lo, hi = 31 - y1, 32 - y0
    e = [part((0, 0, 4), (32, 32, 32), skin), part((0, hi, 0), (32, 32, 4), skin), part((0, 0, 0), (32, lo, 4), skin),
         part((0, lo, 0), (6, hi, 4), {**skin, "west": "#inner"}), part((26, lo, 0), (32, hi, 4), {**skin, "east": "#inner"})]
    e[3]["faces"]["west"]["texture"], e[3]["faces"]["east"]["texture"] = "#right", "#inner"
    e[4]["faces"]["west"]["texture"], e[4]["faces"]["east"]["texture"] = "#inner", "#left"
    for i, (a, b) in enumerate(ARCH):
        y = hi - i - 1
        e += [part((6, y, 0), (a, y + 1, 4), {"*": "#inner", "north": "#front"}), part((b + 1, y, 0), (26, y + 1, 4), {"*": "#inner", "north": "#front"})]
    return e + [part((6, lo, 3.9), (26, hi, 4), "#glow", only=("north",), light=on)]


def octant(elements, x, y, z):
    """Das Achtel (x, y, z je 0 oder 1) des 32er-Modells als eigener Block; Schnittflächen entfallen, Außenflächen verdeckt ein Nachbar."""
    out, lo = [], (x * 16, y * 16, z * 16)
    for e in elements:
        f, t = [max(a, b) for a, b in zip(e["from"], lo)], [min(a, b + 16) for a, b in zip(e["to"], lo)]
        if any(a > b for a, b in zip(f, t)) or sum(a == b for a, b in zip(f, t)):
            continue
        n = {**copy.deepcopy(e), "from": [a - b for a, b in zip(f, lo)], "to": [a - b for a, b in zip(t, lo)], "faces": {}}
        for side, face in e["faces"].items():
            ax, hi = PLANES[side]
            if (t if hi else f)[ax] != (e["to"] if hi else e["from"])[ax]:
                continue
            n["faces"][side] = {**face, "uv": [min(16, max(0, v)) for v in auto_uv(side, [v / 2 for v in f], [v / 2 for v in t])]}
            if (t if hi else f)[ax] == (32 if hi else 0):
                n["faces"][side]["cullface"] = side
        if n["faces"]:
            out.append(n)
    return out


PLANES = {"west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1), "north": (2, 0), "south": (2, 1)}


def sockets(x, y, z):
    """Buchse auf allen Außenseiten des Achtels; vorn bleibt das Bild frei."""
    e = []
    for side in ("east" if x else "west", "up" if y else "down", *(("south",) if z else ())):
        ax, hi = PLANES[side]
        f, t = [3, 3, 3], [13, 13, 13]
        f[ax], t[ax] = (15.9, 16.02) if hi else (-.02, .1)
        e.append(box(f, t, "#port", uv=[3, 3, 13, 13], only=(side,)))
    return e


def dump(path, obj):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def save(img, name):
    img.save(os.path.join(RES, "assets/crazypc/textures/block/smelter_v1", name + ".png"))


os.makedirs(os.path.join(RES, "assets/crazypc/textures/block/smelter_v1"), exist_ok=True)
inner = new(64); slab(inner, 0, 0, 31, 31, STONE, 2, 41); save(inner, "inner")
CELLS = [(x, y, z) for z in (0, 1) for y in (0, 1) for x in (0, 1)]
tag = "data/minecraft/tags/block/mineable/pickaxe.json"
pick = json.load(open(os.path.join(RES, tag), encoding="utf-8"))
for tier, draw, mouth in ((1, furnace, (20, 29)), (2, blast, None), (3, computer, None)):
    save(wall(tier), f"wall_{tier}"); save(port(tier), f"port_{tier}"); save(core(tier, False), f"core_{tier}")
    one = {"wall": B + f"wall_{tier}"}
    full = ((0, 0, 0), (16, 16, 16))

    def solid(tex):
        e = box(*full, tex)
        for side, face in e["faces"].items():
            face["cullface"] = side
        return [e]
    write_model(RES, f"smelter_v1/wall_{tier}", one, solid("#wall"))
    write_model(RES, f"smelter_v1/port_{tier}", {"port": B + f"port_{tier}"}, solid("#port"))
    write_model(RES, f"smelter_v1/core_{tier}", {**one, "core": B + f"core_{tier}"}, solid({"north": "#core", "*": "#wall"}))
    for on in (False, True):
        s = "_on" if on else ""
        if tier == 1:
            save(glow(on), "glow" + s)
        tex = {"inner": B + "inner", "glow": B + "glow" + s, "port": B + f"port_{tier}"} if tier == 1 else {"port": B + f"port_{tier}"}
        for side in ("front", "left", "right", "back", "top"):
            save(draw(side, on), f"{tier}_{side}{s}")
            tex[side] = B + f"{tier}_{side}{s}"
        for i, c in enumerate(CELLS):
            for kind, more in (("cell", []), ("port", sockets(*c))):
                parts = octant(cube(mouth, on), *c) + more
                used = {f["texture"][1:] for e in parts for f in e["faces"].values()}
                write_model(RES, f"smelter_v1/{kind}_{tier}_{i + 1}{s}", {k: v for k, v in tex.items() if k in used}, parts, one["wall"])
    for kind in ("wall", "core", "port"):
        states = {}
        for facing, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            for on in (False, True):
                for i in range(9):
                    m = f"{kind}_{tier}" if i == 0 else f"{'port' if kind == 'port' else 'cell'}_{tier}_{i}" + ("_on" if on else "")
                    states[f"cell={i},facing={facing},on={str(on).lower()}"] = {"model": B + m, **({"y": rot} if rot else {})}
        name = f"smelter_{kind}_{tier}"
        dump(f"assets/crazypc/blockstates/{name}.json", {"variants": states})
        dump(f"assets/crazypc/items/{name}.json", {"model": {"type": "minecraft:model", "model": B + f"{kind}_{tier}"}})
        dump(f"data/crazypc/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
            "rolls": 1, "condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": "crazypc:" + name}]}],
            "random_sequence": "crazypc:blocks/" + name})
        if "crazypc:" + name not in pick["values"]:
            pick["values"].append("crazypc:" + name)
dump(tag, pick)
print("Schmelzofen fertig")
