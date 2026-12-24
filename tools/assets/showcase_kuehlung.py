"""Reihe -2 der Ausstellung: zwei gleiche Kühlkreisläufe, links mit Wasser, rechts mit Kühlflüssigkeit. Wird von gen_showcase.py aufgerufen."""

PC = '{On:1b,Energy:{energy:50000},Parts:[{id:"crazypc:cpu_3",count:1},{id:"crazypc:ram_2",count:1},{},{id:"crazypc:ssd",count:1,components:{"crazypc:drive_id":%DRIVE:vergleich%}},{id:"crazypc:water_block",count:1},{},{id:"crazypc:gpu_2",count:1},{}]}'


def bauen(Y, S, put, fill, text, kabel, stand, fass):
    x, z = stand(-2, False, "Wasser oder Kühlflüssigkeit?", "light_blue")
    for a, titel, inhalt in ((2, "Kreislauf mit Wasser", "{Water:16000}"), (15, "Kreislauf mit Kühlflüssigkeit", "{Water:16000,Coolant:1b}")):
        a += x
        put(a, Y - 1, z, "creative_energy")
        put(a, Y, z, "computer", S, PC)
        for b in range(3):
            for y in (1, 2):
                put(a + b, Y + y, z, "advanced_expandable_monitor", S)
        text(a + 1.5, Y + 3.5, z + .6, titel, 1.3, "aqua")
        put(a + 4, Y - 1, z, "creative_energy")
        put(a + 4, Y, z, "pump", S)
        for y in (0, 1):
            put(a + 6, Y + y, z, "tank", "", inhalt)
        put(a + 8, Y, z, "radiator", "[axis=x]")
        kabel(a, a + 8, z - 1, 1 << 16)
    text(x + 12.5, Y + 4.3, z + 1, "Gleicher Computer, gleiche Last, je ein Radiator", 1, "gold")
    put(x + 27, Y, z, "tank")
    text(x + 27.5, Y + 1.55, z + .5, "Leerer Tank: Kühlflüssigkeit in die Hand und anklicken", .8)
    fass(x + 30, z, "Kühlflüssigkeit und Zutaten", ["crazypc:coolant 16", "minecraft:water_bucket 1", "minecraft:snowball 2", "minecraft:lapis_lazuli 1", "crazypc:plastic_sheet 1", "minecraft:crafting_table 1"])
