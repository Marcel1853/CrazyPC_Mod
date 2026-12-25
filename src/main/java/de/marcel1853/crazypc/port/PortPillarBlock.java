package de.marcel1853.crazypc.port;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Stamm mit der neuen Klick-Methode. */
public class PortPillarBlock extends RotatedPillarBlock {
    public PortPillarBlock(Properties p) {
        super(p);
    }

    @Override
    protected final ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return PortBlock.convert(portUseItemOn(stack, state, level, pos, player, hand, hit));
    }

    protected InteractionResult portUseItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return PortBlock.TRY_WITH_EMPTY_HAND;
    }
}
