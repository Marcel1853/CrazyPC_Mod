"""Chat-Gerät, Sensor-Station, Stromzähler und Spieler-Lager: Texturen, Modelle, Blockzustände, Items und Beute.

Aufruf: python3 design_stations.py <src/main/resources>
Vorderseite = Norden. Beim Stromzähler ist vorn der Ausgang (grüner Pfeil), hinten der Eingang.
"""
import json
import math
import os
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/station_"
AMBER = [(70, 44, 6), (128, 84, 16), (196, 134, 34), (255, 184, 77), (255, 214, 140), (255, 240, 210)]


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


def bubble(img, x, y, w, h, ramp, tail_left):
    """Sprechblase mit Textzeilen."""
    rect(img, x + 1, y, x + w - 1, y + h, ramp[2]); rect(img, x, y + 1, x + w, y + h - 1, ramp[2])
    rect(img, x + 1, y, x + w - 1, y, ramp[4])
    tx = x + 2 if tail_left else x + w - 3
    rect(img, tx, y + h + 1, tx + 1, y + h + 1, ramp[2]); px(img, tx if tail_left else tx + 1, y + h + 2, ramp[2])
    for i, n in enumerate((w - 4, w - 7)):
        if y + 2 + i * 2 < y + h:
            rect(img, x + 2, y + 2 + i * 2, x + 2 + n, y + 2 + i * 2, ramp[5])


def chat_screen(on):
    img = new()
    glass(img, 0, 0, 31, 23)
    dim = [mix(c, GLASS[1], 0.55) for c in BLUE], [mix(c, GLASS[1], 0.55) for c in VIOLET]
    a, b = (BLUE, VIOLET) if on else dim
    bubble(img, 3, 3, 17, 6, a, True)
    bubble(img, 11, 13, 17, 6, b, False)
    return img


def dial():
    """Runde Anzeige des Zählers von oben: Skala mit Zeiger."""
    img = plate(GRAPHITE, 2, 103)
    for y in range(32):
        for x in range(32):
            d, a = math.hypot(x - 15.5, y - 15.5), math.degrees(math.atan2(15.5 - y, x - 15.5))
            if d < 13:
                px(img, x, y, ALU[3] if d > 11.6 else GLASS[1])
            if 8.6 < d < 11 and -20 < a < 200 or 8.6 < d < 11 and a < -160:
                px(img, x, y, GREEN[3] if a > 70 or a < -160 else AMBER[3] if a > 20 else (230, 80, 70))
    for i in range(9):
        px(img, 15 - i * 6 // 9, 16 - i, BLUE[5]); px(img, 16 - i * 6 // 9, 16 - i, BLUE[4])
    rect(img, 14, 15, 17, 18, ALU[4])
    rect(img, 10, 21, 21, 24, GLASS[0])
    for x in (11, 14, 17, 20):
        rect(img, x, 22, x, 23, GREEN[4])
    return img


def arrow():
    """Flussrichtung auf der Seite."""
    img = plate(GRAPHITE, 2, 104)
    rect(img, 4, 12, 27, 19, GRAPHITE[1])
    for k in range(3):
        for i in range(4):
            for y in (15 - i, 16 + i):
                rect(img, 7 + k * 7 + i, y, 8 + k * 7 + i, y, GREEN[3 if k else 2])
    return img


def socket(ramp):
    img = plate(ALU, 2, 105)
    rect(img, 7, 7, 24, 24, GRAPHITE[0]); bevel(img, 7, 7, 24, 24, GRAPHITE, inset=True)
    rect(img, 11, 11, 20, 20, ramp[2]); rect(img, 13, 13, 18, 18, ramp[4])
    return img


def locker_front(on):
    """Doppeltür mit Fenster, darin eine Figur mit Pfeilen."""
    img = plate(GRAPHITE, 3, 106)
    rect(img, 15, 1, 16, 30, GRAPHITE[0])
    glass(img, 5, 4, 26, 21); bevel(img, 4, 3, 27, 22, ALU)
    glass(img, 5, 4, 26, 21)
    c = BLUE if on else [mix(x, GLASS[2], 0.5) for x in BLUE]
    rect(img, 13, 6, 18, 11, c[3]); rect(img, 13, 6, 18, 6, c[4])               # Kopf
    rect(img, 11, 13, 20, 19, c[2]); rect(img, 13, 13, 18, 13, c[4])            # Körper
    g = GREEN if on else [mix(x, GLASS[2], 0.6) for x in GREEN]
    for i in range(3):                                                          # hinein und heraus
        rect(img, 6 + i, 12 - i, 6 + i, 12 + i, g[4]); rect(img, 25 - i, 12 - i, 25 - i, 12 + i, g[4])
    rect(img, 12, 24, 13, 27, ALU[4]); rect(img, 18, 24, 19, 27, ALU[4])        # Griffe
    return img


def lens():
    img = plate(GRAPHITE, 1, 107)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5)
            if d < 13:
                px(img, x, y, ALU[2] if d > 11 else VIOLET[0] if d > 8 else VIOLET[1] if d > 5 else BLUE[2] if d > 2.5 else BLUE[4])
    rect(img, 10, 9, 12, 10, BLUE[5])
    return img


TEX = {"case": plate(GRAPHITE, 2, 101, True), "panel": plate(GRAPHITE, 3, 102), "metal": plate(ALU, 2, 108), "chat": chat_screen(False), "chat_on": chat_screen(True),
       "dial": dial(), "arrow": arrow(), "in": socket(AMBER), "out": socket(GREEN), "locker": locker_front(False), "locker_on": locker_front(True), "lens": lens(),
       "led": solid((36, 44, 52)), "led_on": solid(GREEN[3]), "accent": solid(BLUE[3]), "violet": solid(VIOLET[3])}
for n, i in TEX.items():
    save_tex(RES, i, "station_" + n)


def tex(on, *names):
    t = {n: B + n for n in ("case", "panel", "metal") + names}
    t["led"] = B + ("led_on" if on else "led")
    for n in ("chat", "locker"):
        if n in t and on:
            t[n] += "_on"
    return t


def chat(on):
    """Tischgerät: Sockel, schräg gestaffelter Schirm, Mikrofon und Stummelantenne."""
    e = [box((2, 0, 3), (14, 1.5, 14), "#case"), box((2.5, 1.5, 2.5), (13.5, 2, 3), "#accent", uv=[0, 0, 11, 1], glow=on),
         box((6, 1.5, 8), (10, 4, 12), "#panel"),
         box((1, 3.5, 6.5), (15, 13, 10), "#case"), box((2, 4.5, 10), (14, 12, 11), "#panel"),
         box((1, 12.5, 6), (15, 13.5, 10), "#metal", uv=[0, 0, 14, 2]), box((1, 3, 6), (15, 4, 10), "#metal", uv=[0, 0, 14, 2]),
         box((1, 4, 6), (1.75, 12.5, 6.5), "#metal", uv=[0, 0, 1, 9]), box((14.25, 4, 6), (15, 12.5, 6.5), "#metal", uv=[0, 0, 1, 9]),
         with_face(box((1.75, 4, 6.25), (14.25, 12.5, 6.5), "#panel", only=("north",), glow=on), "north", "#chat", (0, 0, 16, 12)),
         box((11.5, 13.5, 7.5), (12.5, 16, 8.5), "#panel", uv=[0, 0, 2, 5]), box((11.25, 16, 7.25), (12.75, 17, 8.75), "#led", uv=[0, 0, 2, 2], glow=on),
         box((3, 1.5, 4), (6, 2.25, 6), "#metal", uv=[0, 0, 3, 2])]
    return tex(on, "accent", "chat"), e


def sensor(on):
    """Wetterstation: Kasten mit Linse, Mast, Windkreuz mit Schalen und Lichtkuppel."""
    e = [box((3, 0, 3), (13, 1.5, 13), "#metal"), box((4, 1.5, 4), (12, 8, 12), "#case"),
         with_face(box((5, 2.5, 3.25), (11, 7.25, 4), "#panel"), "north", "#lens"),
         box((3.5, 8, 3.5), (12.5, 8.75, 12.5), "#panel"), box((7.25, 8.75, 7.25), (8.75, 14, 8.75), "#metal", uv=[0, 0, 2, 6]),
         box((2, 12, 7.6), (14, 12.75, 8.4), "#metal", uv=[0, 0, 12, 1]), box((7.6, 12, 2), (8.4, 12.75, 14), "#metal", uv=[0, 0, 12, 1])]
    for x, z in ((0.75, 7), (13.25, 7), (7, 0.75), (7, 13.25)):
        e.append(box((x, 11.4, z), (x + 2, 13.4, z + 2), "#violet", uv=[0, 0, 2, 2]))
    e += [box((6.5, 14, 6.5), (9.5, 15.5, 9.5), "#led", uv=[0, 0, 3, 2], glow=on),
          box((10, 8.75, 10), (11, 11, 11), "#accent", uv=[0, 0, 1, 2]), box((4, 5, 12), (12, 6, 12.5), "#metal", uv=[0, 0, 8, 1])]
    return tex(on, "accent", "violet", "lens"), e


def meter(on):
    """Zählerkasten zwischen zwei Anschlüssen; die Anzeige sieht man von oben, den Pfeil an der Seite."""
    side = {"west": "#arrow", "east": "#arrow", "*": "#case"}
    body = box((3, 2, 3), (13, 11, 13), side)
    for s in ("west", "east"):
        body["faces"][s]["uv"] = [0, 0, 16, 16] if s == "west" else [16, 0, 0, 16]
    e = [body, box((2.5, 0, 2.5), (13.5, 2, 13.5), "#metal"), box((4.5, 4.5, 1), (11.5, 10.5, 3), "#panel"), box((4.5, 4.5, 13), (11.5, 10.5, 15), "#panel"),
         with_face(box((5, 5, 0), (11, 11, 1), "#metal"), "north", "#out"), with_face(box((5, 5, 15), (11, 11, 16), "#metal"), "south", "#in"),
         with_face(box((3.5, 11, 3.5), (12.5, 12, 12.5), "#panel"), "up", "#dial"),
         box((12, 11, 12), (13, 12.75, 13), "#led", uv=[0, 0, 1, 2], glow=on)]
    return tex(on, "arrow", "in", "out", "dial"), e


def locker(on):
    """Schrank mit Glastür."""
    e = [box((0.5, 0, 1.5), (15.5, 1, 15.5), "#metal"), with_face(box((1, 1, 2), (15, 14, 15), "#case"), "north", "#locker"),
         box((0.5, 14, 1.5), (15.5, 15, 15.5), "#metal"), box((5, 15, 6), (11, 15.5, 12), "#panel"),
         box((1, 0.95, 1.75), (15, 1.5, 2), "#accent", uv=[0, 0, 14, 1], glow=on),
         box((7.25, 15.5, 8.25), (8.75, 16, 9.75), "#led", uv=[0, 0, 2, 2], glow=on)]
    return tex(on, "accent", "locker"), e


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


tag = "data/minecraft/tags/block/mineable/pickaxe.json"
pick = json.load(open(os.path.join(RES, tag), encoding="utf-8"))
for name, make in (("chat_station", chat), ("sensor_station", sensor), ("power_meter", meter), ("player_locker", locker)):
    var = {}
    for on in (False, True):
        m = f"stations_v1/{name}" + ("_on" if on else "")
        t, e = make(on)
        write_model(RES, m, t, e, particle=B + "case")
        for facing, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            var[f"facing={facing},on={str(on).lower()}"] = {"model": "crazypc:block/" + m, **({"y": rot} if rot else {})}
    dump(f"assets/crazypc/blockstates/{name}.json", {"variants": var})
    dump(f"assets/crazypc/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"crazypc:block/stations_v1/{name}_on"}})
    dump(f"data/crazypc/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
        "entries": [{"type": "minecraft:item", "name": f"crazypc:{name}"}]}], "random_sequence": f"crazypc:blocks/{name}"})
    if f"crazypc:{name}" not in pick["values"]:
        pick["values"].append(f"crazypc:{name}")
dump(tag, pick)
print("Stationen fertig")
