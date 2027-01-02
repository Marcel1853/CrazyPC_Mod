"""Reihe -1 der Ausstellung: Rechenzentrum mit Solarstrom und Wasserkühlung. Wird von gen_showcase.py aufgerufen."""


def bauen(Y, S, put, fill, text, kabel, stand, pc_nbt):
    fill(327, Y - 1, 240, 333, Y - 1, 281, "smooth_stone")
    for a in (326, 334):
        fill(a, Y - 1, 240, a, Y - 1, 281, "gray_concrete")
    for b in (243, 250, 257, 264, 270, 277):
        put(330, Y - 1, b, "minecraft:sea_lantern")
    x, z = stand(-1, False, "Rechenzentrum", "cyan")
    BUND = 1 << 5 | 1 << 16 | 1 << 17                 # Netzwerk (Limette), Wasser, Strom in einem Block
    put(x + 2, Y, z, "computer", S, pc_nbt("rechenzentrum", 2))
    for a in range(3):
        for y in (1, 2):
            put(x + 2 + a, Y + y, z, "advanced_expandable_monitor", S)
    text(x + 3.5, Y + 3.75, z + .6, "Leitstand", 1.3, "aqua")
    text(x + 3.5, Y + 3.25, z + .6, "Pause, Normal oder Volllast antippen", .7)
    nr = 0
    for y in (1, 0):
        for a in range(4):                            # Serverwand 4 × 2 Racks mit je zwei Einschüben
            bays = []
            for bay in (0, 2):
                nr += 1
                bays.append('Bay%d:{On:1b,Parts:[{id:"crazypc:cpu_2",count:1},{id:"crazypc:ram_3",count:1},{id:"crazypc:ram_3",count:1},{id:"crazypc:ssd",count:1,components:{"crazypc:drive_id":%%DRIVE:arbeiter %d%%}},{id:"crazypc:water_block",count:1},{},{},{},{},{}]}' % (bay, nr))
            put(x + 8 + a, Y + y, z, "server_rack", S, "{Energy:{energy:200000},%s}" % ",".join(bays))
    text(x + 10, Y + 2.9, z + .6, "Serverwand mit 16 Servern", .9)
    fill(x + 13, Y - 1, z, x + 17, Y - 1, z, "water")      # unter den Pumpen, in einer Reihe also endlos
    for a in (13, 15, 17):
        put(x + a, Y, z, "pump", S)
    text(x + 15.5, Y + 1.6, z + .5, "3 Pumpen", .9)
    for a, b, y in ((a, b, y) for a in (19, 20) for b in (0, 1) for y in (0, 1)):
        put(x + a, Y + y, z + b, "tank", "", "{Water:16000,Coolant:1b}")
    text(x + 20, Y + 2.6, z + 1, "Tank mit Kühlflüssigkeit", .9)
    for c in (22, 26, 30):
        for a in range(3):
            put(x + c + a, Y, z, "radiator", "[axis=x,prev=%s,next=%s]" % (str(a > 0).lower(), str(a < 2).lower()), strict=True)
    text(x + 27.5, Y + 1.7, z + .5, "3 lange Radiatoren", .9)
    kabel(x + 2, x + 33, z - 1, BUND)
    # Strom und Netzwerk unter der Straße hindurch zu den Solarfeldern
    UNTEN = 1 << 5 | 1 << 17
    put(x + 33, Y - 1, z - 1, "conduit", "", "{Types:%d}" % UNTEN)
    kabel(x + 33, 363, z - 1, UNTEN, Y - 2)
    fill(335, Y - 1, 266, 369, Y - 1, 276, "polished_andesite")
    fill(335, Y - 1, 277, 369, Y - 1, 277, "yellow_concrete")
    for a in (337, 349):
        for c in range(10):
            for b in range(10):
                put(a + c, Y, 267 + b, "solar_panel")
    for a in (340, 352, 361, 363):
        put(a, Y - 1, z - 1, "conduit", "", "{Types:%d}" % UNTEN)
    for a, b, y in ((a, b, y) for a in (361, 362) for b in (0, 1) for y in range(3)):
        put(a, Y + y, z - 1 + b, "power_cell", "", "{Energy:{energy:300000}}")
    put(363, Y, z - 1, "adapter", "[facing=west]")
    text(348, Y + 2.6, 272, "Zwei Solarfelder (je 10×10) versorgen das Rechenzentrum", 1.2, "gold")
    text(362, Y + 3.7, 270, "Powercells für die Nacht", .9)
