"""Neues Design: Radiator im Industriestil passend zur Pumpe (Texturen + Blockmodelle).

Aufruf: python3 design_radiator.py <src/main/resources>
Erzeugt models/block/radiator_v2/{off,on}.json, dazu off_prev, off_next und off_both für lange Radiatoren (verbunden nach Westen, Osten, beidseitig):
  Stahlrahmen mit Eckpfosten und Schrauben, Lamellenblock (Alu) vorn und hinten sichtbar,
  oben zwei große Lüfter hinter Schutzgittern (im Betrieb: verwischte Flügel, leuchtende Nabe),
  seitlich blau lackierte Wasserkästen mit Flansch-Stutzen (blau Zulauf, rot Rücklauf), Typenschild.
"""
import math
import random
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *
from pump_textures import PAINT, YELLOW, cast, chips, hexbolt, tex_steel, tex_flange

RES = sys.argv[1]
B = "crazypc:block/radiator_v2_"
RED = [(70, 14, 18), (120, 26, 32), (180, 44, 52), (230, 72, 80), (250, 140, 146), (255, 210, 212)]


def tex_fins():
    """Lamellen: dichte senkrechte Alu-Rippen mit Licht links, Schatten rechts, dahinter dunkle Rohre quer."""
    img = new()
    rnd = random.Random(101)
    for y in range(32):
        tube = y % 8 in (3, 4)
        for x in range(32):
            k = x % 3
            c = (ALU[4], ALU[2], ALU[0])[k]
            if tube and k == 2:
                c = PAINT[1]
            c = mix(c, ALU[1], y / 70)
            if rnd.random() < 0.04:
                c = mix(c, (110, 100, 80), 0.35)                              # etwas Staub
            px(img, x, y, c)
    return img


def tex_frame():
    img = tex_steel()
    for x, y in ((2, 2), (27, 2), (2, 27), (27, 27)):
        hexbolt(img, x, y)
    return img


def tex_tank():
    img = new()
    cast(img, PAINT, 102)
    bevel(img, 0, 0, 31, 31, PAINT)
    chips(img, 103, 4)
    for y in (2, 14, 27):
        hexbolt(img, 2, y); hexbolt(img, 27, y)
    rect(img, 9, 3, 22, 12, ALU[3]); bevel(img, 9, 3, 22, 12, ALU)           # Typenschild oben
    rect(img, 11, 5, 14, 7, PAINT[3])
    for y, w in ((5, 6), (8, 10), (10, 8)):
        rect(img, 16 if y == 5 else 11, y, (16 if y == 5 else 11) + w - 1, y, GRAPHITE[2])
    return img


def tex_fan(on):
    """Lüfter von oben: Schutzgitter (Ringe + Kreuz), Flügel bzw. Wischbild im Betrieb, Nabe."""
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=1, seed=104)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            a = math.atan2(y + 0.5 - 16, x + 0.5 - 16)
            if d > 15:
                continue
            if on:
                c = mix(GRAPHITE[2], GRAPHITE[4], 0.5 + 0.5 * math.sin(a * 2 + d * 0.3))
            else:
                c = GRAPHITE[4] if math.cos(a * 5 + d * 0.18) > 0.35 else GRAPHITE[0]
            if d < 4:
                c = mix(BLUE[3], BLUE[5], (4 - d) / 4) if on else GRAPHITE[3]
            if int(d) in (6, 10, 14) or (abs(x - 15.5) < 0.6 or abs(y - 15.5) < 0.6) and d > 4:
                c = ALU[3]                                                    # Gitter
            px(img, x, y, c)
    for x, y in ((1, 1), (28, 1), (1, 28), (28, 28)):
        hexbolt(img, x, y)
    return img


def tex_solid(ramp, base=3, seed=105):
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=base, seed=seed)
    return img


def model(on, prev=False, nxt=False):
    """prev/nxt: Dort geht der Radiator im Nachbarblock weiter – ohne Wasserkasten, Pfosten und Stutzen."""
    t = {"fins": B + "fins", "frame": B + "frame", "tank": B + "tank", "fan": B + "fan" + ("_on" if on else ""),
         "flange": B + "flange", "blue": B + "blue", "red": B + "red", "dark": B + "dark"}
    e = [
        box((0, 0, 0), (16, 1.5, 16), "#frame"),                                              # Sockelrahmen
        with_face(box((0, 13, 0), (16, 14, 16), "#frame"), "up", "#dark"),                    # Deckelrahmen
        box((0 if prev else 3, 1.5, 0.5), (16 if nxt else 13, 13, 15.5), "#fins",
            only=[s for s in ("north", "south", "west", "east", "up", "down") if not (s == "west" and prev or s == "east" and nxt)]),                                         # Lamellenblock
    ]
    if not prev:                                                                             # Wasserkästen links/rechts
        e.append(box((0.5, 1.5, 0.5), (3, 13, 15.5), "#tank"))
    if not nxt:
        e.append(box((13, 1.5, 0.5), (15.5, 13, 15.5), "#tank"))
    for x in [0] * (not prev) + [14.5] * (not nxt):                                                                      # Eckpfosten
        for z in (0, 14.5):
            e.append(box((x, 1.5, z), (x + 1.5, 13, z + 1.5), "#frame"))
    for cz in (4, 12):                                                                       # zwei Lüfter oben
        e += [with_face(box((3.25, 14, cz - 3.75), (12.75, 15.25, cz + 3.75), "#dark"), "up", "#fan"),
              box((3, 15.25, cz - 4), (13, 15.5, cz - 3.5), "#frame"),
              box((3, 15.25, cz + 3.5), (13, 15.5, cz + 4), "#frame")]
    # Stutzen mit Flansch an den Wasserkästen: Zulauf blau (West), Rücklauf rot (Ost)
    for x0, x1, fx0, fx1, col, side in ((-0.0, 0.5, -0.5, 0.0, "#blue", "west"), (15.5, 16, 16, 16.5, "#red", "east")):
        if side == "west" and prev or side == "east" and nxt:
            continue
        e += [box((x0, 3.5, 6.5), (x1, 6.5, 9.5), col),
              with_face(box((fx0, 3, 6), (fx1, 7, 10), "#frame"), side, "#flange")]
    write_model(RES, "radiator_v2/" + ("on" if on else "off") + {(0, 0): "", (1, 0): "_prev", (0, 1): "_next", (1, 1): "_both"}[prev, nxt], t, e, particle=B + "frame")


save_tex(RES, tex_fins(), "radiator_v2_fins")
save_tex(RES, tex_frame(), "radiator_v2_frame")
save_tex(RES, tex_tank(), "radiator_v2_tank")
save_tex(RES, tex_flange(), "radiator_v2_flange")
save_tex(RES, tex_solid(BLUE), "radiator_v2_blue")
save_tex(RES, tex_solid(RED), "radiator_v2_red")
save_tex(RES, tex_solid(GRAPHITE, base=1), "radiator_v2_dark")
for on in (False, True):
    save_tex(RES, tex_fan(on), "radiator_v2_fan" + ("_on" if on else ""))
    model(on)
for p, n in ((True, False), (False, True), (True, True)):
    model(False, p, n)
print("Radiator-Entwurf fertig")
