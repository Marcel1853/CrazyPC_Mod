"""Neues Design: Computer als All-in-One-PC mit eingebautem Bildschirm (Texturen + Blockmodelle).

Aufruf: python3 design_computer.py <src/main/resources>
Erzeugt models/block/computer_v2/{off,on}.json (All-in-One). Zusätzlich liegt der erste Entwurf – ein Tower mit
offener Glasseite – als computer_v2/tower_{off,on}.json bereit (z. B. für einen späteren Server/Workstation-Block).
"""
import math
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
P = "computer_v2_"
B = "crazypc:block/" + P


# ============================ Texturen ============================

def case():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=21)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    return img


def mesh(on):
    """Vorderseite: Lochblech, oben eine Statusleiste, unten Einschaltknopf."""
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=1, seed=22, streak=False)
    for y in range(7, 30, 2):
        for x in range(3 + (y // 2) % 2, 29, 2):
            px(img, x, y, GRAPHITE[0])
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    rect(img, 3, 2, 28, 4, GRAPHITE[0])                         # Statusleiste
    if on:
        accent(img, 4, 27, 3, BLUE[4], VIOLET[4])
    else:
        rect(img, 4, 3, 27, 3, GRAPHITE[2])
    return img


def button(on):
    img = new()
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5)
            if d < 15:
                c = mix(GRAPHITE[4], GRAPHITE[1], (x + y) / 62)
                if 7 < d < 10:
                    c = BLUE[4] if on else GRAPHITE[0]
                px(img, x, y, c)
            else:
                px(img, x, y, GRAPHITE[1])
    return img


def pcb():
    img = new()
    material(img, 0, 0, 31, 31, [(14, 40, 34), (20, 56, 46), (28, 72, 58), (38, 90, 72), (52, 112, 90), (72, 140, 112)],
             base=2, seed=23, streak=False)
    for y in range(3, 32, 6):
        rect(img, 0, y, 31, y, (26, 70, 56))
    for x in range(5, 32, 7):
        rect(img, x, 0, x, 31, (24, 64, 52))
        px(img, x, 9 + x % 11, (200, 160, 70))
    return img


def fins():
    img = new()
    for x in range(32):
        rect(img, x, 0, x, 31, ALU[4] if x % 2 == 0 else ALU[1])
    rect(img, 0, 0, 31, 0, ALU[5])
    return img


def gpu(on):
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=24)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    if on:
        accent(img, 2, 29, 28, VIOLET[4], BLUE[4])
    else:
        rect(img, 2, 28, 29, 28, GRAPHITE[1])
    return img


def fan(on):
    """Lüfter von vorn: Rahmen, Flügel, im Betrieb leuchtender Ring."""
    img = new()
    rect(img, 0, 0, 31, 31, GRAPHITE[1])
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5)
            a = math.atan2(y - 15.5, x - 15.5)
            if 12 <= d < 14:
                px(img, x, y, BLUE[3] if on else GRAPHITE[3])
            elif 4 <= d < 12:
                px(img, x, y, mix(GRAPHITE[1], GRAPHITE[4], (math.sin(a * 7 + d * 0.35) + 1) / 2))
            elif d < 4:
                px(img, x, y, GRAPHITE[3])
    return img


def ram():
    img = new()
    rect(img, 0, 0, 31, 31, GRAPHITE[2])
    rect(img, 0, 0, 31, 3, BLUE[3])
    rect(img, 0, 4, 31, 4, GRAPHITE[4])
    return img


def shroud():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=25)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    rect(img, 4, 14, 27, 17, GRAPHITE[1])
    accent(img, 6, 25, 15, BLUE[3], VIOLET[3])
    return img


def vent():
    img = case()
    for y in range(5, 28, 3):
        for x in range(5, 27, 3):
            rect(img, x, y, x + 1, y + 1, GRAPHITE[0])
    return img


# ============================ Modell ============================

def model(on):
    t = {k: B + k for k in ("case", "pcb", "fins", "ram", "shroud", "vent", "glow")}
    t.update({"mesh": B + ("mesh_on" if on else "mesh"), "button": B + ("button_on" if on else "button"),
              "gpu": B + ("gpu_on" if on else "gpu"), "fan": B + ("fan_on" if on else "fan")})
    e = [
        # Gehäuse (Breite 14, Höhe 15, Füße)
        box((1, 0.5, 0.5), (15, 1.5, 15.5), "#case"),                                   # Boden
        with_face(box((1, 14.5, 0.5), (15, 15.5, 15.5), "#case"), "up", "#vent"),        # Deckel mit Lüftung
        with_face(box((1, 1.5, 14.5), (15, 14.5, 15.5), "#case"), "south", "#vent"),    # Rückwand
        box((1, 1.5, 0.5), (2, 14.5, 14.5), "#case"),                                   # rechte Wand (geschlossen)
        box((14, 1.5, 0.5), (15, 14.5, 1.5), "#case"),                                  # Glasseite: vorderer Pfosten
        box((14, 1.5, 13.5), (15, 14.5, 14.5), "#case"),                                # Glasseite: hinterer Pfosten
        with_face(box((2, 1.5, 0.25), (14, 14.5, 1.5), "#case"), "north", "#mesh"),     # Mesh-Front
        with_face(box((6.75, 2.25, -0.25), (9.25, 4.75, 0.25), "#case"), "north", "#button"),   # Einschaltknopf
        # Innenleben (Mainboard an der rechten Wand, Teile ragen Richtung Glasseite)
        with_face(box((2, 4, 1.5), (2.5, 14.5, 14.5), "#pcb"), "east", "#pcb"),        # Mainboard
        with_face(box((2, 1.5, 1.5), (14, 4, 14.5), "#case"), "east", "#shroud"),       # Netzteil-Abdeckung
        box((2.5, 9.5, 5.5), (8, 13.25, 9.5), "#fins"),                                 # CPU-Kühler (Turm)
        with_face(box((8, 9.25, 5.25), (8.75, 13.5, 9.75), "#case"), "east", "#fan", (0, 0, 16, 16)),  # Kühler-Lüfter
        with_face(box((2.5, 8.75, 10.5), (5.5, 13.75, 11), "#ram"), "east", "#ram"),   # RAM 1
        with_face(box((2.5, 8.75, 11.75), (5.5, 13.75, 12.25), "#ram"), "east", "#ram"),  # RAM 2
        with_face(box((2.5, 5.25, 2.5), (11, 7.25, 12.75), "#gpu"), "east", "#gpu"),    # Grafikkarte
        with_face(box((2.5, 9, 13.5), (7, 13.5, 14.5), "#case"), "north", "#fan"),      # Hecklüfter
    ]
    if on:   # Leuchtteile: Statusleiste vorn, RGB an Grafikkarte, RAM und Lüftern, Lichtleiste innen oben
        e += [
            with_face(box((2, 13, 0.24), (14, 14, 0.25), "#mesh", only=("north",), glow=True), "north", "#mesh", (1, 1, 15, 2.5)),
            box((11, 5.5, 2.75), (11.05, 5.9, 12.5), "#glow", only=("east",), glow=True),      # Grafikkarte
            box((2.5, 13.75, 10.5), (5.5, 13.8, 11), "#glow", only=("up",), glow=True),        # RAM 1
            box((2.5, 13.75, 11.75), (5.5, 13.8, 12.25), "#glow", only=("up",), glow=True),    # RAM 2
            with_face(box((8.75, 9.25, 5.25), (8.8, 13.5, 9.75), "#fan", only=("east",), glow=True), "east", "#fan"),
            box((2.5, 14.4, 2), (13.5, 14.45, 13.5), "#glow", only=("down",), glow=True),      # Lichtleiste unter dem Deckel
        ]
    write_model(RES, "computer_v2/tower_" + ("on" if on else "off"), t, e, B + "case")


# ============================ All-in-One ============================

def desktop():
    """Bildschirm im Betrieb (64 × 64): CrazyOS-Desktop mit Leiste, App-Symbolen und einem Fenster."""
    img = new(64)
    for y in range(64):
        for x in range(64):
            px(img, x, y, mix((22, 40, 86), (52, 30, 96), (x + y) / 126))
    rect(img, 0, 0, 63, 4, (14, 18, 30))                          # obere Leiste
    accent(img, 2, 10, 2, BLUE[4], VIOLET[4])
    rect(img, 54, 1, 61, 3, (90, 100, 124))                       # Uhr
    for i, c in enumerate((BLUE[3], GREEN[3], VIOLET[3], (255, 184, 77))):   # App-Symbole
        rect(img, 4, 9 + i * 10, 10, 15 + i * 10, c)
        rect(img, 4, 9 + i * 10, 10, 9 + i * 10, mix(c, (255, 255, 255), 0.4))
    rect(img, 18, 12, 58, 50, (16, 20, 32))                       # Fenster (Terminal)
    rect(img, 18, 12, 58, 15, (36, 42, 58))
    for i, (w, c) in enumerate(((26, (220, 226, 236)), (18, GREEN[3]), (30, (150, 160, 180)), (12, BLUE[4]))):
        rect(img, 21, 19 + i * 5, 21 + w, 20 + i * 5, c)
    rect(img, 21, 40, 23, 41, (220, 226, 236))                     # Cursor
    return img


def screen_off():
    img = new(64)
    glass(img, 0, 0, 63, 63, GLASS, glare=0.08)
    return img


def logo(on):
    img = new()
    rect(img, 0, 0, 31, 31, GRAPHITE[2])
    for y in range(32):
        for x in range(32):
            if math.hypot(x - 15.5, y - 15.5) < 12:
                px(img, x, y, mix(BLUE[4], VIOLET[4], x / 31) if on else GRAPHITE[4])
    return img


def aio(on, mon="monitor_v2", name=""):
    """All-in-One = einzelner Monitor (Rahmen, Glas, Standfuß aus design_monitor.py) mit eingebauter Technik:
    Bildschirm zeigt im Betrieb den Desktop, hinten ein tieferes Technik-Gehäuse mit Lüftung und Leuchtstreifen."""
    import json, os
    base = os.path.join(RES, "assets/crazypc/models/block", mon)
    single = json.load(open(os.path.join(base, "single.json"), encoding="utf-8"))
    stand = json.load(open(os.path.join(base, "stand.json"), encoding="utf-8"))
    t = {k: v for k, v in single["textures"].items() if k != "particle"}
    t.update({"vent": B + "vent", "glow": B + "glow", "screen": B + ("desktop" if on else "screen_off")})
    e = []
    for el in single["elements"]:
        if el["from"] == [2, 2, 3.5]:          # Gehäusebuckel des Monitors → größeres Technik-Gehäuse
            continue
        if el["from"] == [5.5, 6, 6]:          # Halterung sitzt jetzt am Technik-Gehäuse
            el = box((5.5, 6, 8), (10.5, 12, 9.5), "#plain")
        if el["faces"].get("north", {}).get("texture") == "#screen":
            el = with_face(box(el["from"], el["to"], "#screen", only=("north",), glow=on), "north", "#screen")
        e.append(el)
    e.append(with_face(box((1.5, 1.5, 3.5), (14.5, 14.5, 8), "#plain"), "south", "#hump"))   # Technik-Gehäuse (Lüftung wie beim Monitor)
    for el in stand["elements"]:               # Standfuß: Hals bis an das tiefere Gehäuse
        if el["from"][2] == 8:
            el = dict(el, **{"from": [7, 1.25, 8], "to": [9, 9, 9.5]})
        e.append(el)
    if on:
        e.append(box((2.5, 2.25, 8), (13.5, 2.75, 8.05), "#glow", only=("south",), glow=True))   # Leuchtstreifen hinten
    write_model(RES, "computer_v2/" + name + ("on" if on else "off"), t, e, "crazypc:block/" + mon + "_bezel")


save_tex(RES, case(), P + "case")
save_tex(RES, vent(), P + "vent")
save_tex(RES, pcb(), P + "pcb")
save_tex(RES, fins(), P + "fins")
save_tex(RES, ram(), P + "ram")
save_tex(RES, shroud(), P + "shroud")
glow = new()
for y in range(32):
    for x in range(32):
        px(glow, x, y, mix(BLUE[4], VIOLET[4], x / 31))
save_tex(RES, glow, P + "glow")
for on in (False, True):
    sfx = "_on" if on else ""
    save_tex(RES, mesh(on), P + "mesh" + sfx)
    save_tex(RES, button(on), P + "button" + sfx)
    save_tex(RES, gpu(on), P + "gpu" + sfx)
    save_tex(RES, fan(on), P + "fan" + sfx)
    model(on)
    save_tex(RES, logo(on), P + "logo" + sfx)
    aio(on)
    aio(on, "advanced_monitor_v2", "advanced_")         # Advanced All-in-One: Aluminium wie der Advanced Monitor
save_tex(RES, desktop(), P + "desktop")
save_tex(RES, screen_off(), P + "screen_off")
print("Computer-Entwurf fertig")
