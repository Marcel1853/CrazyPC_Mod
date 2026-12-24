"""Kartenleser und Nummernpad: Texturen, Modelle, Blockzustände, Items und Beute.

Aufruf: python3 design_doors.py <src/main/resources>
Beide hängen an der Wand: Vorderseite = Norden, Rückseite liegt bei z = 16 an.
"""
import json
import os
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/door_"
RED = [(70, 14, 18), (130, 26, 32), (196, 44, 48), (255, 92, 92), (255, 160, 156), (255, 226, 222)]
STATE = {"": BLUE, "_on": GREEN, "_no": RED}
DIGITS = {"1": "010110010010111", "2": "110001010100111", "3": "110001010001110", "4": "101101111001001", "5": "111100110001110", "6": "011100110101010",
          "7": "111001010010010", "8": "010101010101010", "9": "010101011001110", "0": "010101101101010", "<": "001010100010001", ">": "001001101110010"}


def plate(ramp, base, seed):
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=base, seed=seed)
    bevel(img, 0, 0, 31, 31, ramp)
    return img


def solid(c):
    img = new()
    rect(img, 0, 0, 31, 31, c)
    return img


def reader(ramp):
    """Glasfläche mit Karte und Funkwellen."""
    img = new()
    glass(img, 0, 0, 31, 31)
    rect(img, 6, 17, 25, 27, ramp[1]); rect(img, 7, 18, 24, 26, ramp[3]); rect(img, 7, 19, 24, 21, ramp[1])
    rect(img, 9, 23, 12, 25, ramp[5]); rect(img, 18, 24, 22, 24, ramp[1])
    for r, c in ((3, ramp[4]), (7, ramp[3]), (11, ramp[2])):
        for y in range(32):
            for x in range(32):
                d = math.hypot(x - 15.5, y - 15)
                if r - 0.6 < d < r + 0.9 and y < 15 - abs(x - 15.5) * 0.75:
                    px(img, x, y, c)
    return img


def keys():
    """Zwölf Tastenflächen zu je 8 × 8 Pixeln, drei je Zeile."""
    img = new()
    rect(img, 0, 0, 31, 31, GRAPHITE[3])
    for i, k in enumerate("123456789<0>"):
        x0, y0 = i % 3 * 8, i // 3 * 8
        ramp, ink = {"<": (RED, RED[5]), ">": (GREEN, GREEN[5])}.get(k, (ALU, GRAPHITE[0]))
        b = 1 if k in "<>" else 3
        rect(img, x0, y0, x0 + 7, y0 + 7, ramp[b]); bevel(img, x0, y0, x0 + 7, y0 + 7, ramp, hi=b + 1, lo=b - 1)
        for j, on in enumerate(DIGITS[k]):
            if on == "1":
                px(img, x0 + 2 + j % 3, y0 + 1 + j // 3, ink)
    return img


def display(ramp):
    img = new()
    glass(img, 0, 0, 31, 7)
    for i in range(4):
        rect(img, 5 + i * 6, 3, 7 + i * 6, 5, ramp[3]); px(img, 5 + i * 6, 3, ramp[5])
    return img


TEX = {"case": plate(GRAPHITE, 2, 201), "metal": plate(ALU, 2, 202), "keys": keys()}
for s, ramp in STATE.items():
    TEX["reader" + s], TEX["display" + s], TEX["glow" + s] = reader(ramp), display(ramp), solid(ramp[3])
for n, i in TEX.items():
    save_tex(RES, i, "door_" + n)


def card_reader(s):
    e = [box((4.5, 2.5, 14.25), (11.5, 13.5, 16), "#metal"), box((5, 3, 13.5), (11, 13, 14.25), "#case"),
         with_face(box((5.5, 5, 13.25), (10.5, 12.5, 13.5), "#case", glow=True), "north", "#face"),
         box((5.5, 3.6, 13.25), (10.5, 4.2, 13.5), "#glow", uv=[0, 0, 5, 1], glow=True)]
    return {"case": B + "case", "metal": B + "metal", "face": B + "reader" + s, "glow": B + "glow" + s}, e


def keypad(s):
    e = [box((4, 2, 14.25), (12, 14, 16), "#metal"), box((4.5, 2.5, 13.75), (11.5, 13.5, 14.25), "#case"),
         with_face(box((5, 11.1, 13.5), (11, 12.6, 13.75), "#case", glow=True), "north", "#face", (0, 0, 16, 4)),
         box((5, 12.9, 13.5), (11, 13.2, 13.75), "#glow", uv=[0, 0, 6, 1], glow=True)]
    for i in range(12):
        col, row = i % 3, i // 3
        x, y = 9.4 - col * 2.2, 9 - row * 2
        e.append(with_face(box((x, y, 13.25), (x + 1.6, y + 1.6, 13.75), "#metal", uv=[0, 0, 2, 1]), "north", "#keys", (col * 4, row * 4, col * 4 + 4, row * 4 + 4)))
    return {"case": B + "case", "metal": B + "metal", "keys": B + "keys", "face": B + "display" + s, "glow": B + "glow" + s}, e


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


tag = "data/minecraft/tags/block/mineable/pickaxe.json"
pick = json.load(open(os.path.join(RES, tag), encoding="utf-8"))
for name, make in (("card_reader", card_reader), ("keypad", keypad)):
    for s in STATE:
        t, e = make(s)
        write_model(RES, f"doors_v1/{name}{s}", t, e, particle=B + "case")
    t, e = make("")
    for b in e:                                                             # fürs Inventar in die Mitte geholt
        b["from"][2] -= 6.5; b["to"][2] -= 6.5
    write_model(RES, f"doors_v1/{name}_item", t, e, particle=B + "case")
    path = f"assets/crazypc/models/block/doors_v1/{name}_item.json"         # Vorderseite zum Betrachter, etwas größer
    m = json.load(open(os.path.join(RES, path), encoding="utf-8"))
    m["display"] = {"gui": {"rotation": [15, 205, 0], "scale": [1.25, 1.25, 1.25]}, "ground": {"translation": [0, 3, 0], "scale": [0.4, 0.4, 0.4]},
                    **{f"firstperson_{h}hand": {"rotation": [0, 200, 0], "translation": [0, 2, 0], "scale": [0.6, 0.6, 0.6]} for h in ("right", "left")},
                    **{f"thirdperson_{h}hand": {"rotation": [75, 225, 0], "translation": [0, 2.5, 0], "scale": [0.45, 0.45, 0.45]} for h in ("right", "left")}}
    dump(path, m)
    var = {}
    for facing, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for on in (False, True):
            for no in (False, True):
                m = f"crazypc:block/doors_v1/{name}" + ("_no" if no else "_on" if on else "")
                var[f"denied={str(no).lower()},facing={facing},on={str(on).lower()}"] = {"model": m, **({"y": rot} if rot else {})}
    dump(f"assets/crazypc/blockstates/{name}.json", {"variants": var})
    dump(f"assets/crazypc/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"crazypc:block/doors_v1/{name}_item"}})
    dump(f"data/crazypc/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
        "entries": [{"type": "minecraft:item", "name": f"crazypc:{name}"}]}], "random_sequence": f"crazypc:blocks/{name}"})
    if f"crazypc:{name}" not in pick["values"]:
        pick["values"].append(f"crazypc:{name}")
dump(tag, pick)
print("Türschlösser fertig")
