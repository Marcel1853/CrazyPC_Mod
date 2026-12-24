package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.block.PowerCellBlockEntity;
import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stromkabel: verteilt Strom (FE) zwischen allen Geräten eines Kabelnetzes. Einmal pro Tick rechnet nur das erste
 * Bündel des Netzes. Erst bekommen die Verbraucher (Computer, Rack, Pumpe …) Strom von Erzeugern (z. B.
 * Kreativ-Energie) und, wenn das nicht reicht, aus Powercells; Überschuss der Erzeuger lädt danach die Powercells.
 * Batterien anderer Mods (nehmen und geben) helfen vor den Powercells aus und füllen diese auf.
 * Ein Netz schafft höchstens {@link #RATE} FE pro Tick.
 */
public final class PowerNetworks {
    private PowerNetworks() {
    }

    public static final int RATE = 20_000;

    /** Vom Bündel jeden Tick aufgerufen; tut nur etwas auf dem ersten Bündel des Netzes. */
    static void tick(ServerLevel level, BlockPos pos) {
        WiredNetworks.Net net = WiredNetworks.net(level, pos, ConduitTypes.POWER);
        if (net.leader() != pos.asLong() || net.links().size() < 2) return;
        List<EnergyHandler> sources = new ArrayList<>(), cells = new ArrayList<>(), sinks = new ArrayList<>(), stores = new ArrayList<>();
        Map<Access, Integer> access = new LinkedHashMap<>();   // nur Anschlüsse, die Redstone gerade erlaubt
        for (WiredNetworks.Link l : net.links()) {
            if (l.active(level) == null) continue;
            boolean own = level.getBlockState(l.pos()).getBlock() instanceof ConduitTarget;
            access.merge(new Access(l.pos(), own ? null : l.side()), l.rights(), (a, b) -> a | b);
        }
        for (Map.Entry<Access, Integer> e : access.entrySet()) {
            BlockPos p = e.getKey().pos;
            boolean insert = (e.getValue() & WiredNetworks.INSERT) != 0, extract = (e.getValue() & WiredNetworks.EXTRACT) != 0;
            EnergyHandler h = level.getCapability(Capabilities.Energy.BLOCK, p, e.getKey().side);
            if (h == null) continue;
            // Nur Entnehmen macht aus einer Powercell eine Quelle, nur Einfügen einen Verbraucher (lädt also zuerst)
            if (insert && extract && level.getBlockEntity(p) instanceof PowerCellBlockEntity) cells.add(h);
            else if (e.getKey().side != null && insert && extract && isStore(h)) stores.add(h);
            else if (extract && canExtract(h)) sources.add(h);
            else if (insert) sinks.add(h);
        }
        int budget = RATE;
        for (EnergyHandler sink : sinks) {
            for (List<EnergyHandler> from : List.of(sources, stores, cells)) if (budget > 0) budget -= move(from, sink, budget);
        }
        for (EnergyHandler cell : cells) {
            for (List<EnergyHandler> from : List.of(sources, stores)) if (budget > 0) budget -= move(from, cell, budget);
        }
        for (EnergyHandler store : stores) if (budget > 0) budget -= move(sources, store, budget);
    }

    /** Ein Gerät im Netz; side nur bei Blöcken anderer Mods, dort zählt die Seite. */
    private record Access(BlockPos pos, @Nullable Direction side) {
    }

    /** Stromanschluss eines Blocks aus einer anderen Mod an dieser Seite, sonst null. Eigene Blöcke regeln das über {@link ConduitTarget}. */
    static @Nullable EnergyHandler foreign(ServerLevel level, BlockPos pos, Direction side) {
        Block b = level.getBlockState(pos).getBlock();
        return b instanceof ConduitTarget || b instanceof ConduitBlock ? null : level.getCapability(Capabilities.Energy.BLOCK, pos, side);
    }

    /** Batterie einer anderen Mod: nimmt Strom an und gibt ihn wieder her, egal wie voll sie gerade ist. */
    private static boolean isStore(EnergyHandler h) {
        try (Transaction tx = Transaction.openRoot()) {   // ohne commit: nur ausprobieren
            int in = h.insert(1, tx), out = h.extract(1, tx);
            return out > 0 && (in > 0 || h.insert(1, tx) > 0);
        }
    }

    private static boolean canExtract(EnergyHandler h) {
        try (Transaction tx = Transaction.openRoot()) {
            return h.extract(1, tx) > 0;   // ohne commit: nur ausprobieren
        }
    }

    /** Bewegt so viel wie möglich (höchstens max) aus den Quellen in das Ziel; liefert die Menge. */
    private static int move(List<EnergyHandler> from, EnergyHandler to, int max) {
        int moved = 0;
        for (EnergyHandler src : from) {
            if (moved >= max) break;
            int want;
            try (Transaction tx = Transaction.openRoot()) {
                want = to.insert(max - moved, tx);
            }
            if (want <= 0) break;
            try (Transaction tx = Transaction.openRoot()) {
                int got = src.extract(want, tx);
                int put = to.insert(got, tx);
                if (put == got) {
                    tx.commit();
                    moved += put;
                }
            }
        }
        return moved;
    }
}
