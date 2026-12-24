package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.model.data.ModelData;
import net.neoforged.neoforge.model.data.ModelProperty;
import org.jspecify.annotations.Nullable;

/** Inhalt eines Leitungsbündels: welche Leitungen drinstecken und was an den Geräteanschlüssen gesperrt ist. */
public class ConduitBlockEntity extends BlockEntity {
    /** Für das Modell: Leitungsarten (Bits 0–17). */
    public static final ModelProperty<Integer> CONTENT = new ModelProperty<>();
    /** Für das Modell: Belegung der vier Plätze (je 5 Bit: Art + 1, 0 = frei). */
    public static final ModelProperty<Integer> SLOTS = new ModelProperty<>();

    /** Für das Modell: Sperren an den Anschlüssen (siehe {@link ConduitGeometry#blocked}). */
    public static final ModelProperty<Long> BLOCKED = new ModelProperty<>();

    private int types;
    private int slots;
    private long blocked;
    /** Im Kreativmodus abgebaut: nichts fallen lassen. */
    boolean noDrops;

    public ConduitBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CONDUIT.get(), pos, state);
    }

    public int types() {
        return types;
    }

    public long blocked() {
        return blocked;
    }

    public boolean has(int type) {
        return (types & (1 << type)) != 0;
    }

    public int count() {
        return Integer.bitCount(types);
    }

    public boolean isEmpty() {
        return types == 0;
    }

    public int slots() {
        return slots;
    }

    /** Platz (0–3) dieser Leitungsart oder −1. */
    public int slotOf(int type) {
        return ConduitGeometry.slotOf(slots, type);
    }

    /** Passt die Leitung noch hinein? Nein, wenn der Block voll oder ihr fester Platz schon belegt ist. */
    public boolean canAdd(int type) {
        return !has(type) && count() < ConduitTypes.MAX_PER_BLOCK && ConduitGeometry.slotType(slots, ConduitGeometry.fixedSlot(type)) < 0;
    }

    /** Fügt eine Leitung auf ihrem festen Platz hinzu; false, wenn das nicht geht ({@link #canAdd}). */
    public boolean add(int type) {
        if (!canAdd(type)) return false;
        types |= 1 << type;
        slots = ConduitGeometry.withSlot(slots, ConduitGeometry.fixedSlot(type), type);
        changed();
        return true;
    }

    public boolean remove(int type) {
        if (!has(type)) return false;
        types &= ~(1 << type);
        int s = slotOf(type);
        if (s >= 0) {
            slots = ConduitGeometry.withSlot(slots, s, -1);
            for (Direction d : Direction.values()) blocked = ConduitGeometry.withBlocked(blocked, s, d, 0);   // neue Leitung: wieder alles offen
        }
        changed();
        return true;
    }

    /**
     * Plätze aus älteren Welten auf die festen Plätze bringen. Liegen dort zwei Netzwerkkabel derselben Farbgruppe
     * im selben Block, bekommt das zweite den nächsten freien Platz (und an der Blockgrenze ein Kupplungsstück).
     */
    private void fixSlots() {
        int fixed = 0;
        int[] ordered = ConduitTypes.ordered(types);
        java.util.List<Integer> rest = new java.util.ArrayList<>();
        for (int t : ordered) {
            int s = ConduitGeometry.fixedSlot(t);
            if (ConduitGeometry.slotType(fixed, s) < 0) fixed = ConduitGeometry.withSlot(fixed, s, t);
            else rest.add(t);
        }
        for (int t : rest) {
            for (int s = 0; s < ConduitTypes.MAX_PER_BLOCK; s++) {
                if (ConduitGeometry.slotType(fixed, s) < 0) {
                    fixed = ConduitGeometry.withSlot(fixed, s, t);
                    break;
                }
            }
        }
        slots = fixed;
    }

    /** Steckt die Leitung hier und ist sie an Seite d nicht abgeklemmt? */
    public boolean isOpen(int type, Direction d) {
        return has(type) && ConduitGeometry.blocked(blocked, slotOf(type), d) != ConduitGeometry.OFF;
    }

    /** Anschluss der Leitung an Seite d einstellen: Summe aus NO_INSERT und NO_EXTRACT, 0 = alles erlaubt. */
    public void setBlocked(int type, Direction d, int value) {
        int slot = slotOf(type);
        if (slot < 0) return;
        blocked = ConduitGeometry.withBlocked(blocked, slot, d, value & ConduitGeometry.OFF);
        changed();
    }

    private void changed() {
        setChanged();
        WiredNetworks.invalidate();
        if (level != null) {
            BlockState s = getBlockState();
            level.sendBlockUpdated(worldPosition, s, s, Block.UPDATE_ALL);
            // Nachbarn neu zeichnen und Formen anpassen (Arme der Nachbarbündel)
            level.updateNeighborsAt(worldPosition, s.getBlock(), null);
        }
    }

    /** Stromkabel im Bündel: Strom im Netz verteilen (rechnet nur auf dem ersten Bündel). */
    public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, ConduitBlockEntity be) {
        if (be.has(ConduitTypes.POWER) && level instanceof net.minecraft.server.level.ServerLevel sl) PowerNetworks.tick(sl, pos);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !noDrops) {
            for (int t : ConduitTypes.ordered(types)) {
                Block.popResource(level, pos, new ItemStack(ModItems.CONDUITS.get(t).get()));
            }
        }
        WiredNetworks.invalidate();
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public ModelData getModelData() {
        return ModelData.builder().with(CONTENT, types).with(SLOTS, slots).with(BLOCKED, blocked).build();
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Types", types);
        out.putLong("Blocked", blocked);
        out.putInt("Slots", slots);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        int oldTypes = types, oldSlots = slots;
        long oldBlocked = blocked;
        types = in.getIntOr("Types", 0);
        slots = in.getIntOr("Slots", 0);
        fixSlots();
        blocked = in.getLongOr("Blocked", 0);
        int disabled = in.getIntOr("Disabled", 0);   // Stand bis 0.1.0: ganze Seiten abgeklemmt
        for (Direction d : Direction.values()) {
            if ((disabled & 1 << d.ordinal()) == 0) continue;
            for (int s = 0; s < ConduitTypes.MAX_PER_BLOCK; s++) blocked = ConduitGeometry.withBlocked(blocked, s, d, ConduitGeometry.OFF);
        }
        if (level != null && level.isClientSide() && (oldTypes != types || oldBlocked != blocked || oldSlots != slots)) {
            requestModelDataUpdate();
            BlockState s = getBlockState();
            level.sendBlockUpdated(worldPosition, s, s, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
