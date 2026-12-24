"""Solarpanel: flacher Multiblock (bis 10 × 10), Teile wie bei Tank und Powercell (siehe design_storage.py).

Aufruf: python3 design_solar.py <src/main/resources>
Rahmen und Seitenwände stehen nur am Rand der Anlage, die Zellen laufen über alle Panels durch.
Erzeugt models/block/solar_v1/…; die Seitenwände mit _on tragen ein leuchtendes Lämpchen (Panel hat Sonne).
"""
import sys

from model_kit import box, write_model, save_tex
from pixel import *

RES = sys.argv[1]
SIDES = {"north": (2, 0), "south": (2, 1), "west": (0, 0), "east": (0, 1)}
LOW, HIGH, O = 5.5, 10.5, 0.05
CELL = [(12, 20, 46), (18, 32, 72), (26, 48, 104), (38, 68, 138), (70, 108, 180)]


def strip(side, depth, y0, y1, tex, out=0.0, **kw):
    """Kasten entlang einer Seite des Blocks."""
    axis, high = SIDES[side]
    lo, hi = [0, y0, 0], [16, y1, 16]
    lo[axis], hi[axis] = (16 - depth, 16 + out) if high else (-out, depth)
    return box(lo, hi, tex, **kw)


def cells():
    """2 × 2 Zellen mit silbernen Leiterbahnen; am Blockrand halbe Fugen, damit alles durchläuft."""
    img = new()
    for y in range(32):
        for x in range(32):
            cx, cy = x % 16, y % 16
            if cx in (0, 15) or cy in (0, 15):
                c = ALU[1]
            elif (cx, cy) in ((1, 1), (14, 1), (1, 14), (14, 14)):
                c = ALU[1]                                               # abgeschrägte Zellenecken
            elif cx in (5, 10):
                c = ALU[4]
            else:
                c = CELL[1 + (cy % 3 == 1)]
                if 10 <= cx + cy <= 12:
                    c = CELL[3]                                          # Glanz schräg über jeder Zelle
            px(img, x, y, c)
    return img


def frame():
    img = new()
    material(img, 0, 0, 31, 31, ALU, base=3, seed=171)
    bevel(img, 0, 0, 31, 31, ALU)
    return img


def wall():
    img = new()
    material(img, 0, 0, 31, 31, ALU, base=2, seed=172)
    rect(img, 0, 14, 31, 14, ALU[1])                                     # Nut im Aluprofil
    rect(img, 0, 15, 31, 15, ALU[4])
    return img


def plate():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=173)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    return img


def lamp(on):
    img = new()
    rect(img, 0, 0, 31, 31, (90, 240, 130) if on else (30, 60, 40))
    return img


b = "crazypc:block/solar_v1_"
t = {k: b + k for k in ("frame", "cells", "wall", "plate", "lamp", "lamp_on")}
for side in SIDES:
    for suffix, tex in (("", "#lamp"), ("_on", "#lamp_on")):
        axis, high = SIDES[side]
        led = strip(side, 0.75, 8.5, 9.25, tex, 0.1, uv=[0, 0, 4, 4], glow=suffix == "_on")
        other = 2 - axis
        led["from"][other], led["to"][other] = 12.5, 13.75
        write_model(RES, f"solar_v1/face_{side}{suffix}", t, [strip(side, 0.75, 6, 9.75, "#wall"), led])
    write_model(RES, f"solar_v1/edge_{side}_up", t, [strip(side, 1, 9.5, HIGH, "#frame", O)])
    write_model(RES, f"solar_v1/edge_{side}_down", t, [strip(side, 1, LOW, 6.25, "#frame", O)])
for a in ("north", "south"):
    for c in ("west", "east"):
        e = strip(a, 1.5, LOW - 0.1, HIGH + 0.1, "#frame", 0.12)
        s = strip(c, 1.5, 0, 1, "#frame", 0.12)
        e["from"][0], e["to"][0] = s["from"][0], s["to"][0]
        write_model(RES, f"solar_v1/edge_{a}_{c}", t, [e])
write_model(RES, "solar_v1/face_up", t, [box((0, 9.5, 0), (16, 10.25, 16), "#cells", only=("up",))])
write_model(RES, "solar_v1/face_down", t, [
    box((0, 5.75, 0), (16, 6.25, 16), "#plate", only=("down",)),
    box((6.5, 0.75, 6.5), (9.5, 5.75, 9.5), "#frame"), box((5, 0, 5), (11, 0.75, 11), "#plate"),
    box((6, 4.75, 6), (10, 5.75, 10), "#plate")])
for name, img in (("cells", cells()), ("frame", frame()), ("wall", wall()), ("plate", plate()), ("lamp", lamp(False)), ("lamp_on", lamp(True))):
    save_tex(RES, img, "solar_v1_" + name)
print("Solarpanel fertig")
