package de.marcel1853.crazypc.item;

import de.marcel1853.crazypc.block.MonitorBlockEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Standfuß für Monitore: Rechtsklick auf einen Monitorblock setzt den Fuß unten hinter den Bildschirm, Schleichen +
 * Rechtsklick nimmt ihn wieder ab. Bei großen Bildschirmen wählst du selbst, unter welchen Blöcken ein Fuß steht.
 */
public class MonitorStandItem extends de.marcel1853.crazypc.port.PortItem {
    public MonitorStandItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (!(level.getBlockEntity(ctx.getClickedPos()) instanceof MonitorBlockEntity m)) return InteractionResult.PASS;
        Player player = ctx.getPlayer();
        boolean remove = player != null && player.isShiftKeyDown();
        if (remove != m.hasStand()) return InteractionResult.FAIL;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        m.setStand(!remove);
        boolean creative = player != null && player.isCreative();
        if (remove && !creative) {
            ItemStack back = new ItemStack(this);
            if (!player.getInventory().add(back)) Block.popResource(level, ctx.getClickedPos(), back);
        } else if (!remove && !creative) {
            ctx.getItemInHand().shrink(1);
        }
        level.playSound(null, ctx.getClickedPos(), remove ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE,
                SoundSource.BLOCKS, 0.7f, 1.3f);
        return InteractionResult.SUCCESS;
    }
}
