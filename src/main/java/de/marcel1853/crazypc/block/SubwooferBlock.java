package de.marcel1853.crazypc.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Subwoofer: Rechtsklick dreht den Bassregler eine Stufe weiter (0 → 1 → 2 → 3 → 0). */
public class SubwooferBlock extends FacingEntityBlock implements de.marcel1853.crazypc.conduit.ConduitTarget {
    public SubwooferBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SubwooferBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof SubwooferBlockEntity sub) {
            sub.setBass((sub.bass() + 1) % (SubwooferBlockEntity.MAX_BASS + 1));
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.4f + 0.3f * sub.bass(), 0.6f);
            if (player instanceof ServerPlayer sp) sp.displayClientMessage(Component.translatable("message.crazypc.bass", sub.bass()), true);
        }
        return InteractionResult.SUCCESS;
    }
}
