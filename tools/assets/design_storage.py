"""Neues Design: Wassertank und Powercell als erweiterbare Multiblöcke (bis 10 × 10 × 10).

Aufruf: python3 design_storage.py <src/main/resources>

Ein Quader aus gleichen Blöcken verschmilzt zu einem großen Speicher. Jeder Block setzt sich aus Teilen zusammen:
  face_<seite>      Außenwand, nur wo kein Nachbar des Speichers ist
  edge_<a>_<b>      Rahmenkante, wo zwei Außenseiten zusammenstoßen (12 mögliche Kanten)
  Inhalt            Tank: water_<höhe> (2 … 16, Füllstand des ganzen Tanks von unten nach oben)
                    Powercell: Seitenwände face_<seite>_on, wenn der Block unterhalb des Ladestands liegt
Erzeugt models/block/tank_v2/… und models/block/powercell_v2/….
"""
import math
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *
from pump_textures import hexbolt, tex_steel

RES = sys.argv[1]
T = 1.5                                   # Rahmenstärke
O = 0.02                                  # Rahmen minimal außen, damit nichts flimmert
SIDES = {"north": (2, 0), "south": (2, 1), "west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1)}
EDGES = [("north", "west"), ("north", "east"), ("south", "west"), ("south", "east"),
         ("north", "down"), ("north", "up"), ("south", "down"), ("south", "up"),
         ("west", "down"), ("west", "up"), ("east", "down"), ("east", "up")]
ORANGE = [(90, 30, 4), (160, 62, 10), (230, 110, 20), (255, 150, 40), (255, 200, 110), (255, 240, 200)]


def span(side, depth, out=0.0):
    """Bereich (lo, hi) auf der Achse dieser Seite, depth tief nach innen, out nach außen."""
    axis, hi = SIDES[side]
    return axis, ((16 - depth, 16 + out) if hi else (-out, depth))


def edge(a, b, tex):
    lo, hi = [0, 0, 0], [16, 16, 16]
    for s in (a, b):
        axis, (l, h) = span(s, T, O)
        lo[axis], hi[axis] = l, h
    return box(lo, hi, tex)


def panel(side, depth, tex, out=0.01, **kw):
    lo, hi = [0, 0, 0], [16, 16, 16]
    axis, (l, h) = span(side, depth, out)
    lo[axis], hi[axis] = l, h
    return box(lo, hi, tex, **kw)


def write_shell(name, t, faces):
    """faces: Seite → (Textur, Tiefe, glow) – schreibt face_<seite>[suffix] und alle Kanten."""
    for side, variants in faces.items():
        for suffix, (tex, depth, glow) in variants.items():
            write_model(RES, f"{name}/face_{side}{suffix}", t, [panel(side, depth, tex, glow=glow)])
    for a, b in EDGES:
        write_model(RES, f"{name}/edge_{a}_{b}", t, [edge(a, b, "#frame")])


# ---------------- Wassertank ----------------
def tank_glass():
    img = new()
    for y in range(32):
        for x in range(32):
            px(img, x, y, (175, 205, 235), 40)
    for i in range(32):                                                    # zwei feine Glanzlinien schräg
        for d in (0, 1):
            x = i + d
            if 4 <= i <= 14:
                px(img, x, 18 - i, (240, 248, 255), 120)
            if 9 <= i <= 15:
                px(img, x, 27 - i, (240, 248, 255), 80)
    return img


def tank_plate():
    img = tex_steel()
    for x, y in ((3, 3), (26, 3), (3, 26), (26, 26)):
        hexbolt(img, x, y)
    for y in range(32):                                                    # Revisionsdeckel
        for x in range(32):
            d = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            if 7 <= d < 8:
                px(img, x, y, ALU[1])
            elif d < 7:
                shade(img, x, y, 0.08)
    return img


TEAL = [(6, 48, 52), (10, 92, 96), (18, 140, 140), (47, 211, 192), (130, 240, 225), (215, 255, 248)]


def tank_water(top, pal=BLUE):
    img = new()
    for y in range(32):
        for x in range(32):
            c = mix(pal[3], pal[1], 0.4)                                   # ohne Verlauf, sonst Streifen je Block
            if top and (x * 2 + y) % 11 == 0:
                c = pal[5]                                                 # kleine Wellen an der Oberfläche
            px(img, x, y, c, 200)
    return img


def tank():
    b = "crazypc:block/tank_v2_"
    t = {"frame": b + "frame", "glass": b + "glass", "plate": b + "plate", "water": b + "water",
         "surface": b + "surface", "coolant": b + "coolant", "coolant_surface": b + "coolant_surface"}
    faces = {s: {"": ("#glass", 0.5, False)} for s in ("north", "south", "west", "east")}
    faces["up"] = {"": ("#plate", 1.0, False)}
    faces["down"] = {"": ("#plate", 1.0, False)}
    write_shell("tank_v2", t, faces)
    for h in range(2, 17, 2):
        top = min(h, 15.99)
        for name, tex in (("water", "#water"), ("coolant", "#coolant")):   # Wasser bzw. Kühlflüssigkeit (türkis)
            e = box((0, 0, 0), (16, top, 16), tex, only=("north", "south", "west", "east"))
            for side, f in e["faces"].items():
                f["cullface"] = side                                       # keine Wände im Inneren (StorageBlock.skipRendering)
            if h < 16:
                e["faces"]["up"] = {"texture": "#surface" if name == "water" else "#coolant_surface"}
            write_model(RES, f"tank_v2/{name}_{h}", t, [e])
    frame = tex_steel()
    for y in range(0, 32, 4):                                              # Füllstands-Skala auf den Kanten
        rect(frame, 4, y, 27 if y % 16 == 0 else (19 if y % 8 == 0 else 13), y, GRAPHITE[1])
        rect(frame, 4, y + 1, 27 if y % 16 == 0 else (19 if y % 8 == 0 else 13), y + 1, ALU[4])
    save_tex(RES, frame, "tank_v2_frame")
    save_tex(RES, tank_glass(), "tank_v2_glass")
    save_tex(RES, tank_plate(), "tank_v2_plate")
    save_tex(RES, tank_water(False), "tank_v2_water")
    save_tex(RES, tank_water(True), "tank_v2_surface")
    save_tex(RES, tank_water(False, TEAL), "tank_v2_coolant")
    save_tex(RES, tank_water(True, TEAL), "tank_v2_coolant_surface")


# ---------------- Powercell ----------------
def cell_face(on):
    """Seitenwand: Graphit mit vier senkrechten Zellenfenstern; geladen leuchten die Balken orange."""
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=131)
    for i in range(4):
        x0 = 4 + i * 6
        rect(img, x0, 3, x0 + 4, 28, GRAPHITE[0])
        bevel(img, x0, 3, x0 + 4, 28, GRAPHITE, inset=True)
        for y in range(5, 27, 3):
            c = mix(ORANGE[4], ORANGE[2], (y - 5) / 22) if on else GRAPHITE[2]
            rect(img, x0 + 1, y, x0 + 3, y + 1, c)
    return img


def cell_plate():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=132)
    vent_slots(img, 5, 5, 26, 26, GRAPHITE, step=3)
    for x, y in ((2, 2), (27, 2), (2, 27), (27, 27)):
        hexbolt(img, x, y)
    return img


def cell_frame():
    img = new()
    material(img, 0, 0, 31, 31, ALU, base=2, seed=133)
    rect(img, 14, 0, 17, 31, ORANGE[3])                                    # Akzentstreifen entlang der Kante
    rect(img, 0, 14, 31, 17, ORANGE[3])
    return img


def powercell():
    b = "crazypc:block/powercell_v2_"
    t = {"frame": b + "frame", "face": b + "face", "face_on": b + "face_on", "plate": b + "plate"}
    faces = {s: {"": ("#face", 0.75, False), "_on": ("#face_on", 0.75, True)}
             for s in ("north", "south", "west", "east")}
    faces["up"] = {"": ("#plate", 0.75, False)}
    faces["down"] = {"": ("#plate", 0.75, False)}
    write_shell("powercell_v2", t, faces)
    save_tex(RES, cell_frame(), "powercell_v2_frame")
    save_tex(RES, cell_face(False), "powercell_v2_face")
    save_tex(RES, cell_face(True), "powercell_v2_face_on")
    save_tex(RES, cell_plate(), "powercell_v2_plate")


tank()
powercell()
print("Tank- und Powercell-Entwurf fertig")
