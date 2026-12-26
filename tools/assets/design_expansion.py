"""Erweiterungsblock: offener Kartenkäfig mit sieben Steckkarten in den Farben des Teile-Fensters.

Aufruf: python3 design_expansion.py <src/main/resources>
Vorderseite = Norden. Eingeschaltet leuchten die Karten und die Lampen darüber.
"""
import json
import math
import os
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/expansion_"
PINK = [(70, 20, 46), (120, 38, 80), (190, 70, 128), (255, 122, 182), (255, 168, 208), (255, 220, 236)]
AMBER = [(70, 44, 6), (128, 84, 16), (196, 134, 34), (255, 184, 77), (255, 214, 140), (255, 240, 210)]
CYAN = [(12, 54, 62), (24, 96, 108), (44, 152, 168), (77, 216, 230), (150, 236, 244), (224, 250, 252)]
CARDS = (("ram", VIOLET), ("ram", VIOLET), ("gpu", PINK), ("sound", AMBER), ("sound", AMBER), ("disk", GREEN), ("fan", CYAN))


def plate(ramp, base, seed):
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=base, seed=seed)
    bevel(img, 0, 0, 31, 31, ramp)
    return img


def solid(c):
    img = new()
    rect(img, 0, 0, 31, 31, c)
    return img


def card(ramp, on):
    """Stirnseite einer Karte, 1,5 Einheiten breit: Blende, Buchse, Farbstreifen."""
    img = new()
    rect(img, 0, 0, 31, 31, GRAPHITE[3])
    r = ramp if on else [mix(c, GRAPHITE[1], 0.45) for c in ramp]
    rect(img, 0, 0, 31, 7, r[3]); rect(img, 0, 0, 31, 1, r[4])
    rect(img, 6, 11, 25, 17, GRAPHITE[0]); rect(img, 6, 17, 25, 17, ALU[3])
    rect(img, 10, 21, 21, 23, r[2]); rect(img, 4, 27, 27, 28, ALU[2])
    return img


def vent():
    """Lüftergitter im Deckel."""
    img = plate(GRAPHITE, 3, 141)
    for y in range(32):
        for x in range(32):
            d, a = math.hypot(x - 15.5, y - 15.5), math.degrees(math.atan2(y - 15.5, x - 15.5))
            if d < 13:
                px(img, x, y, ALU[3] if d > 11.5 else ALU[2] if d < 3.2 else GRAPHITE[4] if (a + d * 7) % 72 < 34 else GRAPHITE[0])
    return img


def side():
    img = plate(GRAPHITE, 2, 142)
    for y in range(7, 25, 4):
        rect(img, 6, y, 25, y + 1, GRAPHITE[0]); rect(img, 6, y + 2, 25, y + 2, GRAPHITE[4])
    return img


def back():
    """Rückseite mit Netzwerkbuchse und Lüftungsschlitzen."""
    img = plate(GRAPHITE, 2, 143)
    rect(img, 10, 16, 21, 26, ALU[2]); rect(img, 12, 18, 19, 24, GRAPHITE[0]); rect(img, 13, 18, 18, 19, AMBER[3])
    for x in range(6, 27, 4):
        rect(img, x, 5, x + 1, 11, GRAPHITE[0])
    return img


TEX = {"case": plate(GRAPHITE, 2, 140), "metal": plate(ALU, 2, 144), "hole": solid(GRAPHITE[0]), "vent": vent(), "side": side(), "back": back(),
       "led": solid((36, 44, 52)), "led_on": solid(BLUE[3])}
for n, r in dict(CARDS).items():
    TEX["card_" + n], TEX["card_" + n + "_on"] = card(r, False), card(r, True)
for n, i in TEX.items():
    save_tex(RES, i, "expansion_" + n)


def model(on):
    x = "_on" if on else ""
    t = {n: B + n for n in ("case", "metal", "hole", "vent", "side", "back")}
    t["led"] = B + "led" + x
    t.update({"card_" + n: B + "card_" + n + x for n, _ in CARDS})
    body = box((1.5, 1, 4), (14.5, 13, 15), {"west": "#side", "east": "#side", "north": "#hole", "south": "#back", "*": "#case"})
    for s in ("west", "east", "south"):
        body["faces"][s]["uv"] = [0, 0, 16, 16]
    e = [body, box((1, 0, 1), (15, 1, 15.5), "#metal"), box((1, 13, 1), (15, 14, 15.5), "#metal"),
         box((1.5, 1, 2), (2.25, 13, 4), "#case"), box((13.75, 1, 2), (14.5, 13, 4), "#case"),
         box((2.25, 11.25, 2.5), (13.75, 13, 4), "#case"),
         with_face(box((4, 14, 5), (12, 14.5, 13), "#case"), "up", "#vent")]
    for i, (n, _) in enumerate(CARDS):   # die Karten stehen unterschiedlich weit vor
        a = 12.1 - i * 1.6
        z = 2.75 if n in ("gpu", "fan") else 3.1
        e.append(with_face(box((a, 1.25, z), (a + 1.3, 11, 4), "#case", glow=on), "north", "#card_" + n, (0, 0, 16, 16)))
        e.append(box((a + 0.35, 11.75, 2.25), (a + 0.95, 12.35, 2.5), "#led", uv=[0, 0, 1, 1], glow=on))
    return t, e


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


NAME, var = "expansion_unit", {}
for on in (False, True):
    m = f"expansion_v1/{NAME}" + ("_on" if on else "")
    t, e = model(on)
    write_model(RES, m, t, e, particle=B + "case")
    for facing, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        var[f"facing={facing},on={str(on).lower()}"] = {"model": "crazypc:block/" + m, **({"y": rot} if rot else {})}
dump(f"assets/crazypc/blockstates/{NAME}.json", {"variants": var})
dump(f"assets/crazypc/items/{NAME}.json", {"model": {"type": "minecraft:model", "model": f"crazypc:block/expansion_v1/{NAME}_on"}})
dump(f"data/crazypc/loot_table/blocks/{NAME}.json", {"type": "minecraft:block", "pools": [{
    "rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
    "entries": [{"type": "minecraft:item", "name": f"crazypc:{NAME}"}]}], "random_sequence": f"crazypc:blocks/{NAME}"})
tag = "data/minecraft/tags/block/mineable/pickaxe.json"
pick = json.load(open(os.path.join(RES, tag), encoding="utf-8"))
if f"crazypc:{NAME}" not in pick["values"]:
    pick["values"].append(f"crazypc:{NAME}")
    dump(tag, pick)
print("Erweiterungsblock fertig")
