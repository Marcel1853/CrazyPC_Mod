"""Roboter: Gehäuse, Gesichter und Module aus docs/blockbench/roboter.bbmodel, dort auch ändern.

Aufruf: python3 design_robot.py <src/main/resources>
Vorderseite = Norden. Im Gehäuse ist der Bildschirm leer; das Gesicht legt der RobotRenderer darüber.
"""
import base64
import io
import json
import os
import sys

from PIL import Image

from model_kit import box, with_face, write_model

RES = sys.argv[1]
BB = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../docs/blockbench/roboter.bbmodel"), encoding="utf-8"))
IMG = {t["name"][5:-4]: Image.open(io.BytesIO(base64.b64decode(t["source"].split(",")[1]))).convert("RGBA") for t in BB["textures"]}
T = "crazypc:block/robot/"
SCREEN = (3, 4, 29, 26)   # Bildfläche in der Vorderseite
FACES = {"normal": "g_normal", "work": "g_arbeit", "tired": "g_muede", "error": "g_fehler", "off": "g_aus"}
MODULES = {"battery": "m_akku", "radio": "m_funk", "chunks": "m_chunk", "sensor": "m_sensor"}


def save(name, img):
    path = os.path.join(RES, "assets/crazypc/textures/block/robot", name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def empty(img):
    """Bildschirm ohne Gesicht: nur der Farbverlauf von CrazyOS."""
    img = img.copy()
    colors = [(0x1b, 0x1d, 0x4a, 255), (0x26, 0x20, 0x58, 255), (0x33, 0x25, 0x66, 255)]
    for y in range(SCREEN[1], SCREEN[3]):
        j = y - SCREEN[1]
        for x in range(SCREEN[0], SCREEN[2]):
            img.putpixel((x, y), colors[0 if j < 22 / 3 else 1 if j < 44 / 3 else 2])
    return img


def blink():
    """Wie „normal“, nur mit geschlossenen Augen."""
    img = IMG["g_normal"].copy()
    back = empty(img)
    for x0 in (7, 19):
        for x in range(x0, x0 + 6):
            for y in range(10, 18):
                img.putpixel((x, y), (0x7f, 0xd6, 0xff, 255) if y == 14 else back.getpixel((x, y)))
    return img


for name, src in FACES.items():
    save("face_" + name, IMG[src].crop(SCREEN))
save("face_blink", blink().crop(SCREEN))
save("front", empty(IMG["g_normal"]))
save("front_item", IMG["g_normal"])
for name, src in (("shell", "s"), ("side", "s_side"), ("back", "s_back"), ("top", "s_top"), ("dark", "dark"), ("module", "m_plain"), ("steel", "steel"), ("glow", "glow")):
    save(name, IMG[src])
for name, src in MODULES.items():
    save("module_" + name, IMG[src])


def full(e, faces):
    for side, tex in faces.items():
        with_face(e, side, tex)
    return e


def body(front):
    side = ("east", "west")
    return [full(box((2, 1.5, 2), (14, 14, 13.5), "#side"), {"north": "#shell", "south": "#back", "up": "#top", "down": "#dark", **{s: "#side" for s in side}}),
            full(box((1.8, 2, 1), (14.2, 14.3, 2), "#shell"), {"north": "#front"}),
            box((3, 0.5, 3), (13, 1.5, 12.5), "#dark")]


def module(name, side):
    f, t = {"right": ((14, 4.3, 4), (15.8, 11.3, 11)), "left": ((0.2, 4.3, 4), (2, 11.3, 11)), "back": ((4.5, 4.5, 13.5), (11.5, 11.5, 15.3)),
            "item": ((4.5, 4.5, 7.1), (11.5, 11.5, 8.9))}[side]
    face = {"right": "east", "left": "west", "back": "south", "item": "south"}[side]
    e = full(box(f, t, "#case"), {s: "#case" for s in ("north", "south", "east", "west", "up", "down")})
    parts = [with_face(e, face, "#label")]
    if name == "radio":   # Antenne wie im Entwurf
        x, y, z = {"right": (14.9, 11.3, 5), "left": (1.1, 11.3, 10), "back": (10.5, 11.5, 14.4), "item": (10.5, 11.5, 8)}[side]
        parts += [box((x - .3, y, z - .3), (x + .3, y + 4.1, z + .3), "#steel"), box((x - .5, y + 4.1, z - .5), (x + .5, y + 4.9, z + .5), "#glow", glow=True)]
    return parts


names = {n: T + n for n in ("shell", "side", "back", "top", "dark")}
for model, front in (("robot", "front"), ("robot_item", "front_item")):
    write_model(RES, "robot_v1/" + model, {**names, "front": T + front}, body(front), particle=T + "shell")
for name in MODULES:
    for side in ("left", "right", "back", "item"):
        write_model(RES, f"robot_v1/{name}_{side}", {"case": T + "module", "label": T + "module_" + name, **({"steel": T + "steel", "glow": T + "glow"} if name == "radio" else {})}, module(name, side), particle=T + "module")
    # Im Inventar schaut man auf die beschriftete Seite
    path = os.path.join(RES, f"assets/crazypc/models/block/robot_v1/{name}_item.json")
    data = json.load(open(path, encoding="utf-8"))
    data["display"] = {"gui": {"rotation": [20, 25, 0], "scale": [1.5, 1.5, 1.5]}, "fixed": {"rotation": [0, 0, 0], "scale": [1.2, 1.2, 1.2]}}
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)
    dump(f"assets/crazypc/items/robot_{name}.json", {"model": {"type": "minecraft:model", "model": f"crazypc:block/robot_v1/{name}_item"}})

dump("assets/crazypc/blockstates/robot.json", {"variants": {
    f"facing={f},on={o}": {"model": "crazypc:block/robot_v1/robot_item", **({"y": r} if r else {})}
    for f, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270)) for o in ("false", "true")}})
dump("assets/crazypc/items/robot.json", {"model": {"type": "minecraft:model", "model": "crazypc:block/robot_v1/robot_item"}})
dump("data/crazypc/loot_table/blocks/robot.json", {"type": "minecraft:block", "pools": [{
    "rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
    "entries": [{"type": "minecraft:item", "name": "crazypc:robot"}]}], "random_sequence": "crazypc:blocks/robot"})
tag = "data/minecraft/tags/block/mineable/pickaxe.json"
pick = json.load(open(os.path.join(RES, tag), encoding="utf-8"))
if "crazypc:robot" not in pick["values"]:
    pick["values"].append("crazypc:robot")
    dump(tag, pick)
print("Roboter fertig")
