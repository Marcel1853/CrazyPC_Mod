"""Drucker, Telefon und Rechen-Beschleuniger: Texturen, Modelle, Blockzustände, Items und Beute.

Aufruf: python3 design_office.py <src/main/resources>
Vorderseite = Norden.
"""
import json
import math
import os
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/office_"
PAPER = [(150, 154, 160), (190, 194, 200), (222, 225, 229), (240, 242, 244), (250, 251, 252), (255, 255, 255)]


def plate(ramp, base, seed, screws=False):
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=base, seed=seed)
    bevel(img, 0, 0, 31, 31, ramp)
    if screws:
        for x in (3, 27):
            for y in (3, 27):
                screw(img, x, y)
    return img


def solid(c):
    img = new()
    rect(img, 0, 0, 31, 31, c)
    return img


def paper():
    """Blatt mit Überschrift, Textzeilen und kleinem Bild."""
    img = new()
    rect(img, 0, 0, 31, 31, PAPER[4])
    rect(img, 4, 4, 20, 6, BLUE[2])
    for i, n in enumerate((27, 25, 27)):
        rect(img, 4, 10 + i * 4, n, 11 + i * 4, PAPER[1])
    rect(img, 4, 22, 15, 28, BLUE[4]); rect(img, 4, 26, 15, 28, GREEN[2]); rect(img, 11, 23, 13, 25, (255, 214, 90))
    rect(img, 18, 23, 27, 24, PAPER[1]); rect(img, 18, 27, 25, 28, PAPER[1])
    return img


def panel(on):
    """Bedienfeld des Druckers: Anzeige, Ziffern und Starttaste."""
    img = plate(GRAPHITE, 2, 203)
    glass(img, 3, 4, 14, 14)
    if on:
        for i, n in enumerate((12, 9, 11)):
            rect(img, 5, 6 + i * 3, n, 6 + i * 3, BLUE[4])
        rect(img, 5, 13, 10, 13, GREEN[4])
    for i in range(9):
        x, y = 17 + i % 3 * 3, 5 + i // 3 * 4
        rect(img, x, y, x + 1, y + 1, ALU[4]); px(img, x + 1, y + 1, ALU[2])
    rect(img, 27, 5, 28, 14, GREEN[3] if on else GREEN[1])
    accent(img, 3, 28, 20)
    vent_slots(img, 3, 24, 28, 28, GRAPHITE)
    return img


def scan_glass(on):
    img = plate(GRAPHITE, 1, 204)
    glass(img, 2, 2, 29, 29)
    if on:
        rect(img, 2, 15, 29, 16, BLUE[5]); rect(img, 2, 14, 29, 14, BLUE[3]); rect(img, 2, 17, 29, 17, BLUE[3])
    return img


def keys():
    """Tastenfeld des Telefons."""
    img = plate(GRAPHITE, 2, 205)
    for r in range(4):
        for c in range(3):
            x, y = 4 + c * 9, 3 + r * 7
            rect(img, x, y, x + 6, y + 4, ALU[4] if r < 3 or c == 1 else (GREEN if c == 0 else [(110, 24, 24)] * 2 + [(176, 48, 48)] + [(230, 80, 70)] * 3)[3])
            rect(img, x, y + 4, x + 6, y + 4, ALU[1])
            rect(img, x + 3, y + 1, x + 3, y + 2, GRAPHITE[1])
    return img


def phone_screen(on):
    img = new()
    glass(img, 0, 0, 31, 31)
    c = GREEN if on else [mix(x, GLASS[1], 0.5) for x in BLUE]
    for x in range(32):                                  # Hörer
        for y in range(32):
            d = math.hypot(x - 15.5, y - 24)
            if 10 < d < 14 and y < 20:
                px(img, x, y, c[3])
    rect(img, 2, 17, 8, 22, c[4]); rect(img, 23, 17, 29, 22, c[4])
    if on:
        for i in range(3):
            rect(img, 13 + i * 2, 4 - 0, 13 + i * 2, 5, c[5])
    return img


def grille():
    img = plate(GRAPHITE, 1, 206)
    for y in range(5, 28, 4):
        for x in range(5, 28, 4):
            rect(img, x, y, x + 1, y + 1, GRAPHITE[0])
    return img


def circuit(on):
    """Leiterbahnen rund um den Rechenkern."""
    img = new()
    material(img, 0, 0, 31, 31, [(6, 26, 34), (9, 36, 46), (12, 46, 58), (18, 62, 76), (26, 84, 100), (40, 110, 128)], base=2, seed=207)
    c = BLUE[4] if on else BLUE[1]
    v = VIOLET[4] if on else VIOLET[1]
    for i, p in enumerate((4, 9, 14, 17, 22, 27)):
        col = c if i % 2 else v
        rect(img, p, 0, p, 7, col); rect(img, p, 24, p, 31, col); rect(img, 0, p, 7, p, col); rect(img, 24, p, 31, p, col)
        for q in (8, 23):
            rect(img, p - 1, q, p, q + 1, col); rect(img, q, p - 1, q + 1, p, col)
    return img


def core(on):
    img = plate(ALU, 3, 208)
    r = VIOLET if on else [mix(x, GRAPHITE[1], 0.55) for x in VIOLET]
    b = BLUE if on else [mix(x, GRAPHITE[1], 0.55) for x in BLUE]
    rect(img, 5, 5, 26, 26, GRAPHITE[0])
    for y in range(6, 26):
        for x in range(6, 26):
            d = max(abs(x - 15.5), abs(y - 15.5))
            px(img, x, y, r[2] if d > 8 else b[2] if d > 6 else b[3] if d > 3.5 else r[4] if d > 1.6 else (255, 255, 255) if on else r[5])
    return img


def fins():
    img = new()
    for x in range(32):
        rect(img, x, 0, x, 31, (ALU[4], ALU[3], ALU[1], GRAPHITE[0])[x % 4])
    rect(img, 0, 0, 31, 0, ALU[5])
    return img


TEX = {"case": plate(GRAPHITE, 2, 201, True), "light": plate(ALU, 4, 202), "metal": plate(ALU, 2, 209), "panel": plate(GRAPHITE, 3, 210), "paper": paper(), "sheet": solid(PAPER[4]),
       "control": panel(False), "control_on": panel(True), "scan": scan_glass(False), "scan_on": scan_glass(True), "slot": solid(GRAPHITE[0]),
       "keys": keys(), "phone": phone_screen(False), "phone_on": phone_screen(True), "grille": grille(),
       "circuit": circuit(False), "circuit_on": circuit(True), "core": core(False), "core_on": core(True), "fins": fins(),
       "led": solid((36, 44, 52)), "led_on": solid(GREEN[3]), "accent": solid(BLUE[3]), "violet": solid(VIOLET[3])}
for n, i in TEX.items():
    save_tex(RES, i, "office_" + n)
SWITCH = ("control", "scan", "phone", "circuit", "core", "led")


def tex(on, *names):
    return {n: B + n + ("_on" if on and n in SWITCH else "") for n in ("case", "panel", "metal", "led") + names}


def printer(on):
    """Bürodrucker: Papierkassette unten, Ausgabeschacht mit Blatt, Bedienfeld vorn, Scannerdeckel und Papiereinzug hinten."""
    e = [box((1, 0, 2.5), (15, 3.5, 15), "#case"), box((2, 0.75, 1.75), (14, 3, 2.5), "#light"), box((6, 1.5, 1.25), (10, 2.25, 1.75), "#metal", uv=[0, 0, 4, 1]),
         box((1, 3.5, 7), (15, 7.5, 15), "#light"), box((1, 3.5, 2.5), (2.5, 7.5, 7), "#light"), box((13.5, 3.5, 2.5), (15, 7.5, 7), "#light"),
         with_face(box((2.5, 3.75, 6.75), (13.5, 7.25, 7), "#slot", only=("north",)), "north", "#slot"),
         with_face(box((4, 4, 1), (12, 4.25, 6.75), "#sheet", uv=[0, 0, 8, 1]), "up", "#paper", (16, 16, 0, 0)),
         box((1, 7.5, 2.5), (15, 10.5, 15), "#light"),
         with_face(box((2, 7.75, 1.75), (14, 10.25, 2.5), "#panel", glow=False), "north", "#control", (0, 0, 16, 11)),
         box((1.5, 10.5, 3), (14.5, 11, 14.5), "#scan"), box((1, 11, 2.75), (15, 12.25, 15), "#case"),
         box((3, 12.25, 10), (13, 13.25, 14.5), "#panel"),
         with_face(with_face(box((4, 13.25, 12.5), (12, 16, 12.75), "#sheet", uv=[0, 0, 8, 1]), "north", "#paper"), "south", "#sheet"),
         box((1, 10.55, 2.6), (15, 10.95, 3), "#accent", uv=[0, 0, 14, 1], glow=on),
         box((13, 12.25, 3.5), (14, 12.75, 4.5), "#led", uv=[0, 0, 2, 2], glow=on)]
    return tex(on, "light", "paper", "sheet", "control", "scan", "slot", "accent"), e


def phone(on):
    """Tischtelefon: flaches Pult, Tastenfeld oben, Anzeige hinten hochgestellt, Hörer links auf der Gabel."""
    e = [box((1.5, 0, 3), (14.5, 1.5, 14), "#case"), box((2, 1.5, 6), (14, 2.75, 13.5), "#panel"),
         with_face(box((2, 2.75, 7), (9, 3.5, 13), "#case"), "up", "#keys", (16, 16, 0, 0)),
         box((2, 3.5, 12), (9, 7, 13.5), "#panel"),
         with_face(box((2.5, 4, 11.75), (8.5, 6.75, 12), "#panel", only=("north",), glow=on), "north", "#phone", (0, 0, 16, 16)),
         box((10.5, 2.75, 7), (13, 4, 8.5), "#metal", uv=[0, 0, 3, 2]), box((10.5, 2.75, 11.5), (13, 4, 13), "#metal", uv=[0, 0, 3, 2]),
         box((10.75, 5.25, 5), (12.75, 6.75, 14), "#light"), box((10.25, 4, 4), (13.25, 6.25, 7), "#grille"), box((10.25, 4, 12), (13.25, 6.25, 15), "#grille"),
         box((1.5, 0.5, 2.75), (14.5, 1, 3), "#accent", uv=[0, 0, 13, 1], glow=on),
         box((5, 7, 12.25), (6, 7.75, 13.25), "#led", uv=[0, 0, 2, 2], glow=on),
         box((13.25, 5, 9), (13.75, 5.5, 14.5), "#violet", uv=[0, 0, 5, 1])]
    return tex(on, "light", "keys", "phone", "grille", "accent", "violet"), e


def accelerator(on):
    """Offene Rechenkarte: leuchtender Kern in der Mitte, vier Kühltürme an den Ecken, Leiterbahnen dazwischen."""
    e = [box((0.5, 0, 0.5), (15.5, 2, 15.5), "#case"), with_face(box((1.5, 2, 1.5), (14.5, 3, 14.5), "#panel", glow=False), "up", "#circuit"),
         box((5, 3, 5), (11, 4, 11), "#metal"), with_face(box((5.5, 4, 5.5), (10.5, 7, 10.5), "#core", glow=on), "up", "#core")]
    for x in (2, 11):
        for z in (2, 11):
            e += [box((x, 3, z), (x + 3, 9, z + 3), "#fins", uv=[0, 0, 6, 12]), box((x - 0.25, 9, z - 0.25), (x + 3.25, 9.75, z + 3.25), "#metal", uv=[0, 0, 7, 7])]
    for a, b in (((5, 8, 3), (11, 9, 4)), ((5, 8, 12), (11, 9, 13)), ((3, 8, 5), (4, 9, 11)), ((12, 8, 5), (13, 9, 11))):
        e.append(box(a, b, "#violet", uv=[0, 0, 6, 1], glow=on))
    e += [box((0.75, 0.75, 0.25), (15.25, 1.25, 0.5), "#accent", uv=[0, 0, 14, 1], glow=on), box((7.25, 2, 0.75), (8.75, 2.75, 1.5), "#led", uv=[0, 0, 2, 2], glow=on)]
    return tex(on, "circuit", "core", "fins", "accent", "violet"), e


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


tag = "data/minecraft/tags/block/mineable/pickaxe.json"
pick = json.load(open(os.path.join(RES, tag), encoding="utf-8"))
for name, make in (("printer", printer), ("phone", phone), ("accelerator", accelerator)):
    var = {}
    for on in (False, True):
        m = f"office_v1/{name}" + ("_on" if on else "")
        t, e = make(on)
        write_model(RES, m, t, e, particle=B + "case")
        for facing, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            var[f"facing={facing},on={str(on).lower()}"] = {"model": "crazypc:block/" + m, **({"y": rot} if rot else {})}
    dump(f"assets/crazypc/blockstates/{name}.json", {"variants": var})
    dump(f"assets/crazypc/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"crazypc:block/office_v1/{name}_on"}})
    dump(f"data/crazypc/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
        "entries": [{"type": "minecraft:item", "name": f"crazypc:{name}"}]}], "random_sequence": f"crazypc:blocks/{name}"})
    if f"crazypc:{name}" not in pick["values"]:
        pick["values"].append(f"crazypc:{name}")
dump(tag, pick)
print("Bürogeräte fertig")
