"""Rüstung fürs Spiel: Form (JSON), Texturen mit Leuchtschicht, Item-Bilder, dazu Panzerplatte, Helm-Bildschirm und Ladestation.

Aufruf: python3 design_suit.py <src/main/resources>. Die Form selbst steht in entwurf_ruestung.py.
Im Spiel zeigt y nach unten und die rechte Körperseite nach -x; hier wird umgerechnet, je Körperteil ab seinem Drehpunkt.
"""
import json
import math
import os
import sys

from PIL import Image

import entwurf_ruestung as e
from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
A = os.path.join(RES, "assets/crazypc/")
HIGH = 256                                            # Höhe des Atlas im Spiel
# Gruppe → Körperteil; Drehpunkte wie im Spielermodell
BONES = {"helm": "head", "visier": "head", "helm2": "head", "front2": "head", "brustplatte": "body", "schwinge_rechts": "body", "schwinge_links": "body", "arm_rechts": "right_arm", "arm_links": "left_arm",
         "hose": "body", "bein_rechts": "right_leg", "bein_links": "left_leg", "stiefel_rechts": "right_leg", "stiefel_links": "left_leg"}
PIVOT = {"head": (0, 0, 0), "body": (0, 0, 0), "right_arm": (-5, 2, 0), "left_arm": (5, 2, 0), "right_leg": (-1.9, 12, 0), "left_leg": (1.9, 12, 0)}
NORMAL = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}


def dump(path, data, tight=False):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, **({"separators": (",", ":")} if tight else {"indent": 2}))
        f.write("\n")


def corners(side, a, b):
    """Ecken von außen gesehen: oben links, unten links, unten rechts, oben rechts."""
    (x0, y0, z0), (x1, y1, z1) = a, b
    return {"north": [(x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)], "south": [(x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)],
            "east": [(x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)], "west": [(x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)],
            "up": [(x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)], "down": [(x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1)]}[side]


def turn(p, part):
    if not part.get("rot"):
        return p
    w, (px_, py_, _) = math.radians(part["rot"][2]), part["pivot"]
    x, y = p[0] - px_, p[1] - py_
    return x * math.cos(w) - y * math.sin(w) + px_, x * math.sin(w) + y * math.cos(w) + py_, p[2]


def hidden(pts, part):
    """Steckt die Fläche ganz in einem anderen Quader derselben Gruppe?"""
    return any(q is not part and q["group"] == part["group"] and not q.get("rot") and q["mat"] != "glass"
               and all(q["a"][i] - 1e-6 <= p[i] <= q["b"][i] + 1e-6 for p in pts for i in range(3)) for q in e.parts)


def lit(c):
    """Gehört der Farbpunkt zur Leuchtschicht?"""
    return c[3] == 255 and max(c[:3]) > 120 and max(c[:3]) - min(c[:3]) > 60


atlas = e.build().crop((0, 0, e.SIZE, HIGH))
glow = Image.new("RGBA", atlas.size)
for y in range(HIGH):
    for x in range(e.SIZE):
        c = atlas.getpixel((x, y))
        if lit(c):
            glow.putpixel((x, y), c)
groups, count = {}, 0
for part in e.parts:
    if part["group"] not in BONES:
        continue
    bone = BONES[part["group"]]
    px0, py0, pz0 = PIVOT[bone]
    for side, uv in part["uv"].items():
        pts = [turn(p, part) for p in corners(side, part["a"], part["b"])]
        if part["name"] == "bild" and side != "north" or hidden(pts, part):
            continue
        n = turn(NORMAL[side], {**part, "pivot": (0, 0, 0)})
        u0, v0, u1, v1 = uv
        shine = any(glow.getpixel((x, y))[3] for x in range(u0, u1) for y in range(v0, v1))
        flat = [round(v, 3) for p in pts for v in (-p[0] - px0, 24 - p[1] - py0, p[2] - pz0)]
        kind = 2 if part["mat"] == "glass" else 3 if part["name"] == "bild" else 1 if shine else 0       # 0 matt, 1 leuchtet, 2 Glas, 3 Bildschirm
        groups.setdefault(part["group"], []).append(flat + [round(-n[0], 3), round(-n[1], 3), round(n[2], 3), u0, v0, u1, v1, kind])
        count += 1
# Ohne Strom ist der Bildschirm dunkel: Das Gesicht steht nur in der Leuchtschicht
for part in e.parts:
    if part["name"] == "bild":
        u0, v0, u1, v1 = part["uv"]["north"]
        off = new(max(u1 - u0, v1 - v0))
        glass(off, 0, 0, u1 - u0 - 1, v1 - v0 - 1)
        atlas.paste(off.crop((0, 0, u1 - u0, v1 - v0)), (u0, v0))
dump("assets/crazypc/suit/mesh.json", {"width": e.SIZE, "height": HIGH, "bones": BONES, "groups": groups}, tight=True)
os.makedirs(A + "textures/entity/suit", exist_ok=True)
screen = {(x, y) for p in e.parts if p["name"] == "bild" for u in [p["uv"]["north"]] for x in range(u[0], u[2]) for y in range(u[1], u[3])}
unlit = atlas.copy()                                  # ohne Strom sind die Leuchtlinien nur dunkles Glas
for y in range(HIGH):
    for x in range(e.SIZE):
        if glow.getpixel((x, y))[3] and (x, y) not in screen:
            r, g, b, a = atlas.getpixel((x, y))
            unlit.putpixel((x, y), (r * 3 // 10, g * 3 // 10, b * 3 // 10, a))
unlit.save(A + "textures/entity/suit/suit.png")
glow.save(A + "textures/entity/suit/suit_glow.png")


# ---------------- Item-Bilder: Vorderansicht, auf 32 × 32 verkleinert ----------------
def icon(name, wanted):
    parts = [p for p in e.parts if p["group"] in wanted]
    x0, x1 = min(p["a"][0] for p in parts), max(p["b"][0] for p in parts)
    y0, y1 = min(p["a"][1] for p in parts), max(p["b"][1] for p in parts)
    big = Image.new("RGBA", (math.ceil((x1 - x0) * e.P), math.ceil((y1 - y0) * e.P)))
    both = Image.alpha_composite(atlas, glow)
    for p in sorted(parts, key=lambda p: -p["a"][2]):
        img = both.crop(p["uv"]["north"])
        at = Image.new("RGBA", big.size)
        at.paste(img, (round((x1 - p["b"][0]) * e.P), round((y1 - p["b"][1]) * e.P)))
        big = Image.alpha_composite(big, at)
    k = 30 / max(big.size)
    small = big.resize((max(1, round(big.width * k)), max(1, round(big.height * k))), Image.Resampling.BOX)
    img = new(32)
    img.paste(small, ((32 - small.width) // 2, (32 - small.height) // 2))
    for y in range(32):                               # klare Kanten, etwas heller
        for x in range(32):
            r, g, b, a = img.getpixel((x, y))
            img.putpixel((x, y), tuple(min(255, int(v * 1.25 + 8)) for v in (r, g, b)) + (255,) if a > 100 else (0, 0, 0, 0))
    item(name, img)


def item(name, img):
    path = A + f"textures/item/v2/{name}.png"
    img.save(path)
    dump(f"assets/crazypc/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "crazypc:item/v2/" + name}})
    dump(f"assets/crazypc/items/{name}.json", {"model": {"type": "minecraft:model", "model": "crazypc:item/" + name}})


icon("visor_helmet", ("helm", "visier"))
icon("screen_helmet", ("helm2", "front2"))
icon("suit_chestplate", ("brustplatte", "arm_rechts", "arm_links"))
icon("suit_leggings", ("hose", "bein_rechts", "bein_links"))
icon("suit_boots", ("stiefel_rechts", "stiefel_links"))
icon("helmet_screen", ("front2",))


def recolor(src, ramp):
    """Eigene Eisenplatte in anderen Farben."""
    img = Image.open(A + f"textures/item/v2/{src}.png").convert("RGBA")
    out = Image.new("RGBA", img.size)
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = img.getpixel((x, y))
            if a:
                t = min(4.999, max(0, ((r + g + b) / 3 - 40) / 205 * 5))
                out.putpixel((x, y), mix(ramp[int(t)], ramp[int(t) + 1], t % 1) + (a,))
    return out


item("titanium_plate", recolor("iron_plate", [(34, 40, 56), (56, 66, 88), (86, 100, 128), (122, 140, 172), (170, 188, 216), (226, 238, 252)]))
img = new(32)                                         # Panzerplatte: dunkle Platte mit Rippen und Leuchtlinie
rect(img, 4, 6, 27, 25, e.PLATE[2]); material(img, 4, 6, 27, 25, e.PLATE, base=2, seed=5); bevel(img, 4, 6, 27, 25, e.PLATE)
for y in (11, 15):
    rect(img, 7, y, 24, y, e.PLATE[0]); rect(img, 7, y + 1, 24, y + 1, e.PLATE[4])
e.line(img, 7, 20, 24, 21)
for x, y in ((5, 7), (25, 7), (5, 23), (25, 23)):
    rect(img, x, y, x + 1, y + 1, ALU[4])
item("armor_plate", img)


# ---------------- Module: Karte mit Goldkontakten, das Zeichen sagt, was sie kann ----------------
SIGNS = {
    "night": (VIOLET, ("..####..", ".#....#.", "#..##..#", "#..##..#", ".#....#.", "..####..")),
    "warner": (((90, 20, 24), (150, 32, 36), (220, 60, 56), (255, 104, 92), (255, 160, 140), (255, 214, 200)), ("...##...", "...##...", "...##...", "...##...", "........", "...##...")),
    "scanner": (BLUE, ("...##...", ".##..##.", "#..##..#", "#..##..#", ".##..##.", "...##...")),
    "magnet": (((90, 20, 24), (150, 32, 36), (220, 60, 56), (255, 104, 92), (255, 160, 140), (255, 214, 200)), ("##....##", "##....##", "##....##", "##....##", ".######.", "..####..")),
    "shield": (BLUE, ("########", "########", "########", ".######.", "..####..", "...##...")),
    "speed": (GREEN, ("##..##..", ".##..##.", "..##..##", "..##..##", ".##..##.", "##..##..")),
    "locker": (((74, 44, 12), (120, 74, 22), (176, 114, 36), (224, 160, 62), (250, 200, 104), (255, 232, 176)), ("########", "#......#", "###..###", "#..##..#", "#......#", "########")),
    "jump": (GREEN, ("...##...", "..####..", ".######.", "...##...", "...##...", ".######.")),
}
for name, (ramp, rows) in SIGNS.items():
    img = new(32)
    rect(img, 4, 5, 27, 24, e.PLATE[2]); material(img, 4, 5, 27, 24, e.PLATE, base=2, seed=len(name)); bevel(img, 4, 5, 27, 24, e.PLATE)
    rect(img, 6, 7, 25, 21, GRAPHITE[0])
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c == "#":
                rect(img, 8 + x * 2, 8 + y * 2, 9 + x * 2, 9 + y * 2, ramp[4 if y < 3 else 3])
    for x in range(7, 25, 4):                         # Kontakte
        rect(img, x, 25, x + 1, 27, (236, 190, 84)); rect(img, x + 1, 25, x + 1, 27, (168, 120, 44))
    item("suit_" + name, img)


# ---------------- Ladestation: flache Platte zum Draufstellen ----------------
def pad(on):
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=8); bevel(img, 0, 0, 31, 31, GRAPHITE)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5)
            t = (x + y) / 62
            if 10.4 < d < 12.6:
                px(img, x, y, mix(BLUE[3], VIOLET[3], t) if on else GRAPHITE[4])
            elif 7.5 < d < 8.6:
                px(img, x, y, GRAPHITE[0])
    for x0, x1 in ((9, 14), (17, 22)):                # zwei Fußabdrücke
        rect(img, x0, 9, x1, 17, GRAPHITE[4] if not on else ALU[2]); rect(img, x0, 19, x1, 22, GRAPHITE[4] if not on else ALU[2])
    for x, y in ((2, 2), (28, 2), (2, 28), (28, 28)):
        screw(img, x, y)
    return img


side = new()
material(side, 0, 0, 31, 31, GRAPHITE, base=2, seed=3)
for y in range(0, 32, 6):
    rect(side, 0, y, 31, y, GRAPHITE[4]); rect(side, 0, y + 5, 31, y + 5, GRAPHITE[0])
lamp = {on: new() for on in (False, True)}
for on, img in lamp.items():
    for x in range(32):
        rect(img, x, 0, x, 31, mix(BLUE[3], VIOLET[3], x / 31) if on else GRAPHITE[3])
for on in (False, True):
    save_tex(RES, pad(on), "suit_charger_top" + ("_on" if on else ""))
    save_tex(RES, lamp[on], "suit_charger_lamp" + ("_on" if on else ""))
save_tex(RES, side, "suit_charger_side")
B = "crazypc:block/suit_charger_"
for on in (False, True):
    s = "_on" if on else ""
    write_model(RES, "suit_charger" + s, {"side": B + "side", "top": B + "top" + s, "lamp": B + "lamp" + s}, [
        with_face(box((0, 0, 0), (16, 2, 16), "#side"), "up", "#side"),
        with_face(box((1, 2, 1), (15, 2.6, 15), "#side", only=("up", "north", "south", "east", "west"), glow=False), "up", "#top"),
        *[box(a, b, "#lamp", glow=on) for a, b in (((0, 2, 0), (1, 3, 5)), ((1, 2, 0), (5, 3, 1)), ((15, 2, 11), (16, 3, 16)), ((11, 2, 15), (15, 3, 16)))]])
turns = {"north": 0, "east": 90, "south": 180, "west": 270}
dump("assets/crazypc/blockstates/suit_charger.json", {"variants": {
    f"facing={f},on={str(on).lower()}": {"model": "crazypc:block/suit_charger" + ("_on" if on else ""), **({"y": y} if y else {})} for on in (False, True) for f, y in turns.items()}})
dump("assets/crazypc/items/suit_charger.json", {"model": {"type": "minecraft:model", "model": "crazypc:block/suit_charger_on"}})
dump("data/crazypc/loot_table/blocks/suit_charger.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
     "entries": [{"type": "minecraft:item", "name": "crazypc:suit_charger"}]}], "random_sequence": "crazypc:blocks/suit_charger"})
p = os.path.join(RES, "data/minecraft/tags/block/mineable/pickaxe.json")
tag = json.load(open(p, encoding="utf-8"))
if "crazypc:suit_charger" not in tag["values"]:
    tag["values"].append("crazypc:suit_charger")
    dump("data/minecraft/tags/block/mineable/pickaxe.json", tag)
print("Rüstung fertig:", count, "Flächen im Spiel")
