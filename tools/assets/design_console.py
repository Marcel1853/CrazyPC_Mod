"""Entwurf: Server-Steuerung in zwei Formen (Marcels Wahl 22.12.).

Aufruf: python3 design_console.py <src/main/resources>
  console_v2/kvm  – Server-Konsole: Rack mit herausgezogener Konsolenschublade (Tastatur, hochgeklappter Bildschirm
                    mit Server-Kacheln), darüber und darunter Einschübe mit LEDs
  console_v2/holo – Holo-Steuertisch: achteckiger Sockel mit Leuchtring, darüber schwebende Hologramm-Tafeln
"""
import math
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/console_v2_"
RED = [(60, 12, 18), (110, 24, 34), (170, 40, 54), (255, 92, 108), (255, 160, 170), (255, 225, 230)]
AMBER = (255, 184, 77)
CYAN = [(4, 40, 52), (8, 80, 100), (20, 140, 170), (60, 210, 240), (150, 240, 255), (225, 252, 255)]


def side():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=71)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    return img


def trim():
    img = new()
    material(img, 0, 0, 31, 31, ALU, base=3, seed=74)
    return img


def units():
    """Rack-Einschübe von vorn: 1-HE-Blenden mit Griffen, Lüftung und LEDs (4 Reihen)."""
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=1, seed=81)
    for r in range(4):
        y = r * 8
        material(img, 1, y + 1, 30, y + 6, GRAPHITE, base=3, seed=82 + r)
        bevel(img, 1, y + 1, 30, y + 6, GRAPHITE)
        vent_slots(img, 9, y + 2, 22, y + 5, GRAPHITE, step=2, vertical=True)
        rect(img, 2, y + 2, 2, y + 5, ALU[4]); rect(img, 29, y + 2, 29, y + 5, ALU[4])
        led(img, 5, y + 3, GREEN if r != 2 else RED); led(img, 25, y + 3, BLUE)
    return img


def keyboard():
    """Tastatur der Schublade von oben (um 180° gedreht gespeichert, siehe design_console.panel)."""
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=1, seed=83)
    for r in range(4):
        for c in range(13):
            x, y = 2 + c * 2 + (r % 2), 4 + r * 3
            px(img, x, y, ALU[3]); px(img, x, y + 1, ALU[1])
    rect(img, 9, 17, 21, 18, ALU[2])                              # Leertaste
    rect(img, 12, 22, 19, 28, GRAPHITE[2]); bevel(img, 12, 22, 19, 28, GRAPHITE)   # Touchpad
    return img.rotate(180)


def tiles(glow_ramp=BLUE, holo=False):
    """Übersicht als Kacheln: je Server ein Feld mit Statusfarbe und Lastbalken. holo = Lücken durchsichtig."""
    img = new()
    if not holo:
        glass(img, 0, 0, 31, 31)
        rect(img, 1, 1, 30, 3, glow_ramp[1]); rect(img, 2, 2, 12, 2, glow_ramp[5])
    states = (1, 1, 0, 1, 2, 1, 1, 1, 0)
    loads = (0.7, 0.4, 0, 0.9, 0.5, 0.2, 0.6, 0.8, 0)
    for i in range(9):
        x, y = 2 + (i % 3) * 10, (6 if not holo else 2) + (i // 3) * (8 if not holo else 10)
        ramp = (RED, GREEN, (AMBER,) * 6)[states[i]] if not holo else glow_ramp
        c = ramp[3] if states[i] == 1 or holo else (RED[3] if states[i] == 0 else AMBER)
        a = 200 if holo else 255
        for xx in range(x, x + 8):
            px(img, xx, y, c, a); px(img, xx, y + 6, c, a)
        for yy in range(y, y + 7):
            px(img, x, yy, c, a); px(img, x + 7, yy, c, a)
        w = int(5 * loads[i])
        for xx in range(x + 1, x + 1 + w):
            px(img, xx, y + 4, glow_ramp[4], a); px(img, xx, y + 5, glow_ramp[3], a)
        px(img, x + 2, y + 2, c, a); px(img, x + 3, y + 2, c, a)
    return img


def ring():
    """Leuchtring des Holo-Sockels von oben: Kreis aus Licht, innen feines Gitter."""
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=1, seed=84)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            if 12 <= d <= 14:
                px(img, x, y, mix(CYAN[4], CYAN[2], abs(d - 13)))
            elif d < 11 and (x % 4 == 0 or y % 4 == 0):
                px(img, x, y, CYAN[1])
    return img


def kvm():
    t = {"side": B + "side", "trim": B + "trim", "units": B + "units", "kbd": B + "keyboard", "scr": B + "tiles"}
    e = [box((0, 0, 0), (1, 16, 1), "#trim"), box((15, 0, 0), (16, 16, 1), "#trim"),       # Pfosten vorn
         box((0, 0, 15), (1, 16, 16), "#trim"), box((15, 0, 15), (16, 16, 16), "#trim"),     # Pfosten hinten
         box((0, 0, 1), (16, 1, 15), "#side"), box((0, 15, 1), (16, 16, 15), "#side"),       # Boden, Deckel
         box((1, 1, 15), (15, 15, 15.5), "#side"),                                           # Rückwand
         box((1, 1, 1), (15, 1.25, 15), "#side"), box((0.25, 1, 1), (0.75, 15, 15), "#side"),
         box((15.25, 1, 1), (15.75, 15, 15), "#side"),                                       # Seitenbleche
         with_face(box((1, 1, 2), (15, 6, 15), "#side"), "north", "#units", (0, 8, 16, 13)),    # Einschübe unten
         with_face(box((1, 13.25, 2), (15, 15, 15), "#side"), "north", "#units", (0, 0, 16, 1.75)),  # Einschub oben
         with_face(box((1, 6, 1), (15, 6.75, 11), "#trim"), "up", "#kbd", (1, 0, 15, 10)),     # Schublade
         box((1.5, 6.75, 8.5), (14.5, 13, 9.5), "#side"),                                      # Bildschirmdeckel
         box((2, 7.25, 8.45), (14, 12.5, 8.5), "#scr", uv=[0, 0, 16, 16], only=("north",), glow=True),
         box((1, 6, 1), (15, 6.75, 1.5), "#trim")]                                           # Griffleiste
    write_model(RES, "console_v2/kvm", t, e)


def holo():
    t = {"side": B + "side", "trim": B + "trim", "ring": B + "ring", "holo": B + "holo"}
    e = [box((3, 0, 3), (13, 1, 13), "#side"),
         box((2, 1, 4), (14, 4, 12), "#side"), box((4, 1, 2), (12, 4, 14), "#side"),          # achteckiger Sockel
         box((3, 1, 3), (13, 4, 13), "#side"),
         box((2.5, 4, 4.5), (13.5, 4.5, 11.5), "#trim"), box((4.5, 4, 2.5), (11.5, 4.5, 13.5), "#trim"),
         with_face(box((3.5, 4, 3.5), (12.5, 4.6, 12.5), "#trim"), "up", "#ring"),
         box((7, 4.6, 7), (9, 5.6, 9), "#ring", uv=[7, 7, 9, 9], glow=True)]                  # Projektor
    for x0, x1, y0, y1, z in ((2, 14, 6.5, 15.5, 8), (0.5, 4.5, 8, 12, 5), (11.5, 15.5, 8, 12, 5)):
        e.append(box((x0, y0, z), (x1, y1, z + 0.01), "#holo", uv=[0, 0, 16, 16], only=("north", "south"), glow=True))
    write_model(RES, "console_v2/holo", t, e)


save_tex(RES, side(), "console_v2_side")
save_tex(RES, trim(), "console_v2_trim")
save_tex(RES, units(), "console_v2_units")
save_tex(RES, keyboard(), "console_v2_keyboard")
save_tex(RES, tiles(), "console_v2_tiles")
save_tex(RES, tiles(CYAN, holo=True), "console_v2_holo")
save_tex(RES, ring(), "console_v2_ring")
kvm()
holo()
print("Steuerung-Entwürfe fertig")
