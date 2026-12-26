"""Neues Design der Boxen: vom Regallautsprecher bis zur Bühnenbox, dazu die Subwoofer.

Aufruf: python3 design_boxes.py <src/main/resources>
Schreibt models/block/boxen/*.json und textures/block/boxen/*.png. Vorderseiten haben 4 Pixel je Einheit (64 × 64 für einen
ganzen Block), damit die Membranen und Metallringe rund wirken. Standbox, Soundbar, Line-Array und Bühnenbox sind Multiblöcke:
kern steht immer da, die anderen Teile nur am Rand des Verbunds. <name>_ganz ist das Bild für den Gegenstand, bewegt/<name>
sind die Membranen, die sich zur Musik bewegen (gezeichnet von BoxRenderer).
"""
import json
import math
import os

from box_kit import *
from box_kit import RES
from model_kit import box, with_face
from pixel import *


def lautsprecher():
    img = baffle(10, 13.5, GRAPHITE, 61)
    L = [(5, 2.9, 1.65), (5, 8.2, 3.65)]
    driver(img, 5, 2.9, 2.1, ALU, ALU, ALU)
    driver(img, 5, 8.2, 4.1, STAGE, ALU, ALU)
    slot(img, 3, 12.55, 7, 13)
    save(img, "lautsprecher_vorn")
    e = feet(3.5, 12.5, 4.5, 11.5) + korpus(3, 0.5, 13, 14, 3.5, 12, L, 1.2) + [box((3.3, 14, 4), (12.7, 14.25, 11.7), "#deckel")]
    e += kappe(13, 14, 3.5, 5, 8.2, 0.9, 1.2) + kappe(13, 14, 3.5, 5, 2.9, 0.5, 1.2) + [box((12, 13.1, 3.4), (12.5, 13.5, 3.5), "#led", glow=True)]
    e += [box((2.8, 1.5, 5), (3, 13, 11), "#streifen"), box((13, 1.5, 5), (13.2, 13, 11), "#streifen")]    # Alu-Wangen
    schreibe("lautsprecher", tex("lautsprecher_vorn", "graphit", deckel="graphit_glatt", streifen="alu"), e)


def regalbox():
    img = baffle(6.6, 9.6, GRAPHITE, 62)
    driver(img, 3.3, 2.1, 1.5, ALU, ALU, ALU)
    driver(img, 3.3, 6.2, 2.8, COPPER, GRAPHITE, ALU)
    save(img, "regalbox_vorn")
    e = [box((4.3, 0.3, 4.6), (4.7, 10.7, 12), "#side"), box((11.3, 0.3, 4.6), (11.7, 10.7, 12), "#side"),    # Furnier steht als Rahmen vor
         box((4.7, 10.3, 4.6), (11.3, 10.7, 12), "#side"), box((4.7, 0.3, 4.6), (11.3, 0.7, 12), "#side")]
    e += korpus(4.7, 0.7, 11.3, 10.3, 5, 12, [(3.3, 2.1, 1.1), (3.3, 6.2, 2.35)], 1.0, "#rand") + kappe(11.3, 10.3, 5, 3.3, 6.2, 0.6) + kappe(11.3, 10.3, 5, 3.3, 2.1, 0.35)
    e += feet(4.6, 11.4, 5.8, 11.6, 0.3, 1.2) + [box((10.6, 0.95, 4.9), (10.9, 1.2, 5), "#led", glow=True)]
    schreibe("regalbox", tex("regalbox_vorn", "holz", rand="graphit_glatt"), e)


def studiomonitor():
    """Abhörmonitor: gelbe Membran, abgeschrägte Schallführung, Bassreflex unten."""
    img = baffle(9.5, 13, GRAPHITE, 71)
    for y in range(10, 25):                              # Schallführung des Hochtöners
        for x in range(38):
            if ((x + 0.5 - 19) / 15) ** 2 + ((y + 0.5 - 13) / 10.5) ** 2 < 1:
                px(img, x, y, GRAPHITE[1])
    driver(img, 4.75, 3.2, 1.5, ALU, ALU)
    driver(img, 4.75, 8.3, 3.7, GOLD, GRAPHITE, GRAPHITE_HELL)
    slot(img, 1, 12.1, 3.4, 12.6); slot(img, 6.1, 12.1, 8.5, 12.6)
    save(img, "studio_vorn")
    e = feet(3.75, 12.25, 5, 12, 0.6) + korpus(3.25, 0.6, 12.75, 13.6, 4, 13, [(4.75, 3.2, 1.45), (4.75, 8.3, 3.25)], 1.2)
    e += kappe(12.75, 13.6, 4, 4.75, 8.3, 0.85, 1.2) + kappe(12.75, 13.6, 4, 4.75, 3.2, 0.45, 1.2, 0.6)
    e += [box((3.75, 12.8, 3.9), (4.2, 13.2, 4), "#led", glow=True), box((3.6, 13.6, 4.4), (12.4, 13.9, 12.6), "#deckel")]
    schreibe("studiomonitor", tex("studio_vorn", "graphit", deckel="graphit_glatt"), e)


def einbau():
    """Einbaulautsprecher: flach im weißen Blendrahmen, für Wand, Decke und Boden (Modell: an der Wand, der Blockzustand kippt es)."""
    img = new(64)
    material(img, 0, 0, 63, 63, WHITE, base=3, seed=63, streak=False)
    bevel(img, 0, 0, 47, 47, WHITE, hi=4, lo=0)
    metal_ring(img, 6, 6, 5.1, WHITE)
    driver(img, 6, 6, 4.6, STAGE, ALU)
    for y in range(48):
        for x in range(48):
            if math.hypot(x + 0.5 - 24, y + 0.5 - 24) < 18.4 and (x % 3 == 0 or y % 3 == 0):
                px(img, x, y, mix(get(img, x, y), WHITE[2], 0.55))    # Gitter
    save(img, "einbau_vorn")
    e = korpus(2, 2, 14, 14, 14.2, 16, [(6, 6, 4.6)], 0.9, stufe=False)
    e += [box((12.6, 12.6, 14.1), (13, 13, 14.2), "#led", glow=True)]
    schreibe("einbau", tex("einbau_vorn", "weiss", tief="weiss_dunkel"), e)


def standbox():
    """Säule 9 breit: unten Sockel und Tieftöner, Mitte zwei Tieftöner, oben Mittel- und Hochtöner."""
    x0, x1, z0, z1 = 3.5, 12.5, 2.6, 13
    H, M = (1.8, ALU, ALU, ALU), (3.6, COPPER, GRAPHITE, ALU)
    sockel = [box((2.5, 0, 1.8), (13.5, 1, 13.8), "#sockel"), box((3.2, 1, 2.3), (12.8, 1.4, 13.2), "#ring")]
    deckel = [box((3.2, 15, 2.3), (12.8, 15.4, 13.2), "#sockel"), box((3.6, 15.4, 2.7), (12.4, 15.6, 12.8), "#ring")]
    led = [box((11.6, 14.3, 2.5), (12, 14.7, 2.6), "#led", glow=True)]
    for n, y0, y1, ds in (("unten", 1.4, 16, ((3.6, M), (10.6, M))), ("mitte", 0, 16, ((4, M), (12, M))),
                          ("oben", 0, 15, ((2.5, H), (8.4, M))), ("einzeln", 1.4, 15, ((2.4, H), (8.2, M)))):
        img = baffle(9, y1 - y0, GRAPHITE, 64)
        e, L = [], []
        for v, (r, cone, c, trim) in ds:
            driver(img, 4.5, v, r, cone, c, trim)
            L.append((4.5, v, r - 0.45))
            e += kappe(x1, y1, z0, 4.5, v, r * 0.24, 1.2)
        save(img, "standbox_" + n)
        e += korpus(x0, y0, x1, y1, z0, z1, L, 1.2)
        e += (sockel if y0 else []) + (deckel + led if y1 < 16 else [])
        schreibe("standbox_" + n, tex("standbox_" + n, "holz", sockel="graphit_glatt", ring="kupfer"), e)


def soundbar():
    """Soundbar: flache Leiste, mehrere nebeneinander werden zu einer langen (Enden nur außen)."""
    img = baffle(16, 3.4, GRAPHITE, 72)
    for y in range(14):
        for x in range(64):
            px(img, x, y, GRAPHITE[2] if (x + y) % 2 else GRAPHITE[0])     # Stoffbespannung
    for u in (3, 8, 13):
        driver(img, u, 1.7, 1.35, STAGE, ALU)
    save(img, "soundbar_vorn")
    t = tex("soundbar_vorn", "graphit_glatt", kante="alu")
    e = korpus(0, 0.6, 16, 4, 8, 12.5, [(u, 1.7, 1.3) for u in (3, 8, 13)], 0.8)
    e += [box((0, 4, 8.3), (16, 4.2, 12.3), "#kante"), box((1.5, 0, 9), (3.5, 0.6, 12), "#foot"), box((12.5, 0, 9), (14.5, 0.6, 12), "#foot")]
    for u in (3, 8, 13):
        e += kappe(16, 4, 8, u, 1.7, 0.4, 0.8, 0.35)
    schreibe("soundbar_kern", t, e)
    schreibe("soundbar_links", t, [box((15.5, 0.5, 7.8), (16.02, 4.3, 12.6), "#kante")])
    schreibe("soundbar_rechts", t, [box((-0.02, 0.5, 7.8), (0.5, 4.3, 12.6), "#kante"), box((0.9, 3.2, 7.9), (1.2, 3.5, 8), "#led", glow=True)])
    ganz("soundbar", t, "kern", "links", "rechts")


def horn():
    """Druckkammerlautsprecher: grauer Trichter am Bügel, für Bahnhof, Hof und Durchsagen."""
    t = tex("horn_innen", "horn", tief="horn_dunkel")
    img = new(64)
    for y in range(64):
        for x in range(64):
            dx, dy = (x + 0.5) / 32 - 1, (y + 0.5) / 32 - 1
            d = max(abs(dx), abs(dy))
            px(img, x, y, mix(HORN[0], HORN[2], max(0, min(1, d * 0.8 - (dx + dy) * 0.18))))
    save(img, "horn_innen")
    e = []
    stufen = ((7, 5.2, 1, 2.6), (6, 4.4, 2.6, 4.2), (4.9, 3.6, 4.2, 5.8), (3.7, 2.7, 5.8, 7.4), (2.5, 1.9, 7.4, 9))
    for n, (w, h, z0, z1) in enumerate(stufen):           # Trichter: Rahmen, die nach hinten enger werden
        w2, h2 = stufen[n + 1][:2] if n + 1 < len(stufen) else (1.6, 1.1)
        dx, d, y = w - w2 + 0.3, h - h2 + 0.3, 8.4        # so dick, dass die nächste Stufe dahinter anschließt
        e += [box((8 - w, y + h - d, z0), (8 + w, y + h, z1), "#side"), box((8 - w, y - h, z0), (8 + w, y - h + d, z1), "#side"),
              box((8 - w, y - h + d, z0), (8 - w + dx, y + h - d, z1), "#side"), box((8 + w - dx, y - h + d, z0), (8 + w, y + h - d, z1), "#side")]
    e += [with_face(box((5.6, 6.6, 8.6), (10.4, 10.2, 9), "#side"), "north", "#front"), box((6.9, 7.4, 6.6), (9.1, 9.4, 8.6), "#cap"),
          box((5, 5.6, 9), (11, 11.2, 13), "#side"), box((5.5, 6.1, 13), (10.5, 10.7, 13.8), "#tief"),
          box((3.9, 3, 10), (4.7, 9, 11.6), "#foot"), box((11.3, 3, 10), (12.1, 9, 11.6), "#foot"), box((3.9, 2.2, 10), (12.1, 3, 11.6), "#foot"),
          box((7, 0, 9.8), (9, 2.2, 11.8), "#foot"), box((5, 0, 7.8), (11, 0.6, 13.8), "#foot")]
    KAPPEN.append((0, 0, [box((6.9, 7.4, 6.6), (9.1, 9.4, 8.6), "#cap")]))    # Druckkammer: der Stopfen schwingt
    MEMBRAN.append((8, 8.4, 6.6, 0.1, 0, 0, 0.5, False))
    schreibe("horn", t, e)


def verstaerker():
    """Gitarrenverstärker: Kunstleder, Bespannstoff, Regler oben, Tragegriff."""
    img = new(64)
    material(img, 0, 0, 63, 63, STOFF, base=2, seed=73, streak=False)
    for y in range(64):
        for x in range(64):
            if (x + y) % 4 == 0 or (x - y) % 4 == 0:
                px(img, x, y, mix(get(img, x, y), STOFF[0], 0.45))
    driver(img, 6.25, 4.7, 4, STAGE, ALU, GRAPHITE_HELL)
    save(img, "amp_vorn")
    pult = new(64)
    material(pult, 0, 0, 63, 63, ALU, base=2, seed=74)
    for n in range(6):
        cx = 6 + n * 7
        for y in range(10):
            for x in range(cx - 3, cx + 3):
                if math.hypot(x + 0.5 - cx, y + 0.5 - 4.5) < 2.7:
                    px(pult, x, y, GRAPHITE[1] if x != cx or y > 4 else WHITE[3])
    save(pult, "amp_pult")
    t = tex("amp_vorn", "leder", pult="amp_pult", ecke="alu")
    e = [box((1, 0.4, 3.4), (15, 1.4, 13.5), "#side"), box((1, 13.4, 3.4), (15, 14.4, 13.5), "#side"),
         box((1, 1.4, 3.4), (1.75, 13.4, 13.5), "#side"), box((14.25, 1.4, 3.4), (15, 13.4, 13.5), "#side")]
    e += korpus(1.75, 1.4, 14.25, 11, 4.2, 13.4, [(6.25, 4.7, 3.55)], 1.3) + kappe(14.25, 11, 4.2, 6.25, 4.7, 0.95, 1.3)
    e += [with_face(box((1.75, 11, 4.4), (14.25, 13.4, 13.4), "#side"), "north", "#pult", (0, 0, 12.5, 2.4)), box((13.3, 11.3, 4.3), (13.7, 11.7, 4.4), "#led", glow=True)]
    e += [box((x, y, 3.2), (x + 1.3, y + 1.3, 4.6), "#ecke") for x in (0.85, 13.85) for y in (0.25, 13.25)]
    e += [box((5, 14.4, 8), (5.8, 15.4, 9), "#foot"), box((10.2, 14.4, 8), (11, 15.4, 9), "#foot"), box((5, 15.4, 8), (11, 15.9, 9), "#foot")]
    e += feet(1.6, 14.4, 4, 13, 0.4)
    schreibe("verstaerker", t, e)


def linearray():
    """Line-Array: hängt an der Traverse, Element unter Element; oben der Flugrahmen, unten der Abschluss."""
    img = baffle(15, 7.4, GRAPHITE, 75)
    for u in (2.9, 12.1):
        driver(img, u, 3.7, 2.7, STAGE, ALU, GRAPHITE_HELL)
    for y in range(3, 27):                                # Hochton-Schlitz mit Lamellen
        for x in range(23, 37):
            px(img, x, y, GRAPHITE[0] if (y // 2) % 2 else GRAPHITE[4])
    save(img, "array_vorn")
    t = tex("array_vorn", "graphit", rahmen="alu_dunkel")
    e = []
    for y in (0.3, 8.3):
        e += korpus(0.5, y, 15.5, y + 7.4, 2.2, 12, [(2.9, 3.7, 2.25), (12.1, 3.7, 2.25)], 1.3)
        e += kappe(15.5, y + 7.4, 2.2, 2.9, 3.7, 0.65, 1.3) + kappe(15.5, y + 7.4, 2.2, 12.1, 3.7, 0.65, 1.3)
        e += [box((0.2, y - 0.3, 5), (0.5, y + 7.7, 6.4), "#rahmen"), box((15.5, y - 0.3, 5), (15.8, y + 7.7, 6.4), "#rahmen")]
    schreibe("array_kern", t, e)
    schreibe("array_oben", t, [box((0.2, 15.7, 3), (15.8, 16, 11), "#rahmen"), box((7.2, 15.5, 3.5), (8.8, 16.02, 10.5), "#foot")])
    schreibe("array_unten", t, [box((0.4, 0, 2.6), (15.6, 0.3, 11.6), "#rahmen"), box((1, 0.6, 2.1), (1.3, 0.9, 2.2), "#led", glow=True)])
    ganz("array", t, "kern", "oben", "unten")


def buehne(name, sub):
    """Bühnenbox: ganzer Block mit Lochblech um die Membranen. Kern immer, Rahmenleisten nur am Rand des Verbunds."""
    img = new(64)
    material(img, 0, 0, 63, 63, GRAPHITE, base=1, seed=66 if sub else 65, streak=False)
    grille(img, 0, 0, 16, 16, 0.32)
    L = [(8, 8, 6.4)] if sub else [(4.1, 4.1, 3), (11.9, 4.1, 3), (4.1, 11.9, 3), (11.9, 11.9, 3), (8, 8, 1.2)]
    for u, v, r in L:
        driver(img, u, v, r + 0.45, STAGE if r > 2 else ALU, STAGE if sub else ALU, GRAPHITE_HELL)
    save(img, name + "_vorn")
    t = tex(name + "_vorn", "buehne_seite", rahmen="rahmen", ecke="alu_dunkel")
    e = korpus(0, 0, 16, 16, 1, 16, L, 1.8 if sub else 1.3, stufe=sub)
    for u, v, r in L:
        e += kappe(16, 16, 1, u, v, r * 0.25, 1.8 if sub else 1.3, 0.5, "#rahmen" if sub else "#cap")
    schreibe(name + "_kern", t, e)
    b = 1.1
    leisten = {"oben": ((0, 16 - b, 0), (16, 16, 1)), "unten": ((0, 0, 0), (16, b, 1)),
               "links": ((16 - b, 0, 0), (16, 16, 1)), "rechts": ((0, 0, 0), (b, 16, 1))}
    for n, (f, to) in leisten.items():
        schreibe(f"{name}_{n}", t, [box(f, to, "#rahmen")])
    for v, ey in (("oben", (14.2, 16.05)), ("unten", (-0.05, 1.8))):       # Blech-Ecken: nur wo zwei Ränder zusammentreffen
        for s, ex in (("links", (14.2, 16.05)), ("rechts", (-0.05, 1.8))):
            schreibe(f"{name}_{v}_{s}", t, [box((ex[0], ey[0], -0.1), (ex[1], ey[1], 1.8), "#ecke")])
    for v, x in (("links", (15.95, 16.1)), ("rechts", (-0.1, 0.05))):      # Griffmulde an den Seiten
        schreibe(f"{name}_griff_{v}", t, [box((x[0], 6, 5), (x[1], 10, 11), "#rahmen"), box((x[0] - 0.05, 7, 6), (x[1] + 0.05, 9, 10), "#foot")])
    ganz(name, t, "kern", *leisten, *(f"{v}_{s}" for v in ("oben", "unten") for s in ("links", "rechts")), "griff_links", "griff_rechts")


def subwoofer():
    img = baffle(13, 11.5, GRAPHITE, 67)
    driver(img, 6.5, 5.75, 5.2, STAGE, ALU, ALU)
    save(img, "subwoofer_vorn")
    t = tex("subwoofer_vorn", "graphit", deckel="graphit_glatt", knopf="regler")
    e = feet(2, 14, 2, 14) + korpus(1.5, 0.5, 14.5, 12, 1.3, 14.5, [(6.5, 5.75, 4.75), (1.35, 10.2, 0.75), (11.65, 10.2, 0.75)], 1.7)
    e += [box((1.8, 12, 1.8), (14.2, 12.25, 14.2), "#deckel")] + kappe(14.5, 12, 1.3, 6.5, 5.75, 1.25, 1.7, 0.6)
    e += [with_face(box((5, 12.25, 5), (11, 12.4, 11), "#deckel"), "up", "#knopf"), box((6.6, 12.4, 7.2), (9.4, 13.6, 8.8), "#ring"),
          box((7.2, 12.4, 6.6), (8.8, 13.6, 9.4), "#ring"), box((7.85, 13.6, 6.7), (8.15, 13.65, 8), "#foot"),
          box((13.5, 11.2, 1.2), (13.95, 11.6, 1.3), "#led", glow=True)]
    e += [box((1.3, 2, 3), (1.5, 10.5, 13), "#ring"), box((14.5, 2, 3), (14.7, 10.5, 13), "#ring")]
    schreibe("subwoofer", t, e)


def regler():
    """Skala des Bassreglers von oben mit Leuchtring."""
    img = new()
    for y in range(32):
        for x in range(32):
            d = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            ang = math.degrees(math.atan2(x + 0.5 - 16, -(y + 0.5 - 16))) % 360
            on = 10 < d <= 13.5 and (ang >= 220 or ang <= 140)
            px(img, x, y, (mix(VIOLET[3], BLUE[3], ang / 360) if ang >= 220 or ang <= 60 else GRAPHITE[2]) if on else GRAPHITE[1])
    return img


def save(img, name):
    save_tex(RES, img, "boxen/" + name)


os.makedirs(os.path.join(RES, "assets/crazypc/textures/block/boxen"), exist_ok=True)
for n, i in (("graphit", plain(GRAPHITE, 52)), ("graphit_glatt", flat(GRAPHITE, 53, 1)), ("alu", flat(ALU, 54, 3)), ("alu_dunkel", flat(ALU, 55, 1)),
             ("gummi", flat(GRAPHITE, 56, 0)), ("kupfer", flat(COPPER, 57, 2)), ("weiss", flat(WHITE, 58, 3)), ("holz", wood()), ("regler", regler()),
             ("buehne_seite", plain(GRAPHITE, 59, 1)), ("led", flat([BLUE[4]] * 5, 60)), ("rahmen", flat(GRAPHITE, 61, 3)), ("weiss_dunkel", flat(WHITE, 62, 1)),
             ("horn", plain(HORN, 63)), ("horn_dunkel", flat(HORN, 64, 1)), ("leder", flat(LEDER, 65, 1))):
    save(i, n)
for f in (lautsprecher, regalbox, studiomonitor, einbau, standbox, soundbar, horn, verstaerker, linearray, subwoofer):
    f()
buehne("buehnenbox", False)
buehne("buehnensub", True)

# ---------------- Blockzustände ----------------
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}
B = "crazypc:block/boxen/"


def zustand(name, obj):
    path = os.path.join(RES, "assets/crazypc/blockstates", name + ".json")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def dreh(model, y=0, x=0):
    return {"model": B + model, **({"x": x} if x else {}), **({"y": y} if y else {})}


for block, model in (("speaker", "lautsprecher"), ("subwoofer", "subwoofer"), ("shelf_speaker", "regalbox"), ("studio_monitor", "studiomonitor"),
                     ("horn_speaker", "horn"), ("guitar_amp", "verstaerker")):
    zustand(block, {"variants": {f"facing={d}": dreh(model, y) for d, y in ROT.items()}})
zustand("panel_speaker", {"variants": {**{f"facing={d}": dreh("einbau", y) for d, y in ROT.items()}, "facing=up": dreh("einbau", 0, 270), "facing=down": dreh("einbau", 0, 90)}})
zustand("tower_speaker", {"multipart": [{"when": {"facing": d, "up": u, "down": n}, "apply": dreh("standbox_" + m, y)} for d, y in ROT.items()
                                        for u, n, m in (("false", "false", "einzeln"), ("true", "false", "unten"), ("true", "true", "mitte"), ("false", "true", "oben"))]})
SEITE = {"oben": "up", "unten": "down", "links": "left", "rechts": "right"}
for block, model, teile in (("soundbar", "soundbar", ["links", "rechts"]), ("line_array", "array", ["oben", "unten"]),
                            ("stage_speaker", "buehnenbox", None), ("stage_subwoofer", "buehnensub", None)):
    out = []
    for d, y in ROT.items():
        out.append({"when": {"facing": d}, "apply": dreh(model + "_kern", y)})
        for n in teile or [*SEITE, "oben_links", "oben_rechts", "unten_links", "unten_rechts", "griff_links", "griff_rechts"]:
            out.append({"when": {"facing": d, **{SEITE[k]: "false" for k in n.split("_") if k in SEITE}}, "apply": dreh(f"{model}_{n}", y)})
    zustand(block, {"multipart": out})
print("Boxen fertig")
