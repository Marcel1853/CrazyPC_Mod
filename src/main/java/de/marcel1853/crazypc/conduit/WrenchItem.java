package de.marcel1853.crazypc.conduit;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Schraubenschlüssel: Rechtsklick auf einen Geräteanschluss öffnet sein Fenster (das macht {@link ConduitBlock}),
 * Schleichen + Rechtsklick baut die angezielte Leitung aus dem Bündel aus.
 */
public class WrenchItem extends Item {
    public WrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null || !player.isSecondaryUseActive()
                || !(ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof ConduitBlockEntity be)) return InteractionResult.PASS;
        int type = ConduitBlock.aimed(ctx.getLevel(), ctx.getClickedPos(), player);
        return type < 0 ? InteractionResult.PASS : ConduitItem.takeOut(ctx.getLevel(), ctx.getClickedPos(), be, type, player);
    }
}
