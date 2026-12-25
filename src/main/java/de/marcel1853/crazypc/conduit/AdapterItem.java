package de.marcel1853.crazypc.conduit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Farbadapter: verbindet an der Kante zweier Leitungsblöcke ein Netzwerkkabel mit einem andersfarbigen. Braucht keinen
 * Strom und hat kein Fenster. Rechtsklick auf das Kabel setzt ihn ein, Schleichen + Rechtsklick nimmt ihn heraus.
 */
public class AdapterItem extends de.marcel1853.crazypc.port.PortItem {
    public AdapterItem(Properties properties) {
        super(properties);
    }

    /** Mögliche Stelle: Seite des Blocks, Kabel hier und Kabel drüben. */
    private record Spot(Direction side, int own, int other) {
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        Player player = ctx.getPlayer();
        if (player == null || !(level.getBlockEntity(pos) instanceof ConduitBlockEntity be)) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        Vec3 hit = ctx.getClickLocation().subtract(Vec3.atCenterOf(pos));
        if (player.isSecondaryUseActive()) {
            Direction side = nearest(hit, d -> Adapters.own(be.adapters(), d) >= 0);
            if (side == null) return InteractionResult.FAIL;
            be.removeAdapter(side, !player.isCreative());
            level.playSound(null, pos, SoundEvents.COPPER_BREAK, SoundSource.BLOCKS, 0.8f, 1.2f);
            return InteractionResult.SUCCESS;
        }
        Spot spot = find(level, pos, be, ConduitBlock.aimed(level, pos, player), hit);
        if (spot == null) {
            if (player instanceof ServerPlayer sp) sp.displayClientMessage(Component.translatable("message.crazypc.adapter_none"), true);
            return InteractionResult.FAIL;
        }
        be.setAdapter(spot.side, spot.own, spot.other);
        if (!player.isCreative()) ctx.getItemInHand().shrink(1);
        level.playSound(null, pos, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 0.8f, 1.3f);
        return InteractionResult.SUCCESS;
    }

    /** Erst das angezielte Kabel; zielt der Spieler auf etwas anderes als ein Netzwerkkabel, irgendeines im Bündel. */
    private static @Nullable Spot find(Level level, BlockPos pos, ConduitBlockEntity be, int aimed, Vec3 hit) {
        for (int own : ConduitTypes.isNetwork(aimed) ? new int[]{aimed} : ConduitTypes.ordered(be.types())) {
            if (!ConduitTypes.isNetwork(own)) continue;
            Direction side = nearest(hit, d -> partner(level, pos, be, own, d) >= 0);
            if (side != null) return new Spot(side, own, partner(level, pos, be, own, side));
        }
        return null;
    }

    /** Kabel im Nachbarblock, das hier endet und deshalb zu own passt (am liebsten auf demselben Platz), oder −1. */
    private static int partner(Level level, BlockPos pos, ConduitBlockEntity be, int own, Direction d) {
        if (Adapters.own(be.adapters(), d) >= 0) return -1;
        if (!(level.getBlockEntity(pos.relative(d)) instanceof ConduitBlockEntity o) || o.has(own)) return -1;
        int found = -1;
        for (int t = 0; t < 16; t++) {
            if (!o.has(t) || be.has(t)) continue;
            if (found < 0 || ConduitGeometry.fixedSlot(t) == ConduitGeometry.fixedSlot(own)) found = t;
        }
        return found;
    }

    /** Passende Seite, die dem Treffpunkt am nächsten liegt. */
    private static @Nullable Direction nearest(Vec3 hit, java.util.function.Predicate<Direction> ok) {
        Direction best = null;
        double most = Double.NEGATIVE_INFINITY;
        for (Direction d : Direction.values()) {
            double score = hit.x * d.getStepX() + hit.y * d.getStepY() + hit.z * d.getStepZ();
            if (score > most && ok.test(d)) {
                best = d;
                most = score;
            }
        }
        return best;
    }
}
