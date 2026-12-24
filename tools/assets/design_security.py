"""Sicherheitsblock: Texturen, Blockmodell (aus/an), Blockzustände, Item und Beute.

Aufruf: python3 design_security.py <src/main/resources>
Ein Tresorgehäuse mit gerahmtem Bildschirm; darauf leuchtet ein Schild mit Schloss, oben sitzt ein Lämpchen.
"""
import json
import os
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/security_"
SHIELD = ["..#########..", ".###########.", "#############", "#############", "#############", "#############",
          "#############", ".###########.", ".###########.", "..#########..", "...#######...", "....#####....", ".....###.....", "......#......"]


def screen(on):
    """22 × 18 Pixel: Glas mit Schild und Vorhängeschloss."""
    img = new()
    glass(img, 0, 0, 21, 17)
    r = GREEN if on else GRAPHITE
    for y, line in enumerate(SHIELD):
        for x, ch in enumerate(line):
            if ch != "#":
                continue
            edge = any(not (0 <= y + dy < len(SHIELD) and 0 <= x + dx < 13 and SHIELD[y + dy][x + dx] == "#")
                       for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            px(img, 4 + x, 2 + y, r[4] if edge else r[2] if x < 6 else r[1])
    rect(img, 9, 5, 12, 5, r[5]); px(img, 8, 6, r[5]); px(img, 13, 6, r[5])   # Bügel
    rect(img, 8, 6, 8, 7, r[5]); rect(img, 13, 6, 13, 7, r[5])
    rect(img, 7, 8, 14, 12, r[5])                                            # Schlosskörper
    rect(img, 10, 9, 11, 11, r[0])                                           # Schlüsselloch
    return img


def case():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=91)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    for x in (3, 28):
        for y in (3, 28):
            screw(img, x, y)
    vent_slots(img, 9, 12, 22, 21, GRAPHITE, step=2)
    return img


def front():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=3, seed=92)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    return img


def frame():
    img = new()
    material(img, 0, 0, 31, 31, ALU, base=2, seed=93)
    bevel(img, 0, 0, 31, 31, ALU)
    return img


def solid(c):
    img = new()
    rect(img, 0, 0, 31, 31, c)
    return img


def model(on):
    t = {"case": B + "case", "front": B + "front", "frame": B + "frame", "screen": B + ("screen_on" if on else "screen"),
         "led": B + "led" if on else B + "dark", "accent": B + "accent"}
    body = with_face(box((1, 1.5, 3), (15, 13, 15), "#case"), "north", "#front")
    e = [box((0, 0, 1), (16, 1.5, 16), "#front", uv=[0, 0, 16, 3]), body,
         box((1.5, 1.5, 2.5), (14.5, 2, 3), "#accent", glow=on),
         # Rahmen um den Bildschirm
         box((1.5, 11.25, 1.75), (14.5, 12.5, 3), "#frame", uv=[0, 0, 13, 1]), box((1.5, 2, 1.75), (14.5, 3.25, 3), "#frame", uv=[0, 0, 13, 1]),
         box((1.5, 3.25, 1.75), (2.75, 11.25, 3), "#frame", uv=[0, 0, 1, 8]), box((13.25, 3.25, 1.75), (14.5, 11.25, 3), "#frame", uv=[0, 0, 1, 8])]
    e.append(with_face(box((2.75, 3.25, 2.25), (13.25, 11.25, 3), "#front", only=("north",), glow=on), "north", "#screen", (0, 0, 11, 9)))
    e += [box((2, 13, 4), (14, 13.75, 14), "#frame", uv=[0, 0, 12, 1]), box((6, 13.75, 7), (10, 14.25, 11), "#front", uv=[4, 4, 8, 8]),
          box((6.75, 14.25, 7.75), (9.25, 15.75, 10.25), "#led", uv=[0, 0, 2, 2], glow=on)]
    with_face(e[-3], "up", "#case")
    write_model(RES, "security_v1/" + ("on" if on else "off"), t, e, particle=B + "case")


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


for name, img in (("screen", screen(False)), ("screen_on", screen(True)), ("case", case()), ("front", front()), ("frame", frame()),
                  ("led", solid(GREEN[3])), ("dark", solid(GRAPHITE[4])), ("accent", solid(VIOLET[3]))):
    save_tex(RES, img, "security_" + name)
for state in (False, True):
    model(state)
var = {}
for facing, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
    for on in (False, True):
        v = {"model": "crazypc:block/security_v1/" + ("on" if on else "off")}
        if rot:
            v["y"] = rot
        var[f"facing={facing},on={str(on).lower()}"] = v
dump("assets/crazypc/blockstates/security_block.json", {"variants": var})
dump("assets/crazypc/items/security_block.json", {"model": {"type": "minecraft:model", "model": "crazypc:block/security_v1/on"}})
dump("data/crazypc/loot_table/blocks/security_block.json", {"type": "minecraft:block", "pools": [{
    "rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
    "entries": [{"type": "minecraft:item", "name": "crazypc:security_block"}]}], "random_sequence": "crazypc:blocks/security_block"})
tag = "data/minecraft/tags/block/mineable/pickaxe.json"
pick = json.load(open(os.path.join(RES, tag), encoding="utf-8"))
if "crazypc:security_block" not in pick["values"]:
    pick["values"].append("crazypc:security_block")
dump(tag, pick)
print("Sicherheitsblock fertig")
