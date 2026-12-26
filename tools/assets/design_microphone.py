"""Mikrofon für den Tisch (hier gebaut) und Mikrofonständer (in Blockbench gezeichnet).

Der Ständer kommt aus docs/blockbench/mikrofonstaender.bbmodel, dort auch ändern.

Aufruf: python3 design_microphone.py <src/main/resources>
Vorderseite = Norden, dort steht der Sprecher. Bereit = roter Leuchtring und Lampe im Fuß.
"""
import base64
import io
import json
import math
import os
import sys

from PIL import Image

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
STAND = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../docs/blockbench/mikrofonstaender.bbmodel")
B = "crazypc:block/microphone_"
RED = [(62, 14, 16), (110, 24, 26), (176, 40, 42), (255, 74, 70), (255, 150, 140), (255, 224, 216)]


def plate(ramp, base, seed):
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=base, seed=seed)
    bevel(img, 0, 0, 31, 31, ramp)
    return img


def solid(c):
    img = new()
    rect(img, 0, 0, 31, 31, c)
    return img


def mesh():
    """Drahtkorb: Rautengitter mit Glanz links und Schatten rechts, damit er rund wirkt."""
    img = new()
    for y in range(32):
        for x in range(32):
            wire = (x + y) % 4 == 0 or (x - y) % 4 == 0
            light = 0.9 - abs(x - 9) / 26
            c = mix(ALU[1], ALU[5], max(0, light)) if wire else GRAPHITE[1]
            px(img, x, y, c)
    rect(img, 0, 0, 31, 1, ALU[4]); rect(img, 0, 30, 31, 31, ALU[1])
    return img


def body():
    """Gehäuse: dunkles Metall mit Glanzstreifen, Nierensymbol und Schalter."""
    img = new()
    for y in range(32):
        for x in range(32):
            px(img, x, y, mix(GRAPHITE[1], GRAPHITE[4], max(0, 0.95 - abs(x - 8) / 13)))
    rect(img, 0, 0, 31, 0, ALU[3]); rect(img, 0, 31, 31, 31, GRAPHITE[0])
    for a in range(0, 360, 6):   # Niere = Richtung, aus der es hört
        r = 4.6 * (0.55 + 0.45 * math.sin(math.radians(a)))
        px(img, int(16 + math.cos(math.radians(a)) * r), int(11 + math.sin(math.radians(a)) * r), ALU[4])
    rect(img, 13, 21, 18, 25, GRAPHITE[0]); rect(img, 13, 21, 15, 25, ALU[4])
    return img


def pop():
    """Popschutz: feiner Stoff im Metallring, die Ecken bleiben durchsichtig."""
    img = new()
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5)
            if d > 15.6:
                continue
            if d > 13.2:
                px(img, x, y, ALU[4] if x + y < 31 else ALU[2])
            elif (x + y) % 2 == 0:
                px(img, x, y, GRAPHITE[2] if (x - y) % 4 else GRAPHITE[4])
    return img


def foot(on):
    """Oberseite des Fußes mit Taste."""
    img = plate(GRAPHITE, 2, 152)
    ring = RED[3] if on else GRAPHITE[0]
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 6.5)
            if d < 4.2:
                px(img, x, y, ring if d > 2.6 else ALU[3])
    for x, y in ((2, 2), (28, 2), (2, 28), (28, 28)):
        screw(img, x, y)
    return img


TEX = {"case": plate(GRAPHITE, 2, 150), "metal": plate(ALU, 3, 151), "rubber": solid(GRAPHITE[0]), "mesh": mesh(), "body": body(), "pop": pop(),
       "foot": foot(False), "foot_on": foot(True), "ring": solid(RED[0]), "ring_on": solid(RED[3])}
for n, i in TEX.items():
    save_tex(RES, i, "microphone_" + n)


def full(e, sides, tex):
    for s in sides:
        with_face(e, s, tex)
    return e


def model(on):
    x = "_on" if on else ""
    t = {n: B + n for n in ("case", "metal", "rubber", "mesh", "body", "pop")}
    t.update(foot=B + "foot" + x, ring=B + "ring" + x)
    side = ("north", "south", "east", "west")
    e = [box((4, 0, 4.5), (12, 0.5, 12.5), "#rubber"),
         with_face(box((3.75, 0.5, 4.25), (12.25, 1.5, 12.75), "#case"), "up", "#foot"),
         box((7.25, 1.5, 9.25), (8.75, 2.25, 10.75), "#metal"), box((7.5, 2.25, 9.5), (8.5, 6.5, 10.5), "#metal"),
         # Spinne: Ring um das Mikrofon mit vier Gummibändern
         box((5.25, 6.5, 6.25), (10.75, 7, 6.75), "#metal"), box((5.25, 6.5, 11.25), (10.75, 7, 11.75), "#metal"),
         box((5.25, 6.5, 6.75), (5.75, 7, 11.25), "#metal"), box((10.25, 6.5, 6.75), (10.75, 7, 11.25), "#metal"),
         box((5.75, 6.6, 8.75), (6.5, 6.9, 9.25), "#rubber"), box((9.5, 6.6, 8.75), (10.25, 6.9, 9.25), "#rubber"),
         box((7.75, 6.6, 6.75), (8.25, 6.9, 7.5), "#rubber"), box((7.75, 6.6, 10.5), (8.25, 6.9, 11.25), "#rubber"),
         # Mikrofon
         full(box((6.5, 6.5, 7.5), (9.5, 10.5, 10.5), "#metal"), side, "#body"),
         box((6.35, 10.5, 7.35), (9.65, 11, 10.65), "#ring", glow=on),
         full(box((6.5, 11, 7.5), (9.5, 14.5, 10.5), "#mesh"), side + ("up",), "#mesh"),
         box((6.9, 14.5, 7.9), (9.1, 15, 10.1), "#metal"),
         # Popschutz an seinem Arm
         full(box((5.5, 9.75, 4.9), (10.5, 14.75, 5.1), "#pop", only=("north", "south")), ("north", "south"), "#pop"),
         box((7.8, 5, 4.8), (8.2, 9.9, 5.2), "#metal"), box((7.8, 4.6, 4.8), (8.2, 5, 9.5), "#metal")]
    return t, e


def stand(on):
    """Modell aus Blockbench; bereit = der Ring leuchtet."""
    bb = json.load(open(STAND, encoding="utf-8"))
    names = [t["name"].split(".")[0].replace("microphone_", "") for t in bb["textures"]]
    grip = Image.open(io.BytesIO(base64.b64decode(bb["textures"][names.index("grip")]["source"].split(",")[1]))).convert("RGBA")
    save_tex(RES, grip, "microphone_grip")
    e = []
    for c in bb["elements"]:
        o = {"from": c["from"], "to": c["to"], "faces": {}}
        for side, f in c["faces"].items():
            if f.get("texture") is not None:
                o["faces"][side] = {"texture": "#" + names[f["texture"]], "uv": f["uv"], **({"rotation": f["rotation"]} if f.get("rotation") else {})}
        for axis, angle in zip("xyz", c.get("rotation", (0, 0, 0))):
            if angle:
                o["rotation"] = {"origin": c["origin"], "axis": axis, "angle": angle}
        if on and c["name"] == "ring":
            o["light_emission"], o["shade"] = 15, False
        e.append(o)
    return {n: B + n + ("_on" if on and n == "ring" else "") for n in names}, e


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


for NAME, build in (("microphone", model), ("microphone_stand", stand)):
    var = {}
    for on in (False, True):
        m = f"microphone_v1/{NAME}" + ("_on" if on else "")
        t, e = build(on)
        write_model(RES, m, t, e, particle=B + "case")
        for facing, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            var[f"facing={facing},on={str(on).lower()}"] = {"model": "crazypc:block/" + m, **({"y": rot} if rot else {})}
    low = {"type": "minecraft:survives_explosion"}
    if build is stand:   # der obere Block ist unsichtbar und lässt nichts fallen
        top = f"microphone_v1/{NAME}_top"
        dump(f"assets/crazypc/models/block/{top}.json", {"textures": {"particle": B + "case"}, "elements": []})
        var = {**{k + ",upper=false": v for k, v in var.items()}, **{k + ",upper=true": {"model": "crazypc:block/" + top} for k in var}}
        low = {"type": "minecraft:match_block", "blocks": f"crazypc:{NAME}", "state": {"upper": "false"}}
    dump(f"assets/crazypc/blockstates/{NAME}.json", {"variants": var})
    dump(f"assets/crazypc/items/{NAME}.json", {"model": {"type": "minecraft:model", "model": f"crazypc:block/microphone_v1/{NAME}_on"}})
    dump(f"data/crazypc/loot_table/blocks/{NAME}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "condition": low,
        "entries": [{"type": "minecraft:item", "name": f"crazypc:{NAME}"}]}], "random_sequence": f"crazypc:blocks/{NAME}"})
    tag = "data/minecraft/tags/block/mineable/pickaxe.json"
    pick = json.load(open(os.path.join(RES, tag), encoding="utf-8"))
    if f"crazypc:{NAME}" not in pick["values"]:
        pick["values"].append(f"crazypc:{NAME}")
        dump(tag, pick)
print("Mikrofone fertig")
