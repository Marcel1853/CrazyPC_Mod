"""Adapter (Blöcke auslesen, Redstone): Texturen, Modell, Blockzustände, Item, Beute.

Aufruf: python3 design_adapter.py <src/main/resources>
Der Messkopf zeigt im Modell nach Norden, hinten sitzt die Netzwerkbuchse.
"""
import json
import os
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/adapter_"


def shell(seed):
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=seed)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    return img


def side():
    img = shell(91)
    glass(img, 9, 9, 22, 22)
    rect(img, 11, 15, 20, 16, BLUE[2])                           # Datenlinie mit Knoten
    for x in (11, 15, 19):
        rect(img, x, 14, x + 1, 17, BLUE[4])
    return img


def case():
    return shell(94)


def back():
    img = shell(92)
    rect(img, 10, 10, 21, 21, ALU[2]); bevel(img, 10, 10, 21, 21, ALU)
    rect(img, 12, 12, 19, 19, GRAPHITE[0])
    for x in range(13, 19, 2):
        rect(img, x, 12, x, 14, ALU[4])
    return img


def probe():
    img = new()
    material(img, 0, 0, 31, 31, ALU, base=2, seed=93)
    bevel(img, 0, 0, 31, 31, ALU)
    rect(img, 10, 10, 21, 21, GLASS[1]); rect(img, 13, 13, 18, 18, BLUE[3]); rect(img, 14, 14, 16, 16, BLUE[5])
    return img


def solid(c):
    img = new()
    rect(img, 0, 0, 31, 31, c)
    return img


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


for name, img in (("side", side()), ("case", case()), ("back", back()), ("probe", probe()), ("on", solid((255, 60, 50))), ("off", solid((70, 20, 20)))):
    save_tex(RES, img, "adapter_" + name)
STUB = {"side": B + "side", "back": B + "back"}
for on in (False, True):
    t = {"case": B + "case", "side": B + "side", "back": B + "back", "probe": B + "probe", "led": B + ("on" if on else "off")}
    # schlanker Messkopf am Block, schmaler Hals, kleines Gehäuse mit gestuften Kanten
    e = [box((4.5, 4.5, 0), (11.5, 11.5, 1), "#probe"), box((6, 6, 1), (10, 10, 4), "#back"),
         box((4.75, 5.5, 4), (11.25, 10.5, 11), {"up": "#case", "down": "#case", "*": "#side"}), box((5.5, 4.75, 4), (10.5, 11.25, 11), {"up": "#case", "down": "#case", "*": "#side"}),
         box((6.5, 6.5, 11), (9.5, 9.5, 11.75), "#back")]
    for y0, y1 in ((11.25, 11.5), (4.5, 4.75)):                    # Redstone-Lämpchen oben und unten
        e.append(box((7.5, y0, 5.25), (8.5, y1, 9.75), "#led", uv=[0, 0, 2, 2], glow=on))
    write_model(RES, "adapter" + ("_on" if on else ""), t, e, particle=B + "side")
# Stutzen zum Blockrand: nur an Seiten, an denen wirklich ein Netzwerkkabel ankommt (hier nach Norden)
write_model(RES, "adapter_stub", STUB, [box((6.5, 6.5, 0.75), (9.5, 9.5, 5), "#back"), box((5.75, 5.75, 0), (10.25, 10.25, 0.75), "#back")])
parts = []
ROT = (("north", {}), ("east", {"y": 90}), ("south", {"y": 180}), ("west", {"y": 270}), ("up", {"x": 270}), ("down", {"x": 90}))
for facing, rot in ROT:
    for on in (False, True):
        parts.append({"when": {"facing": facing, "powered": str(on).lower()}, "apply": {"model": "crazypc:block/adapter" + ("_on" if on else ""), **rot}})
    parts.append({"when": {facing: "true"}, "apply": {"model": "crazypc:block/adapter_stub", **rot}})
dump("assets/crazypc/blockstates/adapter.json", {"multipart": parts})
dump("assets/crazypc/items/adapter.json", {"model": {"type": "minecraft:model", "model": "crazypc:block/adapter"}})
dump("data/crazypc/loot_table/blocks/adapter.json", {"type": "minecraft:block", "pools": [{
    "rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
    "entries": [{"type": "minecraft:item", "name": "crazypc:adapter"}]}], "random_sequence": "crazypc:blocks/adapter"})
tag = "data/minecraft/tags/block/mineable/pickaxe.json"
pick = json.load(open(os.path.join(RES, tag), encoding="utf-8"))
if "crazypc:adapter" not in pick["values"]:
    pick["values"].append("crazypc:adapter")
dump(tag, pick)
print("Adapter fertig")
