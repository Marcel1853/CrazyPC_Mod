"""Netzwerkgeräte (Switch, Router, Funkbrücke, Netzwerkspeicher): Texturen, Blockmodelle, Blockzustände, Items, Beute.

Aufruf: python3 design_netdev.py <src/main/resources>
Erzeugt models/block/netdev/<gerät>[_on].json (Block) und <gerät>_bay0..3[_on].json (Einschub im Server-Rack).
Die Frontseite liegt in einer Textur: Zeilen 0–20 = Block (30 × 21), Zeilen 22–27 = Einschub (27 × 6).
"""
import json
import os
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/netdev_"
RACK = "crazypc:block/server_rack_v2_"
AMBER = [(70, 42, 10), (120, 74, 18), (180, 116, 30), (255, 179, 71), (255, 210, 140), (255, 236, 205)]
RAMP = {"switch": BLUE, "router": VIOLET, "bridge": GREEN, "storage": AMBER}
BAYS = [(15 - 3.5 * (i + 1), 15 - 3.5 * i) for i in range(4)]


def port(img, x, y, ramp=ALU):
    """Netzwerkbuchse, 3 × 3 Pixel mit heller Lippe."""
    rect(img, x, y, x + 2, y + 2, ramp[3])
    rect(img, x, y + 1, x + 2, y + 2, GRAPHITE[0])
    px(img, x + 1, y, GRAPHITE[0])


def tray(img, x, y, w, h):
    """Festplatten-Schublade mit Griff."""
    rect(img, x, y, x + w - 1, y + h - 1, GRAPHITE[3])
    bevel(img, x, y, x + w - 1, y + h - 1, GRAPHITE)
    rect(img, x + 1, y + h - 2, x + w - 2, y + h - 2, ALU[2])


def front(kind):
    img = new()
    ramp = RAMP[kind]
    material(img, 0, 0, 29, 20, GRAPHITE, base=2, seed=81)
    bevel(img, 0, 0, 29, 20, GRAPHITE)
    rect(img, 2, 2, 27, 2, ramp[2])                              # Farbstreifen
    material(img, 0, 22, 26, 27, GRAPHITE, base=2, seed=82)
    bevel(img, 0, 22, 26, 27, GRAPHITE)
    for x in (1, 25):                                            # Schrauben am Einschub
        px(img, x, 24, ALU[4]); px(img, x, 25, ALU[1])
    if kind == "switch":
        for i in range(6):
            port(img, 3 + i * 4, 7); port(img, 3 + i * 4, 14)
        for i in range(5):
            port(img, 4 + i * 4, 24)
    elif kind == "router":
        for i in range(2):
            port(img, 3 + i * 4, 8, BLUE); port(img, 3 + i * 4, 14, BLUE)
            port(img, 20 + i * 4, 8, VIOLET); port(img, 20 + i * 4, 14, VIOLET)
        glass(img, 11, 6, 18, 17)
        for x in range(12, 18):                                  # Pfeile hin und her
            px(img, x, 9, BLUE[3]); px(img, x, 14, VIOLET[3])
        for d in (-1, 1):
            px(img, 16, 9 + d, BLUE[3]); px(img, 13, 14 + d, VIOLET[3])
        port(img, 4, 24, BLUE); port(img, 8, 24, BLUE); port(img, 16, 24, VIOLET); port(img, 20, 24, VIOLET)
        rect(img, 12, 24, 14, 26, GLASS[1]); px(img, 13, 25, VIOLET[4])
    elif kind == "bridge":
        glass(img, 9, 5, 20, 17)
        for r in (2, 4):                                          # Funkwellen
            for a in range(-r, r + 1):
                h = abs(a) if abs(a) < r else r
                for s in (-1, 1):
                    px(img, 14 + (1 if s > 0 else 0) + s * (r + 1 - max(0, h - r + 1)), 11 + a, GREEN[3])
        rect(img, 14, 10, 15, 12, GREEN[5])
        port(img, 3, 14); port(img, 24, 14)
        port(img, 4, 24); port(img, 20, 24)
        rect(img, 10, 23, 16, 26, GLASS[1])
        for x in (11, 13, 15):
            rect(img, x, 24, x, 25, GREEN[3])
    else:
        for i in range(4):
            tray(img, 2 + (i % 2) * 13, 5 + (i // 2) * 7, 12, 6)
        for i in range(4):
            tray(img, 3 + i * 5 + (i // 2), 23, 5, 4)
    return img


def top(kind):
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=83)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    vent_slots(img, 5, 6, 26, 17, GRAPHITE, step=2)
    accent(img, 4, 27, 26, RAMP[kind][2], RAMP[kind][4])
    return img


def side():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=84)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    for x in range(8, 24, 3):                                     # Lüftungsschlitze
        rect(img, x, 14, x, 20, GRAPHITE[0]); rect(img, x + 1, 14, x + 1, 20, GRAPHITE[4])
    return img


def solid(ramp, i):
    img = new()
    rect(img, 0, 0, 31, 31, ramp[i])
    return img


def leds(kind, rack):
    """Lämpchen (Spalte, Zeile) in Pixeln der Frontseite, bezogen auf die linke obere Ecke."""
    if kind == "switch":
        return [(4 + i * 4, 1) for i in range(5)] if rack else [(4 + i * 4, 5) for i in range(6)] + [(4 + i * 4, 12) for i in range(6)]
    if kind == "router":
        return [(4, 1), (8, 1), (17, 1), (21, 1)] if rack else [(4, 6), (8, 6), (21, 6), (25, 6)]
    if kind == "bridge":
        return [(8, 2), (18, 2)] if rack else [(4, 6), (25, 6)]
    return [(6 + i * 5 + i // 2, 2) for i in range(4)] if rack else [(12 + (i % 2) * 13, 6 + (i // 2) * 7) for i in range(4)]


def lamps(kind, on, rack, right, topy, z):
    """Leuchtende Punkte vor der Front; right = x-Kante links aus Sicht des Spielers."""
    out = []
    for i, (cx, cy) in enumerate(leds(kind, rack)):
        x1, y1 = right - cx / 2, topy - cy / 2
        out.append(box((x1 - 0.5, y1 - 0.5, z - 0.05), (x1, y1, z), "#led" if on and (kind != "switch" or i % 3 != 2) else "#dark",
                       uv=[0, 0, 1, 1], only=("north",), glow=on))
    return out


def models(kind):
    t = {"front": B + kind, "top": B + kind + "_top", "side": B + "side", "inner": RACK + "inner", "post": RACK + "post",
         "led": B + "led_" + kind, "dark": B + "dark"}
    for on in (False, True):
        body = box((0.5, 0.5, 1), (15.5, 11, 15), "#side")
        with_face(body, "north", "#front", (0, 0, 15, 10.5))
        with_face(body, "up", "#top")
        e = [body]
        for x in (1.5, 12.5):                                      # Füße
            for z in (2, 12):
                e.append(box((x, 0, z), (x + 2, 0.5, z + 2), "#inner"))
        e += [box((0, 1, 2), (0.5, 10, 3.5), "#post", uv=[0, 0, 3, 9]), box((15.5, 1, 2), (16, 10, 3.5), "#post", uv=[0, 0, 3, 9])]
        if kind == "bridge":                                       # zwei Antennen
            for x in (2, 12.5):
                e += [box((x, 11, 11.5), (x + 1.5, 11.75, 13), "#post", uv=[0, 0, 3, 2]),
                      box((x + 0.5, 11.75, 12), (x + 1, 16, 12.5), "#inner"),
                      box((x + 0.25, 15, 11.75), (x + 1.25, 16, 12.75), "#led" if on else "#dark", uv=[0, 0, 1, 1], glow=on)]
        e += lamps(kind, on, False, 15.5, 11, 1)
        name = f"netdev/network_{kind}"
        write_model(RES, name + ("_on" if on else ""), t, e, particle=B + "side")
        for bay, (y0, y1) in enumerate(BAYS):
            lo, hi = y0 + 0.25, y1 - 0.25
            b = box((1.25, lo, 0.4), (14.75, hi, 13.5), "#side")
            with_face(b, "north", "#front", (0, 11, 13.5, 14))
            with_face(b, "up", "#top")
            write_model(RES, f"{name}_bay{bay}" + ("_on" if on else ""), t, [b] + lamps(kind, on, True, 14.75, hi, 0.4), particle=B + "side")


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def data_files(kind):
    n = "network_" + kind
    var = {}
    for facing, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for on in (False, True):
            v = {"model": f"crazypc:block/netdev/{n}" + ("_on" if on else "")}
            if rot:
                v["y"] = rot
            var[f"facing={facing},on={str(on).lower()}"] = v
    dump(f"assets/crazypc/blockstates/{n}.json", {"variants": var})
    dump(f"assets/crazypc/items/{n}.json", {"model": {"type": "minecraft:model", "model": f"crazypc:block/netdev/{n}"}})
    # Einstellungen und Festplatten bleiben am Item
    dump(f"data/crazypc/loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
        "entries": [{"type": "minecraft:item", "name": f"crazypc:{n}", "modifier": {
            "type": "minecraft:copy_components", "source": "block_entity",
            "include": ["minecraft:custom_name", "minecraft:container", "crazypc:net_config"]}}]}],
        "random_sequence": f"crazypc:blocks/{n}"})


save_tex(RES, side(), "netdev_side")
save_tex(RES, solid(GRAPHITE, 4), "netdev_dark")
for k in RAMP:
    save_tex(RES, front(k), "netdev_" + k)
    save_tex(RES, top(k), "netdev_" + k + "_top")
    save_tex(RES, solid(GREEN if k == "switch" else RAMP[k], 3), "netdev_led_" + k)
    models(k)
    data_files(k)
tag = "data/minecraft/tags/block/mineable/pickaxe.json"
pick = json.load(open(os.path.join(RES, tag), encoding="utf-8"))
pick["values"] += [v for v in (f"crazypc:network_{k}" for k in RAMP) if v not in pick["values"]]
dump(tag, pick)
print("Netzwerkgeräte fertig")
