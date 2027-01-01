"""Bahnübergang im Stil von Zug und Computer: Schaltschrank, Mast mit Lampentafel, seitlich Motor und Balken.

Aufruf: python3 tools/assets/design_crossing.py src/main/resources
Vorderseite (zur Straße) = Norden, der Balken geht nach Osten (+x) über die Straße und dreht sich um PIVOT. Den Balken
setzt client/CrossingRenderer.java aus Stücken zusammen: arm, dann je Block drei Teile im Wechsel, am Ende cap.
"""
import json
import os
import sys

from PIL import Image

import train_kit as k
from model_kit import box, with_face, write_model

RES = sys.argv[1]
B, R = "crazypc:block/crossing_", "crazypc:block/robot/"
TEXTURES = os.path.join(RES, "assets/crazypc/textures/block")
PIVOT = (14, 8.5, 7.5)
PART = 16 / 3                            # Länge eines Balkenstücks
RED, DIM = [(255, 214, 206), (255, 104, 92), (206, 44, 52)], [(84, 40, 58), (66, 28, 50), (52, 24, 48)]


def lamp(c):
    """Rundes Warnlicht, 9 × 9 Pixel, drumherum durchsichtig."""
    img = Image.new("RGBA", (16, 16))
    for y in range(9):
        for x in range(9):
            d = (x - 4) ** 2 + (y - 4) ** 2
            if d <= 21:
                img.putpixel((x, y), (*(c[0] if d <= 3 else c[1] if d <= 11 else c[2]), 255))
    return img


def board(w=26, h=13):
    """Lampentafel als Bildschirm: zwei dunkle Warnlichter auf dem Farbverlauf von CrazyOS."""
    img = Image.new("RGBA", (32, 32))
    k.rect(img, 0, 0, w - 1, h - 1, k.RIM)
    for y in range(1, h - 1):
        k.rect(img, 1, y, w - 2, y, k.SKY[(y - 1) * 3 // (h - 2)])
    for x0 in (3, w - 12):
        img.alpha_composite(lamp(DIM), (x0, 2))
    return img


def pictogram():
    """Schild auf dem Steckmodul: Zug von vorn."""
    img = Image.open(os.path.join(TEXTURES, "robot/module_battery.png")).convert("RGBA")
    s = img.width / 16
    draw = lambda x0, y0, x1, y1, c: k.rect(img, int(x0 * s), int(y0 * s), int((x1 + 1) * s) - 1, int((y1 + 1) * s) - 1, c)
    draw(3, 3, 12, 12, k.RIM); draw(5, 4, 10, 10, k.ARROW[1]); draw(6, 5, 9, 7, k.SKY[1])
    draw(6, 9, 6, 9, k.SKY[0]); draw(9, 9, 9, 9, k.SKY[0]); draw(5, 11, 6, 11, k.ARROW[2]); draw(9, 11, 10, 11, k.ARROW[2])
    return img


def cabinet_front(w=22, h=19):
    img = k.side(w, h)
    k.bay(img, w - 8, 3, w - 3, 13)                     # vom Betrachter aus rechts, links sitzt das Modul
    return img


TEX = {"board": board(), "lamp": lamp(RED), "front": cabinet_front(), "flank": k.side(17, 19, (3, 3, 13, 12)), "label": pictogram(), "hull": k.hull(32, 32, 32, False), "plate": k.hull(32, 32, 32),
       "violet": k.flat(k.LINE), "red": k.flat(RED[1])}
for n, i in TEX.items():
    i.save(os.path.join(TEXTURES, f"crossing_{n}.png"))


def turned(e, angle, origin):
    e["rotation"] = {"origin": list(origin), "axis": "z", "angle": angle}
    return e


def cabinet():
    """Schaltschrank: vorn das helle Modul mit Zugsymbol neben Lüftungsschlitzen, Klappen an den Seiten."""
    return [box((0, 0, 2), (16, 1.5, 13), "#dark", uv=[0, 0, 16, 11]),
            k.panel((1, 1.5, 3.5), (12, 11, 12), north=("#front", 22, 19), south=("#front", 22, 19), west=("#flank", 17, 19)),
            box((0.7, 11, 3.2), (12.3, 11.8, 12.3), "#hull", uv=[0, 0, 16, 5]),
            with_face(box((5.75, 4, 2.6), (11.25, 9.5, 3.5), "#module", uv=[2, 2, 12, 5]), "north", "#label"),
            box((4, 11.8, 6), (9, 13, 9.5), "#dark", uv=[0, 0, 5, 3]), box((5, 13, 6.75), (6, 17, 8), "#steel", uv=[0, 0, 2, 8]), box((7, 13, 6.75), (8, 17, 8), "#steel", uv=[0, 0, 2, 8])]


def base(closed):
    e = cabinet()
    e += [box((12, 3.5, 3.5), (16, 12.5, 11.5), "#plate", uv=[0, 0, 7, 16]), box((11.9, 4.5, 3.4), (16.1, 5, 11.6), "#violet", glow=True)]         # Motor
    e += [box((-0.5, 16.5, 6), (13.5, 24, 9), "#plate", uv=[0, 0, 16, 9]),
          with_face(box((0, 17, 5.6), (13, 23.5, 6), "#dark", uv=[0, 0, 13, 1]), "north", "#board", (0, 0, 13, 6.5)),
          box((-0.9, 24, 4.6), (13.9, 24.7, 9.2), "#hull", uv=[0, 0, 16, 5]), box((1, 16.2, 5.7), (12, 16.5, 6.2), "#violet", glow=True)]
    e[-3]["light_emission"] = 15 if closed else 7
    e += [box((6, 24.7, 7), (7, 29, 8), "#steel", uv=[0, 0, 2, 5])]                                                                             # Kreuz
    c = (6.5, 29.6, 6.6)
    for a, z in ((45, 6.2), (-45, 6.6)):
        e.append(turned(box((c[0] - 5, c[1] - 0.9, z), (c[0] + 5, c[1] + 0.9, z + 0.8), "#module", uv=[2, 2, 12, 4]), a, c))
        for x in (-7, 5):
            e.append(turned(box((c[0] + x, c[1] - 0.9, z), (c[0] + x + 2, c[1] + 0.9, z + 0.8), "#red" if closed else "#violet", glow=True), a, c))
    return e + [box((12.7, 24.7, 7.7), (13.3, 28.7, 8.3), "#steel", uv=[0, 0, 1, 4]), box((12.4, 28.7, 7.4), (13.6, 29.9, 8.6), "#glow", uv=[0, 0, 2, 2], glow=True)]


def bearing():
    x0, y, _ = PIVOT
    return box((x0 - 1.5, y - 1.5, 2.7), (x0 + 1.5, y + 1.5, 3.5), "#module", uv=[2, 2, 8, 8])


def arm():
    x0, y, z = PIVOT
    return [box((x0 - 1, y - 1.4, z - 1.4), (x0 + 5, y + 1.4, z + 1.4), "#hull", uv=[0, 0, 12, 6])]


def part(lit):
    """Ein Stück des Balkens: hell oder mit Leuchtstreifen (rot bei Gefahr, sonst violett)."""
    x, y, z = PIVOT[0] + 5, PIVOT[1], PIVOT[2]
    if lit is None:
        return [box((x, y - 1, z - 1), (x + PART, y + 1, z + 1), "#module", uv=[2, 2, 12, 5])]
    return [box((x, y - 1, z - 0.9), (x + PART, y + 1, z + 0.9), "#dark", uv=[0, 0, 11, 4]),
            box((x + 0.4, y - 0.55, z - 1.05), (x + PART - 0.4, y + 0.55, z + 1.05), lit, glow=True)]


def cap(lit):
    x, y, z = PIVOT[0] + 5, PIVOT[1], PIVOT[2]
    return [box((x, y - 1.3, z - 1.3), (x + 1, y + 1.3, z + 1.3), "#hull", uv=[0, 0, 3, 5]), box((x + 1, y - 0.8, z - 0.8), (x + 1.4, y + 0.8, z + 0.8), lit, glow=True)]


def light(x):
    """Leuchtendes Licht knapp vor der Tafel; x = rechte Kante in Texturpixeln der Tafel."""
    x1 = 13 - x / 2
    return [box((x1 - 4.5, 18, 5.55), (x1, 22.5, 5.55), "#lamp", uv=[0, 0, 9, 9], only=("north",), glow=True)]


def moved(e, dx):
    return [{**q, "from": [q["from"][0] + dx, *q["from"][1:]], "to": [q["to"][0] + dx, *q["to"][1:]]} for q in e]


def upright(e):
    """Balken senkrecht gestellt, für das Bild im Inventar."""
    x0, y0, _ = PIVOT
    out = []
    for q in e:
        (ax, ay, az), (bx, by, bz) = q["from"], q["to"]
        out.append({**q, "from": [x0 - (by - y0), y0 + ax - x0, az], "to": [x0 - (ay - y0), y0 + bx - x0, bz]})
    return out


TEXTURES_USED = {**{n: B + n for n in TEX}, **{n: R + n for n in ("dark", "module", "steel", "glow")}}


def model(name, elements):
    for face in (f for e in elements for f in e["faces"].values()):
        if face["texture"] in ("#red", "#violet"):
            face["uv"] = [4, 4, 12, 12]        # sonst läge der Ausschnitt außerhalb des Blocks neben der Farbe
    text = json.dumps(elements)
    write_model(RES, "crossing_v1/" + name, {n: t for n, t in TEXTURES_USED.items() if f'"#{n}"' in text}, elements, particle=B + "hull")


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


for closed, state in ((False, "open"), (True, "closed")):
    lit = "#red" if closed else "#violet"
    x0, y, _ = PIVOT
    hub = box((x0 - 0.75, y - 0.75, 2.5), (x0 + 0.75, y + 0.75, 2.7), lit, glow=True)
    model(state, base(closed) + [bearing(), hub])
    model("part_" + state, part(lit))
    model("cap_" + state, cap(lit))
model("arm", arm())
model("part", part(None))
model("lamp_left", light(3))
model("lamp_right", light(14))

pole = arm() + part("#violet") + moved(part(None), PART) + moved(part("#violet"), 2 * PART) + moved(cap("#violet"), 3 * PART)
model("item", base(False) + [bearing()] + upright(pole))
path = os.path.join(RES, "assets/crazypc/models/block/crossing_v1/item.json")
item = json.load(open(path, encoding="utf-8"))
item["display"] = {"gui": {"rotation": [20, 155, 0], "translation": [0, -3.4, 0], "scale": [0.42] * 3},
                   "ground": {"translation": [0, 2, 0], "scale": [0.2] * 3}, "fixed": {"rotation": [0, 180, 0], "translation": [0, -3.5, 0], "scale": [0.42] * 3},
                   "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 1.5, 0], "scale": [0.28] * 3},
                   "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.17] * 3},
                   "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.17] * 3}}
dump("assets/crazypc/models/block/crossing_v1/item.json", item)
dump("assets/crazypc/models/block/crossing_v1/barrier.json", {"textures": {"particle": B + "hull"}})

ROT = {"north": 0, "east": 90, "south": 180, "west": 270}
dump("assets/crazypc/blockstates/rail_crossing.json", {"variants": {
    f"facing={f},on={str(on).lower()}": {"model": "crazypc:block/crossing_v1/" + ("closed" if on else "open"), **({"y": r} if r else {})}
    for on in (False, True) for f, r in ROT.items()}})
dump("assets/crazypc/blockstates/rail_crossing_arm.json", {"variants": {"": {"model": "crazypc:block/crossing_v1/barrier"}}})
dump("assets/crazypc/items/rail_crossing.json", {"model": {"type": "minecraft:model", "model": "crazypc:block/crossing_v1/item"}})
dump("data/crazypc/loot_table/blocks/rail_crossing.json", {"type": "minecraft:block", "pools": [{
    "rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
    "entries": [{"type": "minecraft:item", "name": "crazypc:rail_crossing"}]}], "random_sequence": "crazypc:blocks/rail_crossing"})
path = "data/minecraft/tags/block/mineable/pickaxe.json"
tag = json.load(open(os.path.join(RES, path), encoding="utf-8"))
if "crazypc:rail_crossing" not in tag["values"]:
    tag["values"].append("crazypc:rail_crossing")
    dump(path, tag)
print("Bahnübergang fertig")
