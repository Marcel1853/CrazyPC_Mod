package de.marcel1853.crazypc.block;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetName;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.core.init.ModSounds;
import de.marcel1853.crazypc.item.Media;
import de.marcel1853.crazypc.lua.Args;
import de.marcel1853.crazypc.lua.Lua;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.model.data.ModelData;
import net.neoforged.neoforge.model.data.ModelProperty;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Disketten-Array (5 Schächte) und USB-Hub (4 Buchsen): jeder Schacht wird als eigene Disk eingehängt. Lua-Methoden
 * nehmen die Schachtnummer (1 …) als erstes Argument. Was steckt und wie die LEDs stehen, bekommt das Modell als
 * {@link #LOOK} (je Schacht 5 Bit: Medium 0–4, LED 0–2).
 */
public class MultiDriveBlockEntity extends BlockEntity implements PeripheralProvider, Peripheral {
    public static final ModelProperty<Integer> LOOK = new ModelProperty<>();

    private final MediaSlot[] slots;
    private final Map<Computer, String> attached = new ConcurrentHashMap<>();
    private final NetName netName = new NetName();
    private int look;

    public MultiDriveBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MULTI_DRIVE.get(), pos, state);
        int n = state.getBlock() instanceof MultiDriveBlock b ? b.kind.slots : 1;
        slots = new MediaSlot[n];
        for (int i = 0; i < n; i++) slots[i] = new MediaSlot();
    }

    public MultiDriveBlock.Kind kind() {
        return getBlockState().getBlock() instanceof MultiDriveBlock b ? b.kind : MultiDriveBlock.Kind.ARRAY;
    }

    public int slotCount() {
        return slots.length;
    }

    public boolean isEmpty(int slot) {
        return slots[slot].isEmpty();
    }

    /** Medium in Schacht slot stecken (Server-Thread). */
    public boolean insert(int slot, ItemStack stack) {
        if (!(level instanceof ServerLevel sl) || !slots[slot].isEmpty() || !kind().accepts(stack)) return false;
        slots[slot].put(sl, stack);
        changed();
        level.playSound(null, worldPosition, ModSounds.DISK_INSERT.get(), SoundSource.BLOCKS, 0.8f, 1.0f);
        for (Map.Entry<Computer, String> e : attached.entrySet()) {
            slots[slot].mountOn(e.getKey(), sl);
            e.getKey().queueEvent("disk", e.getValue(), (double) (slot + 1));
        }
        return true;
    }

    /** Medium aus Schacht slot auswerfen (Server-Thread). */
    public void eject(int slot) {
        MediaSlot s = slots[slot];
        if (s.isEmpty() || level == null) return;
        for (Map.Entry<Computer, String> e : attached.entrySet()) {
            e.getKey().unmountDisk(s);
            e.getKey().queueEvent("disk_eject", e.getValue(), (double) (slot + 1));
        }
        Direction front = getBlockState().getValue(FacingEntityBlock.FACING);
        BlockPos out = worldPosition.relative(front);
        Containers.dropItemStack(level, out.getX() + 0.5, out.getY() + 0.3, out.getZ() + 0.5, s.take());
        changed();
        level.playSound(null, worldPosition, ModSounds.DISK_EJECT.get(), SoundSource.BLOCKS, 0.8f, 1.0f);
    }

    private void changed() {
        setChanged();
        updateLook();
    }

    private void updateLook() {
        if (level == null) return;
        int now = 0;
        for (int i = 0; i < slots.length; i++) {
            now |= (slots[i].media.ordinal() | (slots[i].led(level.getGameTime()) << 3)) << (i * 5);
        }
        if (now != look) {
            look = now;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MultiDriveBlockEntity be) {
        for (MediaSlot s : be.slots) {
            if (s.accessed) {
                s.accessed = false;
                s.busyTicks = 12;
            }
            if (s.busyTicks > 0) s.busyTicks--;
        }
        be.updateLook();
    }

    // ---------------- Peripherie ----------------

    @Override
    public @Nullable Peripheral getPeripheral(Direction side) {
        return this;
    }

    @Override
    public double busPower() {
        return kind() == MultiDriveBlock.Kind.HUB ? 2 : 3;
    }

    @Override
    public String getPeripheralType() {
        return kind() == MultiDriveBlock.Kind.HUB ? "usb_hub" : "drive_array";
    }

    @Override
    public String networkName() {
        return netName.get(this, getPeripheralType());
    }

    @Override
    public void attach(Computer c, String side) {
        attached.put(c, side);
        if (level instanceof ServerLevel sl) for (MediaSlot s : slots) s.mountOn(c, sl);
    }

    @Override
    public void detach(Computer c, String side) {
        attached.remove(c);
        for (MediaSlot s : slots) c.unmountDisk(s);
    }

    private MediaSlot slotArg(Object[] a, String fn) throws LuaError {
        int i = (int) Args.checkNumber(a, 0, fn);
        if (i < 1 || i > slots.length) throw new LuaError(tr("Schacht ") + i + tr(" gibt es nicht (1–") + slots.length + ")");
        return slots[i - 1];
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        m.put("getSlotCount", LuaFunction.of("getSlotCount", (s, a) -> Args.ret((double) slots.length)));
        m.put("isDiskPresent", LuaFunction.of("isDiskPresent", (s, a) -> Args.ret(slotArg(a, "isDiskPresent").id >= 0)));
        m.put("getDiskID", LuaFunction.of("getDiskID", (s, a) -> {
            int id = slotArg(a, "getDiskID").id;
            return Args.ret(id < 0 ? null : (double) id);
        }));
        m.put("getDiskLabel", LuaFunction.of("getDiskLabel", (s, a) -> Args.ret(slotArg(a, "getDiskLabel").label)));
        m.put("getMediaType", LuaFunction.of("getMediaType", (s, a) -> {
            Media md = slotArg(a, "getMediaType").media;
            return Args.ret(md == Media.NONE ? null : md.type);
        }));
        m.put("getCapacity", LuaFunction.of("getCapacity", (s, a) -> {
            Media md = slotArg(a, "getCapacity").media;
            return Args.ret(md == Media.NONE ? null : (double) md.capacity);
        }));
        m.put("getMountPath", LuaFunction.of("getMountPath", (s, a) -> Args.ret(c.getDiskMount(slotArg(a, "getMountPath")))));
        m.put("ejectDisk", LuaFunction.of("ejectDisk", (s, a) -> {
            MediaSlot slot = slotArg(a, "ejectDisk");
            c.runMain(() -> {
                for (int i = 0; i < slots.length; i++) if (slots[i] == slot) eject(i);
            });
            return Lua.NONE;
        }));
        return m;
    }

    // ---------------- Speichern und Abgleich ----------------

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        for (Computer c : attached.keySet()) for (MediaSlot s : slots) c.unmountDisk(s);
        if (level != null) {
            for (MediaSlot s : slots) {
                if (!s.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, s.take());
            }
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public ModelData getModelData() {
        return ModelData.of(LOOK, look);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        netName.save(out);
        for (int i = 0; i < slots.length; i++) {
            if (!slots[i].isEmpty()) out.store("Disk" + i, ItemStack.CODEC, slots[i].stack);
        }
        out.putInt("Look", look);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        netName.load(in);
        for (int i = 0; i < slots.length; i++) {
            slots[i].stack = in.read("Disk" + i, ItemStack.CODEC).orElse(ItemStack.EMPTY);
            slots[i].cache();
        }
        int old = look;
        look = in.getIntOr("Look", 0);
        if (level != null && level.isClientSide() && old != look) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Look", look);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
