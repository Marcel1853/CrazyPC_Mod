"""Entwurf: CrazyPC-Datenbunker – Fundort des Chunk-Ankers (nicht herstellbar).

Aufruf: python3 design_bunker.py <ausgabe.json>
Schreibt die Blockliste [{"x", "y", "z", "b", "f", "lvl"}] (b = Blockname, f = Blickrichtung für Modell-Blöcke,
lvl = Ebene für die Vorschau). Daraus wird später die Strukturdatei (NBT) gebaut; vorerst dient sie der Vorschau
in Blockbench.

Grundsatz: nur wenige echte CrazyPC-Blöcke (man soll sie craften, nicht abbauen) und nichts voll besetzt – Racks ohne
Einschübe, Computer ohne Teile. Der Rest sind ausgeschlachtete Hüllen aus Vanilla-Blöcken ("husk", glatter Basalt).
Beute: nur einzelne Teile, nie ein vollständiger Satz (z. B. höchstens zwei von CPU, RAM, Speicher; keine Einschübe).

Aufbau (Erdoberfläche auf Höhe 13):
- Bunkerhaus oben (7 × 7) mit Warnstreifen, Mast-Stumpf auf dem Dach, Leiter nach unten
- Ebene 1 – Serverhalle (17 × 15): Reihen kaputter Server-Racks, Kontrollpult, Zombie-Spawner im Mittelgang
- Ebene 2 – Technik (17 × 15): Pumpen, Radiatoren, Tanks, Powercells, überfluteter Teil, Lagerraum,
  Skelett-Spawner
- Ebene 3 – Tresor (11 × 9, Tiefenschiefer): Beutetruhe auf Sockel im Gitterkäfig, zwei Spawner (Höhlenspinne)
"""
import json
import random
import sys

rnd = random.Random(7)
blocks = {}
GROUND = 13


def put(x, y, z, b, f=None, lvl=None):
    if lvl is None:
        lvl = "oben" if y >= 12 else "ebene1" if y >= 8 else "ebene2" if y >= 4 else "ebene3"
    blocks[(x, y, z)] = {"x": x, "y": y, "z": z, "b": b, "lvl": lvl, **({"f": f} if f else {})}


def clear(x, y, z):
    blocks.pop((x, y, z), None)


def concrete():
    r = rnd.random()
    return "cracked_stone_bricks" if r < 0.15 else "mossy_stone_bricks" if r < 0.22 else "gray_concrete"


def deepslate():
    r = rnd.random()
    return "cracked_deepslate_tiles" if r < 0.2 else "chiseled_deepslate" if r < 0.27 else "deepslate_tiles"


def room(x0, x1, z0, z1, floor, wall, floor_block, ceiling=None, height=3):
    """Raum: Boden auf Höhe floor, Wände bis floor + height, Decke (falls angegeben) darüber."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            put(x, floor, z, floor_block() if callable(floor_block) else floor_block)
            if ceiling:
                put(x, floor + height + 1, z, ceiling() if callable(ceiling) else ceiling)
            if x in (x0, x1) or z in (z0, z1):
                for y in range(floor + 1, floor + height + 1):
                    put(x, y, z, wall())


def ladder(x, z, y0, y1, face):
    """Leiter von y0 bis y1; Löcher in Böden/Decken dazwischen werden freigeräumt."""
    for y in range(y0, y1 + 1):
        clear(x, y, z)
        put(x, y, z, "ladder", face)


def ceiling_block():
    return "light_gray_concrete" if rnd.random() < 0.85 else "cracked_stone_bricks"


# ---------------- Ebene 3: Tresor (x 3..13, z 3..11, Boden 0, Decke 4 = Boden von Ebene 2)
room(3, 13, 3, 11, 0, deepslate, "polished_blackstone_bricks")
for z in range(4, 11):                                   # Tresorwand aus Eisen mit Tür: Vorraum (x 4..6) | Tresor
    for y in (1, 2, 3):
        if not (z == 7 and y < 3):
            put(7, y, z, "iron_block")
put(7, 1, 7, "iron_door_bottom", "west")
put(7, 2, 7, "iron_door_top", "west")
put(6, 2, 6, "stone_button", "west")                     # Knöpfe zum Öffnen der Tresortür
put(8, 2, 6, "stone_button", "east")
for x, z in ((8, 4), (12, 4), (8, 10), (12, 10)):          # Säulen im Tresor
    for y in (1, 2, 3):
        put(x, y, z, "chiseled_deepslate")
for x in range(9, 12):                                   # Gitterkäfig um den Sockel, zur Tür hin offen
    for z in range(6, 9):
        if (x, z) not in ((10, 7), (9, 7)):
            for y in (1, 2):
                put(x, y, z, "iron_bars")
put(10, 1, 7, "iron_block")
put(10, 2, 7, "chest", "west")                           # Beute: Chunk-Anker (selten), Teile, Disketten
for x, z in ((5, 9), (5, 5)):
    put(x, 1, z, "spawner")                              # Höhlenspinnen im Vorraum
for x, z in ((9, 5), (11, 5), (9, 9), (11, 9)):
    put(x, 1, z, "redstone_lamp_on")                     # Bodenlampen um den Käfig
put(12, 1, 5, "barrel")
put(12, 1, 9, "barrel")
put(4, 3, 9, "cobweb")
put(6, 3, 4, "cobweb")

# ---------------- Ebene 2: Technik (x 0..16, z 0..14, Boden 4, Decke 8 = Boden von Ebene 1)
room(0, 16, 0, 14, 4, concrete, "smooth_stone")
for x in range(2, 8):                                    # Kühlanlage in der Mitte: Radiatoren Rücken an Rücken
    for z, f in ((4, "north"), (5, "south")):
        if (x, z) == (2, 4):
            put(x, 5, z, "crazypc:pump_v2/off", f)
        elif (x, z) in ((3, 4), (4, 5)):
            put(x, 5, z, "crazypc:radiator_v2/off", f)
        else:
            put(x, 5, z, "husk")
put(10, 5, 2, "crazypc:tank_v2/item")                    # ein Tank (leer), Rest ausgebaut
for x, z in ((11, 2), (10, 3), (14, 2), (15, 2), (14, 3)):
    put(x, 5, z, "husk")
for x in range(9, 16):                                   # überfluteter Teil
    for z in range(8, 14):
        if rnd.random() < 0.9:
            put(x, 5, z, "water")
for z in range(8, 14):                                   # Lagerraum im Westen
    if z != 10:
        for y in (5, 6, 7):
            put(5, y, z, concrete())
for x, z in ((1, 9), (2, 9), (1, 11), (3, 13), (1, 13), (2, 13), (4, 9)):
    put(x, 5, z, "barrel")
put(1, 6, 13, "barrel")
put(8, 5, 9, "spawner")                                  # Skelette
for x, z in ((4, 4), (12, 4), (8, 10)):
    put(x, 8, z, "redstone_lamp_on")
for x, y, z in ((1, 7, 1), (15, 7, 6), (6, 7, 13)):
    put(x, y, z, "cobweb")
for x, z in ((8, 12), (7, 12)):
    put(x, 5, z, "cobblestone")

# ---------------- Ebene 1: Serverhalle (x 0..16, z 0..14, Boden 8, Decke 12)
room(0, 16, 0, 14, 8, concrete, "polished_andesite", ceiling_block)
for x in (5, 9, 13):                                     # Rack-Reihen, einige ausgebaut
    for z in (2, 3, 4, 10, 11, 12):
        f = "east" if x != 13 else "west"
        if (x, z) in ((5, 3), (9, 11), (13, 2)):
            put(x, 9, z, "crazypc:server_rack_v2/single", f)   # echt, aber leer (keine Einschübe)
        elif rnd.random() < 0.8:
            put(x, 9, z, "husk")
            if rnd.random() < 0.6:
                put(x, 10, z, "husk")
        else:
            put(x, 9, z, "cobweb")
for z in range(5, 10):                                   # Rack-Wand an der Ostwand
    if z != 7:
        put(15, 9, z, "husk")
        if rnd.random() < 0.6:
            put(15, 10, z, "husk")
put(9, 9, 7, "spawner")                                  # Zombies im Mittelgang
for x in (1, 2, 3):                                      # Kontrollpult an der Westwand
    put(x, 9, 13, "desk")
put(2, 10, 13, "crazypc:computer_v2/off", "north")       # echt, aber ohne Teile
for x, z in ((3, 7), (7, 3), (11, 11), (15, 7)):
    put(x, 12, z, "redstone_lamp_on")
for x, z in ((6, 7), (7, 8)):
    put(x, 9, z, "cobblestone")
clear(11, 12, 7)                                         # eingestürzte Stelle in der Decke
put(11, 9, 7, "cobblestone")
put(15, 11, 1, "cobweb")

# ---------------- Oben: Bunkerhaus (x 0..6, z 0..6), Boden = Decke der Halle
room(0, 6, 0, 6, 12, concrete, "polished_andesite", "light_gray_concrete")
put(3, 13, 0, "iron_door_bottom", "north")
put(3, 14, 0, "iron_door_top", "north")
put(2, 14, -1, "stone_button", "north")                  # Knöpfe außen und innen
put(2, 14, 1, "stone_button", "south")
for x in (2, 3, 4):
    put(x, 15, 0, "yellow_concrete" if x != 3 else "black_concrete")
for x in range(7):                                       # Brüstung, teils weggebrochen
    for z in range(7):
        if (x in (0, 6) or z in (0, 6)) and rnd.random() < 0.6:
            put(x, 17, z, "stone_bricks" if rnd.random() < 0.6 else "mossy_cobblestone")
put(3, 17, 3, "gray_concrete")                           # Mast-Stumpf (Sockel ausgebaut)
put(3, 18, 3, "crazypc:radio_v2/mast_segment")
put(3, 19, 3, "crazypc:radio_v2/mast_segment_red")
put(5, 17, 5, "chiseled_stone_bricks")                   # Lüftung
put(5, 18, 5, "iron_bars")

# ---------------- Leitern zwischen den Ebenen
ladder(1, 3, 9, 13, "east")                              # Haus → Halle
ladder(15, 13, 5, 8, "west")
clear(15, 9, 13)
put(15, 9, 13, "ladder", "west")                             # Halle → Technik
ladder(4, 7, 1, 4, "east")                               # Technik → Tresor

mod = sum(1 for b in blocks.values() if b["b"].startswith("crazypc:"))
json.dump(sorted(blocks.values(), key=lambda b: (b["y"], b["z"], b["x"])), open(sys.argv[1], "w"), indent=1)
print(f"Bunker: {len(blocks)} Blöcke, davon {mod} CrazyPC-Blöcke, Erdoberfläche auf Höhe {GROUND}")
