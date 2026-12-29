"""Reihe -2 rechts der Ausstellung: Kohlezug mit Fahrplan im Oval, in der Mitte pendelt die Automatik-Lok. Wird von gen_showcase.py aufgerufen."""


def bauen(Y, S, put, text, kabel, stand, vorfuehrung, fass, summon):
    x, z = stand(-2, True, "Elektrische Züge", "blue")
    W, E, N, M, Q = x + 6, x + 30, z + 1, z + 3, z + 5      # Kanten des Ovals, M = Gleis der Automatik-Lok
    netz = "{Types:%d}" % (1 << 14)

    def gleis(a, b, form, art="electric_rail"):
        put(a, Y, b, art, f"[shape={form}]", strict=True)

    def bahnhof(a, b, name):
        put(a, Y - 1, b, "creative_energy")
        put(a, Y, b, "station_rail", "[shape=east_west]", '{Station:"%s",Energy:{energy:100000}}' % name, strict=True)
        text(a + .5, Y + 1.7, b + .5, name, .8, "yellow")

    vorfuehrung(x + 20, z, "zuege", "Zugleitstelle", "Der Kohlezug fährt nach Fahrplan, der Computer bringt die Kohle zurück")
    kabel(x + 21, x + 25, z)
    put(x + 26, Y, z, "train_control", S, "{%OWNER%}")
    text(x + 26.5, Y + 1.55, z + .5, "block.crazypc.train_control", .9)
    for a in range(W + 1, E):
        gleis(a, N, "east_west")
        gleis(a, Q, "east_west", "fast_rail")
    for b in range(N + 1, Q):
        gleis(W, b, "north_south")
        gleis(E, b, "north_south")
    for a, b, form in ((W, N, "south_east"), (E, N, "south_west"), (W, Q, "north_east"), (E, Q, "north_west")):
        gleis(a, b, form)
    # Die Kistenlore steht zwei Schienen hinter der Lok: im Bahnhof Depot am Entlader, in Mine am Belader
    bahnhof(x + 16, N, "Depot")
    bahnhof(x + 18, N, "Mine")
    put(x + 14, Y, N + 1, "cart_unloader", "[facing=north]")
    put(x + 16, Y, N + 1, "cart_loader", "[facing=north]", '{Items:[{Slot:0b,id:"minecraft:coal",count:64},{Slot:1b,id:"minecraft:coal",count:64},{Slot:2b,id:"minecraft:coal",count:64}]}')
    kabel(x + 15, x + 19, z)                                 # unter dem Gleis hindurch zu Belader und Entlader
    for y, b in ((Y - 1, z), (Y - 2, z), (Y - 2, z + 1), (Y - 2, z + 2), (Y - 1, z + 2)):
        put(x + 15, y, b, "conduit", "", netz)
    # Item-Pipe dazwischen, zu beiden Seiten mit Mini-PC (fester Platz 3, West = 4, Ost = 5): der Computer schickt die Kohle zurück
    mini = ",".join('{At:%d,Items:[{Slot:10b,id:"crazypc:pipe_computer",count:1}]}' % (3 * 6 + d) for d in (4, 5))
    put(x + 15, Y, z + 2, "conduit", "", "{Types:%d,PipeManual:1b,Connectors:[%s]}" % (1 << 14 | 1 << 18, mini))
    summon("chest_minecart", x + 23.9, Y + .0625, N + .5, "")
    summon("crazypc:locomotive", x + 25.5, Y + .0625, N + .5, 'Rotation:[-90f,0f],Energy:100000,Couple:1b,%OWNER%,Mode:"GOTO",Target:"Mine",Plan:"TIME 8 Mine\\nEMPTY 0 Depot"', "Kohlezug")
    for a in range(x + 10, x + 27):
        gleis(a, M, "east_west")
    bahnhof(x + 9, M, "Alpha")
    bahnhof(x + 27, M, "Beta")
    summon("crazypc:wagon", x + 19.7, Y + .0625, M + .5, 'Rotation:[-90f,0f],Look:"steam"')
    summon("crazypc:auto_locomotive", x + 21.5, Y + .0625, M + .5, 'Rotation:[-90f,0f],Energy:100000,Couple:1b,%OWNER%,Mode:"SHUTTLE",Stay:5,Look:"steam"')
    text(x + 10.5, Y + 3.6, z + .6, "Mitte: Die Automatik-Lok fährt allein. Rechtsklick öffnet ihr Fenster", .8)
    fass(x + 2, z, "Züge und Schienen", ["crazypc:auto_locomotive 1", "crazypc:locomotive 1", "crazypc:wagon 1", "crazypc:wagon[crazypc:train_look=retro] 1", "crazypc:coupler 1", "minecraft:chest_minecart 1", "minecraft:rail 64", "crazypc:electric_rail 64", "crazypc:fast_rail 64",
                                             "crazypc:station_rail 8", "crazypc:train_control 1", "crazypc:cart_loader 2", "crazypc:cart_unloader 2", "crazypc:creative_energy 2",
                                             'crazypc:usb_stick_1[custom_name={translate:"%NAME%"},crazypc:drive_id=%DISK:train%] 1'])
