package de.marcel1853.crazypc.netdev;

import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.security.Security;
import de.marcel1853.crazypc.security.SecurityBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** Funkbrücken absichern: Besitzer, privat oder öffentlich, und wer mit wem koppeln darf. */
public final class BridgeAccess {
    private BridgeAccess() {
    }

    /** Dürfen die beiden Brücken koppeln? Beide Seiten müssen einverstanden sein. */
    static boolean accepts(NetDevice a, NetDevice b) {
        return admits(a, b.config().owner()) && admits(b, a.config().owner());
    }

    /** Ein Sicherheitsblock im Netz entscheidet; ohne ihn lässt eine private Brücke nur ihren Besitzer herein. */
    private static boolean admits(NetDevice d, PlayerRef other) {
        NetConfig c = d.config();
        Level level = d.owner().netLevel();
        List<SecurityBlockEntity> locks = level == null ? List.of() : Security.locks(level, d.owner().netPos());
        if (locks.isEmpty()) return !c.locked() || c.owner().is(other.id());
        for (SecurityBlockEntity s : locks) if (!s.permits(other.id())) return false;
        return true;
    }

    /** Eine private Brücke öffnet und verstellt nur ihr Besitzer. */
    static boolean mayUse(NetDevice d, ServerPlayer p) {
        NetConfig c = d.config();
        return !c.locked() || c.owner().isNone() || c.owner().is(p.getUUID()) || Security.bypass(p);
    }

    /** Neu gesetzt oder ins Rack geschoben. */
    public static void own(NetDevice d, ServerPlayer p) {
        if (d.kind == NetDeviceKind.BRIDGE) d.setConfig(d.config().withOwner(PlayerRef.of(p)));
    }

    /** Diamant in der Hand: Brücke privat machen. */
    public static void lock(NetDevice d, ServerPlayer p, ItemStack diamond) {
        NetConfig c = d.config();
        boolean mine = c.owner().isNone() || c.owner().is(p.getUUID());
        if (!mine) {
            Security.deny(p);
        } else if (c.locked()) {
            p.displayClientMessage(Component.translatable("message.crazypc.bridge_already_private"), true);
        } else {
            d.setConfig(c.withOwner(PlayerRef.of(p)).withLocked(true));
            diamond.consume(1, p);
            p.displayClientMessage(Component.translatable("message.crazypc.bridge_private"), true);
        }
    }

    /** Knopf im Fenster: privat (nimmt einen Diamanten aus dem Inventar) oder wieder öffentlich (gibt ihn zurück). */
    static void toggle(NetDevice d, ServerPlayer p) {
        if (!mayUse(d, p)) return;
        if (d.config().locked()) {
            d.setConfig(d.config().withLocked(false));
            ItemStack back = new ItemStack(Items.DIAMOND);
            if (!p.isCreative() && !p.getInventory().add(back)) Block.popResource(p.level(), p.blockPosition(), back);
            p.displayClientMessage(Component.translatable("message.crazypc.bridge_public"), true);
            return;
        }
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.is(Items.DIAMOND)) continue;
            lock(d, p, s);
            return;
        }
        if (p.isCreative()) lock(d, p, new ItemStack(Items.DIAMOND));
        else p.displayClientMessage(Component.translatable("message.crazypc.bridge_needs_diamond"), true);
    }

    /** Private Brücken (Block) baut nur der Besitzer ab. */
    public static boolean mayBreak(ServerPlayer p, BlockPos pos) {
        return !(p.level().getBlockEntity(pos) instanceof NetDeviceBlockEntity be) || mayUse(be.device(), p);
    }
}
