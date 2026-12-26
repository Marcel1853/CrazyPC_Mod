package de.marcel1853.crazypc.item;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.enet.DimensionNames;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Weltensplitter: Rechtsklick merkt sich die Welt, in der man gerade ist, danach führt er einen Ender-Sender dorthin.
 * So geht jede Welt, auch aus anderen Mods. Schleichen + Rechtsklick stellt einen benutzten Splitter um.
 */
public class DimensionShardItem extends Item {
    public DimensionShardItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ResourceKey<Level> old = stack.get(ModComponents.DIMENSION.get()), here = level.dimension();
        if (old == here) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        if (old != null && !player.isSecondaryUseActive()) {
            sp.sendOverlayMessage(Component.translatable("message.crazypc.shard_used", DimensionNames.name(old)));
            return InteractionResult.SUCCESS;
        }
        stack.set(ModComponents.DIMENSION.get(), here);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.2f);
        sp.sendOverlayMessage(Component.translatable("message.crazypc.shard_bound", DimensionNames.name(here)));
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModComponents.DIMENSION.get()) || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        ResourceKey<Level> dim = stack.get(ModComponents.DIMENSION.get());
        tip.accept(dim == null ? Component.translatable("tooltip.crazypc.shard_empty").withStyle(ChatFormatting.GRAY)
                : Component.translatable("tooltip.crazypc.shard_world", DimensionNames.name(dim)).withStyle(ChatFormatting.LIGHT_PURPLE));
        if (dim != null) tip.accept(Component.literal(dim.identifier().toString()).withStyle(ChatFormatting.DARK_GRAY));
    }
}
