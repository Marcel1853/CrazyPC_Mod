package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Netzwerkkabel (eine Farbe) oder Wasserleitung: wird als Leitung in ein Bündel gelegt. */
public class ConduitItem extends de.marcel1853.crazypc.port.PortItem {
    public final int type;

    public ConduitItem(Properties properties, int type) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        BlockPos clicked = ctx.getClickedPos();
        boolean sneaking = player != null && player.isSecondaryUseActive();

        if (level.getBlockEntity(clicked) instanceof ConduitBlockEntity be && !Facades.hides(level, clicked, player)) {
            if (!sneaking && !be.has(type)) return addTo(level, clicked, be, ctx.getItemInHand(), player);
            // Diese Leitung steckt schon drin, oder der Spieler schleicht: wie ein normaler Block daneben setzen
        }

        BlockPos target = level.getBlockState(clicked).canBeReplaced() ? clicked : clicked.relative(ctx.getClickedFace());
        if (level.getBlockEntity(target) instanceof ConduitBlockEntity be) {
            return be.has(type) ? InteractionResult.FAIL : addTo(level, target, be, ctx.getItemInHand(), player);
        }
        BlockState there = level.getBlockState(target);
        BlockState conduit = ModBlocks.CONDUIT.get().defaultBlockState();
        if (!there.canBeReplaced() || !level.isUnobstructed(conduit, target, CollisionContext.empty())) return InteractionResult.FAIL;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        level.setBlock(target, conduit, Block.UPDATE_ALL);
        if (level.getBlockEntity(target) instanceof ConduitBlockEntity be) {
            be.add(type);
            done(level, target, ctx.getItemInHand(), player);
        }
        return InteractionResult.SUCCESS;
    }

    private InteractionResult addTo(Level level, BlockPos pos, ConduitBlockEntity be, ItemStack stack, Player player) {
        if (!be.canAdd(type)) {
            String key = be.count() >= ConduitTypes.MAX_PER_BLOCK ? "message.crazypc.conduit_full" : "message.crazypc.conduit_slot_taken";
            if (player instanceof ServerPlayer sp) sp.displayClientMessage(Component.translatable(key), true);
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        be.add(type);
        done(level, pos, stack, player);
        return InteractionResult.SUCCESS;
    }

    private void done(Level level, BlockPos pos, ItemStack stack, Player player) {
        level.playSound(null, pos, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 0.8f, 1.1f);
        if (player == null || !player.isCreative()) stack.shrink(1);
    }

    /** Schraubenschlüssel mit Schleichen: diese Leitung aus dem Bündel nehmen (ist es danach leer, verschwindet der Block). */
    static InteractionResult takeOut(Level level, BlockPos pos, ConduitBlockEntity be, int type, Player player) {
        if (!be.has(type)) return InteractionResult.FAIL;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        be.remove(type);
        if (player != null && !player.isCreative()) {
            ItemStack back = new ItemStack(ModItems.CONDUITS.get(type).get());
            if (!player.getInventory().add(back)) net.minecraft.world.level.block.Block.popResource(level, pos, back);
        }
        if (be.isEmpty()) {
            if (be.facade() != null && player != null && !player.isCreative()) net.minecraft.world.level.block.Block.popResource(level, pos, Facades.stack(be.facade()));
            be.noDrops = true;
            level.removeBlock(pos, false);
        }
        level.playSound(null, pos, SoundEvents.COPPER_BREAK, SoundSource.BLOCKS, 0.8f, 1.0f);
        return InteractionResult.SUCCESS;
    }
}
