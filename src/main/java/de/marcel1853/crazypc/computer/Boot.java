package de.marcel1853.crazypc.computer;

import de.marcel1853.crazypc.api.CrazyPcApi;
import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.core.init.ModSounds;

import java.util.Set;

/** Startphase nach dem Einschalten: Wie lange sie dauert und wie sie klingt, hängt vom Startlaufwerk ab. */
final class Boot {
    /** Startlaufwerke mit Startdauer in Ticks. */
    enum Medium {
        CREATIVE("Kreativ-Speicher", 20), NVME("NVMe", 30), SSD("SSD", 50), NONE("–", 40), HDD("HDD", 120), FLOPPY("Diskette", 160);

        final String label;
        final int ticks;

        Medium(String label, int ticks) {
            this.label = label;
            this.ticks = ticks;
        }

        /** Festplatte im Computer; ohne sie eine Diskette mit Autostart in einem Laufwerk daneben. */
        static Medium of(Computer c) {
            PartKind storage = c.hardware().storage();
            if (storage == PartKind.CREATIVE_STORAGE) return CREATIVE;
            if (storage == PartKind.NVME) return NVME;
            if (storage == PartKind.SSD) return SSD;
            if (storage != null) return HDD;
            boolean start = c.fileSystem().exists("disk/startup.lua") || c.fileSystem().exists("disk/startup")
                    || CrazyPcApi.languages().keySet().stream().anyMatch(e -> c.fileSystem().exists("disk/startup." + e));
            return start ? FLOPPY : NONE;
        }
    }

    /** Eingaben beim Hochfahren gehen nicht verloren, die Shell bekommt sie danach. */
    private static final Set<Object> KEPT = Set.of("key", "char", "paste", "terminate", "crazyos_run");
    private static final int BAR = 30;

    private final Computer computer;
    final Medium medium;
    private int tick;

    Boot(Computer computer) {
        this.computer = computer;
        this.medium = Medium.of(computer);
        line(0, 3, "CrazyPC BIOS");
        computer.host.playSound(ModSounds.COMPUTER_POWER.get());
    }

    /** Was das Einschalten verhindert (zwei Zeilen) oder null. */
    static String @org.jspecify.annotations.Nullable [] problem(ComputerHost host, Hardware hw) {
        if (hw.cpu() == null) return new String[]{"Kein Prozessor eingebaut.", "Schleichen + Rechtsklick: Teile einbauen."};
        if (hw.ram().isEmpty()) return new String[]{"Kein Arbeitsspeicher eingebaut.", "Schleichen + Rechtsklick: Teile einbauen."};
        if (!host.hasEnergyFor(hw.energyPerTick(0.1))) return new String[]{"Kein Strom.", "Der Computer braucht Energie (FE/RF)."};
        if (host.isOverheated()) return new String[]{"Zu heiß!", "Erst abkühlen lassen."};
        return null;
    }

    static boolean keeps(Object event) {
        return KEPT.contains(event);
    }

    /** Fortschritt in Promille, für den Startbildschirm von CrazyOS. */
    int progress() {
        return Math.min(1000, 1000 * tick / medium.ticks);
    }

    /** Ein Tick weiter; true, sobald das Betriebssystem starten kann. */
    boolean tick() {
        tick++;
        Hardware hw = computer.hardware();
        if (tick == 6) line(2, 0, tr("Prozessor") + ": " + hw.cpu().luaName() + "  OK");
        if (tick == 10) line(3, 0, tr("Arbeitsspeicher") + ": " + hw.ram().size() + "×  OK");
        if (tick == 14) {
            line(4, 0, tr("Startlaufwerk") + ": " + tr(medium.label));
            line(6, 8, tr("CrazyOS wird geladen ..."));
            computer.host.playSound(ModSounds.BEEP.get());
        }
        if (tick >= 14 && tick % 2 == 0) {
            int done = Math.min(BAR, BAR * (tick - 14) / (medium.ticks - 14));
            line(7, 3, "[" + "#".repeat(done) + ".".repeat(BAR - done) + "] " + 100 * done / BAR + " %");
        }
        sound();
        return tick >= medium.ticks;
    }

    /** Kurze Stücke statt eines langen Tons: Beim Ausschalten ist es sofort still. SSD und NVMe hört man nicht. */
    private void sound() {
        if (medium == Medium.HDD) {
            if (tick == 4) computer.host.playSound(ModSounds.HDD_SPINUP.get());
            if (tick >= 44 && tick < medium.ticks - 10 && (tick - 44) % 20 == 0) computer.host.playSound(ModSounds.HDD_SEEK.get());
        } else if (medium == Medium.FLOPPY && tick >= 20 && tick < medium.ticks - 10 && tick % 20 == 0) {
            computer.host.playSound(ModSounds.FLOPPY_READ.get());
        }
    }

    private String tr(String text) {
        return Lang.tr(computer.language, text);
    }

    private void line(int y, int color, String text) {
        computer.terminal.setTextColor(color);
        computer.terminal.setCursorPos(1, y + 1);
        computer.terminal.write(text);
        computer.terminal.setTextColor(0);
    }
}
