"""Neues Design: Kreativ-Energieblock (Texturen + Blockmodell).

Aufruf: python3 design_energy.py <src/main/resources>
Erzeugt models/block/creative_energy_v2.json: Graphit-Rahmen mit vier Eckpfeilern, Glasfenster auf allen
Seiten, dahinter ein leuchtender Energiekern (Magenta–Violett–Blau), oben eine Abdeckung mit Blitzsymbol,
unten ein Sockel mit Anschlussbuchsen.
"""
import math
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/creative_energy_v2_"
MAGENTA = [(70, 10, 60), (130, 24, 110), (190, 50, 170), (235, 90, 215), (255, 160, 240), (255, 225, 250)]


def frame():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=61)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    return img


def base_side():
    """Sockel-Seite: Lüftung links, Energie-Buchse rechts, Akzentstreifen."""
    img = frame()
    vent_slots(img, 3, 6, 15, 24, GRAPHITE, step=2, vertical=True)
    rect(img, 19, 8, 28, 22, GRAPHITE[1])
    rect(img, 21, 10, 26, 20, GRAPHITE[0])
    for y in (12, 15, 18):
        rect(img, 22, y, 25, y, MAGENTA[3])
    accent(img, 2, 29, 28, MAGENTA[3], BLUE[3])
    return img


def inside(poly, x, y):
    """Punkt-in-Polygon (Strahlverfahren)."""
    hit = False
    for (x0, y0), (x1, y1) in zip(poly, poly[1:]):
        if (y0 > y) != (y1 > y) and x < x0 + (y - y0) * (x1 - x0) / (y1 - y0):
            hit = not hit
    return hit


def top():
    """Abdeckung von oben: Blitzsymbol im Kreis."""
    img = frame()
    for y in range(32):
        for x in range(32):
            d = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            if 10 <= d <= 11.5:
                px(img, x, y, mix(MAGENTA[3], BLUE[3], y / 31))
    bolt = [(20, 4), (11, 17), (15.5, 17), (12, 28), (21, 14), (16.5, 14), (20, 4)]
    for y in range(32):
        for x in range(32):
            if inside(bolt, x + 0.5, y + 0.5):
                px(img, x, y, mix(MAGENTA[5], MAGENTA[3], (y - 4) / 24))
    return img


def core():
    """Energiekern: weiches Plasma, oben magenta, unten blau, mit hellen Wellenbändern."""
    img = new()
    for y in range(32):
        for x in range(32):
            c = mix(MAGENTA[3], BLUE[3], y / 31)
            w = math.sin(y * 0.7 + math.sin(x * 0.4) * 1.5)
            c = mix(c, VIOLET[3], 0.35 * (w + 1) / 2)
            if w > 0.85:
                c = mix(c, MAGENTA[5], 0.55)
            px(img, x, y, c)
    return img


def window():
    """Durchsichtiges Fenster: klar (Cutout), nur ein paar Glanzpixel oben links und eine dunkle Fassung am Rand."""
    img = new()
    for y in range(32):
        for x in range(32):
            if x + y in (9, 10, 15) and 2 <= x <= 12:
                px(img, x, y, (205, 215, 235))
    for i in range(32):
        for x, y in ((i, 0), (i, 31), (0, i), (31, i)):
            px(img, x, y, GRAPHITE[0])
    return img


def model():
    t = {"frame": B + "frame", "base": B + "base", "top": B + "top", "core": B + "core", "glass": B + "glass"}
    e = [
        # Sockel und Abdeckung
        with_face(box((0, 0, 0), (16, 3, 16), "#base"), "up", "#frame"),
        with_face(with_face(box((0, 13, 0), (16, 16, 16), "#base"), "up", "#top"), "down", "#frame"),
    ]
    for x, z in ((0, 0), (13, 0), (0, 13), (13, 13)):                        # Eckpfeiler
        e.append(box((x, 3, z), (x + 3, 13, z + 3), "#frame"))
    e += [
        box((4.5, 3, 4.5), (11.5, 13, 11.5), "#core", glow=True),             # Energiekern
        box((4, 5, 4), (12, 5.75, 12), "#frame"), box((4, 10.25, 4), (12, 11, 12), "#frame"),   # Halteringe
        # Glasfenster zwischen den Pfeilern (nur außen sichtbar)
        box((3, 3, 1), (13, 13, 1.01), "#glass", only=("north",)),
        box((3, 3, 14.99), (13, 13, 15), "#glass", only=("south",)),
        box((1, 3, 3), (1.01, 13, 13), "#glass", only=("west",)),
        box((14.99, 3, 3), (15, 13, 13), "#glass", only=("east",)),
    ]
    write_model(RES, "creative_energy_v2", t, e, particle=B + "frame")


save_tex(RES, frame(), "creative_energy_v2_frame")
save_tex(RES, base_side(), "creative_energy_v2_base")
save_tex(RES, top(), "creative_energy_v2_top")
save_tex(RES, core(), "creative_energy_v2_core")
save_tex(RES, window(), "creative_energy_v2_glass")
model()
print("Energie-Entwurf fertig")
