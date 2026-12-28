"""Elektrische Züge: Lok, Kupplung, Strom-, Schnellfahr- und Bahnhofsschiene, Zugleitstelle, Belader und Entlader, Zwischenteile.

Aufruf: python3 design_train.py <src/main/resources>
Die Lok schaut nach Norden, ihre Mitte ist (8, 0, 8); sie ist 1,6 Blöcke lang.
"""
import train_kit
import train_looks
import train_parts
import train_wagons
from design_rail import *   # Schienen-Bausteine, Farben, dump, tag und ROT

T = "crazypc:block/train_"
YELLOW = [(88, 58, 12), (142, 98, 20), (196, 142, 32), (240, 184, 54), (255, 214, 110), (255, 240, 190)]
CU = [(84, 40, 24), (124, 62, 38), (168, 88, 54), (206, 118, 76), (234, 156, 110), (250, 196, 156)]
CONCRETE = [(92, 96, 102), (118, 122, 128), (138, 142, 148), (158, 162, 168)]


# ---------------- Schienen ----------------
def concrete(img, bent):
    """Betonschwellen der Schnellfahrschiene: dieselben Plätze wie die Holzschwellen."""
    (curve_sleepers if bent else sleepers)(img)
    for y in range(32):
        for x in range(32):
            p = img.getpixel((x, y))
            if p[3] and p[:3] in WOOD:
                px(img, x, y, CONCRETE[WOOD.index(p[:3])])


def power_line(img, bent, ramp):
    """Stromleiter in der Mitte, auf Isolatoren."""
    for y in range(32):
        for x in range(32):
            d = math.hypot(32 - x // 2 * 2 - 1, 32 - y // 2 * 2 - 1) - 16 if bent else x // 2 * 2 + 1 - 16
            if abs(d) < 2.2:
                px(img, x, y, ramp[4] if d < 0 else ramp[2])


def rail(kind, bent):
    img = new()
    if kind == "electric":
        (curve_sleepers if bent else sleepers)(img)
    else:
        concrete(img, bent)
    power_line(img, bent, CU if kind == "electric" else BLUE)
    (curve if bent else straight)(img)
    return coarse(img)


def station(on):
    """Bahnhof: Betonplatte mit gelben Kanten und großen Ladekontakten, blau unter Strom."""
    img = new()
    rect(img, 2, 0, 29, 31, CONCRETE[1])
    for y in range(0, 32, 2):
        for x in range(2, 30, 2):
            if (x * 7 + y * 13 + x * y) % 11 < 3:
                rect(img, x, y, x + 1, y + 1, CONCRETE[2])
    for x in (2, 28):
        for y in range(0, 32, 8):
            rect(img, x, y, x + 1, y + 3, YELLOW[3]); rect(img, x, y + 4, x + 1, y + 7, GRAPHITE[2])
    rect(img, 10, 4, 21, 27, GRAPHITE[1]); rect(img, 12, 6, 19, 25, BLUE[3] if on else BLUE[0])
    rect(img, 14, 8, 17, 23, BLUE[5] if on else BLUE[1])
    straight(img)
    return coarse(img)


for n, i in {"electric": rail("electric", False), "electric_corner": rail("electric", True), "fast": rail("fast", False), "fast_corner": rail("fast", True),
             "station": station(False), "station_on": station(True)}.items():
    save_tex(RES, i, "train_" + n)
SHAPES = (("north_south", "", 0), ("east_west", "", 90), ("ascending_north", "_ne", 0), ("ascending_east", "_ne", 90), ("ascending_south", "_sw", 0), ("ascending_west", "_sw", 90),
          ("south_east", "_corner", 0), ("south_west", "_corner", 90), ("north_west", "_corner", 180), ("north_east", "_corner", 270))


def train_ref(m, rot=0):
    return {"model": "crazypc:block/train_v1/" + m, **({"y": rot} if rot else {})}


for kind in ("electric", "fast"):
    for m, e in ((kind, [flat()]), (kind + "_ne", slope(45)), (kind + "_sw", slope(-45)), (kind + "_corner", [flat()])):
        write_model(RES, "train_v1/" + m, {"rail": T + kind + ("_corner" if "corner" in m else "")}, e, particle=B + "case")
    dump(f"assets/crazypc/blockstates/{kind}_rail.json", {"variants": {"shape=" + s: train_ref(kind + m, r) for s, m, r in SHAPES}})
var = {}
for on in (False, True):
    m = "station" + ("_on" if on else "")
    write_model(RES, "train_v1/" + m, {"rail": T + m}, [flat()], particle=B + "case")
    for s, end, r in SHAPES[:6]:   # liegt immer eben, die anderen Formen kommen nicht vor
        var[f"on={str(on).lower()},shape={s}"] = train_ref(m, r if not end else r % 180)
dump("assets/crazypc/blockstates/station_rail.json", {"variants": var})


# ---------------- Texturen der Lok und Geräte ----------------
def wheel():
    img = new()
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5)
            if d < 15.8:
                px(img, x, y, ALU[1] if d > 13 else GRAPHITE[2] if d > 6 else ALU[3] if d > 3 else GRAPHITE[0])
                if 6 < d < 13 and (abs(x - 15.5) < 1.6 or abs(y - 15.5) < 1.6):
                    px(img, x, y, ALU[2])
    return img


def hazard():
    img = new()
    for y in range(32):
        for x in range(32):
            px(img, x, y, YELLOW[3] if (x + y) // 6 % 2 else GRAPHITE[1])
    return img


def screen(on):
    """Instrumente: Tempo links, Akku rechts."""
    img = new()
    rect(img, 0, 0, 31, 31, GLASS[1]); bevel(img, 0, 0, 31, 31, GRAPHITE, inset=True)
    c, d = (GREEN[3], BLUE[3]) if on else (GRAPHITE[3], GRAPHITE[3])
    for x, h in ((4, 8), (7, 12), (10, 16), (13, 20)):
        rect(img, x, 26 - h, x + 1, 26, d)
    rect(img, 19, 8, 27, 24, GRAPHITE[3]); rect(img, 20, 13 if on else 23, 26, 23, c)
    return img


def track_plan():
    """Bildschirm der Zugleitstelle: Gleisplan mit einem Oval, Weiche und Zügen."""
    img = new()
    rect(img, 0, 0, 31, 31, GLASS[0]); bevel(img, 0, 0, 31, 31, GRAPHITE, inset=True)
    for x in range(6, 26):
        px(img, x, 7, BLUE[3]); px(img, x, 24, BLUE[3])
    for y in range(9, 23):
        px(img, 4, y, BLUE[3]); px(img, 27, y, BLUE[3])
    for x, y in ((5, 8), (26, 8), (5, 23), (26, 23)):
        px(img, x, y, BLUE[3])
    for i in range(9):
        px(img, 9 + i, 8 + i, BLUE[2])
    rect(img, 18, 16, 26, 16, BLUE[2])
    rect(img, 11, 6, 15, 8, GREEN[3]); rect(img, 18, 23, 21, 25, YELLOW[3]); rect(img, 21, 15, 22, 17, RED[3])
    return img


def arrow(down):
    """Seitenzeichen: Pfeil zum Gleis (Belader) oder zum Gerät (Entlader)."""
    img = plate(ALU, 2, 420)
    c = YELLOW if down else VIOLET
    for i in range(8):
        y = 22 - i if down else 9 + i
        rect(img, 15 - i, y, 16 + i, y, c[3])
    rect(img, 13, 6 if down else 17, 18, 14 if down else 25, c[3])
    return img


for n, i in {**train_kit.textures(), "frame": plate(GRAPHITE, 1, 403), "wheel": wheel(), "hazard": hazard(), "copper": solid(CU[3]), "screen": screen(False), "screen_on": screen(True),
             "lamp_on": lamp(YELLOW, True), "tail": solid(RED[1]), "tail_on": solid(RED[3]), "seat": plate(VIOLET, 1, 405), "plan": track_plan(), "load": arrow(True), "unload": arrow(False)}.items():
    save_tex(RES, i, "train_" + n)


# ---------------- Lok ----------------
def display(size, y=0):
    """Wie die Lok im Inventar, in der Hand und im Rahmen liegt."""
    return {"gui": {"rotation": [30, 225, 0], "translation": [0, y, 0], "scale": [size] * 3}, "ground": {"translation": [0, 3, 0], "scale": [0.25] * 3},
            "fixed": {"rotation": [0, 90, 0], "translation": [0, y, 0], "scale": [size * 0.8] * 3},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.3] * 3},
            "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.35] * 3}, "firstperson_lefthand": {"rotation": [0, 225, 0], "scale": [0.35] * 3}}


def look_model(name, elements, on, at):
    train_parts.on_sheet(elements, at)
    used = {f["texture"][1:] for e in elements for f in e["faces"].values()}
    refs = {**train_kit.refs(on, T), "purple": T + "purple", "hazard": T + "hazard", "sheet": T + "looks"}
    write_model(RES, name + ("_on" if on else ""), {n: t for n, t in refs.items() if n in used}, elements, particle=T + "hull")


looks = {}
for on in (False, True):
    write_model(RES, "train_v1/locomotive" + ("_on" if on else ""), train_kit.refs(on, T), train_kit.locomotive(on), particle=T + "hull")
    write_model(RES, "train_v1/auto" + ("_on" if on else ""), train_kit.refs(on, T), train_kit.automatic(on), particle=T + "hull")
    for look, build in train_looks.LOOKS.items():
        looks["train_v1/auto_" + look, on] = train_looks.switched(build(), on)
        looks["train_v1/locomotive_" + look, on] = train_looks.switched(build(True), on)
for look, build in train_wagons.WAGONS.items():
    looks["train_v1/wagon" + ("" if look == "box" else "_" + look), False] = build()
page, places = train_parts.sheet()
save_tex(RES, page, "train_looks")
save_tex(RES, train_kit.flat(train_kit.LINE), "train_purple")
for (name, on), elements in looks.items():
    look_model(name, elements, on, places)
write_model(RES, "train_v1/bar", {"metal": B + "metal", "frame": T + "frame"},
            [box((7, 3, 3.5), (9, 4.25, 12.5), "#metal", uv=[0, 0, 9, 2]), box((6.25, 2.5, 7), (9.75, 4.75, 9), "#frame", uv=[0, 0, 4, 3])], particle=B + "metal")
for item_name, model, on in (("locomotive", "locomotive", "_on"), ("auto_locomotive", "auto", "_on"), ("wagon", "wagon", "")):
    for n in train_looks.LOOKS:
        dump(f"assets/crazypc/models/item/{item_name}_{n}.json", {"parent": f"crazypc:block/train_v1/{model}_{n}{on}", "display": display(0.5, 1)})
    # „overrides“ liest nur Minecraft 1.21.1, neuere Versionen nehmen items/<name>.json
    dump(f"assets/crazypc/models/item/{item_name}.json", {"parent": f"crazypc:block/train_v1/{model}{on}", "display": display(0.5, 1),
         "overrides": [{"predicate": {"crazypc:look": i + 1}, "model": f"crazypc:item/{item_name}_{n}"} for i, n in enumerate(train_looks.LOOKS)]})


# ---------------- Zugleitstelle, Belader und Entlader (vorn = Norden) ----------------
def control(on):
    e = [box((1, 0, 3), (15, 1, 15), "#frame"), box((2, 1, 5), (14, 8, 14), "#case"), box((1, 8, 2), (15, 9.25, 15), "#metal"),
         box((3, 9.25, 3), (13, 9.75, 7), "#frame"), box((1, 9.25, 11), (15, 16, 13), "#case"),
         with_face(box((1.75, 10, 10.75), (14.25, 15.5, 11), "#frame"), "north", "#plan"),
         box((2, 1.25, 4.75), (14, 1.75, 5), "#accent", uv=[0, 0, 12, 1], glow=True)]
    for i, c in enumerate(("#green", "#yellow", "#red", "#accent")):
        e.append(box((3.75 + i * 2.25, 9.75, 4), (5.25 + i * 2.25, 10.1, 5.5), c, uv=[0, 0, 2, 2], glow=on))
    e[5]["light_emission"] = 12
    return e


def loader(loads, on):
    """Trichterkasten mit Rutsche zum Gleis hin."""
    sign = "#sign"
    e = [box((1, 0, 4), (15, 2, 15), "#frame"), with_face(with_face(box((2, 2, 5), (14, 13, 14), "#case"), "east", sign), "west", sign),
         box((1, 13, 4), (15, 16, 15), "#metal"), box((3, 15.75, 6), (13, 16.02, 13), "#frame"),
         box((3.5, 8, 0), (12.5, 9, 5), "#metal"), box((3.5, 9, 0), (4.5, 12, 5), "#metal"), box((11.5, 9, 0), (12.5, 12, 5), "#metal"),
         box((4.5, 9, 0), (11.5, 9.25, 5), "#hazard", uv=[0, 0, 7, 5]),
         box((5, 3.5, 4.75), (11, 5, 5), "#led", uv=[0, 0, 6, 2], glow=on)]
    return e


base = {"case": B + "case", "metal": B + "metal", "frame": T + "frame", "accent": B + "accent"}
for on in (False, True):
    s = "_on" if on else ""
    write_model(RES, "train_v1/control" + s, {**base, "plan": T + "plan", "green": B + "led_green", "yellow": T + "lamp_on", "red": T + "tail_on"}, control(on), particle=B + "case")
    for kind in ("load", "unload"):
        write_model(RES, f"train_v1/{kind}er{s}", {**base, "hazard": T + "hazard", "sign": T + kind, "led": B + "led_green" if on else T + "tail"}, loader(kind == "load", on), particle=B + "case")
for block, m in (("train_control", "control"), ("cart_loader", "loader"), ("cart_unloader", "unloader")):
    dump(f"assets/crazypc/blockstates/{block}.json", {"variants": {f"facing={f},on={str(on).lower()}": train_ref(m + ("_on" if on else ""), r) for on in (False, True) for f, r in ROT.items()}})
    dump(f"assets/crazypc/items/{block}.json", {"model": {"type": "minecraft:model", "model": "crazypc:block/train_v1/" + m}})


# ---------------- Items ----------------
def item(name, img):
    path = os.path.join(RES, "assets/crazypc/textures/item/v2", name + ".png")
    img.save(path)
    flat_item(name, "crazypc:item/v2/" + name)


def flat_item(name, texture):
    dump(f"assets/crazypc/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": texture}})
    dump(f"assets/crazypc/items/{name}.json", {"model": {"type": "minecraft:model", "model": "crazypc:item/" + name}})


def edge(img):
    """Dunkler Rand um die gezeichnete Form (16 × 16)."""
    out = img.copy()
    for y in range(16):
        for x in range(16):
            if not img.getpixel((x, y))[3] and any(0 <= x + a < 16 and 0 <= y + b < 16 and img.getpixel((x + a, y + b))[3] for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px(out, x, y, GRAPHITE[0])
    return out


def coupler():
    img = new(16)
    for i in range(8):
        px(img, 4 + i, 11 - i, ALU[4]); px(img, 5 + i, 11 - i, ALU[2])
    for x, y in ((2, 11), (11, 2)):
        rect(img, x, y, x + 2, y + 2, ALU[3]); px(img, x + 1, y + 1, GRAPHITE[1]); px(img, x, y, ALU[5])
    rect(img, 7, 7, 8, 8, YELLOW[3])
    return edge(img)


def electromagnet():
    img = new(16)
    rect(img, 3, 2, 12, 4, ALU[2]); rect(img, 3, 2, 12, 2, ALU[4]); rect(img, 3, 11, 12, 13, ALU[2]); rect(img, 3, 11, 12, 11, ALU[4])
    for y in range(5, 11):
        for x in range(5, 11):
            px(img, x, y, CU[4 if y % 2 else 2] if x < 9 else CU[2 if y % 2 else 1])
    px(img, 11, 6, CU[3]); px(img, 12, 6, CU[3]); px(img, 13, 6, CU[2]); px(img, 11, 9, CU[3]); px(img, 12, 9, CU[3]); px(img, 13, 9, CU[2])
    return edge(img)


def motor():
    img = new(16)
    rect(img, 3, 4, 10, 11, BLUE[2]); rect(img, 3, 4, 10, 4, BLUE[4]); rect(img, 3, 11, 10, 11, BLUE[1])
    for x in (4, 6, 8):
        rect(img, x, 6, x, 9, BLUE[1])
    rect(img, 11, 5, 11, 10, ALU[2]); rect(img, 12, 7, 14, 8, ALU[4]); rect(img, 12, 8, 14, 8, ALU[2])
    rect(img, 1, 5, 2, 10, GRAPHITE[3]); rect(img, 4, 12, 9, 13, GRAPHITE[2]); rect(img, 5, 2, 8, 3, CU[3])
    return edge(img)


def collector():
    img = new(16)
    rect(img, 2, 11, 13, 12, CU[3]); rect(img, 2, 11, 13, 11, CU[5]); rect(img, 4, 13, 11, 13, CU[1])
    for i in range(4):
        px(img, 4 + i, 10 - i, ALU[3]); px(img, 11 - i, 10 - i, ALU[2]); px(img, 4 + i, 4 + i, ALU[4]); px(img, 11 - i, 4 + i, ALU[2])
    rect(img, 3, 2, 12, 3, YELLOW[3]); rect(img, 3, 3, 12, 3, YELLOW[1])
    return edge(img)


for n, i in {"coupler": coupler(), "electromagnet": electromagnet(), "electric_motor": motor(), "current_collector": collector()}.items():
    item(n, i)
for n in ("locomotive", "auto_locomotive", "wagon"):
    dump(f"assets/crazypc/items/{n}.json", {"model": {"type": "minecraft:select", "property": "minecraft:component", "component": "crazypc:train_look",
         "cases": [{"when": k, "model": {"type": "minecraft:model", "model": f"crazypc:item/{n}_{k}"}} for k in train_looks.LOOKS],
         "fallback": {"type": "minecraft:model", "model": "crazypc:item/" + n}}})
for n, t in (("electric_rail", "electric"), ("fast_rail", "fast"), ("station_rail", "station_on")):
    flat_item(n, T + t)

RAILS, DEVICES = ["electric_rail", "fast_rail", "station_rail"], ["train_control", "cart_loader", "cart_unloader"]
tag("data/minecraft/tags/block/mineable/pickaxe.json", ["crazypc:" + n for n in RAILS + DEVICES])
for kind in ("block", "item"):
    tag(f"data/minecraft/tags/{kind}/rails.json", ["crazypc:" + n for n in RAILS])
for n in RAILS + DEVICES:
    dump(f"data/crazypc/loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
        "entries": [{"type": "minecraft:item", "name": f"crazypc:{n}"}]}], "random_sequence": f"crazypc:blocks/{n}"})
print("Züge fertig")
