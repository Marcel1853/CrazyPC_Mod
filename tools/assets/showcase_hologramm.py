"""Reihe -3 der Ausstellung: Hologramm-Beamer am Boden und an der Decke, zwei Tische. Wird von gen_showcase.py aufgerufen."""


def bauen(Y, S, put, text, stand, rechner, fass, disk):
    x, z = stand(-3, False, "Hologramme", "light_blue")
    put(x + 6, Y, z + 3, "holo_projector", S, "{Size:5d,Height:0d}")
    rechner(x + 7, Y, z + 3, "hologramm sonne")
    text(x + 6.5, Y + 5.6, z + 3.5, "Hologramm-Beamer: 5 Blöcke groß, möglich sind 16", .9)
    # An der Decke, die Leitung läuft hinten hinauf
    rechner(x + 16, Y, z, "hologramm werte")
    for y in range(6):
        put(x + 16, Y + y, z - 1, "conduit", "", "{Types:%d}" % (1 << 14))
    put(x + 16, Y + 5, z, "holo_projector", "[face=ceiling,facing=south]", "{Size:3d,Height:0d}")
    text(x + 16.5, Y + 1.5, z + 1.1, "An der Decke: Messwerte dieses Computers", .8)
    for a, programm, titel in ((22, "uhr", "Uhr"), (27, "haus", "Haus aus Blöcken")):
        put(x + a, Y, z, "holo_table", S, "{Size:1d}")
        rechner(x + a + 1, Y, z, "hologramm " + programm)
        text(x + a + .5, Y + 2.7, z + .5, titel, .9)
    text(x + 25, Y + 4.3, z + .6, "Programme ändern: Rechtsklick auf einen Computer. Er braucht eine Grafikkarte", .7)
    fass(x + 32, z, "Zum Ausprobieren", ["crazypc:holo_table 1", "crazypc:holo_projector 1", "crazypc:gpu_2 1", "crazypc:expansion_unit 1", "crazypc:network_cable_blue 16", disk])
