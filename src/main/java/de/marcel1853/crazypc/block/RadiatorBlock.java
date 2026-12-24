package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.conduit.ConduitTarget;
import de.marcel1853.crazypc.conduit.CoolingLoops;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Radiator: gibt die Wärme des Wasserkreislaufs an die Luft ab. In kalten Biomen und mit Eis daneben
 * schafft er mehr, in Wüste und Nether weniger. Rechtsklick zeigt die Leistung an dieser Stelle.
 */
public class RadiatorBlock extends Block implements ConduitTarget {
    public RadiatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return BlockShapes.of(state);
    }

    @Override
    public boolean connectsNetwork(BlockState state) {
        return false;
    }

    @Override
    public boolean connectsWater(BlockState state) {
        return true;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            double power = CoolingLoops.radiatorPower(level, pos);
            double ambient = de.marcel1853.crazypc.computer.ComputerHeat.ambient(level, pos);
            sp.sendOverlayMessage(Component.translatable("message.crazypc.radiator",
                    String.format(java.util.Locale.ROOT, "%.1f", power), String.format(java.util.Locale.ROOT, "%.0f", ambient)));
        }
        return InteractionResult.SUCCESS;
    }
}
