"""Eisenbahn: Weiche, Gleismelder, Halteschiene und Signal – Texturen, Modelle, Blockzustände, Items und Beute.

Aufruf: python3 design_rail.py <src/main/resources>
Gleise liegen nach Süden/Norden, Spurweite wie bei Minecraft, damit alles zusammenpasst.
"""
import json
import math
import os
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/rail_"
RED = [(60, 12, 16), (120, 24, 30), (190, 40, 46), (255, 74, 74), (255, 150, 140), (255, 225, 220)]
IRON = [(72, 72, 72), (98, 98, 98), (112, 113, 112), (140, 140, 140), (164, 164, 164), (196, 196, 196)]
RUST = [mix(c, (62, 48, 36), 0.6) for c in IRON]
WOOD = [(88, 66, 36), (120, 90, 50), (138, 104, 60), (156, 120, 70)]


def coarse(img):
    """Auf das grobe 16er-Raster von Minecraft bringen."""
    return img.resize((16, 16), 0).resize((32, 32), 0)


def grain(x, y):
    """Holz mit leichter, fester Maserung."""
    return WOOD[1 + (x // 2 * 7 + y // 2 * 13 + x // 2 * (y // 2)) % 3]


def sleepers(img, rows=(2, 10, 18, 26)):
    """Holzschwellen in den Abständen von Minecraft."""
    for y0 in rows:
        for y in range(y0, y0 + 4):
            for x in range(2, 30):
                px(img, x, y, grain(x, y) if y < y0 + 2 else WOOD[0] if x // 2 % 3 else WOOD[1])


def straight(img, ramp=IRON):
    for outer, inner in ((4, 6), (26, 24)):   # außen hell, innen dunkel
        rect(img, outer, 0, outer + 1, 31, ramp[4]); rect(img, inner, 0, inner + 1, 31, ramp[2])


def curve(img, ramp=IRON):
    """Bogen von unten nach rechts, Mittelpunkt ist die Ecke unten rechts."""
    for y in range(32):
        for x in range(32):
            r = math.hypot(32 - x // 2 * 2 - 1, 32 - y // 2 * 2 - 1)
            for r0 in (4, 24):
                if r0 <= r < r0 + 4:
                    px(img, x, y, ramp[4] if (r < r0 + 2) == (r0 == 4) else ramp[2])


def curve_sleepers(img):
    for a in (15, 45, 75):
        ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
        for y in range(32):
            for x in range(32):
                dx, dy = 32 - x // 2 * 2 - 1, 32 - y // 2 * 2 - 1
                along, off = dx * ca + dy * sa, dx * sa - dy * ca
                if 2 <= along <= 30 and abs(off) <= 2:
                    px(img, x, y, grain(x, y) if off > -1 else WOOD[0])


def switch(branch):
    img = new()
    curve_sleepers(img)
    sleepers(img)
    (straight if branch else curve)(img, RUST)
    (curve if branch else straight)(img)
    return coarse(img)


def sensor(on):
    """Vanilla-Schiene mit einer kleinen Meldeplatte in der Mitte."""
    img = new()
    sleepers(img)
    rect(img, 10, 8, 21, 23, IRON[1]); rect(img, 10, 8, 21, 9, IRON[3]); rect(img, 10, 22, 21, 23, IRON[0])
    c = GREEN if on else BLUE
    rect(img, 12, 12, 19, 19, c[1]); rect(img, 14, 14, 17, 17, c[4 if on else 3])
    straight(img)
    return coarse(img)


def stop(on):
    """Vanilla-Schiene mit gelb-schwarzer Bremsplatte; der Balken ist rot beim Anhalten, sonst grün."""
    img = new()
    sleepers(img)
    rect(img, 8, 6, 23, 25, IRON[0])
    for y in range(6, 26):
        for x in range(8, 24):
            if y < 10 or y > 21:
                px(img, x, y, (226, 176, 44) if (x // 2 + y // 2) % 4 < 2 else (34, 34, 38))
    rect(img, 8, 12, 23, 19, IRON[2])
    rect(img, 10, 14, 21, 17, RED[3] if on else GREEN[2])
    straight(img)
    return coarse(img)


def lamp(ramp, on):
    img = new()
    rect(img, 0, 0, 31, 31, GRAPHITE[1])
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5)
            if d < 14:
                px(img, x, y, GRAPHITE[0] if d > 12.5 else (ramp[3] if d > 7 else ramp[4] if d > 3.5 else ramp[5]) if on else (ramp[0] if d > 7 else ramp[1]))
    if not on:
        rect(img, 10, 8, 14, 9, ramp[2])
    return img


def plate(ramp, base, seed):
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=base, seed=seed)
    bevel(img, 0, 0, 31, 31, ramp)
    return img


def solid(c):
    img = new()
    rect(img, 0, 0, 31, 31, c)
    return img


TEX = {"case": plate(GRAPHITE, 2, 302), "metal": plate(ALU, 2, 303), "switch": switch(False), "switch_branch": switch(True), "sensor": sensor(False), "sensor_on": sensor(True), "stop": stop(False), "stop_on": stop(True),
       "red": lamp(RED, False), "red_on": lamp(RED, True), "green": lamp(GREEN, False), "green_on": lamp(GREEN, True), "led_green": solid(GREEN[3]),
       "led_violet": solid(VIOLET[4]), "accent": solid(BLUE[3])}
for n, i in TEX.items():
    save_tex(RES, i, "rail_" + n)
for n in ("switch", "switch_branch"):
    save_tex(RES, TEX[n].transpose(0), "rail_" + n + "_left")


def flat(y=1):
    return {"from": [0, y, 0], "to": [16, y, 16], "faces": {"down": {"uv": [0, 16, 16, 0], "texture": "#rail"}, "up": {"uv": [0, 0, 16, 16], "texture": "#rail"}}}


def slope(angle):
    e = flat(9)
    e["rotation"] = {"origin": [8, 9, 8], "axis": "x", "angle": angle, "rescale": True}
    return [e]


def switch_model(left, branch):
    """Gleis und daneben der Stellmotor mit Leuchte: grün = geradeaus, violett = Abzweig."""
    x = 14.25 if left else 0.25
    lx = 14.5 if left else 0.5
    return [flat(), box((x, 0, 5), (x + 1.5, 2, 11), "#case"), box((lx, 2, 6), (lx + 1, 2.4, 10), "#led", uv=[0, 0, 2, 8], glow=True),
            box((x, 0, 11.5), (x + 1.5, 1.4, 13), "#metal", uv=[0, 0, 3, 3])]


def signal(on):
    """Mast mit Schute über den Lampen; oben rot, unten grün."""
    e = [box((4, 0, 4), (12, 1, 12), "#case"), box((5, 1, 5), (11, 1.75, 11), "#metal"), box((7, 1.75, 8), (9, 6, 10), "#metal", uv=[0, 0, 4, 9]),
         box((4.5, 5, 6), (11.5, 16, 10), "#case"), box((4.5, 15.25, 3.5), (11.5, 16, 6), "#case"), box((4.5, 10.25, 4), (11.5, 10.75, 6), "#case"),
         with_face(box((6, 11.25, 5.5), (10, 15.25, 6), "#case"), "north", "#red"), with_face(box((6, 5.75, 5.5), (10, 9.75, 6), "#case"), "north", "#green"),
         box((5, 1.75, 4.5), (11, 2, 4.75), "#accent", uv=[0, 0, 6, 1], glow=True), box((7.25, 7, 10), (8.75, 14, 10.25), "#accent", uv=[0, 0, 2, 8], glow=True)]
    for i in (6, 7):
        if (i == 7) == on:
            e[i]["light_emission"] = 15
    return e


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def ref(m, rot=0):
    return {"model": "crazypc:block/rail_v1/" + m, **({"y": rot} if rot else {})}


ROT = {"north": 0, "east": 90, "south": 180, "west": 270}
var = {}
for left in (False, True):
    for branch in (False, True):
        m = "switch" + ("_branch" if branch else "") + ("_left" if left else "")
        write_model(RES, "rail_v1/" + m, {"rail": B + m, "case": B + "case", "metal": B + "metal", "led": B + ("led_violet" if branch else "led_green")}, switch_model(left, branch), particle=B + "case")
        for f, r in ROT.items():
            var[f"branch={str(branch).lower()},facing={f},left={str(left).lower()}"] = ref(m, r)
dump("assets/crazypc/blockstates/rail_switch.json", {"variants": var})

for kind in ("sensor", "stop"):
    var = {}
    for on in (False, True):
        s = kind + ("_on" if on else "")
        for m, e in ((s, [flat()]), (s + "_ne", slope(45)), (s + "_sw", slope(-45))):
            write_model(RES, "rail_v1/" + m, {"rail": B + s}, e, particle=B + "case")
        for shape, m, r in (("north_south", s, 0), ("east_west", s, 90), ("ascending_north", s + "_ne", 0), ("ascending_east", s + "_ne", 90),
                            ("ascending_south", s + "_sw", 0), ("ascending_west", s + "_sw", 90)):
            var[f"on={str(on).lower()},shape={shape}"] = ref(m, r)
    dump(f"assets/crazypc/blockstates/rail_{kind}.json", {"variants": var})

var = {}
for on in (False, True):
    m = "signal" + ("_on" if on else "")
    write_model(RES, "rail_v1/" + m, {"case": B + "case", "metal": B + "metal", "accent": B + "accent", "red": B + ("red" if on else "red_on"), "green": B + ("green_on" if on else "green")},
                signal(on), particle=B + "case")
    for f, r in ROT.items():
        var[f"facing={f},on={str(on).lower()}"] = ref(m, r)
dump("assets/crazypc/blockstates/rail_signal.json", {"variants": var})

for n, t in (("rail_switch", "switch"), ("rail_sensor", "sensor_on"), ("rail_stop", "stop_on")):
    dump(f"assets/crazypc/models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": B + t}})
    dump(f"assets/crazypc/items/{n}.json", {"model": {"type": "minecraft:model", "model": "crazypc:item/" + n}})
dump("assets/crazypc/items/rail_signal.json", {"model": {"type": "minecraft:model", "model": "crazypc:block/rail_v1/signal_on"}})


def tag(path, values):
    full = os.path.join(RES, path)
    data = json.load(open(full, encoding="utf-8")) if os.path.exists(full) else {"values": []}
    data["values"] += [v for v in values if v not in data["values"]]
    dump(path, data)


ALL = ["crazypc:rail_switch", "crazypc:rail_sensor", "crazypc:rail_stop", "crazypc:rail_signal"]
tag("data/minecraft/tags/block/mineable/pickaxe.json", ALL)
tag("data/minecraft/tags/block/rails.json", ALL[:3])
tag("data/minecraft/tags/item/rails.json", ALL[:3])
for n in ALL:
    n = n.split(":")[1]
    dump(f"data/crazypc/loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
        "entries": [{"type": "minecraft:item", "name": f"crazypc:{n}"}]}], "random_sequence": f"crazypc:blocks/{n}"})
print("Eisenbahn fertig")
