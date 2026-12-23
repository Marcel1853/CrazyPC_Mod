"""Entwurf: Kohlegenerator (einfach) – verbrennt Kohle/Holzkohle und erzeugt FE.

Aufruf: python3 design_generator.py <src/main/resources>
Erzeugt models/block/generator_v2/{off,on}.json und Texturen generator_v2_*:
Industriestil passend zu Pumpe und Radiator – blau lackierter Stahlkorpus auf dunklem Sockel, vorn eine
gusseiserne Brennkammertür mit Sichtfenster (im Betrieb Glut und Flammen), darüber Anzeige mit Zeiger und LED.
Oben ein Schornstein mit Hitzeverfärbung und Regenkappe, an den Seiten Kühlrippen, hinten der Stromanschluss
mit Kupferklemmen und Warnstreifen.
"""
import math
import random
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *
from pump_textures import PAINT, YELLOW, hexbolt, cast

RES = sys.argv[1]
B = "crazypc:block/generator_v2_"
IRON = [(16, 16, 18), (28, 28, 31), (42, 41, 44), (58, 56, 58), (80, 77, 78), (110, 106, 104)]
COPPER = [(70, 30, 14), (120, 54, 26), (172, 86, 44), (214, 122, 70), (240, 168, 116), (255, 214, 176)]
FIRE = [(60, 8, 0), (140, 30, 0), (220, 80, 8), (255, 140, 20), (255, 200, 70), (255, 245, 190)]
EMBER = [(30, 10, 6), (60, 20, 10), (90, 30, 14)]


def steel(seed, lo=1, hi=3):
    """Gebürsteter dunkler Stahl."""
    rnd = random.Random(seed)
    img = new()
    for y in range(32):
        row = rnd.uniform(-0.08, 0.08)
        for x in range(32):
            t = 0.55 - 0.3 * y / 31 + row + rnd.uniform(-0.04, 0.04)
            px(img, x, y, mix(GRAPHITE[lo], GRAPHITE[hi + 1], max(0, min(1, t))))
    return img


def body_side():
    """Seitenwand: Lack mit Kühlrippen-Feld, Typenschild, Schrauben in den Ecken."""
    img = new()
    cast(img, PAINT, 501)
    rect(img, 4, 5, 27, 22, PAINT[0])
    for y in range(6, 22):                                           # Kühlrippen waagerecht
        c = PAINT[4] if y % 3 == 0 else PAINT[2] if y % 3 == 1 else PAINT[0]
        rect(img, 5, y, 26, y, c)
    bevel(img, 4, 5, 27, 22, PAINT, inset=True)
    rect(img, 9, 25, 22, 29, ALU[3])                                 # Typenschild
    bevel(img, 9, 25, 22, 29, ALU)
    for y in (26, 28):
        rect(img, 11, y, 20, y, ALU[1])
    bevel(img, 0, 0, 31, 31, PAINT, hi=4)
    for x, y in ((1, 1), (28, 1), (1, 28), (28, 28)):
        hexbolt(img, x, y)
    return img


def base():
    """Sockel: dunkler Stahl mit Warnstreifen."""
    img = steel(502)
    for x in range(32):
        for y in range(8, 24):
            px(img, x, y, YELLOW[3] if ((x + y) // 4) % 2 == 0 else GRAPHITE[0])
    rect(img, 0, 7, 31, 7, GRAPHITE[0])
    rect(img, 0, 24, 31, 24, GRAPHITE[4])
    bevel(img, 0, 0, 31, 31, GRAPHITE, hi=5)
    return img


def top():
    """Deckel: Lack mit Revisionsklappe und Lüftungsschlitzen."""
    img = new()
    cast(img, PAINT, 503)
    rect(img, 3, 3, 15, 28, PAINT[1])
    vent_slots(img, 4, 4, 14, 27, PAINT, step=3)
    bevel(img, 3, 3, 15, 28, PAINT, inset=True)
    bevel(img, 0, 0, 31, 31, PAINT, hi=4)
    for x, y in ((1, 1), (28, 1), (1, 28), (28, 28)):
        hexbolt(img, x, y)
    return img


def front(on):
    """Vorderseite: Gusseisentür der Brennkammer mit Sichtfenster, Scharnier, Riegel; oben Anzeige und LED."""
    rnd = random.Random(504)
    img = new()
    cast(img, PAINT, 505)
    bevel(img, 0, 0, 31, 31, PAINT, hi=4)
    # Anzeigeleiste oben
    rect(img, 3, 2, 28, 8, GRAPHITE[1])
    bevel(img, 3, 2, 28, 8, GRAPHITE, inset=True)
    for i in range(16):                                              # Zeigerinstrument (Halbkreis)
        a = math.pi * i / 15
        x, y = 9 + round(4 * math.cos(a)), 7 - round(4 * math.sin(a))
        px(img, x, y, (230, 230, 220) if i < 11 else (220, 60, 40))
    angle = math.pi * (0.25 if on else 0.95)
    for r in range(4):
        px(img, 9 + round(r * math.cos(angle)), 7 - round(r * math.sin(angle)), (240, 70, 40))
    led(img, 25, 4, GREEN if on else GRAPHITE, on)
    rect(img, 16, 4, 22, 4, ALU[2]); rect(img, 16, 6, 20, 6, ALU[1])  # Beschriftung
    # Tür
    rect(img, 4, 10, 27, 29, IRON[2])
    for y in range(10, 30):
        for x in range(4, 28):
            px(img, x, y, mix(IRON[3], IRON[1], (y - 10) / 19 * 0.8 + rnd.choice((0, 0, 0.1))))
    bevel(img, 4, 10, 27, 29, IRON, hi=5)
    # Sichtfenster
    rect(img, 9, 13, 22, 22, IRON[0])
    for y in range(14, 22):
        for x in range(10, 22):
            if on:
                h = (22 - y) / 8 + rnd.uniform(-0.15, 0.25) - abs(x - 15.5) / 14
                c = FIRE[max(0, min(5, int(h * 5.5)))]
                if y >= 19:
                    c = FIRE[4] if rnd.random() < 0.4 else FIRE[2]   # Glutbett
            else:
                c = EMBER[rnd.randrange(3)] if y >= 19 else GLASS[1]
            px(img, x, y, c)
    for x in range(10, 22, 3):                                       # Rost im Fenster
        rect(img, x, 14, x, 21, IRON[0])
    px(img, 11, 14, (220, 220, 230) if not on else (255, 255, 220), 200)
    bevel(img, 9, 13, 22, 22, IRON, inset=True)
    # Lüftungsschieber unten
    rect(img, 9, 25, 22, 27, IRON[0])
    for x in range(10, 22, 2):
        px(img, x, 26, FIRE[2] if on else IRON[3])
    for x, y in ((5, 11), (24, 11), (5, 26), (24, 26)):
        hexbolt(img, x, y, IRON)
    return img


def chimney():
    """Schornstein: Stahlrohr, oben durch Hitze bläulich-braun angelaufen, Ruß am oberen Rand."""
    img = new()
    temper = [(90, 70, 60), (110, 80, 110), (70, 90, 140)]
    for y in range(32):
        for x in range(32):
            t = 0.75 - abs(x - 12) / 22
            c = mix(ALU[1], ALU[4], max(0, min(1, t)))
            if y < 12:
                c = mix(c, temper[min(2, y // 4)], 0.45 - y * 0.02)
            if y < 3:
                c = mix(c, (20, 18, 18), 0.7)
            px(img, x, y, c)
    for y in (14, 24):                                               # Schellen
        rect(img, 0, y, 31, y + 1, ALU[0])
    return img


def terminal():
    """Rückseite: Anschlusskasten mit Kupferklemmen und Blitz-Warnzeichen."""
    img = body_side()
    rect(img, 6, 6, 25, 25, GRAPHITE[1])
    bevel(img, 6, 6, 25, 25, GRAPHITE, inset=True)
    for x in (9, 18):                                                # zwei Klemmen
        rect(img, x, 9, x + 4, 13, COPPER[2])
        bevel(img, x, 9, x + 4, 13, COPPER)
        px(img, x + 2, 11, COPPER[0])
    for y in range(16, 24):                                          # Warndreieck mit Blitz
        w = (y - 16) // 2
        rect(img, 15 - w, y, 16 + w, y, YELLOW[3])
    for x, y in ((16, 17), (15, 18), (16, 19), (15, 20), (16, 21)):
        px(img, x, y, GRAPHITE[0])
    return img


def copper():
    """Kupferblech gebürstet (Klemmen, Leitungsstutzen)."""
    rnd = random.Random(506)
    img = new()
    for y in range(32):
        r = rnd.uniform(-0.1, 0.1)
        for x in range(32):
            px(img, x, y, ramp(COPPER, 0.6 - 0.35 * y / 31 + r))
    return img


def ramp(rp, t):
    t = max(0.0, min(1.0, t)) * (len(rp) - 1)
    i = min(int(t), len(rp) - 2)
    return mix(rp[i], rp[i + 1], t - i)


def model(on):
    s = "on" if on else "off"
    t = {"side": B + "side", "base": B + "base", "top": B + "top", "front": B + "front" + ("_on" if on else ""),
         "back": B + "back", "chimney": B + "chimney", "copper": B + "copper", "steel": B + "steel"}
    e = [
        box((0, 0, 0), (16, 2, 16), "#base", uv=(0, 8, 16, 9)),                                  # Sockel
        with_face(with_face(box((1, 2, 1), (15, 13, 15), {"*": "#side", "up": "#top", "down": "#steel"}),
                            "north", "#front"), "south", "#back"),                                # Korpus
        box((0.5, 13, 0.5), (15.5, 14, 15.5), "#steel"),                                          # Deckelkante
        with_face(box((1.5, 14, 1.5), (14.5, 14.5, 14.5), "#steel"), "up", "#top"),               # Deckel
        box((10, 14.5, 9), (13, 18, 12), "#chimney", uv=(4, 0, 8, 12)),                           # Schornstein
        box((9.5, 18, 8.5), (13.5, 18.5, 12.5), "#steel"),                                        # Regenkappe
        box((10.75, 18.5, 9.75), (12.25, 19, 11.25), "#steel"),                                   # Kappenhalter
        box((3, 4.5, 0.25), (4, 9.5, 1), "#steel"),                                               # Türscharnier
        box((12, 6.5, 0), (13.5, 7.5, 1), "#copper"),                                             # Riegel
        box((5.1, 8.6, 15), (6.5, 9.8, 15.75), "#copper", uv=(0, 0, 2, 2)),                       # Kupferklemmen hinten
        box((9.3, 8.6, 15), (10.7, 9.8, 15.75), "#copper", uv=(0, 0, 2, 2)),
    ]
    for x0 in (0.25, 15):                                                                        # seitliche Kühlrippen
        for y in (4.5, 6.5, 8.5, 10.5):
            e.append(box((x0, y, 3), (x0 + 0.75, y + 0.75, 13), "#steel"))
    if on:
        e.append(box((10.5, 18.5, 9.5), (12.5, 18.51, 11.5), "#chimney", only=("up",), glow=True, uv=(0, 0, 2, 2)))
    write_model(RES, "generator_v2/" + s, t, e, particle=B + "side")


save_tex(RES, body_side(), "generator_v2_side")
save_tex(RES, base(), "generator_v2_base")
save_tex(RES, top(), "generator_v2_top")
save_tex(RES, front(False), "generator_v2_front")
save_tex(RES, front(True), "generator_v2_front_on")
save_tex(RES, terminal(), "generator_v2_back")
save_tex(RES, chimney(), "generator_v2_chimney")
save_tex(RES, copper(), "generator_v2_copper")
save_tex(RES, steel(507), "generator_v2_steel")
model(False)
model(True)
print("Kohlegenerator-Entwurf fertig")
