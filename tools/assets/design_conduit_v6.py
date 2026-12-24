"""Leitungen wie Ender IO (Würfel je Leitung, Kasten an Ecken), gedämpfte Farben, Pfeile am Gerät.

Aufruf: python3 design_conduit_v6.py <ordner für .bbmodel> [<src/main/resources>]
Schreibt leitungen_v6.bbmodel (freies Format): links das volle Bündel mit Abzweig, Ecke und Gerät, davor einzelne Leitungen.
Mit zweitem Pfad auch die Spieltexturen textures/block/conduit_v3/: je Leitung 32 × 32, dazu "case" (64 × 64) für Kasten
und Platte. Die Quader setzt im Spiel ConduitGeometry.parts zusammen, die UV-Bereiche stehen auch in ConduitModel.
"""
import base64
import io
import json
import os
import sys
import uuid

from PIL import Image

O = 1.5                                        # Versatz der Plätze: Würfel stoßen genau aneinander
CUBE, ARM, BOX = 1.5, 1.0, 2.75                # halbe Kanten: Würfel, Rohr, Kasten
PLATE, PLATE_HALF, CONNECTOR = 0.75, 4, 3.75   # Anschluss: Dicke, halbe Breite, Ende des Kästchens
SLOTS = [(8 + O, 8 + O, 8 + O), (8 + O, 8 - O, 8 - O), (8 - O, 8 + O, 8 - O), (8 - O, 8 - O, 8 + O)]
DIRS = {"north": (2, -1), "south": (2, 1), "west": (0, -1), "east": (0, 1), "down": (1, -1), "up": (1, 1)}
OPP = {"north": "south", "south": "north", "west": "east", "east": "west", "down": "up", "up": "down"}
DARK, EDGE, DEEP = (43, 46, 54), (62, 67, 78), (24, 26, 31)
WATER, POWER, ITEMS, REDSTONE = (46, 104, 164), (196, 126, 44), (60, 150, 134), (206, 34, 24)
DYES = {"white": 0xF9FFFE, "orange": 0xF9801D, "magenta": 0xC74EBD, "light_blue": 0x3AB3DA, "yellow": 0xFED83D,
        "lime": 0x80C71F, "pink": 0xF38BAA, "gray": 0x474F52, "light_gray": 0x9D9D97, "cyan": 0x169C9C,
        "purple": 0x8932B8, "blue": 0x3C44AA, "brown": 0x835432, "green": 0x5E7C16, "red": 0xB02E26, "black": 0x1D1D21}


# ---------------- Texturen ----------------
def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def damp(c):
    """Farbstoff gedämpft: etwas entsättigt und dunkler, sehr dunkle Farben angehoben (sonst unsichtbar)."""
    c = [(c >> 16) & 255, (c >> 8) & 255, c & 255] if isinstance(c, int) else c
    grey = sum(c) / 3
    c = [(v + (grey - v) * .15) * .8 for v in c]
    lift = max(0, 60 - max(c) * .55)             # Reihenfolge bleibt: Schwarz dunkler als Grau
    return tuple(int(v + lift) for v in c)


LINES = {"wasser": ("water_pipe", 0), "strom": ("power_cable", 1), "rot": ("network_cable_red", 2), "lime": ("network_cable_lime", 3)}
BOLT = ["....##", "...##.", "..##..", ".####.", "..##..", ".##...", ".#...."]
CHEST = ["######", "#....#", "######", "##..##", "######", "######", "......"]
TORCH = ["..##..", ".####.", ".####.", "..##..", "..##..", "..##..", "..##.."]
DROP = ["..##..", "..##..", ".####.", "######", "######", "######", ".####."]


def cube_tile(color, kind):
    """Würfelseite 12 × 12: dunkler Rahmen, Feld mit Zeichen (Tropfen, Blitz) oder Farbquadrat (Netzwerk)."""
    img = Image.new("RGBA", (12, 12))
    sign = DROP if kind == "wasser" else BOLT if kind == "strom" else CHEST if kind == "items" else TORCH if kind == "redstone" else None
    for y in range(12):
        for x in range(12):
            d = min(x, y, 11 - x, 11 - y)
            c = EDGE if d == 0 and (x == 0 or y == 0) else DARK if d < 2 else DEEP
            if sign is None:
                c = shade(color, 1.15) if d >= 3 and (x == 3 or y == 3) else color if d >= 3 else c
            elif 3 <= x <= 8 and 2 <= y <= 8 and sign[y - 2][x - 3] == "#":
                c = shade(color, 1.25) if y < 5 else color
            img.putpixel((x, y), (*c, 255))
    return img


def pipe_tile(color, kind):
    """Rohrseite 32 × 8, x längs. Netzwerk = dünner Streifen, Strom = Striche, Items = Quadrate, Redstone = schräge Striche, Wasser = breites Band wie ein Schauglas."""
    img = Image.new("RGBA", (32, 8))
    for y in range(8):
        for x in range(32):
            c = EDGE if y == 0 else DEEP if y == 7 else DARK
            if kind == "netz" and y in (3, 4):
                c = shade(color, 1.12) if y == 3 else color
            elif kind == "strom" and y in (3, 4) and x % 8 not in (0, 7):
                c = shade(color, 1.12) if y == 3 else color
            elif kind == "items" and 2 <= y <= 5 and 2 <= x % 8 <= 5:
                c = shade(color, 1.15) if y == 2 else color
            elif kind == "redstone" and y in (2, 3, 4, 5) and (x + y) % 4 < 2:   # Zickzack, damit es nicht wie rotes Netzwerk aussieht
                c = shade(color, 1.2) if y < 4 else color
            elif kind == "wasser" and 2 <= y <= 5:
                c = shade(color, (1.25, 1.05, .95, .78)[y - 2])
            img.putpixel((x, y), (*c, 255))
    return img


def arrow_tile(color, way):
    """Anschlusskästchen 12 × 12: Pfeil zum Gerät (x = 11), Pfeil in beide Richtungen oder Quadrat (Netzwerk)."""
    img = Image.new("RGBA", (12, 12))
    for y in range(12):
        for x in range(12):
            a = abs(y - 5.5)
            if way == "netz":
                on = abs(x - 5.5) < 2 and a < 2
            elif way == "beides":
                tip = min(x - 1, 10 - x)
                on = a <= tip + .5 if tip <= 2 else a < 1
            else:
                on = a <= 10 - x + .5 if 7 <= x <= 10 else 2 <= x < 7 and a < 1
            c = color if on else EDGE if min(x, y) == 0 else DARK if max(x, y) == 11 else DEEP
            img.putpixel((x, y), (*c, 255))
    return img


# Bereiche in der Leitungstextur (Pixel) – gleich wie UV_* in ConduitModel (dort 0–16)
CUBE_UV, INSERT_UV, BOTH_UV, DOT_UV, BACK_UV = (0, 8, 12, 20), (12, 8, 24, 20), (0, 20, 12, 32), (12, 20, 24, 32), (24, 8, 30, 14)
CASE_UV, PLATE_UV, RIM_UV = (0, 0, 22, 22), (32, 0, 64, 32), (0, 32, 32, 35)


def line_texture(name):
    kind = "wasser" if name == "water_pipe" else "strom" if name == "power_cable" else "items" if name == "item_pipe" else "redstone" if name == "redstone_conduit" else "netz"
    color = WATER if kind == "wasser" else POWER if kind == "strom" else ITEMS if kind == "items" else REDSTONE if kind == "redstone" else damp(DYES[name[len("network_cable_"):]])
    img = Image.new("RGBA", (32, 32), (*DARK, 255))
    img.paste(pipe_tile(color, kind), (0, 0))
    img.paste(cube_tile(color, kind), CUBE_UV[:2])
    img.paste(arrow_tile(color, "raus"), INSERT_UV[:2])
    img.paste(arrow_tile(color, "beides"), BOTH_UV[:2])
    img.paste(arrow_tile(color, "netz"), DOT_UV[:2])
    return img


def framed(size, screws):
    img = Image.new("RGBA", (size, size))
    for y in range(size):
        for x in range(size):
            d = min(x, y, size - 1 - x, size - 1 - y)
            c = (EDGE if x == 0 or y == 0 else DEEP) if d == 0 else shade(DARK, .8) if d == 3 else DARK
            img.putpixel((x, y), (*c, 255))
    for x in (5, size - 7) if screws else ():
        for y in (5, size - 7):
            img.paste((*EDGE, 255), (x, y, x + 2, y + 2))
    return img


def case_texture():
    img = Image.new("RGBA", (64, 64), (*DARK, 255))
    img.paste(framed(22, True), (0, 0))
    img.paste(framed(32, True), PLATE_UV[:2])
    for x in range(32):
        img.putpixel((x, 32), (*EDGE, 255))
        img.putpixel((x, 34), (*DEEP, 255))
    return img


# ---------------- Bauteile ----------------
class Scene:
    def __init__(self):
        self.groups = []

    def group(self, name):
        self.groups.append((name, []))

    def box(self, name, lo, hi, faces):
        """faces: Seite → (Textur, Bereich, Drehung) oder (Textur, Bereich) für alle Seiten."""
        if not isinstance(faces, dict):
            faces = {d: (*faces, 0) for d in DIRS}
        self.groups[-1][1].append((name, lo, hi, faces))


def cube(c, h):
    return [v - h for v in c], [v + h for v in c]


def along(p, d, a, b, w):
    """Quader um die Leitung p Richtung d, von Abstand a bis b zur Blockkante gemessen ab Kante (a > b), halbe Breite w."""
    ax, s = DIRS[d]
    lo, hi = cube(p, w)
    e = 16 if s > 0 else 0
    x, y = e - s * a, e - s * b
    lo[ax], hi[ax] = min(x, y), max(x, y)
    return lo, hi


def side_faces(d, tex, uv, end):
    """Bereich mit Längsrichtung x auf die vier Seiten eines Rohrs in Richtung d legen (rechtes Ende zeigt nach d)."""
    ax, s = DIRS[d]
    out = {}
    for f, (fa, fs) in DIRS.items():
        if fa == ax:
            out[f] = (tex, end, 0)
            continue
        # Richtung, in die die Texturachse x auf dieser Seite ohne Drehung zeigt
        right = {"north": "west", "south": "east", "east": "north", "west": "south", "up": "east", "down": "east"}[f]
        down = {"up": "south", "down": "north"}.get(f, "down")
        # Gegenrichtung längs spiegeln statt um 180° drehen: die helle Kante bleibt über Blockkanten hinweg auf einer Seite
        flip = d not in (right, down)
        out[f] = (tex, (uv[2], uv[1], uv[0], uv[3]) if flip else uv, 0 if right in (d, OPP[d]) else 90)
    return out


def bundle(sc, off, lines, device=None, ways=None):
    """Ein Block Leitungen. lines: Name → Seiten; device: Seite mit Gerät."""
    sc.group("block %d %d %d" % off)
    at = lambda lo, hi: ([v + 16 * o for v, o in zip(lo, off)], [v + 16 * o for v, o in zip(hi, off)])
    axes = {DIRS[d][0] for dirs in lines.values() for d in dirs}
    boxed = len(lines) > 1 and len(axes) > 1
    if boxed:
        sc.box("Kasten", *at(*cube((8, 8, 8), BOX)), ("case", CASE_UV))
    for name, dirs in lines.items():
        tex, slot = LINES[name]
        p = list(SLOTS[slot])
        if len(axes) == 1:
            p[next(iter(axes))] = 8              # gerade Strecke: alle Würfel auf einer Höhe
        if not boxed:
            sc.box("Würfel " + name, *at(*cube(p, CUBE)), (tex, CUBE_UV))
        for d in dirs:
            ax, s = DIRS[d]
            start = 8 - BOX if boxed else (16 - p[ax] if s > 0 else p[ax]) - CUBE
            end = CONNECTOR if d == device else 0
            sc.box("Rohr " + name, *at(*along(p, d, start, end, ARM)), side_faces(d, tex, (32 - 4 * (start - end), 0, 32, 8), BACK_UV))
            if d == device:
                way = (ways or {}).get(name)
                uv = DOT_UV if tex.startswith("net") else BOTH_UV if way == "beides" else INSERT_UV
                faces = side_faces(d, tex, uv, BACK_UV)
                if way == "rein":
                    faces = {f: (t, u if u == BACK_UV else (u[2], u[1], u[0], u[3]), r) for f, (t, u, r) in faces.items()}
                sc.box("Anschluss " + name, *at(*along(p, d, CONNECTOR, PLATE, CUBE)), faces)
    if device:
        sc.box("Platte", *at(*along((8, 8, 8), device, PLATE, 0, PLATE_HALF)),
               {f: ("case", PLATE_UV if DIRS[f][0] == DIRS[device][0] else RIM_UV, 0) for f in DIRS})


def scene():
    sc = Scene()

    def device(x, y, z):
        sc.group("Gerät")
        sc.box("Gerät", [16 * x, 16 * y, 16 * z], [16 * x + 16, 16 * y + 16, 16 * z + 16], ("case", CASE_UV))
    ew = ("east", "west")
    every = {n: ew for n in LINES}
    # Hintere Reihe: Gerät – Anschluss – gerade – Abzweig (Rot nach vorn) – gerade – Ecke nach vorn und oben
    device(-1, 0, 0)
    bundle(sc, (0, 0, 0), every, "west", {"wasser": "beides", "strom": "raus"})
    bundle(sc, (1, 0, 0), every)
    bundle(sc, (2, 0, 0), {**every, "rot": (*ew, "north")})
    bundle(sc, (2, 0, -1), {"rot": ("south", "north")})
    bundle(sc, (2, 0, -2), {"rot": ("south", "west")})
    bundle(sc, (1, 0, -2), {"rot": ew})
    bundle(sc, (0, 0, -2), {"rot": ew}, "west", {})
    device(-1, 0, -2)
    bundle(sc, (3, 0, 0), every)
    bundle(sc, (4, 0, 0), {"wasser": ("west", "up"), "strom": ("west", "north"), "rot": ("west", "north"), "lime": ("west", "north")})
    bundle(sc, (4, 1, 0), {"wasser": ("down", "up")})
    bundle(sc, (4, 0, -1), {n: ("south", "north") for n in ("strom", "rot", "lime")})
    bundle(sc, (4, 0, -2), {n: ("south", "north") for n in ("strom", "rot", "lime")}, "north", {"strom": "rein"})
    device(4, 0, -3)
    return sc


# ---------------- Ausgabe ----------------
def bbmodel(path, sc):
    names = ["case"] + sorted({t for t, _ in LINES.values()})
    size = 128
    atlas, at = Image.new("RGBA", (size, size)), {}
    for i, name in enumerate(names):
        at[name] = (0, 0) if i == 0 else (64 + (i - 1) % 2 * 32, (i - 1) // 2 * 32)
        atlas.paste(case_texture() if i == 0 else line_texture(name), at[name])
    buf = io.BytesIO()
    atlas.save(buf, "PNG")
    elements, outliner = [], []
    for name, boxes in sc.groups:
        ids = []
        for n, lo, hi, faces in boxes:
            uid = str(uuid.uuid4())
            ids.append(uid)
            fs = {}
            for f, (t, uv, rot) in faces.items():
                x, y = at[t]
                fs[f] = {"uv": [x + uv[0], y + uv[1], x + uv[2], y + uv[3]], "texture": 0, "rotation": rot}
            elements.append({"name": n, "type": "cube", "box_uv": False, "from": lo, "to": hi, "origin": [0, 0, 0], "uuid": uid, "faces": fs})
        outliner.append({"name": name, "uuid": str(uuid.uuid4()), "origin": [0, 0, 0], "isOpen": False, "children": ids})
    model = {"meta": {"format_version": "4.10", "model_format": "free", "box_uv": False}, "name": "leitungen_v6",
             "resolution": {"width": size, "height": size}, "elements": elements, "outliner": outliner,
             "textures": [{"name": "leitungen", "id": "0", "uuid": str(uuid.uuid4()), "width": size, "height": size, "uv_width": size,
                           "uv_height": size, "internal": True, "saved": False,
                           "source": "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()}]}
    with open(path, "w", encoding="utf-8") as f:
        json.dump(model, f)


def game_textures(res):
    out = os.path.join(res, "assets/crazypc/textures/block/conduit_v3")
    os.makedirs(out, exist_ok=True)
    for name in ["water_pipe", "power_cable", "item_pipe", "redstone_conduit"] + ["network_cable_" + d for d in DYES]:
        line_texture(name).save(os.path.join(out, name + ".png"))
    case_texture().save(os.path.join(out, "case.png"))


if __name__ == "__main__":
    bbmodel(os.path.join(sys.argv[1], "leitungen_v6.bbmodel"), scene())
    if len(sys.argv) > 2:
        game_textures(sys.argv[2])
    print("fertig")
