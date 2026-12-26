package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.TestAccess;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;

/** Spieltests für Stromverbrauch und Hitze. */
final class EnergyHeatTests {
    private EnergyHeatTests() {
    }

    private static final BlockPos PC = new BlockPos(2, 1, 2);

    private static Computer.State state(ComputerBlockEntity be) {
        return be.getComputer().getState();
    }

    /** Ohne Strom darf der Computer nicht starten. */
    static void stromFehlt(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9201);
        h.runAfterDelay(2, () -> be.getComputer().turnOn());
        h.runAfterDelay(5, () -> {
            if (state(be) != Computer.State.OFF) throw h.assertionException(Component.literal("Computer läuft ohne Strom"));
            if (!TestRig.screenContains(be.getComputer().terminal, "Kein Strom")) {
                throw h.assertionException(Component.literal("Meldung fehlt: " + TestRig.screen(be.getComputer().terminal)));
            }
            h.succeed();
        });
    }

    /** Der Kreativ-Energieblock füllt den Speicher, der Computer läuft und verbraucht Strom. */
    static void stromKreativ(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9202);
        TestRig.power(h, PC);
        h.runAfterDelay(3, () -> be.getComputer().turnOn());
        h.succeedWhen(() -> {
            if (state(be) != Computer.State.RUNNING) throw h.assertionException(Component.literal("Computer läuft nicht: " + state(be)));
            if (be.getEnergyStored() <= 0) throw h.assertionException(Component.literal("Kein Strom gespeichert"));
            if (be.getEnergyUsage() <= 0) throw h.assertionException(Component.literal("Verbrauch ist 0"));
        });
    }

    /** Geht der Strom aus, schaltet sich der Computer mit Meldung ab. */
    static void stromLeer(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9203);
        be.energy.set(60);
        h.runAfterDelay(2, () -> {
            be.getComputer().turnOn();
            if (state(be) != Computer.State.RUNNING) {
                throw h.assertionException(Component.literal("Start mit Reststrom klappte nicht: " + TestRig.screen(be.getComputer().terminal)));
            }
        });
        h.runAfterDelay(4, () -> h.succeedWhen(() -> {
            if (state(be) != Computer.State.OFF) throw h.assertionException(Component.literal("Läuft noch, Strom: " + be.getEnergyStored()));
            if (!TestRig.screenContains(be.getComputer().terminal, "Kein Strom mehr")) {
                throw h.assertionException(Component.literal("Meldung fehlt: " + TestRig.screen(be.getComputer().terminal)));
            }
        }));
    }

    /** Ein überhitzter Computer startet nicht. */
    static void hitzeSperre(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9204);
        TestRig.power(h, PC);
        h.runAfterDelay(3, () -> {
            TestAccess.setTemperature(be, 130);
            be.getComputer().turnOn();
            if (state(be) != Computer.State.OFF) throw h.assertionException(Component.literal("Überhitzter Computer ist angegangen"));
            if (!TestRig.screenContains(be.getComputer().terminal, "Zu heiß")) {
                throw h.assertionException(Component.literal("Meldung fehlt: " + TestRig.screen(be.getComputer().terminal)));
            }
            h.succeed();
        });
    }

    /** Ein Kühlkörper kühlt auch den ausgeschalteten Computer ab. */
    static void hitzeKuehlung(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9205);
        be.getParts().setItem(ComputerBlockEntity.SLOT_COOL1, TestRig.part(PartKind.HEATSINK));
        h.runAfterDelay(2, () -> TestAccess.setTemperature(be, 80));
        h.runAfterDelay(100, () -> {
            double t = be.getTemperature();
            if (t >= 70) throw h.assertionException(Component.literal("Kühlt nicht ab, noch " + Math.round(t) + " °C"));
            if (t < 20) throw h.assertionException(Component.literal("Kälter als die Umgebung: " + Math.round(t) + " °C"));
            h.succeed();
        });
    }

    /** Bleibt der Computer über 110 °C, brennt ein Teil durch und er geht aus. */
    static void hitzeDurchbrennen(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9206);
        TestRig.power(h, PC);
        h.runAfterDelay(3, () -> be.getComputer().turnOn());
        h.onEachTick(() -> {
            if (h.getTick() > 5) TestAccess.setTemperature(be, 115);
        });
        h.runAfterDelay(6, () -> h.succeedWhen(() -> {
            for (var k : de.marcel1853.crazypc.computer.PartKind.values()) {   // jede normale Art hat ihr eigenes kaputtes Teil
                if (k.creative()) continue;
                boolean cpu = k.slot == de.marcel1853.crazypc.computer.PartKind.Slot.CPU;
                if ((ModItems.broken(k) == ModItems.BROKEN_PART.get()) != cpu) throw h.assertionException(Component.literal("Falsches kaputtes Teil: " + k));
            }
            boolean broken = false;
            for (int i = 0; i < ComputerBlockEntity.SLOTS; i++) {
                if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(be.getParts().getItem(i).getItem()).getPath().startsWith("broken_")) broken = true;
            }
            if (!broken) throw h.assertionException(Component.literal("Noch kein Teil durchgebrannt"));
            if (state(be) == Computer.State.RUNNING) throw h.assertionException(Component.literal("Computer läuft trotz Schaden weiter"));
            if (!TestRig.screenContains(be.getComputer().terminal, "Überhitzung")) {
                throw h.assertionException(Component.literal("Meldung fehlt: " + TestRig.screen(be.getComputer().terminal)));
            }
        }));
    }
}
