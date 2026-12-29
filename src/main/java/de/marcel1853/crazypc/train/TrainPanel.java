package de.marcel1853.crazypc.train;

import de.marcel1853.crazypc.station.DevicePanel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

/** Fenster der Automatik-Lok: starten, anhalten, Aufenthalt und Name, ohne Computer. */
final class TrainPanel {
    private static final int NAME = 1, STAY = 2, GO = 3, STOP = 4, COUPLE = 5, PROGRAM = 6, STEP = 5, MAX_STAY = 300;
    static final Map<String, String> STATES = Map.of("derailed", "nicht auf Schienen", "no_power", "kein Strom", "waiting", "wartet", "driving", "fährt", "stopped", "steht",
            "unloaded", "Strecke nicht geladen", "blocked", "Lore im Weg", "rail_stop", "hält an der Halteschiene");

    private TrainPanel() {
    }

    static void rows(DevicePanel.Rows r, Locomotive l) {
        r.input(NAME, "Name", l.label());
        r.word("Zustand", STATES.getOrDefault(l.driver.state(), "fährt"));
        if (!l.driver.station().isEmpty()) r.info("Bahnhof", l.driver.station());
        else if (!l.driver.target().isEmpty()) r.info("Ziel", l.driver.target());
        r.info("Tempo", Math.round(l.train.speed() * 72) + " km/h");
        r.info("Akku", l.energy() * 100L / Locomotive.CAPACITY + " %");
        r.info("Loren", String.valueOf(l.train.wagons().size()));
        r.button(COUPLE, "Loren ankuppeln", false);
        r.word("Programm", l.computer.isOn() ? "läuft" : "aus");
        r.button(PROGRAM, "Programm öffnen", false);
        r.step(STAY, "Halt je Bahnhof", l.driver.stay() + " s");
        r.button(GO, "Losfahren", false);
        r.button(STOP, "Anhalten", false);
    }

    static void action(ServerPlayer p, Locomotive l, int id, String value) {
        switch (id) {
            case NAME -> {
                String n = value.replaceAll("[\\p{Cntrl}§]", "").strip();
                if (!n.isEmpty()) l.setCustomName(Component.literal(n.substring(0, Math.min(n.length(), StationRail.MAX_NAME))));
            }
            case STAY -> l.driver.stay(Math.clamp(l.driver.stay() + (value.startsWith("-") ? -STEP : STEP), 0, MAX_STAY));
            case GO -> l.driver.shuttle(1);
            case STOP -> l.driver.stop();
            case PROGRAM -> LocoMenu.open(p, l);
            case COUPLE -> l.train.couple();
            default -> {
            }
        }
    }
}
