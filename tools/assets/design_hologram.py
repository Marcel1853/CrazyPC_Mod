"""Hologramm-Tisch und Hologramm-Beamer: Texturen, Modelle, Blockzustände, Items und Beute.

Aufruf: python3 design_hologram.py <src/main/resources>. Vorderseite = Norden.
"""
import json
import math
import os
import sys

from model_kit import box, save_tex, with_face, write_model
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/holo_"
CYAN = (89, 217, 255)


def plate(base, seed):
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=base, seed=seed)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    return img


def dim(c, on, t=.72):
    return c if on else mix(c, GLASS[0], t)


def top(on):
    """Tischplatte: dunkles Glas mit Gitter, Zielringen und Leuchtkante."""
    img = plate(3, 31)
    glass(img, 3, 3, 28, 28)
    for y in range(3, 29):
        for x in range(3, 29):
            d = math.hypot(x - 15.5, y - 15.5)
            if (x - 3) % 5 == 0 or (y - 3) % 5 == 0:
                px(img, x, y, mix(GLASS[1], dim(BLUE[3], on), .45))
            if 9.2 < d < 10.4 or 3.6 < d < 4.8:
                px(img, x, y, dim(CYAN, on))
            elif d < 1.6:
                px(img, x, y, dim((235, 252, 255), on))
    for i in range(2, 30):
        c = dim(mix(BLUE[3], VIOLET[3], (i - 2) / 27), on)
        for p in ((i, 2), (i, 29), (2, i), (29, i)):
            px(img, *p, c)
    return img


def rim(on):
    """Seite der Platte: Leuchtstreifen und Lüftungsschlitze."""
    img = plate(2, 32)
    accent_row = [dim(mix(BLUE[3], VIOLET[3], x / 31), on) for x in range(32)]
    for x in range(1, 31):
        px(img, x, 2, accent_row[x]); px(img, x, 3, mix(accent_row[x], GRAPHITE[1], .4))
    return img


def lens(on):
    img = plate(2, 33)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5)
            if d < 14:
                c = ALU[3] if d > 12.4 else ALU[1] if d > 11.2 else dim(VIOLET[2], on) if d > 8.5 else dim(BLUE[3], on) if d > 5 else dim(CYAN, on) if d > 2.4 else dim((240, 253, 255), on)
                px(img, x, y, c)
    rect(img, 10, 8, 12, 9, mix(ALU[5], GLASS[1], .2))
    return img


def front(on):
    """Vorderseite des Beamers: Lüfter, Anzeige und Streifen."""
    img = plate(2, 34)
    vent_slots(img, 3, 12, 12, 26, GRAPHITE)
    glass(img, 16, 12, 28, 24)
    for i, h in enumerate((3, 7, 5, 9, 6)):
        rect(img, 18 + i * 2, 23 - h, 18 + i * 2, 22, dim(CYAN if i % 2 else BLUE[3], on))
    for x in range(2, 30):
        px(img, x, 6, dim(mix(BLUE[3], VIOLET[3], x / 31), on))
    return img


for name, make in (("top", top), ("rim", rim), ("lens", lens), ("front", front)):
    save_tex(RES, make(False), "holo_" + name); save_tex(RES, make(True), "holo_" + name + "_on")
save_tex(RES, plate(2, 35), "holo_case"); save_tex(RES, plate(1, 36), "holo_dark")
metal = new(); material(metal, 0, 0, 31, 31, ALU, base=2, seed=37); bevel(metal, 0, 0, 31, 31, ALU); save_tex(RES, metal, "holo_metal")


def tex(on):
    return {n: B + n for n in ("case", "dark", "metal")} | {n: B + n + ("_on" if on else "") for n in ("top", "rim", "lens", "front")}


def table(on):
    e = [box((2, 0, 2), (14, 1, 14), "#dark"), box((3, 1, 3), (13, 1.5, 13), "#metal"),
         box((5, 1.5, 5), (11, 10, 11), "#case"), box((4.5, 3, 4.5), (11.5, 3.5, 11.5), "#rim", uv=[1, 1, 15, 2], glow=on), box((4.5, 7.5, 4.5), (11.5, 8, 11.5), "#rim", uv=[1, 1, 15, 2], glow=on),
         box((2, 10, 2), (14, 11, 14), "#metal"), box((0, 11, 0), (16, 13, 16), {"*": "#rim", "down": "#dark"}, uv=[0, 0, 16, 4])]
    plate_ = with_face(box((0, 13, 0), (16, 13.5, 16), "#dark", only=("north", "south", "east", "west")), "up", "#top")
    e.append(plate_)
    e.append(with_face(box((1, 13.5, 1), (15, 13.52, 15), "#top", only=("up",), glow=on), "up", "#top", (1, 1, 15, 15)))
    return tex(on), e


def projector(on):
    e = [box((2, 0, 2), (14, 1, 14), "#dark"), with_face(box((2.5, 1, 2.5), (13.5, 4.5, 13.5), "#case"), "north", "#front", (0, 2, 16, 13)),
         with_face(box((3, 1.5, 2.45), (13, 4, 2.5), "#front", only=("north",), glow=on), "north", "#front", (0.7, 3.6, 15.3, 11.5)),
         box((1.5, 1.5, 4), (2.5, 4, 12), "#metal", uv=[0, 0, 8, 3]), box((13.5, 1.5, 4), (14.5, 4, 12), "#metal", uv=[0, 0, 8, 3]),
         box((4.5, 4.5, 4.5), (11.5, 5.5, 11.5), "#metal"), with_face(box((5, 5.5, 5), (11, 6.5, 11), "#dark"), "up", "#lens"),
         with_face(box((5.2, 6.5, 5.2), (10.8, 6.52, 10.8), "#lens", only=("up",), glow=on), "up", "#lens", (.5, .5, 15.5, 15.5)),
         box((7, 1.5, 13.5), (9, 3.5, 14.5), "#metal", uv=[0, 0, 2, 2])]
    return tex(on), e


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


tag = "data/minecraft/tags/block/mineable/pickaxe.json"
pick = json.load(open(os.path.join(RES, tag), encoding="utf-8"))
for name, make in (("holo_table", table), ("holo_projector", projector)):
    for on in (False, True):
        t, e = make(on)
        write_model(RES, f"hologram_v1/{name}" + ("_on" if on else ""), t, e, particle=B + "case")
    var = {f"facing={f},on={str(on).lower()}": {"model": f"crazypc:block/hologram_v1/{name}" + ("_on" if on else "")} | ({"y": y} if y else {})
           for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)) for on in (False, True)}
    if name == "holo_projector":   # an der Wand nach vorn gekippt, an der Decke kopfüber
        var = {f"face={m}," + k: v | ({"x": x} if x else {}) | ({"y": (v.get("y", 0) + add) % 360} if (v.get("y", 0) + add) % 360 or "y" in v else {})
               for m, x, add in (("floor", 0, 0), ("wall", 90, 0), ("ceiling", 180, 180)) for k, v in var.items()}
    dump(f"assets/crazypc/blockstates/{name}.json", {"variants": var})
    dump(f"assets/crazypc/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"crazypc:block/hologram_v1/{name}_on"}})
    loot = json.load(open(os.path.join(RES, "data/crazypc/loot_table/blocks/power_meter.json"), encoding="utf-8"))
    dump(f"data/crazypc/loot_table/blocks/{name}.json", json.loads(json.dumps(loot).replace("power_meter", name)))
    if "crazypc:" + name not in pick["values"]:
        pick["values"].append("crazypc:" + name)
dump(tag, pick)
