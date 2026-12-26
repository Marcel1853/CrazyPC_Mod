package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Server-Steuerung: alle Computer, die eine Konsole über Netzwerkkabel erreicht, mit ihren Werten (Server-Thread). */
public final class ServerList {
    private ServerList() {
    }

    public static final int START = 0, STOP = 1, REBOOT = 2, OPEN = 3;
    /** Die einfache Server-Konsole zeigt und steuert höchstens so viele Computer (Holo-Steuertisch: alle). */
    public static final int BASIC_LIMIT = 16;

    /**
     * Ein Eintrag der Liste. state: 0 aus, 1 läuft, 2 abgestürzt · cpu in ‰ · temp in °C·10 ·
     * water: 0 kein Wasserkühler, 1 Kühler ohne Wasser, 2 Wasser fließt · blade: Einschub im Rack.
     */
    public record Entry(int id, String label, int state, int cpu, int temp, int water, boolean blade) {
    }

    public static boolean advanced(Level level, BlockPos console) {
        return level.getBlockState(console).getBlock() instanceof ServerConsoleBlock b && b.advanced;
    }

    /** Computer, die die Konsole gerade steuern kann – ohne Strom keine (Server-Konsole: die ersten {@link #BASIC_LIMIT} nach ID). */
    public static List<Computer> computers(Level level, BlockPos console) {
        if (!(level.getBlockEntity(console) instanceof ServerConsoleBlockEntity be) || !be.isPowered()) return List.of();
        return connected(level, console);
    }

    /** Wie {@link #computers}, aber auch ohne Strom (für die Berechnung des Verbrauchs). */
    static List<Computer> connected(Level level, BlockPos console) {
        List<Computer> all = all(level, console);
        return advanced(level, console) || all.size() <= BASIC_LIMIT ? all : all.subList(0, BASIC_LIMIT);
    }

    public static List<Computer> all(Level level, BlockPos console) {
        List<Computer> out = new ArrayList<>();
        for (BlockPos p : WiredNetworks.reachable(level, console, false)) {
            if (!(level.getBlockEntity(p) instanceof WiredNetworks.ComputerContainer cc)) continue;
            for (Computer c : cc.networkComputers()) if (!out.contains(c)) out.add(c);
        }
        out.sort(Comparator.comparingInt(Computer::getId));
        return out;
    }

    public static List<Entry> entries(Level level, BlockPos console) {
        List<Entry> out = new ArrayList<>();
        for (Computer c : computers(level, console)) out.add(entry(c));
        return out;
    }

    public static Entry entry(Computer c) {
        ComputerUnit u = c.host instanceof ComputerUnit cu ? cu : null;
        String label = c.host.getLabel();
        int water = u == null || u.waterBlocks() == 0 ? 0 : u.waterCooling > 0 ? 2 : 1;
        int temp = u == null ? 0 : (int) Math.round(u.temperature * 10);
        return new Entry(c.getId(), label == null ? "" : label, c.getState().ordinal(),
                (int) Math.round(c.getCpuUsage() * 1000), temp, water, u != null && u.slot >= 0);
    }

    public static @Nullable Computer find(Level level, BlockPos console, int id) {
        for (Computer c : computers(level, console)) if (c.getId() == id) return c;
        return null;
    }

    /** Starten, Herunterfahren oder Neustarten; liefert, ob sich etwas getan hat. */
    public static boolean act(Computer c, int action) {
        switch (action) {
            case START -> {
                if (c.isOn()) return false;
                c.powerOn();
            }
            case STOP -> {
                if (!c.isOn()) return false;
                c.shutdown();
            }
            case REBOOT -> c.reboot();
            default -> {
                return false;
            }
        }
        return true;
    }
}
