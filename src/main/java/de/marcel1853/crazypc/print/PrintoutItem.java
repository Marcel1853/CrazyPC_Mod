package de.marcel1853.crazypc.print;

import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/** Ausdruck: verhält sich in Hand und Rahmen wie eine Karte und lässt sich mit Rechtsklick an die Wand kleben. */
public class PrintoutItem extends MapItem {
    public PrintoutItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    protected @Nullable MapItemSavedData getCustomMapData(ItemStack stack, Level level) {
        MapItemSavedData data = super.getCustomMapData(stack, level);
        PrintText text = stack.get(ModComponents.PRINT_TEXT.get());
        if (data != null && text != null && level.isClientSide()) PrintText.bind(data, text);
        return data;
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        Level level = c.getLevel();
        Player player = c.getPlayer();
        ItemStack stack = c.getItemInHand();
        BlockPos pos = c.getClickedPos().relative(c.getClickedFace());
        if (!stack.has(DataComponents.MAP_ID) || level.isOutsideBuildHeight(pos)) return InteractionResult.PASS;
        if (player != null && !player.mayUseItemAt(pos, c.getClickedFace(), stack)) return InteractionResult.FAIL;
        Poster poster = new Poster(level, pos, c.getClickedFace(), stack);
        if (!poster.survives()) return InteractionResult.CONSUME;
        if (!level.isClientSide()) {
            poster.playPlacementSound();
            level.gameEvent(player, GameEvent.ENTITY_PLACE, poster.position());
            level.addFreshEntity(poster);
        }
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        tip.accept(Component.translatable("tooltip.crazypc.printout").withStyle(ChatFormatting.GRAY));
    }
}
