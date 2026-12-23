package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.enet.EnetChunks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

import java.util.Locale;

/**
 * Chunk-Anker: hält 3 × 3 Chunks um sich herum geladen, solange er Strom hat (sehr viel: {@link #DRAIN} FE/t).
 * Nicht herstellbar – nur als seltene Beute im Datenbunker zu finden.
 */
public class ChunkAnchorBlockEntity extends BlockEntity {
    public static final int DRAIN = 500, CAPACITY = DRAIN * 400, RADIUS = 1;

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, CAPACITY / 20, 0) {
        @Override
        protected void onEnergyChanged(int previous) {
            setChanged();
        }
    };
    private boolean loaded;

    public ChunkAnchorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHUNK_ANCHOR.get(), pos, state);
    }

    public boolean isActive() {
        return loaded;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChunkAnchorBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        boolean powered = !CrazyConfig.energyEnabled() || be.take(DRAIN);
        if (powered != be.loaded) {
            be.force(sl, powered);
            if (state.getValue(ChunkAnchorBlock.ON) != powered) {
                sl.setBlock(pos, state.setValue(ChunkAnchorBlock.ON, powered), Block.UPDATE_ALL);
            }
        }
    }

    private boolean take(int amount) {
        int have = energy.getAmountAsInt();
        if (have < amount) return false;
        energy.set(have - amount);
        return true;
    }

    private void force(ServerLevel sl, boolean add) {
        int cx = worldPosition.getX() >> 4, cz = worldPosition.getZ() >> 4;
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                EnetChunks.TICKETS.forceChunk(sl, worldPosition, cx + dx, cz + dz, add, true);
            }
        }
        loaded = add;
        setChanged();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (loaded && level instanceof ServerLevel sl) force(sl, false);
        super.preRemoveSideEffects(pos, state);
    }

    /** Zustandszeile für Rechtsklick. */
    public Component describe() {
        int n = 2 * RADIUS + 1;
        return Component.translatable("message.crazypc.chunk_anchor",
                Component.translatable(loaded ? "message.crazypc.radio.active" : "message.crazypc.radio.no_power"),
                n, n, String.format(Locale.ROOT, "%,d", energy.getAmountAsInt()), DRAIN);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        energy.serialize(out.child("Energy"));
        out.putBoolean("Loaded", loaded);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        in.child("Energy").ifPresent(energy::deserialize);
        loaded = in.getBooleanOr("Loaded", false);
    }
}
