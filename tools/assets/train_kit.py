"""Aussehen der beiden Loks in der Formsprache des Roboters: Schiefergrau, violette Linie, Bildschirm mit dunklem Rand,
helle Module an den Seiten, Pfeil auf dem Dach. Statt eines Gesichts zeigt der Bildschirm Fahrtpfeile. Benutzt von design_train.py.

Große Flächen haben eigene Texturen mit 2 Pixeln je Einheit auf 64 × 64; „hull“ ist das Gehäuse ohne Kante für kleine Teile.
"""
import random

from PIL import Image

from model_kit import box, with_face

HULL = [(98, 106, 121), (95, 102, 117), (92, 99, 114)]
LIGHT, SHADE, LINE = (143, 151, 167), (60, 66, 78), (139, 108, 255)
RIM, GLASS_OFF, VENT = (12, 14, 20), (6, 9, 16), (35, 39, 48)
SKY = [(27, 29, 74), (38, 32, 88), (51, 37, 102)]          # Bildschirm von CrazyOS
ARROW = [(200, 240, 255), (127, 214, 255), (66, 140, 190)]


def rect(img, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            img.putpixel((x, y), (*c, 255))


def hull(w, h, size=64, edge=True):
    img = Image.new("RGBA", (size, size))
    noise = random.Random(w * 100 + h)
    for y in range(h):
        for x in range(w):
            img.putpixel((x, y), (*HULL[noise.choice((0, 1, 1, 1, 2))], 255))
    if edge:
        rect(img, 0, 0, w - 1, 0, LIGHT); rect(img, 0, 0, 0, h - 1, LIGHT)
        rect(img, 0, h - 1, w - 1, h - 1, SHADE); rect(img, w - 1, 0, w - 1, h - 1, SHADE)
    return img


def line(img, x0, x1, y):
    rect(img, x0, y, x1, y, LINE)


def bay(img, x0, y0, x1, y1):
    """Versenkte Klappe wie an der Seite des Roboters, mit Lüftungsschlitzen."""
    rect(img, x0, y0, x1, y1, SHADE); rect(img, x1, y0, x1, y1, LIGHT); rect(img, x0, y1, x1, y1, LIGHT)
    rect(img, x0 + 1, y0 + 1, x1 - 1, y1 - 1, VENT)
    for y in range(y0 + 2, y1 - 1, 3):
        rect(img, x0 + 2, y, x1 - 2, y, SHADE)


def side(w, h, flap=None):
    img = hull(w, h)
    line(img, 0, w - 1, h - 4)
    if flap:
        bay(img, *flap)
    return img


def back(w, h):
    img = hull(w, h)
    for x0 in (3, w - 9):
        for i in range(0, 6, 2):
            rect(img, x0 + i, 3, x0 + i, h - 7, VENT); rect(img, x0 + i + 1, 3, x0 + i + 1, h - 7, LIGHT)
    line(img, 0, w - 1, h - 4)
    return img


def top(w, h, inset=2):
    """Dach mit vertiefter Platte und Pfeil nach vorn."""
    img = hull(w, h)
    a, b = inset, inset + 1
    rect(img, a, a, w - 1 - a, a, SHADE); rect(img, a, a, a, h - 1 - a, SHADE)
    rect(img, w - 1 - a, a, w - 1 - a, h - 1 - a, LIGHT); rect(img, a, h - 1 - a, w - 1 - a, h - 1 - a, LIGHT)
    m = w // 2
    for i in range(4):
        rect(img, m - 1 - i, b + 2 + i, m + i, b + 2 + i, LINE)
    rect(img, m - 1, b + 6, m, b + 14, LINE)
    return img


def front(w, h):
    img = hull(w, h)
    line(img, 3, w - 4, h - 2)
    return img


def display(on, w=22, h=14):
    """Bildschirm: zwei Fahrtpfeile, aus bleibt nur ein Lichtreflex."""
    img = Image.new("RGBA", (32, 32))
    rect(img, 0, 0, w - 1, h - 1, RIM)
    for y in range(1, h - 1):
        rect(img, 1, y, w - 2, y, SKY[(y - 1) * 3 // (h - 2)] if on else GLASS_OFF)
    m = w // 2
    if not on:
        for i in range(5):
            rect(img, 3 + i, 7 - i, 4 + i, 7 - i, (22, 27, 38))
        return img
    for n, y0 in enumerate((2, 6)):
        for i in range(5):
            for x in (m - 1 - i, m + i):
                rect(img, x, y0 + i, x, min(h - 2, y0 + i + 1), ARROW[n])
    return img


def flat(c):
    return Image.new("RGBA", (32, 32), (*c, 255))


def textures():
    return {"hull": hull(32, 32, 32, False), "auto_side": side(44, 19, (27, 3, 39, 12)), "auto_back": back(26, 19), "auto_top": top(26, 44), "auto_front": front(27, 20),
            "seat_side": side(34, 16, (22, 3, 31, 10)), "seat_back": back(27, 16), "seat_front": front(24, 17),
            "display": display(False), "display_on": display(True), "head": flat((58, 74, 92)), "head_on": flat((226, 246, 255))}


def uv(w, h):
    """Textur mit 64 Pixeln: vier Pixel je UV-Einheit."""
    return (0, 0, w / 4, h / 4)


def panel(frm, to, **faces):
    """Gehäuseteil: benannte Seiten bekommen ihre große Textur, der Rest „hull“. Wert = (Textur, Breite, Höhe) in Pixeln."""
    e = box(frm, to, "#hull", uv=[0, 0, 16, 16])
    for s, f in e["faces"].items():
        d = [b - a for a, b in zip(frm, to)]
        w, h = {"north": (d[0], d[1]), "south": (d[0], d[1]), "east": (d[2], d[1]), "west": (d[2], d[1])}.get(s, (d[0], d[2]))
        f["uv"] = [0, 0, min(16, w), min(16, h)]
    for s, (tex, w, h) in faces.items():
        a = uv(w, h)
        with_face(e, s, tex, (a[2], 0, 0, a[3]) if s == "east" else a)   # gespiegelt, damit die Klappe auf beiden Seiten hinten sitzt
    return e


def screen(x0, y0, z, on):
    """Bildschirm 11 × 7 vor der Front."""
    return with_face(box((x0, y0, z - 0.15), (x0 + 11, y0 + 7, z), "#dark", uv=[0, 0, 11, 1], glow=on), "north", "#display", (0, 0, 11, 7))


def module(east, y, z, label):
    """Helles Steckmodul wie am Roboter, 6 × 6, mit Aufschrift nach außen."""
    x = (14.5, 15.7) if east else (0.3, 1.5)
    return with_face(box((x[0], y, z), (x[1], y + 6, z + 6), "#module"), "east" if east else "west", label)


def lights(on):
    """Scheinwerfer vorn und Rücklichter hinten im Rahmen."""
    e = []
    for x in (2, 11):
        e += [box((x, 3, -4.75), (x + 3, 4.75, -4.25), "#head", glow=on), box((x, 3.25, 20.25), (x + 3, 4.5, 20.5), "#tail", glow=on)]
    return e


def chassis():
    """Rahmen, Räder und Stromabnehmer beider Loks."""
    e = [box((1.25, 3, -4.25), (14.75, 5.5, 20.25), "#dark", uv=[0, 0, 16, 3]),
         box((5.5, 2.5, -5), (10.5, 5, -4.25), "#steel", uv=[0, 0, 5, 3]), box((5.5, 2.5, 20.25), (10.5, 5, 21), "#steel", uv=[0, 0, 5, 3])]
    for z in (-2.5, 12.5):
        for x in (2.25, 12.75):
            e.append(box((x, 0, z), (x + 1, 5, z + 5), {"west": "#wheel", "east": "#wheel", "*": "#steel"}, uv=[0, 0, 16, 16]))
        e.append(box((3.25, 2, z + 2), (12.75, 3, z + 3), "#dark", uv=[0, 0, 10, 1]))
    for x in (0.5, 14):
        e += [box((x, 1.25, 6), (x + 1.5, 3.5, 10), "#dark", uv=[0, 0, 4, 3]), box((x + 0.25, 0.75, 6.5), (x + 1.25, 1.25, 9.5), "#copper")]
    return e


def antenna(x, y, z, h, on):
    return [box((x - 0.3, y, z - 0.3), (x + 0.3, y + h, z + 0.3), "#steel", uv=[0, 0, 1, 4]), box((x - 0.6, y + h, z - 0.6), (x + 0.6, y + h + 1.2, z + 0.6), "#glow" if on else "#head", uv=[0, 0, 2, 2], glow=on)]


def automatic(on):
    """Automatik-Lok: langer Roboter auf Rädern."""
    wall = ("#auto_side", 44, 19)
    return chassis() + lights(on) + [
        panel((1.5, 5.5, -2.5), (14.5, 15, 19.5), east=wall, west=wall, south=("#auto_back", 26, 19), up=("#auto_top", 26, 44)),
        panel((1.25, 5.5, -3.75), (14.75, 15.5, -2.5), north=("#auto_front", 27, 20)), screen(2.5, 7.5, -3.75, on),
        module(True, 7.75, 1.5, "#battery"), module(False, 7.75, 1.5, "#battery")] + antenna(12, 15, 17, 3, on)


def locomotive(on):
    """Lok mit Sitz: derselbe Kasten, oben offen."""
    wall = ("#seat_side", 34, 16)
    e = chassis() + lights(on) + [
        panel((2, 5.5, -2.5), (14, 13.5, 3)), panel((1.75, 5.5, -3.75), (14.25, 14, -2.5), north=("#seat_front", 24, 17)), screen(2.5, 6.25, -3.75, on),
        panel((1.5, 5.5, 3), (2.5, 13.5, 20), west=wall, east=wall), panel((13.5, 5.5, 3), (14.5, 13.5, 20), west=wall, east=wall),
        panel((2.5, 5.5, 3), (13.5, 14.5, 4)), panel((2.5, 5.5, 19), (13.5, 13.5, 20), south=("#seat_back", 27, 16)),
        box((2.5, 5.5, 4), (13.5, 6, 19), "#dark", uv=[0, 0, 11, 15]),
        with_face(box((4, 14.5, 3), (12, 17, 4), "#dark"), "south", "#screen"),
        box((3.5, 6, 13), (12.5, 8, 18), "#seat"), box((3.5, 8, 17), (12.5, 16, 18.5), "#seat"),
        module(True, 6.5, 5, "#battery"), module(False, 6.5, 5, "#battery")]
    if on:
        for q in e:
            if any(f["texture"] == "#screen" for f in q["faces"].values()):
                q["light_emission"] = 15
    return e + antenna(12.75, 13.5, 19.5, 5, on)


def refs(on, own, robot="crazypc:block/robot/"):
    s = "_on" if on else ""
    return {**{n: own + n for n in ("hull", "auto_side", "auto_back", "auto_top", "auto_front", "seat_side", "seat_back", "seat_front", "wheel", "copper", "seat")},
            **{n: own + n + s for n in ("display", "head", "tail", "screen")},
            **{n: robot + n for n in ("dark", "steel", "module", "glow")}, "battery": robot + "module_battery"}
