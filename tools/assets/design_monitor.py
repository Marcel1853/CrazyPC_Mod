"""Neues Design: Monitor und erweiterter Monitor (Texturen + Blockmodell-Teile).

Aufruf: python3 design_monitor.py <src/main/resources>
Normaler Monitor: Graphit-Rahmen, grüne LED. Erweiterter Monitor: Aluminium-Rahmen, blaue LED und Akzent.

Monitore lassen sich zu einem großen Bildschirm zusammenstecken. Damit innen keine Balken stehen, besteht das
Modell aus Teilen, die der Blockzustand je nach Lage im Verbund ein- oder ausblendet:
  core            Glas in der Mitte, Rückwand, Gehäusebuckel, Halterung (immer)
  bar_<seite>     Rahmenleiste, wenn auf dieser Seite der Rand des Verbunds ist
  cap_<a>_<b>     Rahmenecke (vorn und hinten) an einer senkrechten Leiste, wenn dort oben/unten kein Rand ist
  glass_<seite>   Glasstreifen und Kabelstück bis an die Blockkante, wenn dort kein Rand ist
  glass_<a>_<b>   Glasecke, wenn an beiden Seiten kein Rand ist
  led             Betriebs-LED (nur unten rechts im Verbund)
  stand           kleiner Standfuß (Zubehör, frei wählbar)
Seiten aus Sicht des Betrachters: links = großes x (Nordseite: u = 16 − x).
"""
import json
import os
import sys

from pixel import *

RES = sys.argv[1]
TEX = os.path.join(RES, "assets/crazypc/textures/block")
MOD = os.path.join(RES, "assets/crazypc/models/block")
SIDES = ("north", "south", "east", "west", "up", "down")


def save(img, name):
    img.save(os.path.join(TEX, name + ".png"))


# ============================ Texturen ============================

def bezel(ramp):
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=2, seed=3)
    rect(img, 0, 0, 31, 0, ramp[4])                  # Lichtkante oben
    rect(img, 0, 31, 31, 31, ramp[0])                # Schattenkante unten
    return img


def screen():
    """Glas ohne Glanz und Verlauf, damit es im Verbund nahtlos weiterläuft."""
    img = new()
    material(img, 0, 0, 31, 31, GLASS, base=2, seed=5, streak=False)
    return img


def back(ramp):
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=2, seed=7)
    bevel(img, 0, 0, 31, 31, ramp)
    for x, y in ((2, 2), (28, 2), (2, 28), (28, 28)):
        screw(img, x, y, ALU)
    return img


def hump(ramp, acc):
    """Gehäusebuckel hinten: Lüftung links und rechts, Akzent unten."""
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=2, seed=9)
    bevel(img, 0, 0, 31, 31, ramp)
    vent_slots(img, 3, 4, 9, 26, ramp, step=2, vertical=True)
    vent_slots(img, 22, 4, 28, 26, ramp, step=2, vertical=True)
    accent(img, 11, 20, 28, acc[3], acc[2])
    return img


def plain(ramp, seed=11):
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=2, seed=seed)
    return img


def led_tex(acc):
    img = new()
    rect(img, 0, 0, 31, 31, acc[3])
    rect(img, 8, 8, 23, 23, acc[5])
    return img


# ============================ Modellteile ============================

def box(frm, to, tex, uv=None, only=None, glow=False):
    faces = {}
    for s in only or SIDES:
        faces[s] = {"texture": tex}
        if uv:
            faces[s]["uv"] = uv
    e = {"from": list(frm), "to": list(to), "faces": faces}
    if glow:
        e["light_emission"] = 15
        e["shade"] = False
    return e


def with_face(e, side, tex):
    """Eine Seite mit eigener Textur über die ganze Fläche."""
    e["faces"][side] = {"texture": tex, "uv": [0, 0, 16, 16]}
    return e


def seam(e):
    """Stück an einer Naht: Ausschnitt aus der Texturmitte, ohne Licht- und Schattenkante."""
    (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
    for s, f in e["faces"].items():
        w = z1 - z0 if s in ("east", "west") else x1 - x0
        h = z1 - z0 if s in ("up", "down") else y1 - y0
        f["uv"] = [5, 7, 5 + w, 7 + h]
    return e


G0, G1 = 0.5, 2          # Glas: vertieft von z = 0,5 bis 2
N = ("north",)


def frame_parts(w):
    """Rahmen- und Glasteile für Rahmenbreite w (Pixel). Seiten aus Sicht des Betrachters (links = großes x)."""
    a, b = w, 16 - w
    return {
        "bar_top": [box((0, b, 0), (16, 16, 2), "#bezel")],
        "bar_bottom": [box((0, 0, 0), (16, a, 2), "#bezel")],
        "bar_left": [box((b, a, 0), (16, b, 2), "#bezel")],
        "bar_right": [box((0, a, 0), (a, b, 2), "#bezel")],
        "cap_left_top": [seam(box((b, b, 0), (16, 16, 2), "#bezel")), seam(box((15, 15, 4), (16, 16, 5.5), "#bezel"))],
        "cap_left_bottom": [seam(box((b, 0, 0), (16, a, 2), "#bezel")), seam(box((15, 0, 4), (16, 1, 5.5), "#bezel"))],
        "cap_right_top": [seam(box((0, b, 0), (a, 16, 2), "#bezel")), seam(box((0, 15, 4), (1, 16, 5.5), "#bezel"))],
        "cap_right_bottom": [seam(box((0, 0, 0), (a, a, 2), "#bezel")), seam(box((0, 0, 4), (1, 1, 5.5), "#bezel"))],
        "glass_center": [box((a, a, G0), (b, b, G1), "#screen", only=N)],
        "glass_top": [box((a, b, G0), (b, 16, G1), "#screen", only=N), box((7.5, 15, 4), (8.5, 16, 5), "#cable")],
        "glass_bottom": [box((a, 0, G0), (b, a, G1), "#screen", only=N), box((7.5, 0, 4), (8.5, 1, 5), "#cable")],
        "glass_left": [box((b, a, G0), (16, b, G1), "#screen", only=N), box((15, 3.5, 4), (16, 4.5, 5), "#cable")],
        "glass_right": [box((0, a, G0), (a, b, G1), "#screen", only=N), box((0, 3.5, 4), (1, 4.5, 5), "#cable")],
        "glass_left_top": [box((b, b, G0), (16, 16, G1), "#screen", only=N)],
        "glass_left_bottom": [box((b, 0, G0), (16, a, G1), "#screen", only=N)],
        "glass_right_top": [box((0, b, G0), (a, 16, G1), "#screen", only=N)],
        "glass_right_bottom": [box((0, 0, G0), (a, a, G1), "#screen", only=N)],
        "led": [box((w + 0.75, w * 0.3, -0.01), (w + 1.5, w * 0.7, 0), "#led", only=N, glow=True)],
    }


STAND = [
    box((4.5, 0, 4), (11.5, 0.75, 12.5), "#plain"),       # Fußplatte hinter dem Bildschirm
    box((5.5, 0.75, 5), (10.5, 1.25, 11.5), "#bezel"),    # Auflage
    box((7, 1.25, 8), (9, 9, 9.5), "#bezel"),             # Hals bis zur Halterung
]

# Einzelner Monitor: Rahmen 1 Pixel ringsum, Gehäusebuckel mit Halterung
SINGLE_BACK = [
    with_face(box((0, 0, 2), (16, 16, 3.5), "#plain"), "south", "#back"),
    with_face(box((2, 2, 3.5), (14, 14, 6), "#plain"), "south", "#hump"),
    box((5.5, 6, 6), (10.5, 12, 8), "#plain"),
]

# Erweiterbarer Monitor: glatte Rückwand, die nahtlos an die Nachbarn anschließt, dazu durchgehende Kabel
# (waagerecht und senkrecht) mit Verteilerkasten an jeder Kreuzung; am Außenrand eine Rückwand-Kante.
EXT_BACK = {
    "back": [
        with_face(box((0, 0, 2), (16, 16, 4), "#plain"), "south", "#wall"),
        box((1, 3.5, 4), (15, 4.5, 5), "#cable"),                     # waagerechtes Kabel (bis zum Nachbarn: glass_<seite>)
        box((7.5, 1, 4), (8.5, 15, 5), "#cable"),                     # senkrechtes Kabel
        with_face(box((6, 2.5, 4), (10, 5.5, 5.75), "#plain"), "south", "#junction"),
    ],
    "rim_top": [box((0, 15, 4), (16, 16, 5.5), "#bezel")],
    "rim_bottom": [box((0, 0, 4), (16, 1, 5.5), "#bezel")],
    "rim_left": [box((15, 1, 4), (16, 15, 5.5), "#bezel")],
    "rim_right": [box((0, 1, 4), (1, 15, 5.5), "#bezel")],
    # Fuß für große Bildschirme: an die Rückwand geschraubte Platte, flacher Fuß nach hinten, zwei Rippen
    "stand": [
        with_face(box((4, 0.75, 4), (12, 7, 5.25), "#bezel"), "south", "#junction"),   # Wandplatte
        box((2.5, 0, 4), (13.5, 0.75, 13), "#plain"),                                  # Fußplatte
        box((3.5, 0.75, 5.25), (12.5, 1.25, 12), "#bezel"),                            # Auflage
        box((4.75, 1.25, 5.25), (6.25, 5, 7.5), "#bezel"),                             # Rippe links, gestuft
        box((4.75, 1.25, 7.5), (6.25, 3, 10), "#bezel"),
        box((9.75, 1.25, 5.25), (11.25, 5, 7.5), "#bezel"),                            # Rippe rechts, gestuft
        box((9.75, 1.25, 7.5), (11.25, 3, 10), "#bezel"),
    ],
}


def write(prefix, sub, name, elements):
    B = "crazypc:block/"
    tex = {k: B + prefix + "_" + k for k in ("bezel", "screen", "plain", "hump", "back", "led", "wall", "cable", "junction")}
    tex["particle"] = tex["bezel"]
    d = os.path.join(MOD, prefix, sub)
    os.makedirs(d, exist_ok=True)
    with open(os.path.join(d, name + ".json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:block/block", "textures": tex, "elements": elements}, f, indent=2)


def write_parts(prefix):
    one = frame_parts(1)
    single = (one["bar_top"] + one["bar_bottom"] + one["bar_left"] + one["bar_right"] + one["glass_center"]
              + one["led"] + SINGLE_BACK)
    write(prefix, "", "single", single)
    write(prefix, "", "stand", STAND)
    for name, el in {**frame_parts(1), **EXT_BACK}.items():   # Rahmen 1 px wie beim Einzelmonitor (passt zum Bildschirmrand im Renderer)
        write(prefix, "ext", name, el)


def wall(ramp):
    """Rückwand der erweiterbaren Monitore – nahtlos kachelbar (keine Kanten), waagerechte Lüftungsreihen."""
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=2, seed=13)
    for y in (12, 24):
        rect(img, 0, y, 31, y, ramp[0])
        rect(img, 0, y + 1, 31, y + 1, ramp[4])
    return img


def cable():
    img = new()
    for y in range(32):
        for x in range(32):
            px(img, x, y, GRAPHITE[1] if (x + y) % 6 else GRAPHITE[0])
    return img


def junction(ramp, acc):
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=2, seed=17)
    bevel(img, 0, 0, 31, 31, ramp)
    rect(img, 6, 12, 25, 19, ramp[1])
    bevel(img, 6, 12, 25, 19, ramp, inset=True)
    accent(img, 9, 22, 16, acc[3], acc[2])
    return img


for prefix, ramp, acc in (("monitor_v2", GRAPHITE, GREEN), ("advanced_monitor_v2", ALU, BLUE)):
    save(bezel(ramp), prefix + "_bezel")
    save(screen(), prefix + "_screen")
    save(back(ramp), prefix + "_back")
    save(hump(ramp, acc), prefix + "_hump")
    save(plain(ramp), prefix + "_plain")
    save(led_tex(acc), prefix + "_led")
    save(wall(ramp), prefix + "_wall")
    save(cable(), prefix + "_cable")
    save(junction(ramp, acc), prefix + "_junction")
    write_parts(prefix)
print("Monitor-Entwurf fertig")
