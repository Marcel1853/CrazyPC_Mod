"""Maschinen: Mahlwerk, Presse, Montageautomat und Harzpresse – Texturen, Modelle (aus/an, bewegliche Teile einzeln), Blockzustände, Beute.

Aufruf: python3 design_machines.py <src/main/resources>
Alle teilen Sockel, Rahmen und Farbstreifen: Mahlwerk orange mit Trichter und Walzen, Presse blau mit Stempel
zwischen vier Säulen, Montageautomat violett mit Greifarm über einer Platine,
Harzpresse grün mit Spindel über einem Stammkorb und Harzwanne davor.
"""
import json
import math
import os
import sys

from items_parts import COPPER, ORANGE, PCB
from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/machine_"


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def panel(seed, base=2, vents=False):
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=base, seed=seed)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    for x in (2, 28):
        for y in (2, 28):
            screw(img, x, y)
    if vents:
        vent_slots(img, 8, 10, 23, 21, GRAPHITE, step=2)
    return img


def metal(seed):
    img = new()
    material(img, 0, 0, 31, 31, ALU, base=2, seed=seed)
    bevel(img, 0, 0, 31, 31, ALU)
    return img


def solid(c):
    img = new()
    rect(img, 0, 0, 31, 31, c)
    return img


def rollers():
    """Zahnwalzen: schräge Zähne, dunkel dazwischen."""
    img = new()
    for y in range(32):
        for x in range(32):
            k = (x + y) % 8
            px(img, x, y, ALU[4] if k == 0 else ALU[3] if k < 3 else ALU[1] if k < 5 else GRAPHITE[0])
    return img


def control(ramp, on):
    """Bedienfeld: kleiner Bildschirm mit Balken, zwei Knöpfe."""
    img = panel(77, 3)
    rect(img, 4, 8, 19, 23, GRAPHITE[0]); bevel(img, 4, 8, 19, 23, GRAPHITE, inset=True)
    if on:
        for i, h in enumerate((4, 8, 6, 11, 9)):
            rect(img, 6 + i * 3, 21 - h, 7 + i * 3, 21, ramp[3])
    else:
        rect(img, 7, 15, 16, 16, GRAPHITE[3])
    rect(img, 23, 9, 27, 13, ramp[3] if on else ramp[1]); rect(img, 23, 18, 27, 22, GREEN[3] if on else GRAPHITE[4])
    return img


def pcb():
    img = new()
    rect(img, 0, 0, 31, 31, PCB[2]); bevel(img, 0, 0, 31, 31, PCB)
    for y in (6, 12, 20, 26):
        rect(img, 3, y, 28, y, COPPER[3])
    rect(img, 10, 9, 21, 22, GRAPHITE[0]); bevel(img, 10, 9, 21, 22, GRAPHITE)
    return img


def resin():
    """Zähes Harz in der Wanne."""
    img = new()
    for y in range(32):
        for x in range(32):
            k = math.sin(x * 0.4) + math.cos(y * 0.5 + x * 0.2)
            px(img, x, y, (250, 228, 160) if k > 1.5 else (238, 202, 112) if k > 0.5 else (214, 166, 70) if k > -0.9 else (190, 140, 50))
    return img


for name, img in (("case", panel(71, vents=True)), ("dark", panel(72, 1)), ("frame", metal(73)), ("roller", rollers()), ("pcb", pcb()),
                  ("hole", solid((8, 9, 12))), ("resin", resin())):
    save_tex(RES, img, "machine_" + name)
RAMPS = {"crusher": ORANGE, "press": BLUE, "assembler": VIOLET, "extractor": GREEN}
for kind, ramp in RAMPS.items():
    save_tex(RES, solid(ramp[3]), f"machine_{kind}_accent")
    save_tex(RES, solid(ramp[1]), f"machine_{kind}_accent_off")
    for on in (False, True):
        save_tex(RES, control(ramp, on), f"machine_{kind}_panel" + ("_on" if on else ""))


def base(on):
    """Sockel mit Leuchtstreifen und Bedienfeld vorn (Norden)."""
    e = [box((0, 0, 0), (16, 1.5, 16), "#dark", uv=[0, 0, 16, 2]), box((0.5, 1.5, 0.5), (15.5, 6, 15.5), "#case"),
         box((0.25, 6, 0.25), (15.75, 6.5, 15.75), "#accent", glow=on), box((0, 6.5, 0), (16, 7.5, 16), "#frame", uv=[0, 0, 16, 1])]
    with_face(e[1], "north", "#dark")
    e.append(with_face(box((5, 2, 0.1), (11, 5.5, 0.5), "#dark", only=("north",), glow=on), "north", "#panel", (0, 3, 16, 13)))
    with_face(e[3], "up", "#dark")
    return e


# Jede Maschine: feste Teile und bewegliche Teile in Ruhestellung. Läuft sie, zeichnet MachineRenderer die beweglichen Teile.
def crusher(on):
    e = base(on)
    e += [box((1, 7.5, 1), (3, 12, 15), "#case", uv=[0, 0, 14, 4]), box((13, 7.5, 1), (15, 12, 15), "#case", uv=[0, 0, 14, 4]),
          box((3, 7.5, 13), (13, 12, 15), "#case", uv=[0, 0, 10, 4]),
          box((0.5, 12, 0.5), (15.5, 13, 3), "#frame", uv=[0, 0, 15, 1]), box((0.5, 12, 13), (15.5, 13, 15.5), "#frame", uv=[0, 0, 15, 1]),
          box((0.5, 12, 3), (3, 13, 13), "#frame", uv=[0, 0, 10, 1]), box((13, 12, 3), (15.5, 13, 13), "#frame", uv=[0, 0, 10, 1]),
          # Trichter
          box((1.5, 13, 1.5), (14.5, 16, 2.5), "#dark", uv=[0, 0, 13, 3]), box((1.5, 13, 13.5), (14.5, 16, 14.5), "#dark", uv=[0, 0, 13, 3]),
          box((1.5, 13, 2.5), (2.5, 16, 13.5), "#dark", uv=[0, 0, 11, 3]), box((13.5, 13, 2.5), (14.5, 16, 13.5), "#dark", uv=[0, 0, 11, 3]),
          box((1.25, 14.5, 1.25), (14.75, 15, 1.5), "#accent", glow=on)]
    return e, {"roller_front": [box((3, 8, 4), (13, 11, 7), "#roller")], "roller_back": [box((3, 8, 8.5), (13, 11, 11.5), "#roller")]}


def press(on):
    e = base(on)
    for x in (1, 13):
        for z in (1, 13):
            e.append(box((x, 7.5, z), (x + 2, 13, z + 2), "#frame", uv=[0, 0, 2, 6]))
    e += [with_face(box((0.5, 13, 0.5), (15.5, 16, 15.5), "#case", uv=[0, 0, 15, 3]), "up", "#case"),
          box((0.25, 14, 0.25), (15.75, 14.5, 15.75), "#accent", glow=on),
          with_face(box((4, 7.5, 4), (12, 8.25, 12), "#frame", uv=[0, 0, 8, 1]), "up", "#frame")]
    return e, {"stamp": [box((6.5, 12, 6.5), (9.5, 15.5, 9.5), "#frame", uv=[0, 0, 3, 3.5]), box((3.5, 10.5, 3.5), (12.5, 12, 12.5), "#dark", uv=[0, 0, 9, 1.5])]}


def assembler(on):
    e = base(on)
    e += [box((1, 7.5, 12.5), (15, 14.5, 15), "#case", uv=[0, 0, 14, 7]), box((0.75, 14.5, 3), (15.25, 16, 15.25), "#dark", uv=[0, 0, 14, 1.5]),
          box((0.6, 15, 2.75), (15.4, 15.4, 3), "#accent", glow=on),
          box((1, 7.5, 3), (2, 14.5, 4), "#frame", uv=[0, 0, 1, 7]), box((14, 7.5, 3), (15, 14.5, 4), "#frame", uv=[0, 0, 1, 7]),
          box((3, 7.5, 2), (13, 8, 11), "#hole"),
          with_face(box((4.5, 8, 3.5), (11.5, 8.5, 9.5), "#frame", uv=[0, 0, 7, 0.5]), "up", "#pcb"),                     # Platine
          box((2, 12.75, 5.5), (14, 13.75, 7), "#frame", uv=[0, 0, 12, 1])]
    return e, {"carriage": [box((9, 12, 5), (11.5, 14.25, 7.5), "#dark", uv=[0, 0, 3, 2])],                                # Greifarm
               "needle": [box((9.75, 10.5, 5.75), (10.75, 14, 6.75), "#frame", uv=[0, 0, 1, 3.5]),
                          box((9.95, 9.75, 5.95), (10.55, 10.5, 6.55), "#accent", glow=on)]}


def ring(y):
    """Offener Reifen um den Stammkorb."""
    return [box((4, y, 4), (12, y + 0.75, 4.5), "#frame", uv=[0, 0, 8, 1]), box((4, y, 11.5), (12, y + 0.75, 12), "#frame", uv=[0, 0, 8, 1]),
            box((4, y, 4.5), (4.5, y + 0.75, 11.5), "#frame", uv=[0, 0, 7, 1]), box((11.5, y, 4.5), (12, y + 0.75, 11.5), "#frame", uv=[0, 0, 7, 1])]


def extractor(on):
    e = base(on)
    e += [box((1, 7.5, 6), (3, 14, 10), "#frame", uv=[0, 0, 4, 7]), box((13, 7.5, 6), (15, 14, 10), "#frame", uv=[0, 0, 4, 7]),
          with_face(box((0.5, 14, 5.5), (15.5, 16, 10.5), "#case", uv=[0, 0, 15, 2]), "up", "#case"),
          box((0.25, 14.75, 5.25), (15.75, 15.25, 10.75), "#accent", glow=on), *ring(8), *ring(10.25),
          # Wanne mit Auslauf
          box((5, 7.5, 0.5), (11, 7.75, 3.75), "#dark"), box((5, 7.75, 0.5), (11, 8.75, 1), "#frame", uv=[0, 0, 6, 1]),
          box((5, 7.75, 3.25), (11, 8.75, 3.75), "#frame", uv=[0, 0, 6, 1]), box((5, 7.75, 1), (5.5, 8.75, 3.25), "#frame", uv=[0, 0, 2, 1]),
          box((10.5, 7.75, 1), (11, 8.75, 3.25), "#frame", uv=[0, 0, 2, 1]), box((7, 8.75, 3), (9, 9.25, 4.25), "#frame", uv=[0, 0, 2, 1])]
    if on:
        e.append(box((7.4, 9.25, 2.9), (8.6, 9.45, 4.25), "#resin", uv=[4, 4, 8, 8]))
    return e, {"log": [with_face(box((4.6, 7.5, 4.6), (11.4, 12.5, 11.4), "#log", uv=[0, 0, 16, 11]), "up", "#log_top")],
               "plate": [box((4.55, 12.5, 4.55), (11.45, 13.5, 11.45), "#dark", uv=[0, 0, 7, 1])],
               "screw": [box((7, 13.5, 7), (9, 17.5, 9), "#roller", uv=[0, 0, 4, 8])],
               "resin": [with_face(box((5.5, 7.7, 1), (10.5, 8.5, 3.25), "#resin", uv=[4, 4, 9, 5]), "up", "#resin", (3, 4, 13, 9))]}


# Lämpchen vorn, je Sorte Upgrade eins
for i, (led, kind) in enumerate((("speed", "crusher"), ("factory", "press"), ("eco", "extractor"))):
    write_model(RES, "machines_v1/led_" + led, {"led": B + kind + "_accent"}, [box((13.2 - i * 0.9, 3, 0.2), (13.8 - i * 0.9, 4.2, 0.5), "#led", glow=True)])

tag = "data/minecraft/tags/block/mineable/pickaxe.json"
pick = json.load(open(os.path.join(RES, tag), encoding="utf-8"))
for kind, build in (("crusher", crusher), ("press", press), ("assembler", assembler), ("extractor", extractor)):
    parts = []
    for on in (False, True):
        t = {k: B + k for k in ("case", "dark", "frame", "roller", "pcb", "hole", "resin")}
        t["log"], t["log_top"] = "crazypc:block/rubber_log", "crazypc:block/rubber_log_top"
        t["accent"] = B + kind + ("_accent" if on else "_accent_off")
        t["panel"] = B + kind + ("_panel_on" if on else "_panel")
        fixed, moving = build(on)
        rest = [b for part in moving.values() for b in part]
        name = f"machines_v1/{kind}_"
        write_model(RES, name + ("on" if on else "off"), t, fixed if on else fixed + rest, particle=B + "case")
        if on:
            write_model(RES, name + "item", t, fixed + rest, particle=B + "case")
            for part, boxes in moving.items():
                write_model(RES, name + part, t, boxes, particle=B + "case")
        for facing, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            parts.append({"when": {"facing": facing, "on": str(on).lower()},
                          "apply": {"model": f"crazypc:block/machines_v1/{kind}_" + ("on" if on else "off"), **({"y": rot} if rot else {})}})
    dump(f"assets/crazypc/blockstates/{kind}.json", {"multipart": parts + [
        {"when": {"facing": facing, led: "true"}, "apply": {"model": "crazypc:block/machines_v1/led_" + led, **({"y": rot} if rot else {})}}
        for led in ("speed", "factory", "eco") if kind != "assembler" or led != "factory"
        for facing, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270))]})
    dump(f"assets/crazypc/items/{kind}.json", {"model": {"type": "minecraft:model", "model": f"crazypc:block/machines_v1/{kind}_item"}})
    dump(f"data/crazypc/loot_table/blocks/{kind}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": "crazypc:" + kind}]}],
        "random_sequence": "crazypc:blocks/" + kind})
    if "crazypc:" + kind not in pick["values"]:
        pick["values"].append("crazypc:" + kind)
dump(tag, pick)
print("Maschinen fertig")
