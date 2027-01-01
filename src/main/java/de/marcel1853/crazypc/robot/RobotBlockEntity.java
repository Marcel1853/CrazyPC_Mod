package de.marcel1853.crazypc.robot;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.computer.ProgramHost;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.enet.EnetNetwork;
import de.marcel1853.crazypc.security.Security;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Der Roboter: führt das Programm vom eingesteckten Medium aus, mit Inventar und drei Steckplätzen. */
public class RobotBlockEntity extends ComputerBlockEntity {
    public static final int CAPACITY = 100_000;
    private static final String[] SIDES = {"Left", "Right", "Back"};

    private RobotCore core = new RobotCore(this);
    public final RobotLook look = new RobotLook();

    public RobotBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ROBOT.get(), pos, state, CAPACITY);
    }

    public RobotCore core() {
        return core;
    }

    /** Einen Block weiter: Der neue Block übernimmt alles, der alte bleibt leer und verschwindet. */
    void takeOver(RobotBlockEntity old) {
        super.takeOver(old);
        EnetNetwork.remove(core.radio);
        core = old.core;
        old.core = new RobotCore(old);
        core.be = this;
        EnetNetwork.add(core.radio);
        setChanged();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) EnetNetwork.add(core.radio);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide()) EnetNetwork.remove(core.radio);
    }

    static void robotTick(Level level, BlockPos pos, BlockState state, RobotBlockEntity be) {
        serverTick(level, pos, state, be);
        be.core.tick((ServerLevel) level);
    }

    @Override
    public boolean ownView() {
        return true;
    }

    @Override
    public ProgramHost program() {
        return core;
    }

    // ------------------------------------------------------------------ Änderungen

    void gearChanged() {
        energy.resize(CAPACITY + core.modules(RobotModule.BATTERY) * RobotModule.BATTERY_ENERGY);
        setChanged();
        lookChanged();
    }

    /** Aussehen an alle Spieler in der Nähe schicken. */
    void lookChanged() {
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            if (level instanceof ServerLevel sl) core.chunks.release(sl);
            Containers.dropContents(level, pos, core.items);
            Containers.dropContents(level, pos, core.gear);
            Containers.dropContents(level, pos, core.medium);
            Containers.dropContents(level, pos, core.sheet);
        }
        super.preRemoveSideEffects(pos, state);
    }

    // ------------------------------------------------------------------ Fenster

    @Override
    public Component getDisplayName() {
        return getLabel() == null ? super.getDisplayName() : Component.literal(getLabel());
    }

    @Override
    public void openWindow(ServerPlayer player) {
        if (!Security.check(player, worldPosition)) return;
        RobotCore c = core;
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new RobotMenu(id, inv, c), getDisplayName()));
    }

    // ------------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        save(out, "Items", core.items);
        save(out, "Gear", core.gear);
        save(out, "Medium", core.medium);
        save(out, "Plan", core.sheet);
        out.putInt("Selected", core.selected);
        if (core.radio.net != null) out.putString("Net", core.radio.net);
        if (core.chunks.anchor != null) out.putLong("ChunkAnchor", core.chunks.anchor.asLong());
    }

    private static void save(ValueOutput out, String key, SimpleContainer c) {
        ValueOutput.TypedOutputList<ItemStack> list = out.list(key, ItemStack.OPTIONAL_CODEC);
        for (int i = 0; i < c.getContainerSize(); i++) list.add(c.getItem(i));
    }

    private static void load(ValueInput in, String key, SimpleContainer c) {
        int i = 0;
        for (ItemStack s : in.listOrEmpty(key, ItemStack.OPTIONAL_CODEC)) if (i < c.getContainerSize()) c.setItem(i++, s);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        if (in.getString("Face").isPresent()) {   // nur das Aussehen, für den Client
            loadLook(in);
            return;
        }
        load(in, "Items", core.items);
        load(in, "Medium", core.medium);
        load(in, "Plan", core.sheet);
        load(in, "Gear", core.gear);   // vor dem Strom: Akku-Module vergrößern den Speicher
        core.selected = Math.clamp(in.getIntOr("Selected", 0), 0, RobotCore.ITEMS - 1);
        core.radio.net = in.getString("Net").orElse(null);
        long anchor = in.getLongOr("ChunkAnchor", Long.MIN_VALUE);
        core.chunks.anchor = anchor == Long.MIN_VALUE ? null : BlockPos.of(anchor);
        super.loadAdditional(in);
    }

    private void loadLook(ValueInput in) {
        for (int i = 0; i < RobotCore.GEAR; i++) look.gear[i] = in.read(SIDES[i], ItemStack.CODEC).orElse(ItemStack.EMPTY);
        look.work = in.getIntOr("Work", 0) - 1;
        look.motion(in.getIntArray("Motion").orElse(new int[0]));
        look.face(in.getString("Face").orElse("off"), RobotFace.load("auto", in.getString("Pixels").orElse(""), in.getIntArray("Colors").orElse(null)));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        for (int i = 0; i < RobotCore.GEAR; i++) {
            ItemStack s = core.gear.getItem(i);
            if (!s.isEmpty()) de.marcel1853.crazypc.port.PortUtil.store(tag, SIDES[i], ItemStack.CODEC, ops, s.copyWithCount(1));
        }
        RobotFace f = core.face;
        boolean off = core.mood.equals("off") || core.mood.equals("error");
        tag.putString("Face", off || f == RobotFace.AUTO || f.own() ? core.mood : f.name);
        if (f.own() && !off) {
            tag.putString("Pixels", f.pixels);
            tag.putIntArray("Colors", f.colors);
        }
        if (core.swinging() >= 0) tag.putInt("Work", core.swinging() + 1);
        RobotCore.Motion m = core.motion;
        long age = level == null ? RobotCore.DURATION : level.getGameTime() - m.since();
        if (age < RobotCore.DURATION) tag.putIntArray("Motion", new int[]{m.id(), m.direction(), m.turn(), (int) Math.max(0, age)});
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
