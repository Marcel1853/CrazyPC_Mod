package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.block.TankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/**
 * Item-Pipe und Wasserleitung: holen aus Blöcken, deren Anschluss „Entnehmen“ erlaubt, und füllen solche mit „Einfügen“.
 * Funktioniert mit allem, was NeoForge als Inventar oder Tank kennt, also auch mit anderen Mods. Ein Anschluss mit beidem
 * ist ein Puffer: Er nimmt den Rest auf und füllt Ziele, tauscht aber nie mit anderen Puffern – sonst liefe alles im Kreis.
 */
public final class Transport {
    private Transport() {
    }

    /** Alle {@link #INTERVAL} Ticks höchstens so viel je Entnahme-Anschluss: 16 Items bzw. 1 Eimer pro Sekunde, mal Upgrade. */
    public static final int ITEMS = 8, FLUID = 500, INTERVAL = 10;

    private record End<H>(WiredNetworks.Link link, ConnectorSettings set, H target, boolean buffer) {
    }

    private interface Mover<H> {
        int move(End<H> from, End<H> to, int max);
    }

    static void items(ServerLevel level, BlockPos pos) {
        run(level, pos, ConduitTypes.ITEMS, ITEMS, l -> level.getCapability(Capabilities.Item.BLOCK, l.pos(), l.side()), Transport::moveItems);
    }

    static void fluids(ServerLevel level, BlockPos pos) {
        run(level, pos, ConduitTypes.WATER, FLUID, l -> level.getCapability(Capabilities.Fluid.BLOCK, l.pos(), l.side()), Transport::moveFluid);
    }

    private static int moveItems(End<ResourceHandler<ItemResource>> from, End<ResourceHandler<ItemResource>> to, int max) {
        return ResourceHandlerUtil.moveStacking(from.target, to.target, r -> from.set.allows(r) && to.set.allows(r), max, null);
    }

    private static int moveFluid(End<ResourceHandler<FluidResource>> from, End<ResourceHandler<FluidResource>> to, int max) {
        // Kühlflüssigkeit kennen nur unsere eigenen Tanks
        TankBlockEntity a = tank(from.target), b = tank(to.target);
        if (a != null && a.coolant() && a.total() > 0) {
            if (b == null || !from.set.allows(net.minecraft.world.level.material.Fluids.EMPTY, true)
                    || !to.set.allows(net.minecraft.world.level.material.Fluids.EMPTY, true) || a.group() == b.group()) return 0;
            int moved = b.fill((int) Math.min(max, a.total()), true);
            if (moved > 0) a.drain(moved);
            return moved;
        }
        if (a != null && b != null && a.group() == b.group()) return 0;   // zwei Anschlüsse am selben großen Tank
        return ResourceHandlerUtil.move(from.target, to.target, r -> from.set.allows(r.getFluid(), false) && to.set.allows(r.getFluid(), false), max, null);
    }

    private static @Nullable TankBlockEntity tank(ResourceHandler<FluidResource> h) {
        return h instanceof de.marcel1853.crazypc.block.TankFluids t ? t.tank() : null;
    }

    /** Vom Bündel jeden Tick aufgerufen; tut nur etwas auf dem ersten Bündel des Netzes. */
    private static <H> void run(ServerLevel level, BlockPos pos, int type, int amount, Function<WiredNetworks.Link, @Nullable H> find, Mover<H> mover) {
        if (level.getGameTime() % INTERVAL != 0) return;
        WiredNetworks.Net net = WiredNetworks.net(level, pos, type);
        if (net.leader() != pos.asLong() || net.links().size() < 2) return;
        if (net.links().stream().noneMatch(l -> l.rights() == WiredNetworks.INSERT) && net.links().stream().noneMatch(l -> l.rights() == WiredNetworks.EXTRACT)) return;   // nur Puffer
        List<End<H>> from = new ArrayList<>(), targets = new ArrayList<>(), buffers = new ArrayList<>();
        for (WiredNetworks.Link link : net.links()) {
            ConnectorSettings set = link.active(level);
            H h = set == null ? null : find.apply(link);
            if (h == null) continue;
            boolean insert = (link.rights() & WiredNetworks.INSERT) != 0, extract = (link.rights() & WiredNetworks.EXTRACT) != 0;
            End<H> end = new End<>(link, set, h, insert && extract);
            if (extract) from.add(end);
            if (insert) (extract ? buffers : targets).add(end);
        }
        for (End<H> src : from) {
            int max = amount * src.set.factor(), left = max - send(level, src, targets, max, mover);
            if (left > 0 && !src.buffer) send(level, src, buffers, left, mover);
        }
    }

    /** Schickt bis zu max an die Ziele in der eingestellten Reihenfolge; liefert die Menge. */
    private static <H> int send(ServerLevel level, End<H> src, List<End<H>> to, int max, Mover<H> mover) {
        int moved = 0;
        for (End<H> dst : ordered(level, src, to)) {
            if (moved >= max) break;
            if (!dst.link.pos().equals(src.link.pos())) moved += mover.move(src, dst, max - moved);
        }
        return moved;
    }

    private static <H> List<End<H>> ordered(ServerLevel level, End<H> src, List<End<H>> to) {
        if (to.size() < 2) return to;
        List<End<H>> out = new ArrayList<>(to);
        Comparator<End<H>> near = Comparator.comparingDouble(e -> e.link.pos().distSqr(src.link.pos()));
        switch (src.set.spread) {
            case ROUND_ROBIN -> java.util.Collections.rotate(out, -(int) (level.getGameTime() / INTERVAL % out.size()));
            case NEAREST -> out.sort(near);
            case FARTHEST -> out.sort(near.reversed());
            case RANDOM -> net.minecraft.util.Util.shuffle(out, level.getRandom());
        }
        return out;
    }
}
