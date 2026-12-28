"""Entwürfe für das Aussehen der Züge, alle im Stil des Roboters. Sechs davon sind ausgewählt und im Spiel (train_looks.py).

Aufruf: python3 entwurf_zuege.py <src/main/resources> <Arbeitsordner>
Schreibt Modelle und Texturen in den Arbeitsordner; to_bbmodel.py macht daraus docs/blockbench/zug_entwurf.bbmodel.
"""
import os
import shutil
import sys

import entwurf_zuege_2
from train_looks import freight, head, plough, retro, steam
from train_parts import *
from model_kit import write_model

SRC, RES = sys.argv[1], sys.argv[2]
TEX = "assets/crazypc/textures/block"
shutil.copytree(os.path.join(SRC, TEX), os.path.join(RES, TEX), dirs_exist_ok=True)
def express():
    """Schnellzug: flache, gestufte Nase, langes Fensterband, verkleidete Räder."""
    def band(img, w, h):
        window(img, 3, 3, w - 4, 9); stripe(img, w, h)
    def glass(img, w, h):
        window(img, 1, 0, w - 2, h - 1)
    e = k.chassis() + k.lights(True)[1::2]
    e += [part((2, 5.5, -4.5), (14, 8, -2.5)), part((1.5, 5.5, -2.5), (14.5, 10, 0), north=glass, sides=stripe), part((1.5, 5.5, 0), (14.5, 12.5, 2.5), north=glass, sides=stripe),
          part((1.5, 5.5, 2.5), (14.5, 14.5, 19.5), sides=band, up=roof_arrow, south=lambda i, w, h: window(i, 5, 3, w - 6, 9)),
          glow((2.5, 6.25, -4.6), (13.5, 7, -4.5)), box((4, 14.5, 9), (12, 15.5, 17), "#dark", uv=[0, 0, 8, 8])]
    for x in (0.9, 14.6):
        e.append(part((x, 2, 3), (x + 0.5, 5.5, 12)))
    for x in (1.35, 14.5):
        e.append(box((x, 6.75, -2), (x + 0.15, 7.25, 19), "#purple", glow=True))
    return e


def tram():
    """Bahn: hoch und rundum verglast, mit Tür, für Fahrgäste."""
    def wall(img, w, h):
        window(img, 2, 4, 13, 18); window(img, w - 14, 4, w - 3, 18)
        m = w // 2
        k.rect(img, m - 7, 3, m + 6, h - 6, (206, 212, 220)); window(img, m - 6, 4, m - 1, 20); window(img, m, 4, m + 5, 20)
        stripe(img, w, h)
    def end(img, w, h):
        window(img, 2, 3, w - 3, 16)
        k.rect(img, 3, 4, w - 4, 8, k.RIM); k.line(img, 7, w - 8, 6); stripe(img, w, h)
    e = k.chassis() + k.lights(True)
    e += [part((1, 5.5, -2.5), (15, 21, 18.5), sides=wall), part((1.75, 5.5, -3.75), (14.25, 20, -2.5), north=end), part((1.75, 5.5, 18.5), (14.25, 20, 19.75), south=end),
          part((1.75, 21, -1.5), (14.25, 22, 17.5), up=roof_arrow), box((4, 22, 7), (12, 23.25, 15), "#module")]
    for x in (0.9, 15):
        e.append(box((x, 20.25, -2), (x + 0.1, 20.6, 18), "#purple", glow=True))
    return e + k.antenna(12.5, 22, 16.2, 2.5, True)


def electric():
    """E-Lok: vorn und hinten gleich, schräge Stirn in Stufen, Stromabnehmer auf dem Dach."""
    glass = lambda i, w, h: window(i, 2, 1, w - 3, h - 1)
    e = k.chassis() + k.lights(True) + [part((1.25, 5.5, -1.5), (14.75, 16.5, 17.5), sides=louvres), part((2, 16.5, -0.5), (14, 17.5, 16.5))]
    for a, b, c, d in ((-4, -2.75, "north", 11.5), (-2.75, -1.5, "north", 15.5)):
        e += [part((1.5, 5.5, a), (14.5, d, b), **({c: glass} if d > 12 else {})), part((1.5, 5.5, 16 - b), (14.5, d, 16 - a), **({"south": glass} if d > 12 else {}))]
    e += [glow((3, 10, -4.1), (13, 10.6, -4)), box((3, 10, 20), (13, 10.6, 20.1), "#tail", glow=True), box((2.5, 7, -4.1), (13.5, 7.4, -4), "#purple", glow=True)]
    return e + pantograph(12, 17.5) + [box((4, 17.5, 0.5), (12, 18.75, 6.5), "#module")]


def capsule():
    """U-Bahn-Kapsel: runder Querschnitt, runde Enden, Leuchtring um den Bildschirm."""
    rows = [(5.5, 5, 6), (7, 6, 15.5), (6, 15.5, 17), (4, 17, 18)]
    wall = lambda i, w, h: ([window(i, x, 4, x + 7, 11) for x in range(3, w - 9, 10)], stripe(i, w, h))
    e = k.chassis() + k.lights(True) + layers(-1.5, 17.5, rows, sides=wall)
    small = [(4.75, 5.5, 6.5), (6.25, 6.5, 14.75), (5, 14.75, 16.25)]
    e += layers(-2.75, -1.5, small) + layers(17.5, 18.75, small) + layers(-3.75, -2.75, [(5.5, 6.5, 14)]) + layers(18.75, 19.75, [(5.5, 6.5, 14)])
    e += [screen(-3.9, 3, 7.25, 10, 6), box((3, 7.25, 19.75), (13, 13.25, 19.85), "#dark", uv=[0, 0, 10, 6]), box((3.5, 9.5, 19.85), (12.5, 10.25, 19.95), "#tail", glow=True)]
    for f, t in (((2.75, 13.35, -3.9), (13.25, 13.75, -3.75)), ((2.75, 6.75, -3.9), (13.25, 7.15, -3.75))):
        e.append(box(f, t, "#purple", glow=True))
    return e


def crocodile():
    """Krokodil: Führerhaus in der Mitte, an beiden Enden gleich lange, niedrige Hauben."""
    cab = lambda i, w, h: (window(i, 3, 4, w - 4, 13), stripe(i, w, h))
    nose = lambda i, w, h: (k.bay(i, 4, 3, w - 5, h - 7), stripe(i, w, h))
    e = k.chassis() + k.lights(True) + [part((1.25, 5.5, 3.5), (14.75, 18, 12.5), north=cab, south=cab, sides=cab), part((0.75, 18, 2.75), (15.25, 19, 13.25))]
    for a, b in ((-3.5, 3.5), (12.5, 19.5)):
        e += [part((3, 5.5, a), (13, 11.5, b), sides=nose, north=lambda i, w, h: k.line(i, 0, w - 1, h - 3)), part((4, 11.5, a + 0.75), (12, 12.5, b - 0.75))]
    return e + [screen(-3.65, 4, 6.75, 8, 4.5), box((4.5, 8, 19.5), (11.5, 8.75, 19.65), "#tail", glow=True)] + pantograph(8, 19)


def maglev():
    """Magnetbahn: ohne sichtbare Räder, greift um die Schiene, spitze Nase an beiden Enden."""
    band = lambda i, w, h: window(i, 1, 3, w - 2, 9)
    e = [part((0.75, 1, -1), (15.25, 6, 17)), box((3, 0.75, -2), (13, 1.5, 18), "#copper"), part((1.25, 6, 0), (14.75, 13, 16), sides=band), part((2.5, 13, 1.5), (13.5, 14.5, 14.5), up=roof_arrow)]
    for i in range(4):
        a, h, r = -1.25 - i * 1.0, 12 - i * 2.1, 6.4 - i * 0.65
        look = (lambda i, w, h: window(i, 2, 1, w - 3, h - 9)) if i in (0, 1) else None
        e += [part((8 - r, 1.5 + i * 0.4, a), (8 + r, h, a + 1.25), **({"north": look} if look else {})), part((8 - r, 1.5 + i * 0.4, 14.75 + 1.25 + i), (8 + r, h, 14.75 + 2.5 + i), **({"south": look} if look else {}))]
    for x in (0.6, 15.25):
        e.append(box((x, 2.75, -1), (x + 0.15, 3.5, 17), "#glow", uv=[0, 0, 16, 1], glow=True))
        e.append(box((x, 5, -1), (x + 0.15, 5.4, 17), "#purple", glow=True))
    return e + [glow((4.5, 3.75, -4.4), (11.5, 4.5, -4.25)), box((4.5, 3.75, 20.25), (11.5, 4.5, 20.4), "#tail", glow=True)]


def core():
    """Energiekern: zwei gleiche Köpfe, dazwischen ein offener Rahmen mit leuchtendem Kern."""
    e = k.chassis() + k.lights(True)
    for a, b in ((-3.75, 1.5), (14.5, 19.75)):
        e.append(part((1.5, 5.5, a), (14.5, 16, b), sides=lambda i, w, h: stripe(i, w, h)))
    e += [screen(-3.9, 2.5, 7.25, 11, 7), box((3, 8, 19.75), (13, 14, 19.85), "#dark", uv=[0, 0, 10, 6]), box((4, 10.5, 19.85), (12, 11.25, 19.95), "#tail", glow=True)]
    for x in (1.5, 13.5):
        for y in (5.5, 15):
            e.append(box((x, y, 1.5), (x + 1, y + 1, 14.5), "#steel", uv=[0, 0, 13, 1]))
        e.append(box((x, 6.5, 7.5), (x + 1, 15, 8.5), "#steel", uv=[0, 0, 1, 9]))
    e += [box((4, 7.25, 1.5), (12, 14.25, 14.5), "#glow", uv=[0, 0, 16, 16], glow=True)]
    for z in (3, 5.5, 9.5, 12):
        e.append(box((3.5, 6.75, z), (12.5, 14.75, z + 1), "#dark", uv=[0, 0, 8, 8]))
    return e


models = {"a_kasten": k.automatic(True), "b_schnellzug": express(), "c_gueterlok": freight(), "d_bahn": tram(), "e_kopf": head(),
          "f_elok": electric(), "g_kapsel": capsule(), "h_krokodil": crocodile(), "i_dampflok": steam(), "j_magnetbahn": maglev(), "k_energiekern": core(), "q_schneepflug": plough(), "r_retro": retro(), **entwurf_zuege_2.models()}
T = "crazypc:block/train_"
for n, i in {**own, "purple": k.flat(k.LINE)}.items():
    i.save(os.path.join(RES, TEX, f"train_{n}.png"))
for n, e in models.items():
    write_model(RES, "entwurf/" + n, {**k.refs(True, T), **{i: T + i for i in own}, "purple": T + "purple", "hazard": T + "hazard"}, e, particle=T + "hull")
print("Entwürfe:", " ".join("entwurf/" + n for n in models))
