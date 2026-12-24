package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.DirMount;
import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.ProgramMedia;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModSounds;
import de.marcel1853.crazypc.item.Media;
import de.marcel1853.crazypc.item.MediaItem;
import de.marcel1853.crazypc.lua.Args;
import de.marcel1853.crazypc.lua.Lua;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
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
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Laufwerk: hängt die eingesteckte Diskette bzw. den USB-Stick als /disk ein. */
public class DiskDriveBlockEntity extends BlockEntity implements PeripheralProvider, Peripheral {
    private ItemStack disk = ItemStack.EMPTY;
    private volatile int diskId = -1;
    private volatile @Nullable String diskLabel;
    private final Map<Computer, String> attached = new ConcurrentHashMap<>();
    /** Von Computer-Threads gesetzt, wenn auf das Medium zugegriffen wird. */
    private volatile boolean accessed;
    private volatile Media mediaInfo = Media.NONE;
    private int busyTicks;

    public DiskDriveBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DISK_DRIVE.get(), pos, state);
    }

    public boolean hasDisk() {
        return !disk.isEmpty();
    }

    /** Legt eine Diskette ein (Server-Thread). */
    public void insert(ItemStack stack) {
        if (hasDisk() || !(level instanceof ServerLevel sl)) return;
        disk = stack.copyWithCount(1);
        ProgramMedia.idOf(sl.getServer(), disk);
        cacheInfo();
        setChanged();
        updateState(media(), false);
        level.playSound(null, worldPosition, ModSounds.DISK_INSERT.get(), SoundSource.BLOCKS, 0.8f, 1.0f);
        for (Map.Entry<Computer, String> e : attached.entrySet()) {
            mountOn(e.getKey());
            e.getKey().queueEvent("disk", e.getValue());
        }
    }

    /** Wirft die Diskette aus (Server-Thread). */
    public void eject() {
        if (!hasDisk() || level == null) return;
        for (Map.Entry<Computer, String> e : attached.entrySet()) {
            e.getKey().unmountDisk(this);
            e.getKey().queueEvent("disk_eject", e.getValue());
        }
        Direction front = getBlockState().getValue(FacingEntityBlock.FACING);
        BlockPos out = worldPosition.relative(front);
        Containers.dropItemStack(level, out.getX() + 0.5, out.getY() + 0.3, out.getZ() + 0.5, disk);
        disk = ItemStack.EMPTY;
        cacheInfo();
        setChanged();
        updateState(Media.NONE, false);
        level.playSound(null, worldPosition, ModSounds.DISK_EJECT.get(), SoundSource.BLOCKS, 0.8f, 1.0f);
    }

    private void cacheInfo() {
        Integer id = disk.isEmpty() ? null : disk.get(ModComponents.DRIVE_ID.get());
        diskId = id == null ? -1 : id;
        Component name = disk.isEmpty() ? null : disk.get(DataComponents.CUSTOM_NAME);
        diskLabel = name == null ? null : name.getString();
        mediaInfo = media();
    }

    private void mountOn(Computer c) {
        if (diskId < 0 || !(level instanceof ServerLevel sl) || c.fileSystem() == null) return;
        c.mountDisk(this, new DirMount(Ids.driveDir(sl.getServer(), diskId), media().capacity, () -> accessed = true));
    }

    /** Was gerade steckt. */
    public Media media() {
        return disk.getItem() instanceof MediaItem m ? m.media : Media.NONE;
    }

    private void updateState(Media media, boolean busy) {
        if (level == null) return;
        BlockState s = getBlockState();
        if (!s.hasProperty(DiskDriveBlock.MEDIA)) return;
        BlockState now = s.setValue(DiskDriveBlock.MEDIA, media).setValue(DiskDriveBlock.BUSY, busy);
        if (now != s) level.setBlock(worldPosition, now, Block.UPDATE_CLIENTS);
    }

    /** LED: blinkt alle 4 Ticks, solange in den letzten 12 Ticks zugegriffen wurde. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, DiskDriveBlockEntity be) {
        if (be.accessed) {
            be.accessed = false;
            be.busyTicks = 12;
        }
        if (be.busyTicks > 0) be.busyTicks--;
        boolean busy = be.busyTicks > 0 && (level.getGameTime() / 4) % 2 == 0 && be.hasDisk();
        if (state.getValue(DiskDriveBlock.BUSY) != busy || state.getValue(DiskDriveBlock.MEDIA) != be.media()) {
            be.updateState(be.media(), busy);
        }
    }

    // ---------------- Peripherie ----------------

    @Override
    public @Nullable Peripheral getPeripheral(Direction side) {
        return this;
    }

    private final de.marcel1853.crazypc.computer.NetName netName = new de.marcel1853.crazypc.computer.NetName();

    @Override
    public String networkName() {
        return netName.get(this, "drive");
    }

    @Override
    public double busPower() {
        return 1;
    }

    @Override
    public String getPeripheralType() {
        return "drive";
    }

    @Override
    public void attach(Computer c, String side) {
        attached.put(c, side);
        if (hasDisk()) mountOn(c);
    }

    @Override
    public void detach(Computer c, String side) {
        attached.remove(c);
        c.unmountDisk(this);
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        m.put("isDiskPresent", LuaFunction.of("isDiskPresent", (s, a) -> Args.ret(diskId >= 0)));
        m.put("hasData", LuaFunction.of("hasData", (s, a) -> Args.ret(diskId >= 0)));
        m.put("getDiskID", LuaFunction.of("getDiskID", (s, a) -> Args.ret(diskId < 0 ? null : (double) diskId)));
        m.put("getDiskLabel", LuaFunction.of("getDiskLabel", (s, a) -> Args.ret(diskLabel)));
        m.put("getMediaType", LuaFunction.of("getMediaType", (s, a) -> Args.ret(mediaInfo == Media.NONE ? null : mediaInfo.type)));
        m.put("getCapacity", LuaFunction.of("getCapacity", (s, a) -> Args.ret(mediaInfo == Media.NONE ? null : (double) mediaInfo.capacity)));
        m.put("getMountPath", LuaFunction.of("getMountPath", (s, a) -> Args.ret(c.getDiskMount(this))));
        m.put("setDiskLabel", LuaFunction.of("setDiskLabel", (s, a) -> {
            String label = Args.arg(a, 0) == null ? null : Args.checkString(a, 0, "setDiskLabel");
            c.callMain(() -> {
                if (disk.isEmpty()) return null;
                if (label == null) disk.remove(DataComponents.CUSTOM_NAME);
                else disk.set(DataComponents.CUSTOM_NAME, Component.literal(label));
                cacheInfo();
                setChanged();
                return null;
            });
            return Lua.NONE;
        }));
        m.put("ejectDisk", LuaFunction.of("ejectDisk", (s, a) -> {
            c.runMain(this::eject);
            return Lua.NONE;
        }));
        return m;
    }

    // ---------------- Speichern ----------------

    public void dropDisk() {
        if (hasDisk() && level != null) Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, disk);
        disk = ItemStack.EMPTY;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        for (Computer c : attached.keySet()) c.unmountDisk(this);
        dropDisk();
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        netName.save(out);
        if (!disk.isEmpty()) out.store("Disk", ItemStack.CODEC, disk);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        netName.load(in);
        disk = in.read("Disk", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        cacheInfo();
    }
}
