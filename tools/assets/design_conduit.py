"""Neues Design: Leitungen als Glasröhren mit sichtbarem Inhalt, höchstens 4 je Block (wie Ender IO).

Aufruf: python3 design_conduit.py <src/main/resources>

Plätze: 4 feste Plätze je Block. Eine Leitung bekommt beim Setzen den Platz, den die gleiche Leitung im
Nachbarblock hat (sonst den ersten freien) und behält ihn – kommen weitere dazu, verrutscht nichts.
Die vier Plätze haben in jeder Achse verschiedene Koordinaten, daher überdecken sich die Röhren nie.

Aufbau einer Röhre: Glasmantel (durchscheinend, Glanzkante) + leuchtender Kern mit dem Inhalt
  water    blaues Wasser, ruhiger Verlauf
  power    ruhig glühender Energiestrang; dazu im Spiel gelegentlich kleine Blitz-/Funken-Partikel (Effekt)
  network  Glasfaser: dünner Lichtleiter (weiß gezeichnet, im Spiel in der Kabelfarbe)
Im Spiel später als animierte Texturen (.mcmeta) – läuft im Textur-Atlas, kostet praktisch keine Leistung.
Stahlringe an den Blockkanten, Knoten (Ecke/Abzweig/Ende) als Glaswürfel mit Stahlecken.

Erzeugt models/block/conduit_v2/slot<N>_{glass_arm_<seite>, glass_core_<achse>, node, plate_<seite>, ring_<seite>_<platz>}.json
und /<inhalt>_slot<N>_{arm_<seite>, core_<achse>, node}.json für den Kern.
"""
import json
import math
import os
import random
import sys

from PIL import Image

from model_kit import box, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/conduit_v2_"
O = 1.25                                      # Versatz um die Mitte: in jeder Laufrichtung ein 2 × 2-Bündel
SLOTS = [(8 + O, 8 + O, 8 + O), (8 + O, 8 - O, 8 - O), (8 - O, 8 + O, 8 - O), (8 - O, 8 - O, 8 + O)]
GW, RW, NW = 1.1, 1.25, 1.1                   # halbe Breite: Glas, Ring, Knoten (= Röhre: glatte Ecken)
CW = {"water": 0.75, "power": 0.35, "network": 0.35}   # halbe Breite des Kerns
DIRS = {"north": (2, -1), "south": (2, 1), "west": (0, -1), "east": (0, 1), "down": (1, -1), "up": (1, 1)}
FACE_AXES = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
NORMAL = {"north": 2, "south": 2, "east": 0, "west": 0, "up": 1, "down": 1}
AXES = {"x": 0, "y": 1, "z": 2}
ORANGE = [(90, 30, 4), (160, 62, 10), (230, 110, 20), (255, 150, 40), (255, 200, 110), (255, 240, 200)]


# ---------------- Texturen (h = läuft waagerecht, v = senkrecht, end = Querschnitt) ----------------
def tube(w, row):
    img = new()
    for y in range(32):
        r = (y + 0.5 - 16) / (2 * w)
        for x in range(32):
            if abs(r) <= 1:
                c = row(r, x)
                px(img, x, y, c[:3], c[3] if len(c) > 3 else 255)
    return img


def glass_row(r, x):
    """Glas: kaum getönt, eine feine Glanzlinie oben, etwas dunklere Kante unten – keine Muster."""
    if r < -0.72:
        return (235, 245, 255, 150)
    if r > 0.8:
        return (110, 140, 175, 110)
    return (175, 205, 235, 38)


def water_row(r, x):
    """Wasser: ruhiger Verlauf, oben heller."""
    return mix(BLUE[4], BLUE[2], (r + 1) / 2)


def power_row(r, x):
    """Strom: heller Kern, zum Rand orange. Blitze kommen als Partikel-Effekt."""
    return mix((255, 245, 200), ORANGE[3], abs(r))


def network_row(r, x):
    """Glasfaser: heller Lichtleiter, zum Rand etwas dunkler (im Spiel in der Kabelfarbe eingefärbt)."""
    return mix((255, 255, 255), (185, 195, 210), abs(r))


FRAMES = 16


def water_wave(r, x, f):
    """Wasser fließt: helle Wellenkämme wandern entlang der Röhre (Periode 16 px, nahtlos über Blockgrenzen)."""
    c = water_row(r, x)
    wave = math.cos((x - f) / 16 * 2 * math.pi)
    return mix(c, BLUE[5], 0.35 * max(0.0, wave) ** 3) if r < 0.4 else c


def fiber_pulse(r, x, f):
    """Glasfaser: kurze Lichtpulse laufen durch den Leiter."""
    c = network_row(r, x)
    d = (x - 2 * f) % 32
    return mix(c, (120, 125, 135), 0.35) if d > 4 else c


def power_flicker(r, x, f):
    """Strom: der Kern flackert leicht."""
    c = power_row(r, x)
    k = 0.12 * math.sin(f * 2.4 + x * 0.7) + 0.06 * math.sin(f * 5.1)
    return mix(c, (255, 255, 255) if k > 0 else ORANGE[2], abs(k))


def save_anim(name, w, fn, frametime):
    """Animierte Röhre: Bilder untereinander + .mcmeta (Minecraft spielt sie ab, kostet kaum Leistung)."""
    frames_h = [tube(w, lambda r, x, f=f: fn(r, x, f)) for f in range(FRAMES)]
    for suffix, frames in (("h", frames_h), ("v", [im.transpose(Image.Transpose.ROTATE_90) for im in frames_h])):
        strip = Image.new("RGBA", (32, 32 * FRAMES))
        for i, im in enumerate(frames):
            strip.paste(im, (0, 32 * i))
        save_tex(RES, strip, f"conduit_v2_{name}_{suffix}")
        path = os.path.join(RES, f"assets/crazypc/textures/block/conduit_v2_{name}_{suffix}.png.mcmeta")
        with open(path, "w", encoding="utf-8") as fh:
            json.dump({"animation": {"frametime": frametime, "interpolate": True}}, fh)


def end_tex(w, inner, outer, a=255):
    img = new()
    for y in range(32):
        for x in range(32):
            d = max(abs(x + 0.5 - 16), abs(y + 0.5 - 16)) / (2 * w)
            if d <= 1:
                px(img, x, y, outer if d > 0.7 else inner, a if d <= 0.7 else 220)
    return img


def tex_ring():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=3, seed=121)
    rect(img, 0, 0, 31, 0, GRAPHITE[5]); rect(img, 0, 31, 31, 31, GRAPHITE[0])
    return img


def tex_node():
    """Knoten: Glas in der Mitte, Stahlwinkel an den Ecken mit Schraube."""
    img = new()
    for y in range(32):
        for x in range(32):
            px(img, x, y, (180, 210, 240), 55)
    for cx, cy in ((0, 0), (24, 0), (0, 24), (24, 24)):
        rect(img, cx, cy, cx + 7, cy + 7, ALU[3])
        bevel(img, cx, cy, cx + 7, cy + 7, ALU)
        px(img, cx + 3, cy + 3, ALU[5]); px(img, cx + 4, cy + 4, ALU[0])
    for x in range(8, 24):
        px(img, x, 0, ALU[2]); px(img, x, 31, ALU[1]); px(img, 0, x, ALU[2]); px(img, 31, x, ALU[1])
    return img


def tex_plate():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=122)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    rect(img, 10, 10, 21, 21, ALU[3]); bevel(img, 10, 10, 21, 21, ALU, inset=True)
    for x, y in ((2, 2), (28, 2), (2, 28), (28, 28)):
        screw(img, x, y)
    return img


# ---------------- Modelle ----------------
def cube(p, h):
    return [p[i] - h for i in range(3)], [p[i] + h for i in range(3)]


def arm(p, w, axis, sign, start):
    lo, hi = cube(p, w)
    if sign > 0:
        lo[axis], hi[axis] = p[axis] + start, 16
    else:
        lo[axis], hi[axis] = 0, p[axis] - start
    return lo, hi


def piece(lo, hi, axis, w, glow=False):
    """Röhrenstück entlang axis mit flächengenauen UVs (_h/_v je nach Lage, Stirn = Querschnitt)."""
    e = {"from": list(lo), "to": list(hi), "faces": {}}
    n = hi[axis] - lo[axis]
    for side, (ua, va) in FACE_AXES.items():
        if NORMAL[side] == axis:
            e["faces"][side] = {"texture": "#end", "uv": [8 - w, 8 - w, 8 + w, 8 + w]}
        elif ua == axis:
            e["faces"][side] = {"texture": "#h", "uv": [0, 8 - w, n, 8 + w]}
        else:
            e["faces"][side] = {"texture": "#v", "uv": [8 - w, 0, 8 + w, n]}
    if glow:
        e["light_emission"] = 15
        e["shade"] = False
    return e


def slot_models(i, p):
    t = {"h": B + "glass_h", "v": B + "glass_v", "end": B + "glass_end", "ring": B + "ring",
         "node": B + "node", "plate": B + "plate"}
    write_model(RES, f"conduit_v2/slot{i}_node", t, [box(*cube(p, NW), "#node")])
    for n, a in AXES.items():
        write_model(RES, f"conduit_v2/slot{i}_glass_core_{n}", t, [piece(*cube(p, GW), a, GW)])
    for side, (axis, sign) in DIRS.items():
        write_model(RES, f"conduit_v2/slot{i}_glass_arm_{side}", t, [piece(*arm(p, GW, axis, sign, GW), axis, GW)])
        for j, q in enumerate(SLOTS):                                           # Stahlring an der Blockkante; liegt die
            rlo, rhi = arm(p, RW, axis, sign, 0)                                # Leitung nebenan auf Platz j, umfasst
            qlo, qhi = arm(q, RW, axis, sign, 0)                                # er beide Röhren (Kupplungsstück)
            rlo, rhi = [min(u, v) for u, v in zip(rlo, qlo)], [max(u, v) for u, v in zip(rhi, qhi)]
            if sign > 0:
                rlo[axis], rhi[axis] = 15.5, 16
            else:
                rlo[axis], rhi[axis] = 0, 0.5
            write_model(RES, f"conduit_v2/slot{i}_ring_{side}_{j}", t, [box(rlo, rhi, "#ring")])
        plo, phi = cube(p, O)                                                  # Anschlussplatte am Gerät (stößt an die Nachbarn)
        if sign > 0:
            plo[axis], phi[axis] = 15.25, 16
        else:
            plo[axis], phi[axis] = 0, 0.75
        write_model(RES, f"conduit_v2/slot{i}_plate_{side}", t, [box(plo, phi, "#plate")])
    for kind, cw in CW.items():                                               # leuchtender Kern je Inhalt
        tk = {"h": B + kind + "_h", "v": B + kind + "_v", "end": B + kind + "_end"}
        write_model(RES, f"conduit_v2/{kind}_slot{i}_node", tk, [piece(*cube(p, cw + 0.2), 0, cw + 0.2, glow=True)])
        for n, a in AXES.items():
            write_model(RES, f"conduit_v2/{kind}_slot{i}_core_{n}", tk, [piece(*cube(p, cw), a, cw, glow=True)])
        for side, (axis, sign) in DIRS.items():
            write_model(RES, f"conduit_v2/{kind}_slot{i}_arm_{side}", tk,
                        [piece(*arm(p, cw, axis, sign, cw), axis, cw, glow=True)])


def save_tube(name, w, row, inner, outer, a=255):
    h = tube(w, row)
    save_tex(RES, h, f"conduit_v2_{name}_h")
    save_tex(RES, h.transpose(Image.Transpose.ROTATE_90), f"conduit_v2_{name}_v")
    save_tex(RES, end_tex(w, inner, outer, a), f"conduit_v2_{name}_end")


save_tube("glass", GW, glass_row, (175, 205, 235), (235, 245, 255), 38)
save_tube("water", CW["water"], water_row, BLUE[4], BLUE[2])
save_tube("power", CW["power"], power_row, (255, 245, 200), ORANGE[3])
save_tube("network", CW["network"], network_row, (255, 255, 255), (185, 195, 210))
save_anim("water", CW["water"], water_wave, 2)
save_anim("network", CW["network"], fiber_pulse, 1)
save_anim("power", CW["power"], power_flicker, 3)
save_tex(RES, tex_ring(), "conduit_v2_ring")
save_tex(RES, tex_node(), "conduit_v2_node")
save_tex(RES, tex_plate(), "conduit_v2_plate")
for i, p in enumerate(SLOTS):
    slot_models(i, p)
print("Leitungs-Entwurf fertig")
