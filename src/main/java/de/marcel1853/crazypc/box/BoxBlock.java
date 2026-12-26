package de.marcel1853.crazypc.box;

import de.marcel1853.crazypc.block.FacingEntityBlock;
import de.marcel1853.crazypc.block.SpeakerBlockEntity;
import de.marcel1853.crazypc.block.SubwooferBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Lautsprecher und Subwoofer aller Bauarten, die einzeln stehen. Rechtsklick öffnet die Regler dieser Box. */
public class BoxBlock extends FacingEntityBlock implements ConduitTarget, BoxKind.Holder {
    private final BoxKind kind;

    public BoxBlock(Properties properties, BoxKind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public BoxKind boxKind() {
        return kind;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return kind.sub() ? new SubwooferBlockEntity(pos, state) : new SpeakerBlockEntity(pos, state);
    }

    /** Mit einem Block in der Hand wird angebaut, statt das Fenster zu öffnen. */
    @Override
    protected InteractionResult portUseItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return stack.getItem() instanceof BlockItem ? InteractionResult.PASS : super.portUseItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof BoxBlockEntity b) b.origin().use(sp);
        return InteractionResult.SUCCESS;
    }
}
