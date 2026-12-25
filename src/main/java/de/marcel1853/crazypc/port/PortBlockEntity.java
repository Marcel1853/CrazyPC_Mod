package de.marcel1853.crazypc.port;

import net.minecraft.core.component.DataComponentType;
import org.jspecify.annotations.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Block mit Daten, der wie in neueren Versionen über {@link ValueOutput} und {@link ValueInput} speichert. */
public abstract class PortBlockEntity extends BlockEntity implements SideEffects {
    protected PortBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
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
    }

    @Override
    protected final void applyImplicitComponents(DataComponentInput in) {
        super.applyImplicitComponents(in);
        applyImplicitComponents(new DataComponentGetter() {
            @Override
            public <T> @Nullable T get(DataComponentType<? extends T> type) {
                return in.get((DataComponentType<T>) type);
            }
        });
    }

    protected void applyImplicitComponents(DataComponentGetter components) {
    }

    @Override
    public final void removeComponentsFromTag(CompoundTag tag) {
        removeComponentsFromTag(ValueOutput.of(tag, null));
    }

    public void removeComponentsFromTag(ValueOutput out) {
    }
}
