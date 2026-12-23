"""Entwurf: Funk in drei Stufen – Funkmodul (klein), Funkantenne (mittel), Sendemast (Multiblock, groß).

Aufruf: python3 design_radio.py <src/main/resources>
Erzeugt models/block/radio_v2/… und Texturen radio_v2_* (Texturen in radio_textures.py):
  modem[_on]              Funkmodul: Kästchen mit Glasblende, Signalbalken, zwei Gummiantennen, Buchsen hinten
  antenna[_on]            Funkantenne: Fußplatte, Anschlusskasten, Rohr und Yagi-Richtantenne
  mast_base               Sendemast unten: Betonfundament, Technikschrank, Kabelpritsche hoch zum Mast
  mast_segment[_red]      Gitterteil (stapelbar), weiß bzw. rot lackiert (abwechselnd) mit Steigleiter
  mast_top                Spitze: Plattform mit Geländer, drei Sektorantennen, Richtfunkschüssel, Blitzableiter,
                          rotes Flugwarnlicht
"""
import sys

import radio_textures as rt
from model_kit import box, with_face, write_model, save_tex

RES = sys.argv[1]
B = "crazypc:block/radio_v2_"
T = {k: B + k for k in ("case", "lid", "front", "back", "rubber", "jbox", "tube", "steel", "steel_red", "steel_white",
                        "plate", "cabinet", "cabinet_side", "panel", "dish", "light", "cable", "tray")}


def rot(e, axis, angle, origin):
    e["rotation"] = {"angle": angle, "axis": axis, "origin": list(origin)}
    return e


# ---------------- Stufe 1: Funkmodul ----------------
def modem(on):
    t = dict(T, front=B + ("front_on" if on else "front"))
    e = [
        box((3, 0.5, 4.5), (13, 3, 11.5), {"*": "#case", "up": "#lid"}),             # Gehäuse
        with_face(box((3.25, 0.75, 4.25), (12.75, 2.75, 4.5), "#case"), "north", "#front"),   # Glasblende vorn
        with_face(box((3.5, 0.75, 11.5), (12.5, 2.75, 11.75), "#case"), "south", "#back"),    # Buchsen hinten
        box((3.5, 3, 5), (12.5, 3.25, 11), "#lid"),                                    # Deckel, etwas abgesetzt
    ]
    for x in (3.25, 11.75):                                                            # Gummifüße
        for z in (4.75, 10.25):
            e.append(box((x, 0, z), (x + 1, 0.5, z + 1), "#rubber"))
    for x in (4.25, 10.75):                                                            # Antennen mit Gelenk
        e += [box((x - 0.25, 1.75, 11.5), (x + 1.25, 3.25, 12.25), "#tube"),
              rot(box((x, 3.25, 11.4), (x + 1, 13.5, 12.4), "#rubber"), "x", -22.5, (x + 0.5, 3.25, 11.9)),
              rot(box((x + 0.1, 13.5, 11.5), (x + 0.9, 14.25, 12.3), "#tube"), "x", -22.5, (x + 0.5, 3.25, 11.9))]
    if on:                                                                             # Blende leuchtet beim Senden
        e.append(box((3.25, 0.75, 4.24), (12.75, 2.75, 4.25), "#front", only=("north",), glow=True))
    write_model(RES, "radio_v2/modem" + ("_on" if on else ""), t, e, particle=B + "case")


# ---------------- Stufe 2: Funkantenne ----------------
def antenna(on):
    t = dict(T, jbox=B + ("jbox_on" if on else "jbox"))
    e = [
        box((2, 0, 2), (14, 1, 14), "#plate"),                                         # Fußplatte mit Bolzen
        with_face(box((4.5, 1, 4.5), (11.5, 6, 8.5), "#jbox"), "north", "#jbox"),      # Anschlusskasten
        box((7.25, 1.5, 3.75), (8.75, 3, 4.5), "#tube"),                               # Kabelverschraubung
        box((7.5, 1.75, 2), (8.5, 2.75, 3.75), "#cable"),
        box((7.25, 1, 8.5), (8.75, 13, 10), "#tube"),                                  # Mastrohr
        box((6.75, 5.5, 8), (9.25, 6.5, 10.5), "#steel"),                              # Rohrschellen
        box((6.75, 10.5, 8), (9.25, 11.5, 10.5), "#steel"),
        box((7.5, 12, 1), (8.5, 13, 16), "#tube"),                                     # Ausleger der Yagi
        box((6.5, 11.75, 8), (9.5, 13.25, 10.5), "#jbox"),                             # Halter
        box((7.6, 6, 10), (8.4, 12, 10.8), "#cable"),                                  # Kabel am Rohr
    ]
    for z, half in ((1.5, 3.0), (4, 3.5), (6.5, 4.0), (12, 5.5)):                      # Direktoren + Reflektor
        e.append(box((8 - half, 12.25, z), (8 + half, 12.75, z + 0.5), "#tube"))
    e += [box((4, 12.2, 9.75), (12, 12.8, 10.25), "#tube"),                            # Faltdipol
          box((4, 12.2, 10.75), (12, 12.8, 11.25), "#tube"),
          box((3.75, 12.2, 9.75), (4.25, 12.8, 11.25), "#tube"),
          box((11.75, 12.2, 9.75), (12.25, 12.8, 11.25), "#tube")]
    e.append(box((7.4, 13, 9), (8.6, 13.4, 9.6), "#light", glow=on))                   # Kontrolllicht
    write_model(RES, "radio_v2/antenna" + ("_on" if on else ""), t, e, particle=B + "jbox")


# ---------------- Stufe 3: Sendemast ----------------
def lattice(y0, y1, paint, lo=3.5, hi=12.5, w=1.25):
    s = "#" + paint
    e = []
    for x in (lo, hi - w):
        for z in (lo, hi - w):
            e.append(box((x, y0, z), (x + w, y1, z + w), s))                          # Eckpfosten
    for y in (y0, (y0 + y1) / 2):                                                      # Querstreben
        e += [box((lo, y, lo), (hi, y + 0.75, lo + 0.75), s), box((lo, y, hi - 0.75), (hi, y + 0.75, hi), s),
              box((lo, y, lo), (lo + 0.75, y + 0.75, hi), s), box((hi - 0.75, y, lo), (hi, y + 0.75, hi), s)]
    mid, span = (lo + hi) / 2, (y1 - y0) / 2
    for k in range(2):                                                                 # Diagonalen
        yc, ln = y0 + span * (k + 0.5), span * 1.41 / 2
        a = 45 if k else -45
        e += [rot(box((mid - ln, yc - 0.3, lo + 0.1), (mid + ln, yc + 0.3, lo + 0.6), s), "z", a, (mid, yc, lo)),
              rot(box((mid - ln, yc - 0.3, hi - 0.6), (mid + ln, yc + 0.3, hi - 0.1), s), "z", -a, (mid, yc, hi)),
              rot(box((lo + 0.1, yc - 0.3, mid - ln), (lo + 0.6, yc + 0.3, mid + ln), s), "x", a, (lo, yc, mid)),
              rot(box((hi - 0.6, yc - 0.3, mid - ln), (hi - 0.1, yc + 0.3, mid + ln), s), "x", -a, (hi, yc, mid))]
    e += [box((7.3, y0, 7.3), (8.7, y1, 8.7), "#cable"),                               # Speisekabel innen
          box((6.2, y0, 7.6), (6.8, y1, 8.4), "#cable")]
    return e


def ladder(y0, y1):
    """Steigleiter vorn (Norden) mit Holmen und Sprossen."""
    e = [box((6, y0, 2.5), (6.5, y1, 3), "#steel"), box((9.5, y0, 2.5), (10, y1, 3), "#steel"),
         box((6.5, y0, 3), (7, y1, 3.5), "#steel"), box((9, y0, 3), (9.5, y1, 3.5), "#steel")]
    y = y0 + 1
    while y < y1:
        e.append(box((6.5, y, 2.6), (9.5, y + 0.4, 2.9), "#steel"))
        y += 2
    return e


def mast():
    base = [
        box((0, 0, 0), (16, 1.5, 16), "#plate"),                                       # Betonfundament
        with_face(box((2, 1.5, 2), (14, 12.5, 14), "#cabinet_side"), "north", "#cabinet"),   # Technikschrank
        box((1.5, 12.5, 1.5), (14.5, 13.25, 14.5), "#steel_white"),                    # Dach mit Tropfkante
        box((3.5, 13.25, 3.5), (12.5, 14, 12.5), "#plate"),                            # Mastflansch
        box((13.5, 3, 7), (15, 15, 9), {"*": "#tray"}),                                # Kabelpritsche hinten rechts hoch
        box((13.75, 3, 7.5), (14.75, 16, 8.5), "#cable"),
        box((14, 1.5, 2.5), (14.75, 6, 3.25), "#cable"),                               # Erdungsleitung
        box((2.5, 1.5, 1.75), (4.5, 2, 2), "#cable"),                                  # Türdichtung unten
    ]
    for x in (3.5, 11.25):
        for z in (3.5, 11.25):
            base += [box((x, 14, z), (x + 1.25, 16, z + 1.25), "#steel_red"),          # Pfostenansätze
                     box((x - 0.25, 14, z - 0.25), (x + 1.5, 14.5, z + 1.5), "#steel")]  # Fußplatten
    write_model(RES, "radio_v2/mast_base", T, base, particle=B + "steel")
    for paint, name in (("steel_white", "mast_segment"), ("steel_red", "mast_segment_red")):
        write_model(RES, "radio_v2/" + name, T, lattice(0, 16, paint) + ladder(0, 16), particle=B + paint)
    top = lattice(0, 5, "steel_red") + ladder(0, 5) + [
        box((2, 5, 2), (14, 5.75, 14), "#plate"),                                      # Plattform
        box((7.25, 5.75, 7.25), (8.75, 15, 8.75), "#steel_white"),                     # Antennenträger
    ]
    for (x0, z0, x1, z1) in ((2, 2, 14, 2.5), (2, 13.5, 14, 14), (2, 2, 2.5, 14), (13.5, 2, 14, 14)):
        top += [box((x0, 7.5, z0), (x1, 8, z1), "#steel_red")]                         # Geländer
    for (x, z) in ((2, 2), (13.5, 2), (2, 13.5), (13.5, 13.5)):
        top.append(box((x, 5.75, z), (x + 0.5, 8, z + 0.5), "#steel_red"))
    top += [with_face(box((6.5, 8.5, 4.5), (9.5, 14.5, 5.5), "#panel"), "north", "#panel"),     # Sektorantennen
            with_face(box((10.5, 8.5, 6.5), (11.5, 14.5, 9.5), "#panel"), "east", "#panel"),
            with_face(box((4.5, 8.5, 6.5), (5.5, 14.5, 9.5), "#panel"), "west", "#panel"),
            box((7.5, 11, 5.5), (8.5, 12, 7.25), "#steel"), box((8.75, 11, 7.5), (10.5, 12, 8.5), "#steel"),
            box((5.5, 11, 7.5), (7.25, 12, 8.5), "#steel"),
            with_face(box((6, 7, 9.5), (10, 11, 10.5), "#panel"), "south", "#dish"),   # Richtfunkschüssel
            box((7.5, 8.5, 8.75), (8.5, 9.5, 9.5), "#steel"),
            box((7.6, 15, 7.6), (8.4, 17.5, 8.4), "#steel"),                           # Blitzableiter
            box((6.75, 15, 6.75), (9.25, 15.5, 9.25), "#steel_white"),
            box((7.1, 15.5, 7.1), (8.9, 16.75, 8.9), "#light", glow=True)]             # Flugwarnlicht
    write_model(RES, "radio_v2/mast_top", T, top, particle=B + "steel")


TEX = {"case": rt.case(), "lid": rt.lid(), "front": rt.modem_front(False), "front_on": rt.modem_front(True),
       "back": rt.modem_back(), "rubber": rt.antenna(), "jbox": rt.junction_box(False), "jbox_on": rt.junction_box(True),
       "tube": rt.alu_tube(), "steel": rt.steel(), "steel_red": rt.steel("red"), "steel_white": rt.steel("white"),
       "plate": rt.plate(), "cabinet": rt.cabinet(), "cabinet_side": rt.cabinet_side(), "panel": rt.panel(),
       "dish": rt.dish(), "light": rt.light(), "cable": rt.cable(), "tray": rt.tray()}
for name, img in TEX.items():
    save_tex(RES, img, "radio_v2_" + name)
for on in (False, True):
    modem(on)
    antenna(on)
mast()
print("Funk-Entwürfe fertig")
