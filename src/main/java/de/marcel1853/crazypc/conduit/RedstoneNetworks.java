package de.marcel1853.crazypc.conduit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

/**
 * Redstone-Leitung: Das stärkste Signal (0–15), das an einem Anschluss mit „aufnehmen“ ankommt, liegt im ganzen Netz an
 * und wird an jedem Anschluss mit „ausgeben“ abgegeben. Damit sich ein Netz nicht selbst am Leben hält, schweigt es beim
 * Ablesen, und Signale aus Staub oder einem gewöhnlichen Block kommen um 1 schwächer an.
 * Anschlüsse mit Mini-PC gehören nicht zum Netz, sie schaltet nur der Computer: {@link RedstoneController}.
 */
public final class RedstoneNetworks {
    private RedstoneNetworks() {
    }

    /** Netz, das gerade abgelesen wird: Seine Leitungen geben so lange kein Signal ab. */
    private static WiredNetworks.@Nullable Net reading;

    /** Leitungsblock, dessen Eingang gerade gelesen wird. */
    private static @Nullable ConduitBlockEntity silent;

    /** Arbeitet der Block von sich aus mit Redstone? Nur daran schließt sich die Leitung von selbst an. */
    static boolean usesRedstone(BlockState s) {
        if (s.getBlock() instanceof ConduitBlock) return false;
        if (s.getBlock() instanceof ConduitTarget t && t.connectsRedstone(s)) return true;
        // Staub meldet sich, während er rechnet, nicht als Signalquelle – darum einzeln
        return s.isSignalSource() || s.is(Blocks.REDSTONE_WIRE) || s.hasProperty(BlockStateProperties.POWERED) || s.hasProperty(BlockStateProperties.TRIGGERED)
                || s.hasProperty(BlockStateProperties.EXTENDED) || s.hasProperty(BlockStateProperties.ENABLED)
                || s.getBlock() instanceof RedstoneLampBlock || s.getBlock() instanceof TntBlock || s.is(Blocks.COMMAND_BLOCK);
    }

    /** Signal, das die Leitung an ihrer Seite d abgibt. */
    static int output(BlockGetter level, BlockPos pos, Direction d) {
        if (!(level.getBlockEntity(pos) instanceof ConduitBlockEntity c) || c == silent || !c.has(ConduitTypes.REDSTONE)) return 0;
        int slot = c.slotOf(ConduitTypes.REDSTONE);
        ConnectorSettings set = c.settings(slot, d);
        int power = set.controller() ? set.power : reading != null && reading == c.redstoneNet ? 0 : c.signalPower();
        boolean gives = power > 0 && (ConduitGeometry.blocked(c.blocked(), slot, d) & ConduitGeometry.NO_INSERT) == 0;
        return gives && c.accepted(ConduitTypes.REDSTONE, d) ? power : 0;
    }

    /** Starkes Signal, das durch den Block hindurch weiterwirkt. Mit Mini-PC nicht an Redstone-Blöcken: Sonst löst ein Crafter den nächsten daneben mit aus. */
    static int direct(BlockGetter level, BlockPos pos, Direction d) {
        boolean only = level.getBlockEntity(pos) instanceof ConduitBlockEntity c && c.has(ConduitTypes.REDSTONE) && c.settings(c.slotOf(ConduitTypes.REDSTONE), d).controller();
        return only && usesRedstone(level.getBlockState(pos.relative(d))) ? 0 : output(level, pos, d);
    }

    /** Jeden Tick je Bündel; rechnet nur, wenn sich am Netz oder an einem Nachbarn etwas geändert hat (und einmal pro Sekunde). */
    static void tick(ServerLevel level, BlockPos pos, ConduitBlockEntity c) {
        c.redstone.tick(level);
        WiredNetworks.Net net = WiredNetworks.net(level, pos, ConduitTypes.REDSTONE);
        boolean check = net.leader() == pos.asLong() && (level.getGameTime() + pos.asLong()) % 20 == 0;
        if (net == c.redstoneNet && !c.redstoneDirty && !check) return;
        // Staub wird erst nach und nach schwächer: wiederholen, bis sich nichts mehr ändert
        for (int i = 0; i < 16 && update(level, net); i++) ;
    }

    private static boolean update(ServerLevel level, WiredNetworks.Net net) {
        boolean fresh = false;   // neu verlegt, angeschlossen oder umgestellt: Geräte auch bei gleichem Signal wecken
        for (long m : net.members()) {
            ConduitBlockEntity c = member(level, m);
            if (c == null) continue;
            fresh |= c.redstoneNet != net;
            c.redstoneNet = net;
            c.redstoneDirty = false;
        }
        int power = read(level, net);
        boolean changed = false;
        for (long m : net.members()) {
            ConduitBlockEntity c = member(level, m);
            if (c != null) changed |= c.setSignalPower(power);
        }
        if (!changed && !(fresh && power > 0)) return false;
        // Erst wenn das ganze Netz den neuen Wert hat, die Geräte wecken
        for (WiredNetworks.Link l : net.links()) if (fresh || (l.rights() & WiredNetworks.INSERT) != 0) wake(level, l.conduit(), l.side().getOpposite());
        return changed;
    }

    /** Bündel des Netzes, sofern geladen (sonst würde das Nachsehen den Chunk laden). */
    private static @Nullable ConduitBlockEntity member(ServerLevel level, long at) {
        BlockPos p = BlockPos.of(at);
        return level.isLoaded(p) && level.getBlockEntity(p) instanceof ConduitBlockEntity c ? c : null;
    }

    private static int read(ServerLevel level, WiredNetworks.Net net) {
        int best = 0;
        WiredNetworks.Net before = reading;
        reading = net;
        try {
            for (WiredNetworks.Link l : net.links()) {
                if ((l.rights() & WiredNetworks.EXTRACT) == 0 || !level.isLoaded(l.pos())) continue;
                ConduitBlockEntity c = member(level, l.conduit().asLong());
                if (c == null || !c.settings(l.slot(), l.side().getOpposite()).controller()) best = Math.max(best, signal(level, l.pos(), l.side().getOpposite()));
            }
        } finally {
            reading = before;
        }
        return best;
    }

    /** Signal des Blocks n in Richtung d; aus Staub oder einem gewöhnlichen Block um 1 schwächer. */
    private static int signal(ServerLevel level, BlockPos n, Direction d) {
        BlockState s = level.getBlockState(n);
        int got = level.getSignal(n, d);
        return Math.max(0, s.is(Blocks.REDSTONE_WIRE) || !s.isSignalSource() ? got - 1 : got);
    }

    /** Signal, das der Block an Seite d in die Leitung gibt, ohne das eigene mitzulesen. */
    static int input(ServerLevel level, ConduitBlockEntity c, Direction d) {
        BlockPos n = c.getBlockPos().relative(d);
        if (!level.isLoaded(n)) return 0;
        silent = c;
        try {
            return signal(level, n, d);
        } finally {
            silent = null;
        }
    }

    static void wakeAll(ServerLevel level, ConduitBlockEntity c) {
        for (Direction d : Direction.values()) if (c.accepted(ConduitTypes.REDSTONE, d)) wake(level, c.getBlockPos(), d);
    }

    /** Sagt dem Gerät an Seite d Bescheid, bei einem festen Block auch allem, was an diesem hängt. */
    static void wake(ServerLevel level, BlockPos conduit, Direction d) {
        BlockPos n = conduit.relative(d);
        if (!level.isLoaded(n)) return;
        Block self = level.getBlockState(conduit).getBlock();
        level.neighborChanged(n, self, null);
        if (level.getBlockState(n).isRedstoneConductor(level, n)) level.updateNeighborsAtExceptFromFacing(n, self, d.getOpposite(), null);
    }
}
