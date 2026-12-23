"""Pixel-Art-Hilfen für den neuen CrazyPC-Stil.

Regeln: feste Farbrampen (dunkel → hell), Licht immer von oben links, Kanten oben/links hell,
unten/rechts dunkel, Vertiefungen umgekehrt. Kein wildes Rauschen – nur feine, gleichmäßige Struktur.
"""
import math
import random
from PIL import Image

# ---- Farbrampen (je 6 Stufen, 0 = dunkelste) ----
GRAPHITE = [(9, 11, 15), (17, 20, 27), (26, 30, 39), (37, 42, 54), (53, 60, 76), (78, 88, 108)]
ALU = [(58, 63, 74), (86, 93, 106), (116, 124, 139), (148, 156, 170), (182, 189, 201), (216, 221, 230)]
BLUE = [(14, 44, 82), (24, 78, 140), (40, 120, 204), (61, 169, 252), (130, 205, 255), (210, 238, 255)]
VIOLET = [(40, 26, 84), (70, 48, 150), (106, 80, 220), (139, 108, 255), (184, 164, 255), (226, 218, 255)]
GREEN = [(10, 50, 34), (20, 92, 62), (34, 150, 100), (61, 220, 151), (150, 240, 200), (220, 255, 238)]
GLASS = [(5, 7, 11), (9, 12, 18), (14, 18, 27), (20, 26, 38), (30, 38, 54), (46, 58, 80)]


def new(size=32, color=(0, 0, 0, 0)):
    return Image.new("RGBA", (size, size), color)


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def px(img, x, y, c, a=255):
    if 0 <= x < img.size[0] and 0 <= y < img.size[1]:
        img.putpixel((x, y), (*c[:3], a))


def get(img, x, y):
    return img.getpixel((x, y))[:3]


def rect(img, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px(img, x, y, c)


def shade(img, x, y, t):
    """Pixel aufhellen (t > 0) oder abdunkeln (t < 0), t in −1..1."""
    if 0 <= x < img.size[0] and 0 <= y < img.size[1]:
        c = get(img, x, y)
        px(img, x, y, mix(c, (255, 255, 255), t) if t > 0 else mix(c, (0, 0, 0), -t))


def material(img, x0, y0, x1, y1, ramp, base=2, seed=1, streak=True):
    """Gebürstete Fläche: Grundton aus der Rampe, feine waagerechte Striche (nur ±1 Stufe gemischt)."""
    rnd = random.Random(seed)
    for y in range(y0, y1 + 1):
        row = rnd.choice((-0.12, 0, 0, 0.1)) if streak else 0
        for x in range(x0, x1 + 1):
            t = row + rnd.choice((0, 0, 0, 0.06, -0.06))
            c = ramp[base]
            px(img, x, y, mix(c, ramp[base + 1], t) if t > 0 else mix(c, ramp[base - 1], -t))


def bevel(img, x0, y0, x1, y1, ramp, hi=4, lo=0, inset=False):
    """Kantenlicht: oben/links hell, unten/rechts dunkel (bei inset umgekehrt)."""
    a, b = (ramp[lo], ramp[hi]) if inset else (ramp[hi], ramp[lo])
    rect(img, x0, y0, x1, y0, a)
    rect(img, x0, y0, x0, y1, mix(a, ramp[2], 0.35))
    rect(img, x0, y1, x1, y1, b)
    rect(img, x1, y0, x1, y1, mix(b, ramp[2], 0.2))


def screw(img, x, y, ramp=ALU):
    """2 × 2-Schraube mit Glanz oben links."""
    px(img, x, y, ramp[4]); px(img, x + 1, y, ramp[2])
    px(img, x, y + 1, ramp[2]); px(img, x + 1, y + 1, ramp[0])


def vent_slots(img, x0, y0, x1, y1, ramp, step=2, vertical=False):
    """Lüftungsschlitze: dunkler Schlitz, darunter/rechts heller Grat."""
    if vertical:
        for x in range(x0, x1 + 1, step):
            rect(img, x, y0, x, y1, ramp[0])
            if x + 1 <= x1:
                rect(img, x + 1, y0, x + 1, y1, ramp[4])
    else:
        for y in range(y0, y1 + 1, step):
            rect(img, x0, y, x1, y, ramp[0])
            if y + 1 <= y1:
                rect(img, x0, y + 1, x1, y + 1, ramp[4])


def glass(img, x0, y0, x1, y1, ramp=GLASS, glare=0.10):
    """Bildschirmglas: Verlauf nach unten dunkler, weicher Schräg-Glanz oben links, Innenschatten oben."""
    h, w = y1 - y0, x1 - x0
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            t = (y - y0) / max(1, h)
            c = mix(ramp[3], ramp[1], t)
            d = ((x - x0) + (y - y0) * 1.6) / max(1, w)          # schräger Glanzstreifen
            if 0.35 < d < 0.62:
                c = mix(c, (255, 255, 255), glare * math.sin((d - 0.35) / 0.27 * math.pi))
            px(img, x, y, c)
    rect(img, x0, y0, x1, y0, ramp[0])
    rect(img, x0, y0, x0, y1, ramp[0])


def led(img, x, y, ramp, on=True):
    px(img, x, y, ramp[5] if on else GRAPHITE[2])


def accent(img, x0, x1, y, c0=BLUE[3], c1=VIOLET[3]):
    for x in range(x0, x1 + 1):
        px(img, x, y, mix(c0, c1, (x - x0) / max(1, x1 - x0)))
