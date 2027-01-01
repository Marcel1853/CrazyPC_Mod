"""Ticketautomat (zwei Blöcke hoch), Ticketschranke und Fahrscheine im Stil von Zug und Bahnübergang.

Aufruf: python3 tools/assets/design_ticket.py src/main/resources
Vorderseite = Norden. Die Schranke steht quer im Weg: Durchgang von Norden nach Süden, links und rechts eine schmale Säule.
"""
import json
import os
import sys

from PIL import Image

import train_kit as k
from model_kit import _part_uv, box, with_face, write_model

RES = sys.argv[1]
B, R = "crazypc:block/ticket_", "crazypc:block/robot/"
TEXTURES = os.path.join(RES, "assets/crazypc/textures")
RED, PAPER, INK = (255, 104, 92), [(236, 240, 248), (212, 218, 232), (176, 184, 204)], (74, 66, 128)
SUN = (255, 214, 110), (240, 164, 48)


def sky(w, h):
    """Bildschirm mit dunklem Rand und dem Farbverlauf von CrazyOS."""
    img = Image.new("RGBA", (32, 32))
    k.rect(img, 0, 0, w - 1, h - 1, k.RIM)
    for y in range(1, h - 1):
        k.rect(img, 1, y, w - 2, y, k.SKY[(y - 1) * 3 // (h - 2)])
    return img


def train(img, x, y):
    """Zug von vorn, 8 × 9 Pixel."""
    k.rect(img, x + 1, y, x + 6, y, k.ARROW[0]); k.rect(img, x, y + 1, x + 7, y + 6, k.ARROW[1])
    k.rect(img, x + 1, y + 2, x + 6, y + 3, k.SKY[0])
    for a in (1, 6):
        k.rect(img, x + a, y + 5, x + a, y + 5, k.ARROW[0])
    k.rect(img, x, y + 8, x + 1, y + 8, k.ARROW[2]); k.rect(img, x + 6, y + 8, x + 7, y + 8, k.ARROW[2])


def shop():
    """Bildschirm des Automaten: oben Zug und Zeilen, unten zwei Tasten."""
    img = sky(24, 18)
    train(img, 3, 2)
    for y, x1 in ((3, 20), (6, 18), (9, 20)):
        k.rect(img, 13, y, x1, y, k.ARROW[0] if y == 3 else k.ARROW[2])
    k.rect(img, 2, 13, 11, 15, k.ARROW[1]); k.rect(img, 13, 13, 21, 15, k.LINE)
    k.rect(img, 5, 14, 8, 14, k.SKY[0]); k.rect(img, 15, 14, 19, 14, k.SKY[0])
    return img


def dark_screen():
    """Automat außer Betrieb: nur ein Lichtreflex."""
    img = Image.new("RGBA", (32, 32))
    k.rect(img, 0, 0, 23, 17, k.RIM); k.rect(img, 1, 1, 22, 16, k.GLASS_OFF)
    for i in range(7):
        k.rect(img, 3 + i, 10 - i, 4 + i, 10 - i, (22, 27, 38))
    return img


def sign(free):
    """Anzeige der Schranke, 10 × 10: Pfeil = durchgehen, Kreuz = zu."""
    img = sky(10, 10)
    if free:
        for i in range(3):
            k.rect(img, 4 - i, 2 + i, 4 - i, 3 + i, k.ARROW[0]); k.rect(img, 5 + i, 2 + i, 5 + i, 3 + i, k.ARROW[0])
        k.rect(img, 4, 4, 5, 7, k.ARROW[1])
    else:
        for i in range(6):
            k.rect(img, 2 + i, 2 + i, 2 + i, 2 + i, RED); k.rect(img, 7 - i, 2 + i, 7 - i, 2 + i, RED)
            k.rect(img, min(7, 3 + i), 2 + i, min(7, 3 + i), 2 + i, RED); k.rect(img, max(2, 6 - i), 2 + i, max(2, 6 - i), 2 + i, RED)
    return img


def machine_front():
    img = k.hull(28, 50)
    k.line(img, 0, 27, 46)
    k.rect(img, 3, 24, 11, 32, k.SHADE); k.rect(img, 4, 25, 11, 32, k.VENT)            # Fach für die Bezahlung
    k.rect(img, 5, 31, 10, 31, k.ARROW[2])
    k.rect(img, 3, 36, 24, 43, k.SHADE); k.rect(img, 4, 37, 24, 43, k.LIGHT); k.rect(img, 4, 37, 23, 42, k.VENT)   # Ausgabe
    return img


def label():
    """Aufschrift des Steckmoduls: Fahrschein mit gelochtem Rand."""
    img = Image.open(os.path.join(TEXTURES, "block/robot/module_battery.png")).convert("RGBA")
    s = img.width / 16
    draw = lambda x0, y0, x1, y1, c: k.rect(img, int(x0 * s), int(y0 * s), int((x1 + 1) * s) - 1, int((y1 + 1) * s) - 1, c)
    draw(3, 3, 12, 12, k.RIM); draw(4, 5, 11, 10, k.ARROW[1]); draw(4, 7, 4, 8, k.RIM); draw(11, 7, 11, 8, k.RIM)
    draw(9, 5, 9, 5, k.SKY[1]); draw(9, 7, 9, 8, k.SKY[1]); draw(9, 10, 9, 10, k.SKY[1])
    return img


def glass(c):
    """Halbdurchsichtiger Flügel mit leuchtender Kante."""
    img = Image.new("RGBA", (32, 32), (*k.ARROW[2], 90))
    for y in range(32):
        for x in range(32):
            if (x + y) % 11 < 2:
                img.putpixel((x, y), (*k.ARROW[1], 120))
    k.rect(img, 0, 0, 31, 1, c); k.rect(img, 0, 0, 1, 31, c); k.rect(img, 0, 30, 31, 31, c); k.rect(img, 30, 0, 31, 31, c)
    return img


def ticket(stripe, day=False):
    """Fahrschein im Inventar: Papier mit farbigem Streifen, Kerben am Rand und Abrisslinie."""
    img = Image.new("RGBA", (16, 16))
    k.rect(img, 1, 3, 14, 12, PAPER[1]); k.rect(img, 1, 3, 14, 4, stripe); k.rect(img, 1, 12, 14, 12, PAPER[2])
    k.rect(img, 1, 5, 14, 5, PAPER[0])
    clear = [(x, y) for x in (1, 14) for y in (7, 8)]
    for y in (6, 8, 10):
        img.putpixel((11, y), (*INK, 255))
    if day:                                                       # Tageskarte: Sonne
        for x, y in ((6, 6), (6, 11), (3, 8), (9, 8), (4, 6), (8, 6), (4, 11), (8, 11)):
            img.putpixel((x, y), (*SUN[1], 255))
        k.rect(img, 5, 7, 7, 10, SUN[1]); k.rect(img, 5, 7, 6, 8, SUN[0])
    else:                                                         # Einzelfahrt: Pfeil
        k.rect(img, 3, 8, 8, 9, INK); k.rect(img, 6, 7, 6, 10, INK); k.rect(img, 5, 6, 5, 6, INK); k.rect(img, 5, 11, 5, 11, INK); k.rect(img, 7, 7, 7, 10, INK)
        k.rect(img, 6, 6, 6, 11, INK); k.rect(img, 9, 8, 9, 9, INK); img.putpixel((5, 6), (*PAPER[1], 255)); img.putpixel((5, 11), (*PAPER[1], 255))
    for q in clear:
        img.putpixel(q, (0, 0, 0, 0))
    return img


TEX = {"shop": shop(), "shop_off": dark_screen(), "free": sign(True), "stop": sign(False), "front": machine_front(), "flank": k.side(22, 50, (4, 6, 17, 20)), "back": k.back(28, 50),
       "label": label(), "hull": k.hull(32, 32, 32, False), "plate": k.hull(32, 32, 32), "post": k.side(26, 19, (15, 3, 23, 12)),
       "glass_free": glass(k.LINE), "glass_stop": glass(RED), "paper": k.flat(PAPER[0]), "violet": k.flat(k.LINE), "red": k.flat(RED)}
for n, i in TEX.items():
    i.save(os.path.join(TEXTURES, f"block/ticket_{n}.png"))
for n, i in {"single": ticket(k.LINE), "day": ticket(k.ARROW[2], day=True)}.items():
    i.save(os.path.join(TEXTURES, f"item/ticket_{n}.png"))
USED = {**{n: B + n for n in TEX}, **{n: R + n for n in ("dark", "module", "steel", "glow")}}


def machine(on):
    shop_tex = "#shop" if on else "#shop_off"
    e = [box((0.5, 0, 2.5), (15.5, 2, 14.5), "#dark", uv=[0, 0, 15, 2]),
         k.panel((1, 2, 3), (15, 27, 14), north=("#front", 28, 50), south=("#back", 28, 50), east=("#flank", 22, 50), west=("#flank", 22, 50)),
         box((0.5, 27, 2), (15.5, 28.2, 14.5), "#hull", uv=[0, 0, 16, 5]), box((1.5, 26.4, 2.7), (14.5, 26.8, 3), "#violet", glow=on)]
    shot = box((2, 16.2, 2.4), (14, 25.4, 3), "#dark", uv=[0, 0, 12, 1])
    e.append(with_face(shot, "north", shop_tex, (0, 0, 12, 9)))
    if on:
        shot["light_emission"] = 10
    e += [with_face(box((2.2, 10, 2.2), (7.7, 15.5, 3), "#module", uv=[2, 2, 12, 5]), "north", "#label"),                       # rechts
          box((9.4, 10.6, 2.6), (13.4, 11.2, 3), "#steel", uv=[0, 0, 8, 2]),                                                  # Ablage im Fach
          box((2.8, 5.2, 2), (13.2, 5.8, 3), "#steel", uv=[0, 0, 16, 2]), box((2.8, 8.6, 2.5), (13.2, 9, 3), "#violet", glow=on),
          box((6, 5.8, 1.8), (10, 6.1, 3), "#paper", uv=[0, 0, 8, 2]), box((2.7, 28.2, 11.7), (3.3, 30.6, 12.3), "#steel", uv=[0, 0, 1, 4]),
          box((2.4, 30.6, 11.4), (3.6, 31.8, 12.6), "#glow" if on else "#dark", uv=[0, 0, 2, 2], glow=on)]
    return e


def gate(free):
    """Zwei schmale Säulen, dazwischen der Durchgang; Flügel quer im Weg oder an die Säulen geklappt."""
    lit, wing = ("#violet", "#glass_free") if free else ("#red", "#glass_stop")
    wall, e = ("#post", 26, 19), []
    for x0 in (0, 14):
        x1 = x0 + 2
        e += [box((x0, 0, 1), (x1, 1.5, 15), "#dark", uv=[0, 0, 14, 2]), k.panel((x0, 1.5, 1.5), (x1, 11, 14.5), east=wall, west=wall),
              box((x0, 11, 1), (x1, 11.8, 15), "#hull", uv=[0, 0, 4, 16]),
              box((x0 + 0.65, 2.5, 1.35), (x0 + 1.35, 10, 1.5), lit, glow=True), box((x0 + 0.65, 2.5, 14.5), (x0 + 1.35, 10, 14.65), lit, glow=True)]
    # Lesekopf mit Anzeige, vom Betrachter aus rechts, von beiden Seiten zu sehen
    head = box((0, 11.8, 5.4), (4.2, 16, 7.2), "#hull", uv=[0, 0, 5, 5])
    face = "#free" if free else "#stop"
    with_face(head, "north", face, (0, 0, 5, 5)); with_face(head, "south", face, (0, 0, 5, 5)); head["light_emission"] = 10
    e += [head, with_face(box((0, 11.8, 1.5), (2, 12.7, 5), "#module", uv=[2, 2, 6, 5]), "up", "#dark", (0, 0, 4, 6)), box((0.3, 12.7, 2.6), (1.7, 12.8, 3), lit, glow=True)]
    if free:
        return e + [box((x0, 2.5, 8.2), (x0 + 0.3, 10.8, 13.8), wing, uv=[0, 0, 16, 16]) for x0 in (2, 13.7)]
    return e + [box((x0, 2.5, 7.8), (x0 + 5.85, 10.8, 8.2), wing, uv=[0, 0, 16, 16]) for x0 in (2, 8.15)]


def halves(elements):
    """Zerlegt den Automaten an der Blockgrenze; die obere Hälfte rückt einen Block nach unten."""
    low, high = [], []
    for e in elements:
        (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
        for part, a, b in ((low, y0, min(16, y1)), (high, max(16, y0), y1)):
            if b <= a:
                continue
            dy, faces = 16 if part is high else 0, {}
            for side, f in e["faces"].items():
                if side == "up" and b < y1 or side == "down" and a > y0:
                    continue
                f = dict(f)
                if side not in ("up", "down") and "uv" in f:
                    f["uv"] = _part_uv(side, f["uv"], (0, y0, 1, y1), (0, a, 1, b))
                faces[side] = f
            part.append({**e, "from": [x0, a - dy, z0], "to": [x1, b - dy, z1], "faces": faces})
    return low, high


def model(name, e, display=None):
    for f in (f for q in e for f in q["faces"].values()):
        if f["texture"] in ("#red", "#violet", "#paper"):
            f["uv"] = [4, 4, 12, 12]
    text = str(e)
    write_model(RES, "ticket_v1/" + name, {n: t for n, t in USED.items() if f"'#{n}'" in text}, e, particle=B + "hull")
    if display:
        path = os.path.join(RES, f"assets/crazypc/models/block/ticket_v1/{name}.json")
        m = json.load(open(path, encoding="utf-8"))
        m["display"] = display
        json.dump(m, open(path, "w", encoding="utf-8"), indent=2)


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


for on, n in ((False, "off"), (True, "on")):
    low, high = halves(machine(on))
    model("machine_low_" + n, low)
    model("machine_high_" + n, high)
D = lambda y, gui, hand: {"gui": {"rotation": [22, 150, 0], "translation": [0, y, 0], "scale": [gui] * 3}, "ground": {"translation": [0, 2, 0], "scale": [0.25] * 3},
                          "fixed": {"rotation": [0, 180, 0], "translation": [0, y, 0], "scale": [gui] * 3}, "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2, 0], "scale": [hand] * 3},
                          "firstperson_righthand": {"rotation": [0, 135, 0], "translation": [0, 1, 0], "scale": [hand] * 3}, "firstperson_lefthand": {"rotation": [0, 315, 0], "translation": [0, 1, 0], "scale": [hand] * 3}}
model("machine", machine(True), D(-3.6, 0.46, 0.25))
model("gate_closed", gate(False), D(0, 0.62, 0.36))
model("gate_open", gate(True))

ROT = {"north": 0, "east": 90, "south": 180, "west": 270}
turned = lambda m, r: {"model": "crazypc:block/ticket_v1/" + m, **({"y": r} if r else {})}
dump("assets/crazypc/blockstates/ticket_machine.json", {"variants": {
    f"facing={f},half={h},on={str(on).lower()}": turned(f"machine_{m}_" + ("on" if on else "off"), r)
    for h, m in (("lower", "low"), ("upper", "high")) for on in (False, True) for f, r in ROT.items()}})
dump("assets/crazypc/blockstates/ticket_gate.json", {"variants": {
    f"facing={f},on={str(on).lower()}": turned("gate_open" if on else "gate_closed", r) for on in (False, True) for f, r in ROT.items()}})
for n, m in (("ticket_machine", "machine"), ("ticket_gate", "gate_closed")):
    dump(f"assets/crazypc/items/{n}.json", {"model": {"type": "minecraft:model", "model": "crazypc:block/ticket_v1/" + m}})
    drop = {"type": "minecraft:item", "name": "crazypc:" + n}
    if n == "ticket_machine":
        drop["condition"] = {"type": "minecraft:match_block", "blocks": "crazypc:" + n, "state": {"half": "lower"}}
    dump(f"data/crazypc/loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "condition": {"type": "minecraft:survives_explosion"}, "entries": [drop]}], "random_sequence": "crazypc:blocks/" + n})
    path = "data/minecraft/tags/block/mineable/pickaxe.json"
    tag = json.load(open(os.path.join(RES, path), encoding="utf-8"))
    if "crazypc:" + n not in tag["values"]:
        tag["values"].append("crazypc:" + n)
        dump(path, tag)
for n in ("single", "day"):
    dump(f"assets/crazypc/items/ticket_{n}.json", {"model": {"type": "minecraft:model", "model": f"crazypc:item/ticket_{n}"}})
    dump(f"assets/crazypc/models/item/ticket_{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"crazypc:item/ticket_{n}"}})
print("Fahrscheine fertig")
