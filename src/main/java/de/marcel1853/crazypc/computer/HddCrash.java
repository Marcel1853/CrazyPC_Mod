package de.marcel1853.crazypc.computer;

import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.config.CrazyConfig;
import net.minecraft.util.RandomSource;

/** Ganz selten verschluckt sich eine HDD: blauer Bildschirm, danach startet der Computer von selbst neu. Dateien bleiben heil. */
final class HddCrash {
    /** Im Schnitt ein Absturz in 6 Stunden Laufzeit; die erste Minute nach dem Start nie. */
    private static final int MEAN_TICKS = 6 * 60 * 60 * 20, SAFE_TICKS = 60 * 20;
    /** So lange steht die Meldung da. */
    static final int RESTART_TICKS = 200;

    private HddCrash() {
    }

    static boolean due(Hardware hw, long ticksRunning, RandomSource random) {
        return hw.storage() == PartKind.HDD && ticksRunning > SAFE_TICKS && random.nextInt(MEAN_TICKS) == 0 && CrazyConfig.hddCrashes();
    }

    static void show(Terminal t, String language) {
        t.reset();
        t.setTextColor(0);
        t.setBackgroundColor(11);
        t.clear();
        String[] lines = {":(", "", "CrazyOS ist abgestürzt.", "", "Die Festplatte (HDD) antwortet nicht.", "Deine Dateien sind sicher.", "",
                "Der Computer startet gleich neu ...", "", "Tipp: SSD und NVMe stürzen nicht ab."};
        for (int i = 0; i < lines.length; i++) {
            t.setCursorPos(3, 3 + i);
            t.write(lines[i].length() < 3 ? lines[i] : Lang.tr(language, lines[i]));
        }
        t.setCursorBlink(false);
    }
}
