"""Entwurf: Radio für Musik – modernes Tischradio.

Aufruf: python3 design_music_radio.py <src/main/resources>
  music_radio/off – Gehäuse aus Graphit mit Alu-Front: links Lautsprechergitter, rechts Frequenzskala, zwei Drehknöpfe,
                 hinten eine Teleskopantenne
  music_radio/on  – wie off, Skala und Anzeige leuchten bernsteinfarben
"""
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/music_radio_"
AMBER = [(70, 36, 6), (130, 70, 10), (200, 120, 30), (255, 179, 71), (255, 214, 140), (255, 240, 210)]


def case():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=91)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    return img


def front():
    """Vorderseite (genutzt: Pixel 3–28 × 7–24): Lautsprechergitter links, Skalenfeld rechts."""
    img = new()
    material(img, 0, 0, 31, 31, ALU, base=3, seed=92)
    bevel(img, 3, 7, 28, 24, ALU)
    rect(img, 5, 9, 15, 22, GRAPHITE[1]); bevel(img, 5, 9, 15, 22, GRAPHITE, inset=True)   # Gittermulde
    for y in range(10, 22, 2):
        for x in range(6 + (y // 2) % 2, 15, 2):
            px(img, x, y, ALU[2])
    rect(img, 17, 9, 27, 13, GRAPHITE[0]); bevel(img, 17, 9, 27, 13, GRAPHITE, inset=True)  # Skalenfenster (Glas darüber)
    rect(img, 17, 16, 27, 22, ALU[2]); bevel(img, 17, 16, 27, 22, ALU, inset=True)          # Knopfplatte
    accent(img, 5, 27, 24, AMBER[2], AMBER[3])
    return img


def scale(on):
    """Frequenzskala: Striche, Zahlenmarken und Zeiger; on = leuchtet."""
    img = new()
    bg = AMBER[1] if on else GRAPHITE[1]
    rect(img, 0, 0, 31, 31, bg)
    if on:
        for y in range(32):
            for x in range(32):
                shade(img, x, y, 0.12 - 0.25 * abs(y - 16) / 16)
    tick = AMBER[5] if on else GRAPHITE[4]
    for x in range(2, 31, 3):
        h = 8 if x % 9 == 2 else 4
        rect(img, x, 6, x, 6 + h, tick)
    for x in (2, 11, 20, 29):
        rect(img, x - 1, 20, x + 1, 22, tick)
    rect(img, 18, 2, 19, 29, (255, 80, 60) if on else (110, 40, 36))   # Zeiger
    return img


def knob():
    img = new()
    material(img, 0, 0, 31, 31, ALU, base=4, seed=93)
    bevel(img, 0, 0, 31, 31, ALU)
    for y in range(0, 32, 4):
        rect(img, 0, y, 31, y, ALU[2])   # Riffelung
    return img


def model(on):
    t = {"case": B + "case", "front": B + "front", "knob": B + "knob", "scale": B + ("scale_on" if on else "scale")}
    e = [box((2.5, 0, 5), (4.5, 0.5, 11), "#case"), box((11.5, 0, 5), (13.5, 0.5, 11), "#case"),          # Füße
         with_face(box((1.5, 0.5, 4), (14.5, 9.5, 12), "#case"), "north", "#front", (1.5, 3.5, 14.5, 12.5)),
         box((2.5, 6.5, 3.95), (7.5, 8.5, 4), "#scale", uv=[0, 4, 16, 12], only=("north",), glow=on),   # Skala
         box((2.75, 2.75, 3.2), (4.25, 4.25, 4), "#knob"), box((5.75, 2.75, 3.2), (7.25, 4.25, 4), "#knob"),        # Knöpfe
         box((3.25, 9.5, 10), (4, 16, 10.75), "#knob"), box((3, 15.5, 9.75), (4.25, 16, 11), "#knob"),   # Antenne
         box((1.5, 9.5, 5), (14.5, 9.75, 11), "#case")]                                                # Deckelkante
    write_model(RES, "music_radio/" + ("on" if on else "off"), t, e)


save_tex(RES, case(), "music_radio_case")
save_tex(RES, front(), "music_radio_front")
save_tex(RES, scale(False), "music_radio_scale")
save_tex(RES, scale(True), "music_radio_scale_on")
save_tex(RES, knob(), "music_radio_knob")
model(False)
model(True)
print("Radio-Entwurf fertig")
