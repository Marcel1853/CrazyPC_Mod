"""Neues Design: Tastatur mit Maus und Mauspad in einem Block (Textur + Blockmodelle).

Aufruf: python3 design_keyboard.py <src/main/resources>
Erzeugt models/block/keyboard_v2/{off,on}.json. Der Spieler steht vor der Vorderkante (Norden, z = 0).
Tastatur links und mittig, Maus mit Mauspad rechts (aus Sicht des Spielers; rechts = kleines x).

Sammeltextur keyboard_v2 (32 × 32):
  Zeilen 0–15   Tastenfeld (Oberseite der Tastatur, UV 0,0–16,8; Zeile 0 = Vorderkante)
  Zeilen 16–27  Maus von oben (x 0–7, UV 0,8–4,14)
  Zeilen 16–31  Mauspad (x 8–23, UV 4,8–12,16)
  x 24–31       Gehäusematerial (UV 12,8–16,16)
"""
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/keyboard_v2"


def sheet(on):
    img = new()
    # ---- Tastenfeld (Zeile 0 liegt vorn beim Spieler: dort die Leertaste) ----
    rect(img, 0, 0, 31, 15, GRAPHITE[1])
    if on:                                                   # Hintergrundbeleuchtung schimmert zwischen den Tasten
        for y in range(16):
            for x in range(32):
                px(img, x, y, mix(GRAPHITE[1], mix(BLUE[3], VIOLET[3], x / 31), 0.45))
    key_top, key_lo = GRAPHITE[4], GRAPHITE[2]
    rect(img, 9, 1, 22, 2, key_top)                          # Leertaste
    rect(img, 9, 3, 22, 3, key_lo)
    for x in (2, 5, 25, 28):                                 # Strg/Alt
        rect(img, x, 1, x + 1, 2, key_top)
        rect(img, x, 3, x + 1, 3, key_lo)
    for row in range(3):
        y = 5 + row * 4
        off = (2, 1, 0)[row]
        for col in range(10):
            x = 1 + off + col * 3
            if x + 1 > 30:
                break
            rect(img, x, y, x + 1, y + 1, key_top)
            rect(img, x, y + 2, x + 1, y + 2, key_lo)
    # ---- Maus ----
    rect(img, 0, 16, 7, 27, GRAPHITE[1])
    for y in range(16, 28):
        for x in range(8):
            if (y < 18 or y > 25) and (x == 0 or x == 7):
                continue                                     # abgerundete Ecken
            px(img, x, y, mix(GRAPHITE[4], GRAPHITE[2], (y - 16) / 11))
    rect(img, 3, 16, 4, 20, GRAPHITE[1])                     # Trennung linke/rechte Taste
    px(img, 3, 18, BLUE[4] if on else GRAPHITE[3])           # Mausrad
    px(img, 4, 18, BLUE[3] if on else GRAPHITE[3])
    # ---- Mauspad ----
    rect(img, 8, 16, 23, 31, GRAPHITE[1])
    bevel(img, 8, 16, 23, 31, GRAPHITE)
    if on:
        accent(img, 9, 22, 30, BLUE[3], VIOLET[3])
    # ---- Gehäuse ----
    material(img, 24, 16, 31, 31, GRAPHITE, base=2, seed=31)
    return img


def model(on):
    t = {"sheet": B + ("_on" if on else "")}
    CASE = (12, 8, 16, 16)
    def case(frm, to):
        return box(frm, to, "#sheet", uv=list(CASE))
    e = [
        # Tastatur: flaches Gehäuse, hinten leicht höher
        case((5, 0, 4), (15.5, 0.75, 10.5)),
        case((5, 0.75, 8.5), (15.5, 1.25, 10.5)),
        with_face(case((5.25, 0.75, 4.25), (15.25, 1.0, 8.5)), "up", "#sheet", (0, 0, 16, 5)),       # Tasten vorn
        with_face(case((5.25, 1.25, 8.5), (15.25, 1.5, 10.25)), "up", "#sheet", (0, 5, 16, 8)),     # Tasten hinten
        box((9.75, 0.25, 10.5), (10.25, 0.5, 16), "#sheet", uv=list(CASE)),                         # Kabel nach hinten
        # Mauspad und Maus
        with_face(case((0.5, 0, 3.5), (4.25, 0.15, 10.5)), "up", "#sheet", (4, 8, 12, 16)),
        with_face(case((1.25, 0.15, 5.5), (3.5, 1.0, 8.75)), "up", "#sheet", (0, 14, 4, 8)),   # Maus: Tasten zum Bildschirm hin
    ]
    write_model(RES, "keyboard_v2/" + ("on" if on else "off"), t, e)


for on in (False, True):
    save_tex(RES, sheet(on), "keyboard_v2" + ("_on" if on else ""))
    model(on)
print("Tastatur-Entwurf fertig")


# ---------------------------------------------------------------- Funktastatur (nur als Item, in Blockbench gleich zu öffnen)
def wireless():
    """Eigene Farben: helles Gehäuse, Tasten im Verlauf von Blau nach Violett, Touchfeld rechts, kleine Antenne."""
    img = new()
    rect(img, 0, 0, 31, 15, GRAPHITE[0])
    for row in range(4):                                     # Tasten: Reihe 0 liegt vorn
        y = 1 + row * 4 if row else 1
        for col in range(10):
            x = 1 + col * 3
            if row == 0 and 3 <= col <= 6:
                continue
            c = mix(BLUE[3], VIOLET[3], (x + y) / 45)
            rect(img, x, y, x + 1, y + 1, mix(GRAPHITE[5], c, 0.35))
            rect(img, x, y + 2, x + 1, y + 2, mix(GRAPHITE[1], c, 0.55))
    rect(img, 10, 1, 21, 2, mix(GRAPHITE[5], VIOLET[3], 0.35))
    rect(img, 10, 3, 21, 3, mix(GRAPHITE[1], VIOLET[3], 0.55))
    for x, y in ((13, 5), (10, 9), (13, 9), (16, 9)):        # WASD hervorgehoben
        rect(img, x, y, x + 1, y + 1, BLUE[4])
    rect(img, 0, 16, 11, 31, GRAPHITE[1])                    # Touchfeld
    bevel(img, 0, 16, 11, 31, GRAPHITE)
    accent(img, 1, 10, 30, BLUE[3], VIOLET[3])
    px(img, 9, 18, BLUE[4])
    rect(img, 16, 16, 19, 31, GRAPHITE[2])                   # Antenne mit leuchtender Spitze
    rect(img, 16, 16, 19, 19, VIOLET[4])
    material(img, 20, 16, 31, 31, GRAPHITE, base=4, seed=52)
    return img


def wireless_model():
    import json
    CASE, ANT = [10, 8, 16, 16], [8, 10, 10, 16]
    def case(frm, to):
        return box(frm, to, "#sheet", uv=list(CASE))
    e = [
        with_face(case((3.5, 0, 4), (15.5, 1, 11)), "up", "#sheet", (0, 0, 16, 8)),
        with_face(case((0.5, 0, 4), (3.5, 1, 11)), "up", "#sheet", (0, 8, 6, 16)),
        case((0.5, 0, 11), (15.5, 1.75, 12.5)),
        with_face(box((1, 1.75, 11.25), (2, 5.5, 12.25), "#sheet", uv=ANT), "up", "#sheet", (8, 8, 10, 10)),
        box((1, 5.5, 11.25), (2, 6.5, 12.25), "#sheet", uv=[8, 8, 10, 10]),
    ]
    write_model(RES, "wireless_keyboard", {"sheet": "crazypc:block/wireless_keyboard"}, e)
    p = f"{RES}/assets/crazypc/models/block/wireless_keyboard.json"
    m = json.load(open(p, encoding="utf-8"))
    m["display"] = {
        "gui": {"rotation": [50, 200, 0], "translation": [0, 2.5, 0], "scale": [0.95, 0.95, 0.95]},
        "ground": {"translation": [0, 3, 0], "scale": [0.45, 0.45, 0.45]},
        "fixed": {"rotation": [-90, 0, 0], "translation": [0, 0, -6], "scale": [0.9, 0.9, 0.9]},
        "thirdperson_righthand": {"rotation": [60, 180, 0], "translation": [0, 3, 1], "scale": [0.5, 0.5, 0.5]},
        "firstperson_righthand": {"rotation": [20, 200, 0], "translation": [1, 3.5, 0], "scale": [0.42, 0.42, 0.42]}}
    json.dump(m, open(p, "w", encoding="utf-8"), indent=2, ensure_ascii=False)
    json.dump({"model": {"type": "minecraft:model", "model": "crazypc:block/wireless_keyboard"}}, open(f"{RES}/assets/crazypc/items/wireless_keyboard.json", "w"), indent=2)


save_tex(RES, wireless(), "wireless_keyboard")
wireless_model()
print("Funktastatur fertig")
