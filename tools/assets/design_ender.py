"""Entwurf: Ender-Sender – vierte Funk-Stufe, sendet ins Nether und ins End (und beliebig weit).

Aufruf: python3 design_ender.py <src/main/resources>
Erzeugt models/block/radio_v2/ender[_on].json und Texturen radio_v2_ender_*:
Obsidian-Sockel mit Purpur-Kante, vier Endstab-Säulen, oben ein Ring; in der Mitte schwebt ein Enderauge in einem
violett leuchtenden Feld. Im Betrieb glühen Auge, Feld und die Kristalle in den Ecken.
"""
import math
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/radio_v2_ender_"
OBSIDIAN = [(8, 4, 14), (16, 9, 26), (26, 15, 40), (40, 24, 60), (62, 38, 92), (96, 64, 140)]
PURPUR = [(70, 40, 74), (110, 66, 114), (150, 96, 152), (180, 124, 180), (206, 156, 206), (232, 200, 232)]
EYE = [(6, 40, 34), (12, 80, 66), (24, 130, 104), (60, 190, 150), (140, 236, 200), (220, 255, 240)]


def obsidian():
    img = new()
    material(img, 0, 0, 31, 31, OBSIDIAN, base=1, seed=95, streak=False)
    for i in range(18):
        x, y = (i * 29 + 7) % 31, (i * 47 + 3) % 31
        px(img, x, y, OBSIDIAN[4] if i % 3 else VIOLET[3])
    bevel(img, 0, 0, 31, 31, OBSIDIAN)
    return img


def purpur():
    img = new()
    material(img, 0, 0, 31, 31, PURPUR, base=3, seed=96, streak=False)
    for y in (0, 16):
        rect(img, 0, y, 31, y, PURPUR[1])
    for x in (0, 16):
        rect(img, x, 0, x, 31, PURPUR[1])
    bevel(img, 0, 0, 31, 31, PURPUR)
    return img


def front(on):
    """Sockel vorn: Obsidian mit eingelassenem Enderzeichen (leuchtet im Betrieb) und Statusleiste."""
    img = obsidian()
    c = EYE[3] if on else OBSIDIAN[3]
    for i in range(6):                                    # Raute als Enderzeichen
        rect(img, 15 - i, 6 + i, 16 + i, 6 + i, c)
        rect(img, 15 - i, 17 - i, 16 + i, 17 - i, c)
    rect(img, 13, 10, 18, 13, EYE[5] if on else OBSIDIAN[1])
    for i in range(5):
        led(img, 8 + i * 4, 24, VIOLET if on else GRAPHITE, on)
    return img


def endrod():
    img = new()
    for y in range(32):
        for x in range(32):
            px(img, x, y, mix((255, 255, 255), (214, 206, 232), abs(x - 15.5) / 16))
    return img


def eye(on):
    img = new()
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5) / 16
            c = mix(EYE[5 if on else 3], EYE[1], min(1, d))
            if d < 0.28:
                c = (8, 14, 12)                          # Pupille
            elif d < 0.36:
                c = EYE[4] if on else EYE[2]
            px(img, x, y, c)
    return img


def field(on):
    """Leuchtendes Feld um das Auge: violett gesprenkelt wie ein Endportal, halb durchsichtig."""
    img = new()
    for y in range(32):
        for x in range(32):
            n = (x * 7 + y * 13 + (x * y) % 11) % 17
            a = (110 if on else 45) if n < 6 else (40 if on else 12)
            px(img, x, y, VIOLET[4] if n < 3 else VIOLET[2], a)
    return img


def crystal(on):
    img = new()
    material(img, 0, 0, 31, 31, VIOLET if on else PURPUR, base=3, seed=97, streak=False)
    for i in range(0, 32, 5):
        rect(img, i, 0, i, 31, (255, 255, 255) if on else PURPUR[4])
    return img


def model(on):
    s = "_on" if on else ""
    t = {"obsidian": B + "obsidian", "purpur": B + "purpur", "front": B + "front" + s, "rod": B + "rod",
         "eye": B + "eye" + s, "field": B + "field" + s, "crystal": B + "crystal" + s}
    e = [
        with_face(box((0, 0, 0), (16, 3, 16), "#obsidian"), "north", "#front"),        # Sockel
        box((1, 3, 1), (15, 4, 15), "#purpur"),                                         # Purpur-Kante
        with_face(box((3, 4, 3), (13, 5, 13), "#obsidian"), "north", "#obsidian"),      # Stufe
        box((2, 14, 2), (14, 15, 14), "#purpur"),                                       # Ring oben
        box((4, 15, 4), (12, 15.5, 12), "#obsidian"),
        box((7.25, 15.5, 7.25), (8.75, 17.5, 8.75), "#rod", glow=True),                 # Spitze
    ]
    for x in (1.5, 13):                                                                 # Endstab-Säulen
        for z in (1.5, 13):
            e += [box((x + 0.25, 4, z + 0.25), (x + 1.25, 14, z + 1.25), "#rod", glow=on),
                  box((x - 0.25, 4, z - 0.25), (x + 1.75, 5, z + 1.75), "#purpur"),
                  box((x, 5.5, z), (x + 1.5, 7, z + 1.5), "#crystal", glow=on)]          # Kristall-Fassung
    e += [box((5, 6, 5), (11, 13, 11), "#field", glow=on),                     # Feld um das Auge
          box((6, 7.5, 6), (10, 11.5, 10), "#eye", glow=on),                           # Enderauge
          box((7.5, 5, 7.5), (8.5, 6, 8.5), "#rod", glow=on),                           # Strahl unten
          box((7.5, 13, 7.5), (8.5, 14, 8.5), "#rod", glow=on)]                         # Strahl oben
    write_model(RES, "radio_v2/ender" + s, t, e, particle=B + "obsidian")


save_tex(RES, obsidian(), "radio_v2_ender_obsidian")
save_tex(RES, purpur(), "radio_v2_ender_purpur")
save_tex(RES, endrod(), "radio_v2_ender_rod")
for on in (False, True):
    s = "_on" if on else ""
    save_tex(RES, front(on), "radio_v2_ender_front" + s)
    save_tex(RES, eye(on), "radio_v2_ender_eye" + s)
    save_tex(RES, field(on), "radio_v2_ender_field" + s)
    save_tex(RES, crystal(on), "radio_v2_ender_crystal" + s)
    model(on)
print("Ender-Sender fertig")
