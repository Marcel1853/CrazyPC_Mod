"""Reihe -3 der Ausstellung, rechts: der Schmelzofen in drei Stufen mit Bildschirm. Wird von gen_showcase.py aufgerufen."""

ERZE = ("minecraft:raw_iron", "minecraft:raw_copper", "minecraft:raw_gold", "crazypc:raw_tin", "crazypc:raw_silver", "crazypc:raw_titanium")


def bauen(Y, S, put, text, stand, vorfuehrung, fass, befuellen):
    x, z = stand(-3, True, "Schmelzofen", "orange")

    def ofen(a, stufe, titel, links=0):
        """Würfel aus 2 × 2 × 2: Kern unten vorn links, der Anschluss rechts daneben, der Rest Wände."""
        for dx in (0, 1):
            for dy in (0, 1):
                for dz in (0, 1):
                    if (dx, dy, dz) != (0, 0, 1):
                        put(x + a + dx, Y + dy, z + dz, "smelter_%s_%d" % ("port" if (dx, dy, dz) == (1, 0, 1) else "wall", stufe))
        if stufe > 1:
            put(x + a + 1, Y - 1, z + 1, "creative_energy")
        put(x + a, Y, z + 1, "smelter_core_%d" % stufe, S)
        for i in range(2 * stufe):
            befuellen(x + a, z + 1, 2 * i, ERZE[i if stufe > 1 else i % 2] + " 64")
        if stufe == 1:
            befuellen(x + a, z + 1, 4, "minecraft:coal 64")
        text(x + a + 1 - links, Y + 2.6, z + 1.5, titel, .9)

    put(x + 3, Y, z + 1, "heat_generator", S)
    text(x + 2.9, Y + 1.5, z + 2.2, "block.crazypc.heat_generator", .9)
    ofen(4, 1, "Stufe 1: mit Kohle, 2 Reihen")
    ofen(11, 2, "Stufe 2: mit Strom, 4 Reihen")
    ofen(18, 3, "Stufe 3: mit Strom, 6 Reihen", 1.4)
    vorfuehrung(x + 20, z + 1, "schmelzofen", "Ofen am Computer", "Hitze und Reihen, mit Schalter zum Ausmachen")
    text(x + 12, Y + 4.2, z + .6, "Acht Blöcke einer Stufe: ein Ofenkern, sechs Ofenwände und ein Ofen-Anschluss", .8)
    fass(x + 27, z + 1, "Zum Nachbauen", ["crazypc:smelter_%s_%d %d" % (t, s, n) for s in (1, 2, 3) for t, n in (("core", 1), ("wall", 6), ("port", 1))])
    fass(x + 31, z + 1, "Erz und Upgrades", [e + " 64" for e in ERZE] + ["minecraft:coal 64"] + ["crazypc:" + u + " 4" for u in ("machine_upgrade_speed", "smelter_upgrade_fuel", "machine_upgrade_eco", "smelter_upgrade_insulation")])
