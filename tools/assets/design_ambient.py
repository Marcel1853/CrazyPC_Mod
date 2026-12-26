"""Wärmegenerator (glühender Kern hinter Kupferrippen) und Leere-Generator (dunkler Trichter über dem Abgrund).

Aufruf: python3 design_ambient.py <src/main/resources>
Erzeugt models/block/ambient_v1/{heat,void}_{off,on}.json und die Texturen dazu; eigene Zeichnungen, nichts von Mojang.
"""
import json
import math
import os
import sys

from PIL import Image

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/ambient_v1_"
EMBER = [(48, 14, 8), (110, 30, 10), (186, 62, 14), (240, 116, 28), (255, 178, 64), (255, 232, 150)]
COPPER = [(70, 34, 22), (116, 58, 38), (164, 88, 58), (200, 116, 78), (228, 152, 108), (248, 194, 152)]
PEARL = [(24, 18, 40), (46, 34, 74), (78, 58, 122), (116, 88, 176), (166, 134, 224), (220, 200, 255)]
STONE = [(92, 90, 62), (138, 136, 96), (178, 176, 126), (206, 204, 152), (226, 224, 178), (242, 240, 206)]


def plate(ramp, seed, base=2):
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=base, seed=seed)
    bevel(img, 0, 0, 31, 31, ramp)
    for x, y in ((2, 2), (28, 2), (2, 28), (28, 28)):
        screw(img, x, y)
    return img


def fins():
    img = new()
    for y in range(32):
        rect(img, 0, y, 31, y, COPPER[(4, 3, 1, 0)[y % 4]])
    return img


FRAMES, TICKS = 16, 3   # eine Runde dauert 48 Ticks; Minecraft blendet zwischen den Bildern über


def animate(draw, name):
    """Bilder untereinander + .mcmeta. draw(p) zeichnet Phase p (0 bis 2π), damit läuft es ohne Sprung im Kreis."""
    strip = Image.new("RGBA", (32, 32 * FRAMES))
    for i in range(FRAMES):
        strip.paste(draw(2 * math.pi * i / FRAMES), (0, 32 * i))
    save_tex(RES, strip, name)
    with open(os.path.join(RES, f"assets/crazypc/textures/block/{name}.png.mcmeta"), "w") as f:
        json.dump({"animation": {"frametime": TICKS, "interpolate": True}}, f)


def glow(ramp, on, seed, p=0.0):
    """Wabernder Kern: dunkle Adern, im Betrieb hell und nach oben ziehend."""
    img = new()
    for y in range(32):
        for x in range(32):
            w = math.sin(x * 0.55 + seed + p) + math.sin(y * 0.45 + x * 0.2 + p) + math.sin((x - y) * 0.3 + seed * 2 - p)
            t = (w + 3) / 6 * (4.6 if on else 1.5)
            i = min(4, int(t))
            px(img, x, y, mix(ramp[i], ramp[i + 1], t - i))
    return img


def ring(on, p=0.0):
    """Unterseite des Leere-Generators: Strudel ins Schwarze, dreht sich nach innen."""
    img = plate(PEARL, 9, 1)
    for y in range(32):
        for x in range(32):
            d, a = math.hypot(x - 15.5, y - 15.5), math.atan2(y - 15.5, x - 15.5)
            if d < 13:
                s = (math.sin(a * 3 + d * 0.8 + p) + 1) / 2 * d / 13
                px(img, x, y, mix((6, 4, 12), PEARL[4] if on else PEARL[2], s))
    return img


def gauge(ramp, on):
    """Anzeige vorn: senkrechte Skala mit Balken."""
    img = plate(GRAPHITE, 12)
    rect(img, 8, 5, 23, 26, GRAPHITE[0])
    for i in range(7):
        y = 23 - i * 3
        c = mix(ramp[2], ramp[5], i / 6) if on and i < 6 else GRAPHITE[2]
        rect(img, 10, y, 21, y + 1, c)
    return img


def heat(on):
    s = "_on" if on else ""
    t = {"case": B + "case", "copper": B + "copper", "fins": B + "fins", "core": B + "heat_core" + s, "gauge": B + "heat_gauge" + s}
    e = [box((0, 0, 0), (16, 2, 16), "#case"), box((0, 14, 0), (16, 16, 16), "#case"),
         box((3, 2, 3), (13, 14, 13), "#core", glow=on)]                                                 # Kern
    e += [box((x, 2, z), (x + 2, 14, z + 2), "#copper") for x in (0.5, 13.5) for z in (0.5, 13.5)]        # Pfosten
    for y in (4, 7.5, 11):                                                                          # Kupferrippen
        e.append(box((2, y, 2), (14, y + 0.75, 14), "#copper"))
    e.append(with_face(box((5, 4, 0.25), (11, 12, 1.5), "#case"), "north", "#gauge"))
    e.append(with_face(box((4, 16, 4), (12, 16.75, 12), "#copper"), "up", "#fins"))
    write_model(RES, "ambient_v1/heat" + ("_on" if on else "_off"), t, e, B + "case")


def void(on):
    s = "_on" if on else ""
    t = {"stone": B + "stone", "pearl": B + "pearl", "core": B + "void_core" + s, "ring": B + "ring" + s, "gauge": B + "void_gauge" + s}
    e = [box((0, 0.2, 0), (16, 3, 16), "#stone"),
         with_face(box((1.5, 0, 1.5), (14.5, 0.2, 14.5), "#pearl", glow=on), "down", "#ring"),             # Strudel, leuchtet
         box((1.5, 3, 1.5), (14.5, 4.5, 14.5), "#pearl"),
         box((5.5, 4.5, 5.5), (10.5, 12, 10.5), "#core", glow=on),                                        # schwebender Kern
         box((1.5, 12, 1.5), (14.5, 13.5, 14.5), "#pearl"), box((0, 13.5, 0), (16, 16, 16), "#stone")]
    e += [box((x, 4.5, z), (x + 2, 12, z + 2), "#pearl") for x in (2, 12) for z in (2, 12)]
    e.append(with_face(box((5, 4.5, 1), (11, 12, 2), "#stone"), "north", "#gauge"))
    write_model(RES, "ambient_v1/void" + ("_on" if on else "_off"), t, e, B + "stone")


for name, img in (("case", plate(GRAPHITE, 3)), ("copper", plate(COPPER, 4)), ("fins", fins()), ("stone", plate(STONE, 5)), ("pearl", plate(PEARL, 6))):
    save_tex(RES, img, "ambient_v1_" + name)
save_tex(RES, glow(EMBER, False, 1.3), "ambient_v1_heat_core")
save_tex(RES, glow(PEARL, False, 2.1), "ambient_v1_void_core")
save_tex(RES, ring(False), "ambient_v1_ring")
animate(lambda p: glow(EMBER, True, 1.3, p), "ambient_v1_heat_core_on")
animate(lambda p: glow(PEARL, True, 2.1, p), "ambient_v1_void_core_on")
animate(lambda p: ring(True, p), "ambient_v1_ring_on")
for on in (False, True):
    s = "_on" if on else ""
    save_tex(RES, gauge(EMBER, on), "ambient_v1_heat_gauge" + s)
    save_tex(RES, gauge(PEARL, on), "ambient_v1_void_gauge" + s)
    heat(on)
    void(on)
print("Wärme- und Leere-Generator fertig")
