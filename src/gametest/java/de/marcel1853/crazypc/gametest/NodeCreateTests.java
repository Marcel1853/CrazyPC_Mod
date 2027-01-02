package de.marcel1853.crazypc.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

import static de.marcel1853.crazypc.gametest.CreateTests.put;

/** Die Blueprint-Bausteine für die Mod Create an echten Maschinen. Läuft nur, wenn Create in run-gametest/mods liegt. */
final class NodeCreateTests {
    private NodeCreateTests() {
    }

    private static final BlockPos PC = new BlockPos(3, 1, 3);

    private static final String MACHINES = """
            ac_create_speed ¦ drehzahl=-48 ¦ sleep(0.2) gleich(g("create_motor").getTargetSpeed(), -48)
            da_create ¦ geraet=MOTOR;wert=speed ¦ gleich(o.ergebnis, -48)
            da_create ¦ geraet=MOTOR;wert=gibtsnicht ¦ gleich(o.ergebnis, nil)
            ac_create_filter ¦ item=minecraft:gold_ingot ¦ gleich(g("create_filter").getFilter(), "minecraft:gold_ingot")
            ac_create_filter ¦ item= ¦ gleich(g("create_filter").getFilter(), nil)
            ac_create_value ¦ geraet=MOTOR;wert=32 ¦ sleep(0.2) gleich(g("create_motor").getTargetSpeed(), 32)
            ac_create_nixie ¦ text=Hi ¦ sleep(0.1) gleich(g("create_nixie").getStatus().text, "Hi")
            ac_create_nixie ¦ text=42 ¦ sleep(0.1) gleich(g("create_nixie").getStatus().text, "42")
            """;

    /** Läuft in {@link CreateTests#zug}: Zwei Zugtests zugleich kämen sich in die Quere, weil die Bahnhöfe aus derselben Vorlage stammen. */
    static final String TRAIN = "ac_create_send ¦ ziel=Zwei ¦ warte(\"Abfahrt\", 5, function() return not g(\"create_station\").isTrainPresent() end)\n";

    static final String ALL = MACHINES + TRAIN;

    static void maschinen(GameTestHelper h) {
        if (CreateTests.missing(h)) return;
        put(h, PC.west(), "create:creative_motor[facing=up]");
        put(h, PC.above(), "create:brass_funnel[facing=up,extracting=true]");
        put(h, PC.east(), "create:nixie_tube");
        CreateTests.run(h, PC, 9994, NodeRig.START + "sleep(1)\n" + NodeRig.cases(MACHINES.replace("MOTOR", "right")));
        CreateTests.succeedWhenAll(h, 9994);
    }
}
