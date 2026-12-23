"""Zweite Entwurfsrunde Leitungen: dünn, rund, ruhig, alle Arten in einem Stil (Vorbild Ender IO).

Aufruf: python3 design_conduit_v4.py <vorschau.png> <ordner für .bbmodel> [<bild von heute>]

Achteckige Röhren mit weichen Bögen, ein gemeinsamer Anschluss für das ganze Bündel. Im Spiel würde ConduitModel
diese Flächen direkt erzeugen (keine JSON-Quader nötig). Die vier Plätze bleiben, rücken nur enger zusammen.
  a  Schlicht   glatte Röhre ganz in der Leitungsfarbe
  b  Farblinie  dunkle Röhre mit schmaler Farblinie
  c  Hülsen     Röhre in der Leitungsfarbe, feine helle Hülse an jeder Blockkante
"""
import base64
import io
import json
import math
import os
import sys
import uuid
from multiprocessing import Pool

from PIL import Image, ImageDraw, ImageFont

O, W, R, N = 0.85, 0.55, 3.0, 8              # Versatz der Plätze, halbe Dicke, Bogenradius, Ecken
SLOTS = [(8 + O, 8 + O, 8 + O), (8 + O, 8 - O, 8 - O), (8 - O, 8 + O, 8 - O), (8 - O, 8 - O, 8 + O)]
DIRS = {"north": (2, -1), "south": (2, 1), "west": (0, -1), "east": (0, 1), "down": (1, -1), "up": (1, 1)}
WATER, POWER, RED, GREEN, YELLOW = (52, 140, 226), (240, 146, 44), (176, 46, 38), (112, 146, 34), (240, 200, 56)
DARK, STEEL = (44, 48, 57), (176, 184, 196)
VERSION, PLATE = "v4", 2.35
NAMES = {"a": "A  Schlicht: glatte Röhre in der Leitungsfarbe", "b": "B  Farblinie: dunkle Röhre mit schmaler Linie",
         "c": "C  Hülsen: farbige Röhre, feine helle Hülsen"}


def add(a, b, k=1.0):
    return tuple(x + y * k for x, y in zip(a, b))


def dot(a, b):
    return sum(x * y for x, y in zip(a, b))


def cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def unit(a):
    n = math.sqrt(dot(a, a))
    return tuple(v / n for v in a)


def axis_vec(d):
    a, s = DIRS[d]
    return tuple(s if i == a else 0 for i in range(3))


# ---------------- Formen: Fläche = (Punkte, Normalen, Farbe) ----------------
def tube(out, path, w, color, caps=False):
    """Röhre entlang der Punkte (Ort, Richtung); color = Farbe oder Funktion der Seite 0–7."""
    rings = []
    for p, t in path:
        ref = (0, 1, 0) if abs(t[1]) < 0.9 else (0, 0, 1)
        u = unit(cross(ref, t))
        v = cross(t, u)
        ring = []
        for k in range(N):
            a = (k + 0.5) * 2 * math.pi / N
            n = add(tuple(x * math.cos(a) for x in u), v, math.sin(a))
            ring.append((add(p, n, w / math.cos(math.pi / N)), n))
        rings.append(ring)
    for r1, r2 in zip(rings, rings[1:]):
        # Bezug kann im Bogen umspringen: Ecke mit der nächstliegenden verbinden
        s = min(range(N), key=lambda k: -dot(r1[0][1], r2[k][1]))
        for k in range(N):
            q = [r1[k], r1[(k + 1) % N], r2[(k + 1 + s) % N], r2[(k + s) % N]]
            out.append(([c[0] for c in q], [c[1] for c in q], color(k) if callable(color) else color))
    if caps:
        for ring, (_, t), s in ((rings[0], path[0], -1), (rings[-1], path[-1], 1)):
            n = tuple(x * s for x in t)
            for k in range(1, N - 1, 2):
                pts = [ring[0][0], ring[k][0], ring[k + 1][0], ring[min(k + 2, N - 1)][0]]
                out.append((pts, [n] * 4, color if not callable(color) else DARK))


def straight(a, b):
    t = unit(add(b, a, -1))
    return [(a, t), (b, t)]


def bend(p, d1, d2, style):
    """Weicher Viertelbogen von Richtung d1 nach d2 um den Platz p."""
    e1, e2 = axis_vec(d1), axis_vec(d2)
    c = add(add(p, e1, R), e2, R)
    out = []
    for i in range(7):
        a = i / 6 * math.pi / 2
        pos = add(add(c, e2, -R * math.cos(a)), e1, -R * math.sin(a))
        out.append((pos, unit(add(tuple(-x * math.cos(a) for x in e1), e2, math.sin(a)))))
    return out


def edge(p, d, inset=0.0):
    a, s = DIRS[d]
    q = list(p)
    q[a] = 16 - inset if s > 0 else inset
    return tuple(q)


def conduit(out, style, color, slot, off, dirs, plate=None):
    """Eine Leitung in einem Block: Bogen bei zwei Seiten über Eck, sonst gerade Arme."""
    base = tuple(o * 16 for o in off)
    p = add(SLOTS[slot], base)
    col = (lambda k: color if k in (1, 3, 5, 7) else DARK) if style == "b" else color
    ends = {d: add(edge(SLOTS[slot], d), base) for d in dirs}
    if len(dirs) == 2 and DIRS[dirs[0]][0] != DIRS[dirs[1]][0]:
        d1, d2 = dirs
        arc = bend(p, d1, d2, style)
        t1, t2 = arc[0][1], arc[-1][1]
        tube(out, [(ends[d1], t1), *arc, (ends[d2], t2)], W, col)
    elif len(dirs) == 2:
        tube(out, straight(ends[dirs[0]], ends[dirs[1]]), W, col)
    else:
        for d in dirs:
            tube(out, straight(p, ends[d]), W, col)
    for d in dirs:
        q = add(edge(SLOTS[slot], d, 0.35), base)
        if d == plate:                                                         # Tülle am Anschluss
            tube(out, straight(ends[d], add(edge(SLOTS[slot], d, 1.7), base)), W + 0.17, DARK, True)
        elif style == "c":
            tube(out, straight(ends[d], q), W + 0.08, STEEL, True)


def bundle_plate(out, off, d):
    """Ein gemeinsamer, runder Anschluss für das ganze Bündel."""
    base = tuple(o * 16 for o in off)
    m = (8, 8, 8)
    tube(out, straight(add(edge(m, d), base), add(edge(m, d, 0.6), base)), PLATE, DARK, True)
    tube(out, straight(add(edge(m, d, 0.6), base), add(edge(m, d, 0.75), base)), PLATE - 0.25, STEEL, True)


def block(out, lo, hi, color):
    for d, (a, s) in DIRS.items():
        i, j = [k for k in range(3) if k != a]
        pts = []
        for u, v in ((0, 0), (1, 0), (1, 1), (0, 1)):
            q = [0, 0, 0]
            q[a] = (lo, hi)[s > 0][a]
            q[i], q[j] = (lo, hi)[u][i], (lo, hi)[v][j]
            pts.append(tuple(q))
        out.append((pts, [axis_vec(d)] * 4, color))


# ---------------- Zeichnen ----------------
def light(n):
    """Schattierung wie in Minecraft, aber stufenlos über die Rundung."""
    return n[0] ** 2 * 0.6 + n[1] ** 2 * (3 + n[1]) / 4 + n[2] ** 2 * 0.8


def render(quads, w, h, scale, center):
    w, h, scale = w * 2, h * 2, scale * 2
    d = unit((0.55, 0.6, -1))
    r = unit(cross((0, 1, 0), d))
    u = cross(d, r)
    col, zb = [(54, 58, 66)] * (w * h), [-1e9] * (w * h)
    for pts, normals, color in quads:
        if dot(normals[0], d) <= 0 and all(dot(n, d) <= 0 for n in normals):
            continue
        v = []
        for p, n in zip(pts, normals):
            q = add(p, center, -1)
            v.append((w / 2 + scale * dot(q, r), h / 2 - scale * dot(q, u), dot(q, d), light(n)))
        for a, b, c in ((v[0], v[1], v[2]), (v[0], v[2], v[3])):
            det = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0])
            if abs(det) < 1e-9:
                continue
            for y in range(max(0, int(min(a[1], b[1], c[1]))), min(h, int(max(a[1], b[1], c[1])) + 2)):
                xs = []
                yy = y + 0.5
                for p, q in ((a, b), (b, c), (c, a)):
                    if (p[1] <= yy) != (q[1] <= yy):
                        xs.append(p[0] + (yy - p[1]) / (q[1] - p[1]) * (q[0] - p[0]))
                if len(xs) < 2:
                    continue
                for x in range(max(0, math.ceil(min(xs) - 0.5)), min(w, math.ceil(max(xs) - 0.5))):
                    X, Y = x + 0.5 - a[0], yy - a[1]
                    s = (X * (c[1] - a[1]) - Y * (c[0] - a[0])) / det
                    t = ((b[0] - a[0]) * Y - (b[1] - a[1]) * X) / det
                    z = a[2] + s * (b[2] - a[2]) + t * (c[2] - a[2])
                    i = y * w + x
                    if z > zb[i]:
                        k = a[3] + s * (b[3] - a[3]) + t * (c[3] - a[3])
                        zb[i], col[i] = z, tuple(min(255, int(f * k)) for f in color)
    img = Image.new("RGB", (w, h))
    img.putdata(col)
    return img.resize((w // 2, h // 2), Image.LANCZOS)


def scene(style, near):
    """Gleicher Aufbau wie im Bild von heute: Gerät links außen (im Bild rechts), Bündel, Abzweige, Bögen."""
    out = []
    block(out, (-3, 0, 0), (0, 16, 16), (40, 44, 53))
    ew = ("east", "west")
    bundle_plate(out, (0, 0, 0), "west")
    if near:
        conduit(out, style, WATER, 0, (0, 0, 0), ("west", "up"), "west")
        conduit(out, style, POWER, 1, (0, 0, 0), ew, "west")
        conduit(out, style, RED, 2, (0, 0, 0), ew, "west")
        conduit(out, style, YELLOW, 3, (0, 0, 0), ew, "west")
        return render(out, 560, 430, 34, (7, 8, 8))
    for x in range(3):
        pl = "west" if x == 0 else None
        conduit(out, style, WATER, 0, (x, 0, 0), ew + (("up",) if x == 1 else ()), pl)
        conduit(out, style, POWER, 1, (x, 0, 0), ew, pl)
        conduit(out, style, RED, 2, (x, 0, 0), ew + (("north",) if x == 1 else ()), pl)
    conduit(out, style, GREEN, 3, (0, 0, 0), ew, "west")
    conduit(out, style, GREEN, 3, (1, 0, 0), ("west", "down"))
    conduit(out, style, RED, 2, (1, 0, -1), ("south", "east"))
    conduit(out, style, RED, 2, (2, 0, -1), ew)
    return render(out, 900, 430, 15.5, (22, 11, 6))


def job(a):
    return scene(*a)


# ---------------- Blockbench (freies Format mit Netzen) ----------------
def bbmodel(path, style):
    quads = []
    bundle_plate(quads, (0, 0, 0), "west")
    for color, slot, dirs in ((WATER, 0, ("west", "up")), (POWER, 1, ("east", "west")), (RED, 2, ("east", "west")),
                              (YELLOW, 3, ("east", "west"))):
        conduit(quads, style, color, slot, (0, 0, 0), dirs, "west")
    colors = sorted({c for _, _, c in quads})
    img = Image.new("RGBA", (16, 16))
    for i, c in enumerate(colors):
        img.paste((*c, 255), (2 * i, 0, 2 * i + 2, 16))
    buf = io.BytesIO()
    img.save(buf, "PNG")
    verts, faces = {}, {}
    for n, (pts, _, c) in enumerate(quads):
        ids = [f"v{n}_{i}" for i in range(4)]
        verts.update({k: [round(x, 4) for x in p] for k, p in zip(ids, pts)})
        x = 2 * colors.index(c)
        faces[f"f{n}"] = {"uv": dict(zip(ids, ([x + 0.5, 1], [x + 1.5, 1], [x + 1.5, 15], [x + 0.5, 15]))), "vertices": ids,
                          "texture": 0}
    uid = str(uuid.uuid4())
    model = {"meta": {"format_version": "4.10", "model_format": "free", "box_uv": False}, "name": f"leitungen_{VERSION}_{style}",
             "resolution": {"width": 16, "height": 16},
             "elements": [{"name": "Bündel", "type": "mesh", "uuid": uid, "origin": [0, 0, 0], "rotation": [0, 0, 0],
                           "vertices": verts, "faces": faces}], "outliner": [uid],
             "textures": [{"name": "farben", "id": "0", "uuid": str(uuid.uuid4()), "width": 16, "height": 16, "uv_width": 16,
                           "uv_height": 16, "internal": True, "saved": False,
                           "source": "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()}]}
    with open(path, "w", encoding="utf-8") as f:
        json.dump(model, f)


def main():
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 24)
    with Pool(4) as pool:
        pics = pool.map(job, [(s, n) for s in NAMES for n in (False, True)], 1)
    today = Image.open(sys.argv[3]).crop((0, 0, 1470, 470)) if len(sys.argv) > 3 else None
    top = 470 if today else 0
    sheet = Image.new("RGB", (1470, top + 470 * len(NAMES)), (24, 26, 31))
    if today:
        sheet.paste(today, (0, 0))
    for i, (s, name) in enumerate(NAMES.items()):
        y = top + 470 * i
        ImageDraw.Draw(sheet).text((12, y + 6), name, font=font, fill=(235, 238, 245))
        sheet.paste(pics[2 * i], (0, y + 38))
        sheet.paste(pics[2 * i + 1], (910, y + 38))
        bbmodel(os.path.join(sys.argv[2], f"leitungen_{VERSION}_{s}.bbmodel"), s)
    sheet.save(sys.argv[1])
    print("fertig")


if __name__ == "__main__":
    main()
