package de.marcel1853.crazypc.keyboard;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.ComputerUnit;
import de.marcel1853.crazypc.block.KeyboardBlock;
import de.marcel1853.crazypc.block.MonitorBlockEntity;
import de.marcel1853.crazypc.block.ServerRackBlockEntity;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.tablet.TabletLink;
import de.marcel1853.crazypc.network.KeyboardPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Wer gerade an einer Tastatur tippt (am Kabel oder über Funk) und ob die Verbindung zum Computer noch steht. */
public final class KeyboardLink {
    /** Reichweite der Funktastatur, Abstand zur aufgestellten Tastatur und Sichtweite der Maus in Blöcken. */
    public static final int RANGE = 32, AT_KEYBOARD = 16, MOUSE_RANGE = 48;
    private static final int CHECK = 20;

    /** keyboard = Block der Tastatur, null bei der Funktastatur. */
    private record Typing(BlockPos unit, int slot, @Nullable BlockPos keyboard, long checked, boolean ok) {
    }

    private static final Map<UUID, Typing> ACTIVE = new ConcurrentHashMap<>();

    private KeyboardLink() {
    }

    public static void start(ServerPlayer p, ComputerUnit unit, @Nullable BlockPos keyboard) {
        ACTIVE.put(p.getUUID(), new Typing(unit.getBlockPos().immutable(), unit.hostSlot(), keyboard == null ? null : keyboard.immutable(), p.level().getGameTime(), true));
        unit.openTyping(p);
    }

    public static void stop(UUID player) {
        ACTIVE.remove(player);
    }

    /** Der nächste Computer am Netzwerkkabel der Tastatur; bei gleichem Abstand entscheidet die Position. */
    public static @Nullable ComputerUnit wired(Level level, BlockPos keyboard) {
        ComputerUnit best = null;
        for (BlockPos p : WiredNetworks.trace(level, List.of(keyboard), true).keySet()) {
            ComputerUnit u = unitAt(level, p);
            if (u != null && (best == null || order(keyboard, p, best.getBlockPos()) < 0)) best = u;
        }
        return best;
    }

    private static int order(BlockPos from, BlockPos a, BlockPos b) {
        int d = Double.compare(from.distSqr(a), from.distSqr(b));
        return d != 0 ? d : a.compareTo(b);
    }

    private static @Nullable ComputerUnit unitAt(Level level, BlockPos p) {
        if (!level.isLoaded(p)) return null;
        var be = level.getBlockEntity(p);
        if (be instanceof ComputerBlockEntity c) return c.program() == null ? c.unit() : null;
        if (be instanceof ServerRackBlockEntity r) for (int i = 0; i < ServerRackBlockEntity.BAYS; i++) if (r.unit(i) != null) return r.unit(i);
        return null;
    }

    /** Der mit der Funktastatur gebundene Computer; null, wenn er fehlt, ausgetauscht wurde oder nicht geladen ist. */
    static @Nullable ComputerUnit bound(ServerPlayer p, TabletLink link) {
        if (link.pos().dimension() != p.level().dimension() || !p.level().isLoaded(link.pos().pos())) return null;
        var be = p.level().getBlockEntity(link.pos().pos());
        ComputerUnit u = link.slot() < 0 ? be instanceof ComputerBlockEntity c ? c.unit() : null : be instanceof ServerRackBlockEntity r ? r.unit(link.slot()) : null;
        return u != null && u.getComputer().getId() == link.computer() ? u : null;
    }

    static boolean near(ServerPlayer p, BlockPos pos) {
        return p.distanceToSqr(Vec3.atCenterOf(pos)) <= RANGE * RANGE;
    }

    /** Steht die Verbindung des Spielers zum Computer an unit? Wird jeden Tastendruck gefragt, darum eine Sekunde gemerkt. */
    public static boolean connected(ServerPlayer p, BlockPos unit) {
        Typing t = ACTIVE.get(p.getUUID());
        if (t == null || !t.unit().equals(unit)) return false;
        long now = p.level().getGameTime();
        if (now - t.checked() < CHECK && now >= t.checked()) return t.ok();
        boolean ok = t.keyboard() == null ? carried(p, t) : p.distanceToSqr(Vec3.atCenterOf(t.keyboard())) <= AT_KEYBOARD * AT_KEYBOARD
                && KeyboardBlock.findComputer(p.level(), t.keyboard()) instanceof ComputerUnit u && u.getBlockPos().equals(unit);
        ACTIVE.replace(p.getUUID(), t, new Typing(t.unit(), t.slot(), t.keyboard(), now, ok));
        return ok;
    }

    private static boolean carried(ServerPlayer p, Typing t) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            TabletLink link = p.getInventory().getItem(i).get(ModComponents.KEYBOARD.get());
            if (link != null && link.pos().pos().equals(t.unit()) && link.slot() == t.slot() && bound(p, link) != null && near(p, t.unit())) return true;
        }
        return false;
    }

    /** Darf der Tippende die Maus auf diesem Monitor benutzen? Nur, wenn der Monitor zu seinem Computer gehört. */
    public static boolean mouse(ServerPlayer p, MonitorBlockEntity m) {
        Typing t = ACTIVE.get(p.getUUID());
        if (t == null || !connected(p, t.unit()) || p.distanceToSqr(Vec3.atCenterOf(m.getBlockPos())) > MOUSE_RANGE * MOUSE_RANGE) return false;
        if (!de.marcel1853.crazypc.security.Security.allowed(p, t.unit())) return false;
        for (var c : m.getAttachedComputers()) if (c.host.getBlockPos().equals(t.unit())) return true;
        return false;
    }

    /** Verbindung gerissen: Tippmodus schließen und sagen, warum. */
    public static void lost(ServerPlayer p, BlockPos unit) {
        Typing t = ACTIVE.get(p.getUUID());
        if (t == null || !t.unit().equals(unit)) return;
        ACTIVE.remove(p.getUUID());
        PacketDistributor.sendToPlayer(p, new KeyboardPayload(unit, KeyboardPayload.LOST));
        p.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.crazypc.keyboard_lost"), true);
    }

    /** Welt geschlossen, siehe {@link de.marcel1853.crazypc.core.WorldMemory}. */
    public static void forgetAll() {
        ACTIVE.clear();
    }
}
