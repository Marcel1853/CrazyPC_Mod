package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.Capabilities;
import de.marcel1853.crazypc.port.EnergyHandler;
import de.marcel1853.crazypc.port.Transaction;

/** Kreativ-Energieblock: gibt jedem angrenzenden Energieblock unbegrenzt Strom. */
public class CreativeEnergyBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity {
    public CreativeEnergyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CREATIVE_ENERGY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CreativeEnergyBlockEntity be) {
        for (Direction d : Direction.values()) {
            EnergyHandler target = Capabilities.find(level, Capabilities.Energy.BLOCK, pos.relative(d), d.getOpposite());
            if (target == null) continue;
            try (Transaction tx = Transaction.openRoot()) {
                target.insert(1_000_000, tx);
                tx.commit();
            }
        }
    }
}
