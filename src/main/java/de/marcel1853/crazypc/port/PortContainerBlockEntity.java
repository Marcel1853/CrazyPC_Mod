package de.marcel1853.crazypc.port;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.Containers;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;

/** Block mit Plätzen für Items; beim Abbauen fällt der Inhalt heraus. */
public abstract class PortContainerBlockEntity extends BaseContainerBlockEntity implements SideEffects {
    protected PortContainerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected final void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        saveAdditional(ValueOutput.of(tag, lookup));
    }

    protected void saveAdditional(ValueOutput out) {
    }

    @Override
    protected final void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        loadAdditional(ValueInput.of(tag, lookup));
    }

    protected void loadAdditional(ValueInput in) {
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) Containers.dropContents(level, pos, this);
    }
}
