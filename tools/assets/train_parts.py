"""Bausteine für das Aussehen der Loks (train_looks.py) und die Entwürfe (entwurf_zuege.py, entwurf_zuege_2.py)."""
from PIL import Image

import train_kit as k
from model_kit import box, with_face

GLASS = [(24, 30, 58), (40, 52, 96), (127, 214, 255)]
own = {}


def tex(img):
    """Merkt sich eine Textur und gibt ihren Namen zurück."""
    for n, i in own.items():
        if i.tobytes() == img.tobytes():
            return "#" + n
    own[f"e{len(own)}"] = img
    return f"#e{len(own) - 1}"


def part(frm, to, **draw):
    """Gehäuseteil mit Kanten auf jeder Seite; draw: Seite → Funktion(Bild, Breite, Höhe) malt etwas darauf."""
    d = [b - a for a, b in zip(frm, to)]
    e = box(frm, to, "#hull")
    for s, (a, b) in {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}.items():
        w, h = max(1, round(d[a] * 2)), max(1, round(d[b] * 2))
        img = k.hull(w, h, edge=min(w, h) > 3)
        fn = draw.get(s) or (draw.get("sides") if s in ("east", "west") else None)
        if fn:
            fn(img, w, h)
        u = k.uv(w, h)
        with_face(e, s, tex(img), (u[2], 0, 0, u[3]) if s == "east" else u)
    return e


def window(img, x0, y0, x1, y1):
    k.rect(img, x0, y0, x1, y1, k.RIM); k.rect(img, x0 + 1, y0 + 1, x1 - 1, y1 - 1, GLASS[0])
    for i in range(min(4, y1 - y0 - 2)):
        if x0 + 2 + i < x1:
            k.rect(img, x0 + 2 + i, y1 - 2 - i, x0 + 2 + i, y1 - 2 - i, GLASS[1])


def stripe(img, w, h):
    k.line(img, 0, w - 1, h - 4)


def roof_arrow(img, w, h):
    m = w // 2
    for i in range(4):
        k.rect(img, m - 1 - i, 4 + i, m + i, 4 + i, k.LINE)
    k.rect(img, m - 1, 8, m, 14, k.LINE)


def glow(frm, to, t="#head"):
    return box(frm, to, t, uv=[0, 0, 2, 2], glow=True)


def module(x0, x1, y, z, label="#battery"):
    return with_face(with_face(box((x0, y, z), (x1, y + 6, z + 6), "#module"), "east", label), "west", label)


def screen(z, x0=2.5, y0=7, w=11, h=7, back=False):
    """Bildschirm mit Fahrtpfeilen vorn oder hinten."""
    e = box((x0, y0, z), (x0 + w, y0 + h, z + 0.15), "#dark", uv=[0, 0, 11, 1], glow=True)
    return with_face(e, "south" if back else "north", "#display", (0, 0, 11, 7))


def pantograph(z, y):
    """Stromabnehmer: Raute aus kleinen Stufen, oben die Schleifleiste."""
    e = [box((5, y, z - 3.5), (11, y + 0.75, z + 3.5), "#dark", uv=[0, 0, 6, 7])]
    for i in range(5):
        for a in (-1, 1):          # die Stufen überlappen, sonst sieht es aus wie eine Kette
            d = 0.4 + abs(i - 2) * -1.1 + 2.6
            for x in (5.5, 10):
                e.append(box((x, y + 0.75 + i * 1.1, z + a * d - 0.75), (x + 0.5, y + 1.95 + i * 1.1, z + a * d + 0.75), "#steel", uv=[0, 0, 1, 2]))
    return e + [box((2.5, y + 6.2, z - 1.4), (13.5, y + 6.8, z - 0.5), "#copper"), box((2.5, y + 6.2, z + 0.5), (13.5, y + 6.8, z + 1.4), "#copper")]


def louvres(img, w, h):
    for x in range(8, w - 12, 9):
        k.bay(img, x, 3, x + 6, h - 8)
    stripe(img, w, h)


def layers(z0, z1, rows, **draw):
    """Runder Querschnitt aus Lagen: (halbe Breite, von, bis)."""
    return [part((8 - r, a, z0), (8 + r, b, z1), **(draw if r == max(q[0] for q in rows) else {})) for r, a, b in rows]


def tail_bar(x0, x1, y, z):
    return box((x0, y, z), (x1, y + 0.7, z + 0.15), "#tail", glow=True)


def sheet(size=512):
    """Alle Texturen aus „own“ auf einem Blatt: (Bild, Name → Ecke in Pixeln)."""
    img, at, x, y, row = Image.new("RGBA", (size, size)), {}, 0, 0, 0
    for n, i in sorted(own.items(), key=lambda q: -q[1].getbbox()[3]):
        _, _, w, h = i.getbbox()
        if x + w > size:
            x, y, row = 0, y + row + 1, 0
        assert y + h <= size, "Blatt zu klein"
        img.paste(i.crop((0, 0, w, h)), (x, y))
        at[n] = (x, y)
        x, row = x + w + 1, max(row, h)
    return img, at


def on_sheet(elements, at, size=512):
    """Lenkt die Seiten mit eigener Textur auf das Blatt um."""
    for e in elements:
        for f in e["faces"].values():
            if f["texture"][1:] in at:
                x, y = at[f["texture"][1:]]
                f["uv"] = [((x, y)[i % 2] + v * 4) * 16 / size for i, v in enumerate(f["uv"])]
                f["texture"] = "#sheet"
    return elements
