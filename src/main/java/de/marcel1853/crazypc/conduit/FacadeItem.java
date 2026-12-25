package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import de.marcel1853.crazypc.port.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Consumer;

/** Fassade: Schleichen + Rechtsklick übernimmt das Aussehen eines Blocks, Rechtsklick auf Leitungen verdeckt sie damit. */
public class FacadeItem extends de.marcel1853.crazypc.port.PortItem {
    public FacadeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        Player player = ctx.getPlayer();
        ItemStack stack = ctx.getItemInHand();
        ConduitBlockEntity be = level.getBlockEntity(pos) instanceof ConduitBlockEntity c ? c : null;
        if (player != null && player.isSecondaryUseActive()) {
            BlockState look = be == null ? level.getBlockState(pos) : be.facade();
            boolean ok = look != null && Facades.usable(look);
            if (ok && !level.isClientSide()) stack.set(ModComponents.FACADE.get(), look);
            say(player, ok ? Component.translatable("message.crazypc.facade_look", look.getBlock().getName()) : Component.translatable("message.crazypc.facade_unusable"));
            return ok ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        }
        if (be == null) return InteractionResult.PASS;
        BlockState look = stack.get(ModComponents.FACADE.get());
        if (look == null || !Facades.usable(look)) {
            say(player, Component.translatable("message.crazypc.facade_blank"));
            return InteractionResult.FAIL;
        }
        if (look == be.facade()) return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            boolean free = player != null && player.isCreative();
            if (be.facade() != null && !free) Block.popResource(level, pos, Facades.stack(be.facade()));
            be.setFacade(look);
            level.playSound(null, pos, look.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.8f, 1.0f);
            if (!free) stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    private static void say(Player player, Component text) {
        if (player instanceof ServerPlayer sp) sp.displayClientMessage(text, true);
    }

    @Override
    public Component getName(ItemStack stack) {
        BlockState look = stack.get(ModComponents.FACADE.get());
        return look == null ? super.getName(stack) : Component.translatable("item.crazypc.facade_of", look.getBlock().getName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        tip.accept(Component.translatable("tooltip.crazypc.facade_look").withStyle(ChatFormatting.GRAY));
        tip.accept(Component.translatable("tooltip.crazypc.facade_put").withStyle(ChatFormatting.GRAY));
    }
}
