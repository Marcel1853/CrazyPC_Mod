"""Vorschau von Blockmodellen ohne Blockbench: rendert Modell-JSONs schräg von vorn und von hinten als PNG.

Aufruf: python3 preview_model.py <src/main/resources> <ausgabe.png> <modell> [<modell> …]
  modell z. B. generator_v2/off  (unter assets/crazypc/models/block/)
Jede Zeile der Ausgabe zeigt ein Modell: links von vorn-links-oben, rechts von hinten-rechts-oben.
Einfacher Maler-Algorithmus je Texel – reicht für Entwürfe (keine Drehungen einzelner Elemente).
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw

RES = sys.argv[1] if len(sys.argv) > 1 else "src/main/resources"
SCALE = 18
LIGHT = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.62, "west": 0.62}
NORMAL = {"up": (0, 1, 0), "down": (0, -1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0)}


def load_model(name):
    path = os.path.join(RES, "assets/crazypc/models/block", name + ".json")
    m = json.load(open(path))
    if "parent" in m and "elements" not in m:
        parent = load_model(m["parent"].split("block/", 1)[1])
        parent["textures"] = {**parent.get("textures", {}), **m.get("textures", {})}
        return parent
    return m


TEX = {}


def texture(ref):
    if ref not in TEX:
        ns, p = ref.split(":", 1) if ":" in ref else ("minecraft", ref)
        path = os.path.join(RES, f"assets/{ns}/textures/{p}.png")
        img = Image.open(path).convert("RGBA")
        if os.path.exists(path + ".mcmeta"):                 # animiert: nur das erste Bild
            img = img.crop((0, 0, img.width, img.width))
        TEX[ref] = img
    return TEX[ref]


def resolve(textures, t):
    while t.startswith("#"):
        t = textures[t[1:]]
    return t


def face_point(side, f, to, s, t):
    (x1, y1, z1), (x2, y2, z2) = f, to
    dx, dy, dz = x2 - x1, y2 - y1, z2 - z1
    return {
        "north": (x2 - s * dx, y2 - t * dy, z1), "south": (x1 + s * dx, y2 - t * dy, z2),
        "east": (x2, y2 - t * dy, z2 - s * dz), "west": (x1, y2 - t * dy, z1 + s * dz),
        "up": (x1 + s * dx, y2, z1 + t * dz), "down": (x1 + s * dx, y1, z2 - t * dz)}[side]


def default_uv(side, f, to):
    (x1, y1, z1), (x2, y2, z2) = f, to
    return {
        "north": (16 - x2, 16 - y2, 16 - x1, 16 - y1), "south": (x1, 16 - y2, x2, 16 - y1),
        "east": (16 - z2, 16 - y2, 16 - z1, 16 - y1), "west": (z1, 16 - y2, z2, 16 - y1),
        "up": (x1, z1, x2, z2), "down": (x1, 16 - z2, x2, 16 - z1)}[side]


def camera(d):
    n = math.sqrt(sum(c * c for c in d))
    d = tuple(c / n for c in d)
    r = (d[2], 0, -d[0])                                   # rechts = up × d
    n = math.hypot(r[0], r[2])
    r = (r[0] / n, 0, r[2] / n)
    u = (d[1] * r[2] * 0 - d[2] * 0 + (d[1] * 0), 0, 0)   # Platzhalter, unten richtig berechnet
    u = (r[1] * d[2] - r[2] * d[1], r[2] * d[0] - r[0] * d[2], r[0] * d[1] - r[1] * d[0])
    u = tuple(-c for c in u) if u[1] < 0 else u
    return d, r, u


def render(model, view, size, back=(54, 58, 66, 255)):
    d, r, u = camera(view)
    textures = model.get("textures", {})
    cells = []
    for el in model["elements"]:
        f, to = el["from"], el["to"]
        shade = el.get("shade", True)
        for side, face in el["faces"].items():
            nrm = NORMAL[side]
            if sum(a * b for a, b in zip(nrm, d)) <= 0:
                continue
            img = texture(resolve(textures, face["texture"]))
            w, h = img.size
            u0, v0, u1, v1 = face.get("uv", default_uv(side, f, to))
            tu0, tu1 = u0 / 16 * w, u1 / 16 * w
            tv0, tv1 = v0 / 16 * h, v1 / 16 * h
            nu = max(1, min(64, math.ceil(abs(tu1 - tu0) - 1e-6)))
            nv = max(1, min(64, math.ceil(abs(tv1 - tv0) - 1e-6)))
            light = 1.0 if not shade else LIGHT[side]
            for i in range(nu):
                for j in range(nv):
                    su, sv = (i + 0.5) / nu, (j + 0.5) / nv
                    tx = min(w - 1, max(0, int(tu0 + su * (tu1 - tu0))))
                    ty = min(h - 1, max(0, int(tv0 + sv * (tv1 - tv0))))
                    c = img.getpixel((tx, ty))
                    if c[3] == 0:
                        continue
                    pts = [face_point(side, f, to, a / nu, b / nv) for a, b in ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1))]
                    mid = face_point(side, f, to, su, sv)
                    depth = sum((m - 8) * k for m, k in zip(mid, d))
                    col = tuple(min(255, int(ch * light)) for ch in c[:3]) + (c[3],)
                    cells.append((depth, pts, col))
    cells.sort(key=lambda c: c[0])
    canvas = Image.new("RGBA", (size, size), back)
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)
    cx, cy = size / 2, size / 2 + 20
    for _, pts, col in cells:
        poly = []
        for p in pts:
            q = (p[0] - 8, p[1] - 8, p[2] - 8)
            poly.append((cx + SCALE * sum(a * b for a, b in zip(q, r)), cy - SCALE * sum(a * b for a, b in zip(q, u))))
        if col[3] < 255:
            over = Image.new("RGBA", (size, size), (0, 0, 0, 0))
            ImageDraw.Draw(over).polygon(poly, fill=col)
            layer = Image.alpha_composite(layer, over)
            draw = ImageDraw.Draw(layer)
        else:
            draw.polygon(poly, fill=col, outline=col)
    return Image.alpha_composite(canvas, layer)


if __name__ == "__main__":
    SIZE = 440
    out = Image.new("RGBA", (SIZE * 2, SIZE * len(sys.argv[3:])), (0, 0, 0, 255))
    for row, name in enumerate(sys.argv[3:]):
        m = load_model(name)
        out.paste(render(m, (0.8, 0.75, -1), SIZE), (0, row * SIZE))      # vorn-links (Betrachter links = +x)
        out.paste(render(m, (-0.8, 0.75, 1), SIZE), (SIZE, row * SIZE))   # hinten-rechts
    out.save(sys.argv[2])
    print("Vorschau:", sys.argv[2])
