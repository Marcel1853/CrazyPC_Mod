"""Neues Design: Lautsprecher als Regalbox und Subwoofer mit Bassregler (Texturen + Blockmodelle).

Aufruf: python3 design_speaker.py <src/main/resources>
Erzeugt models/block/speaker_v2.json und subwoofer_v2.json. Die Vorderseite (10 × 13,5 Einheiten) nutzt die ganze 32 × 32-Textur;
weil das Verhältnis nicht quadratisch ist, werden die Lautsprecher als Ellipsen gezeichnet (wirken im Modell rund).
"""
import math
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/speaker_v2_"
SX, SY = 32 / 10, 32 / 13.5          # Pixel pro Einheit auf der Vorderseite


def driver(img, cx, cy, r, cone, aspect=SY / SX):
    """Rundes Chassis: Sicke (hell), Membran mit radialem Verlauf, Staubkappe in der Mitte."""
    ry = r * aspect
    for y in range(32):
        for x in range(32):
            d = math.hypot((x + 0.5 - cx) / r, (y + 0.5 - cy) / ry)
            if d > 1:
                continue
            if d > 0.86:
                c = GRAPHITE[0]                                   # Spalt zum Gehäuse
            elif d > 0.74:
                c = mix(GRAPHITE[4], GRAPHITE[2], (y - cy + ry) / (2 * ry))   # Sicke mit Licht von oben
            elif d > 0.3:
                c = mix(cone[1], cone[3], (1 - d) * 0.9)          # Membran
            else:
                c = mix(cone[3], cone[4], (0.3 - d) * 3)          # Staubkappe
            px(img, x, y, c)


def front():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=51)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    driver(img, 16, 7, 5.5, ALU)                                  # Hochtöner (Alu)
    driver(img, 16, 19.5, 12, GRAPHITE)                           # Tieftöner
    rect(img, 9, 29, 22, 29, GRAPHITE[0])                         # Bassreflex-Schlitz
    rect(img, 9, 30, 22, 30, GRAPHITE[4])
    px(img, 27, 2, BLUE[4]); px(img, 28, 2, BLUE[3])              # Betriebs-LED
    return img


def side():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=52)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    accent(img, 2, 29, 28, BLUE[3], VIOLET[3])
    return img


def model():
    t = {"front": B + "front", "side": B + "side"}
    e = [
        box((3.5, 0, 4.5), (5, 0.5, 6), "#side"), box((11, 0, 4.5), (12.5, 0.5, 6), "#side"),     # Füße
        box((3.5, 0, 10), (5, 0.5, 11.5), "#side"), box((11, 0, 10), (12.5, 0.5, 11.5), "#side"),
        with_face(box((3, 0.5, 4), (13, 14, 12), "#side"), "north", "#front"),                    # Gehäuse
        box((3.25, 14, 4.25), (12.75, 14.25, 11.75), "#side"),                                    # Deckelkante
        box((7.4, 5.1, 3.7), (8.6, 6.0, 4), "#side", uv=[0, 0, 2, 2]),                            # Staubkappe Tieftöner
    ]
    write_model(RES, "speaker_v2", t, e)


# ---------------- Subwoofer ----------------
# Würfelförmiges Gehäuse 13 × 11,5 Einheiten vorn, großer Tieftöner, zwei Bassreflex-Rohre,
# oben ein Drehregler für den Bass mit Leuchtring (Stellung später per Blockzustand / Lua).

def sub_front():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=53)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    driver(img, 15, 15, 12.5, GRAPHITE, aspect=(32 / 11.5) / (32 / 13))
    for cx in (3, 28):                                            # Bassreflex-Rohre in den unteren Ecken
        for y in range(26, 31):
            for x in range(cx - 2, cx + 2):
                if math.hypot(x + 0.5 - cx, (y + 0.5 - 28.5) * 1.1) <= 2:
                    px(img, x, y, GRAPHITE[0])
    px(img, 28, 2, VIOLET[4]); px(img, 29, 2, VIOLET[3])          # Betriebs-LED
    return img


def knob():
    """Drehregler von oben: Leuchtring (Skala) und Knopf mit Markierung."""
    img = new()
    for y in range(32):
        for x in range(32):
            d = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            ang = math.degrees(math.atan2(x + 0.5 - 16, -(y + 0.5 - 16))) % 360
            if d <= 9:
                px(img, x, y, mix(ALU[4], ALU[2], (y + x) / 40))  # Knopf
            elif d <= 13 and 220 <= ang or d <= 13 and ang <= 140:
                lit = ang >= 220 or ang <= 60                      # Bass etwa auf 70 %
                px(img, x, y, mix(VIOLET[3], BLUE[3], ang / 360) if lit else GRAPHITE[2])
            else:
                px(img, x, y, GRAPHITE[1])
    rect(img, 15, 8, 16, 13, GRAPHITE[0])                         # Markierung
    return img


def sub_model():
    t = {"front": B + "sub_front", "side": B + "side", "knob": B + "knob"}
    e = [
        box((2, 0, 2), (3.5, 0.5, 3.5), "#side"), box((12.5, 0, 2), (14, 0.5, 3.5), "#side"),
        box((2, 0, 12.5), (3.5, 0.5, 14), "#side"), box((12.5, 0, 12.5), (14, 0.5, 14), "#side"),
        with_face(box((1.5, 0.5, 1.5), (14.5, 12, 14.5), "#side"), "north", "#front"),
        box((1.75, 12, 1.75), (14.25, 12.25, 14.25), "#side"),
        with_face(box((5, 12.25, 5), (11, 12.4, 11), "#side"), "up", "#knob"),          # Skala mit Leuchtring
        # Knopf: zwei gekreuzte Quader wirken rund, oben gebürstetes Alu, dazu eine Markierung
        box((6.6, 12.4, 7.2), (9.4, 13.6, 8.8), "#knob", uv=[7, 7, 9, 9]),
        box((7.2, 12.4, 6.6), (8.8, 13.6, 9.4), "#knob", uv=[7, 7, 9, 9]),
        box((7.85, 13.6, 6.7), (8.15, 13.65, 8), "#knob", uv=[7.5, 4.5, 8, 6], only=("up",)),
    ]
    write_model(RES, "subwoofer_v2", t, e)


save_tex(RES, sub_front(), "speaker_v2_sub_front")
save_tex(RES, knob(), "speaker_v2_knob")
sub_model()
save_tex(RES, front(), "speaker_v2_front")
save_tex(RES, side(), "speaker_v2_side")
model()
print("Lautsprecher-Entwurf fertig")
