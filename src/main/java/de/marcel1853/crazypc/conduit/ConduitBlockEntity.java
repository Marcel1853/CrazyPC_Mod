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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.model.data.ModelData;
import net.neoforged.neoforge.model.data.ModelProperty;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Inhalt eines Leitungsbündels: welche Leitungen drinstecken und was an den Geräteanschlüssen gesperrt ist. */
public class ConduitBlockEntity extends BlockEntity {
    /** Für das Modell: Leitungsarten (Bits 0–17). */
    public static final ModelProperty<Integer> CONTENT = new ModelProperty<>();
    /** Für das Modell: Belegung der vier Plätze (je 5 Bit: Art + 1, 0 = frei). */
    public static final ModelProperty<Integer> SLOTS = new ModelProperty<>();
    /** Für das Modell: Sperren an den Anschlüssen (siehe {@link ConduitGeometry#blocked}). */
    public static final ModelProperty<Long> BLOCKED = new ModelProperty<>();
    /** Für das Modell: Seiten mit Inventar (Bits 0–5), Tank (Bits 6–11) und von Hand angeschlossenem Redstone (Bits 12–17). */
    public static final ModelProperty<Integer> HANDLER_SIDES = new ModelProperty<>();
    /** Für das Modell: Farbadapter, siehe {@link Adapters}. */
    public static final ModelProperty<Long> ADAPTERS = new ModelProperty<>();

    private int types;
    private int slots;
    private long blocked;
    private int sides;
    private long adapters;
    /** Einstellungen je Platz · 6 + Seite, nur wenn etwas eingestellt ist. */
    private final Map<Integer, ConnectorSettings> settings = new HashMap<>();
    private boolean signal;
    private int signalPower;
    /** Nur Server: zuletzt berechnetes Redstone-Netz, und ob ein Nachbar sich seitdem gemeldet hat. */
    WiredNetworks.@Nullable Net redstoneNet;
    boolean redstoneDirty;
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
        if (type == ConduitTypes.ITEMS) {   // erst einmal nur einfügen, sonst räumt die Pipe sofort jede Kiste aus
            for (Direction d : Direction.values()) blocked = ConduitGeometry.withBlocked(blocked, slotOf(type), d, ConduitGeometry.NO_EXTRACT);
        }
        sides = findSides();
        changed();
        return true;
    }

    public boolean remove(int type) {
        if (!has(type)) return false;
        if (type == ConduitTypes.REDSTONE) silence();
        for (Direction d : Direction.values()) if (Adapters.own(adapters, d) == type) removeAdapter(d, true);
        types &= ~(1 << type);
        int s = slotOf(type);
        sides = findSides();
        if (s >= 0) {
            slots = ConduitGeometry.withSlot(slots, s, -1);
            for (Direction d : Direction.values()) blocked = ConduitGeometry.withBlocked(blocked, s, d, 0);   // neue Leitung: wieder alles offen
            for (Direction d : Direction.values()) dropUpgrade(settings.remove(s * 6 + d.ordinal()));
        }
        changed();
        return true;
    }

    /** Seiten mit Inventar (Bits 0–5, nur mit Item-Pipe) und mit Tank (Bits 6–11, nur mit Wasserleitung), Redstone von Hand (12–17), Strom anderer Mods (18–23). */
    public int handlerSides() {
        return sides;
    }

    private int findSides() {
        if (!(level instanceof ServerLevel sl)) return sides;
        int found = 0;
        for (Direction d : Direction.values()) {
            BlockPos n = worldPosition.relative(d);
            if (!sl.isLoaded(n)) {   // nicht geladen: Stand behalten
                found |= sides & (1 | 1 << 6 | 1 << 12 | 1 << 18) << d.ordinal();
                continue;
            }
            if (has(ConduitTypes.REDSTONE) && !sl.isEmptyBlock(n)) found |= sides & 1 << d.ordinal() + 12;
            Direction to = d.getOpposite();
            if (has(ConduitTypes.ITEMS) && sl.getCapability(Capabilities.Item.BLOCK, n, to) != null) found |= 1 << d.ordinal();
            if (has(ConduitTypes.WATER) && sl.getCapability(Capabilities.Fluid.BLOCK, n, to) != null) found |= 1 << d.ordinal() + 6;
            if (has(ConduitTypes.POWER) && PowerNetworks.foreign(sl, n, to) != null) found |= 1 << d.ordinal() + 18;
        }
        return found;
    }

    /** Server: nachsehen, ob Inventare oder Tanks daneben hinzukamen oder wegfielen. */
    void refreshSides() {
        int now = findSides();
        if (now == sides) return;
        sides = now;
        changed();
    }

    /** Nimmt der Nachbar an Seite d diese Leitung an (auch wenn sie dort abgeklemmt ist)? */
    public boolean accepted(int type, Direction d) {
        return level != null && ConduitGeometry.accepts(type, level.getBlockState(worldPosition.relative(d)), sides, d);
    }

    // ------------------------------------------------------------------ Redstone

    /** Signal (0–15), das die Redstone-Leitung hier führt. */
    public int signalPower() {
        return signalPower;
    }

    /** Setzt das Signal; true, wenn es sich geändert hat. */
    boolean setSignalPower(int power) {
        if (power == signalPower) return false;
        signalPower = power;
        setChanged();
        checkSignal();
        return true;
    }

    /** Leitung kommt weg: Signal abschalten und die Nachbarn wecken. */
    private void silence() {
        if (signalPower == 0) return;
        signalPower = 0;
        if (level instanceof ServerLevel sl) RedstoneNetworks.wakeAll(sl, this);
    }

    /** Lässt sich die Redstone-Leitung an Seite d von Hand anschließen (Block, der nicht von selbst mit Redstone arbeitet)? */
    boolean canAttachRedstone(Direction d) {
        return level != null && has(ConduitTypes.REDSTONE) && !accepted(ConduitTypes.REDSTONE, d) && beside(d) == null
                && !level.isEmptyBlock(worldPosition.relative(d));
    }

    public void attachRedstone(Direction d) {
        if (canAttachRedstone(d)) sides |= 1 << d.ordinal() + 12;
        changed();
    }

    /** Liegt am Leitungsblock ein Signal an – von einem Nachbarn oder von der Redstone-Leitung im selben Bündel? */
    static boolean powered(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ConduitBlockEntity c && c.signalPower > 0 || level.hasNeighborSignal(pos);
    }

    // ------------------------------------------------------------------ Farbadapter

    long adapters() {
        return adapters;
    }

    private @Nullable ConduitBlockEntity beside(Direction d) {
        return level != null && level.isLoaded(worldPosition.relative(d))
                && level.getBlockEntity(worldPosition.relative(d)) instanceof ConduitBlockEntity o ? o : null;
    }

    /** Verbindet das eigene Kabel own an Seite d mit dem Kabel other im Nachbarbündel. */
    public void setAdapter(Direction d, int own, int other) {
        ConduitBlockEntity o = beside(d);
        if (o == null || !has(own) || !o.has(other)) return;
        adapters = Adapters.with(adapters, d, own, other);
        o.adapters = Adapters.with(o.adapters, d.getOpposite(), other, own);
        changed();
        o.changed();
    }

    /** Nimmt den Adapter an Seite d aus beiden Bündeln; drop = als Item fallen lassen. */
    public void removeAdapter(Direction d, boolean drop) {
        if (Adapters.own(adapters, d) < 0) return;
        adapters = Adapters.without(adapters, d);
        ConduitBlockEntity o = beside(d);
        if (o != null) {
            o.adapters = Adapters.without(o.adapters, d.getOpposite());
            o.changed();
        }
        if (drop && level != null) Block.popResource(level, worldPosition, new ItemStack(ModItems.CABLE_ADAPTER.get()));
        if (!isRemoved()) changed();
    }

    /** Farbe, in der das Kabel type an Seite d weitergeht, oder −1. Zählt nur, wenn beide Bündel den Adapter kennen. */
    int adapterTo(int type, Direction d) {
        if (Adapters.own(adapters, d) != type) return -1;
        int to = Adapters.other(adapters, d);
        ConduitBlockEntity o = beside(d);
        return o != null && o.has(to) && Adapters.own(o.adapters, d.getOpposite()) == to && Adapters.other(o.adapters, d.getOpposite()) == type ? to : -1;
    }

    // ------------------------------------------------------------------ Einstellungen der Anschlüsse

    /** Zum Lesen; ohne eigene Einstellungen die Voreinstellung (nicht verändern). */
    ConnectorSettings settings(int slot, Direction d) {
        return settings.getOrDefault(slot * 6 + d.ordinal(), ConnectorSettings.DEFAULT);
    }

    /** Zum Ändern, danach {@link #settingsChanged()} aufrufen. */
    public ConnectorSettings editSettings(int type, Direction d) {
        return settings.computeIfAbsent(slotOf(type) * 6 + d.ordinal(), k -> new ConnectorSettings());
    }

    public void settingsChanged() {
        setChanged();
        WiredNetworks.invalidate();   // Redstone kann einen Anschluss an- oder abgeschaltet haben
    }

    /** Server: Hat sich das Redstone-Signal geändert und hört ein Anschluss darauf, gelten die Netze nicht mehr. */
    void checkSignal() {
        if (level == null || settings.isEmpty()) return;
        boolean now = powered(level, worldPosition);
        if (now == signal) return;
        signal = now;
        if (settings.values().stream().anyMatch(s -> s.redstone != ConnectorSettings.Redstone.ALWAYS)) WiredNetworks.invalidate();
    }

    /** Wie {@link #isOpen}, dazu muss Redstone den Anschluss gerade erlauben. Nur auf dem Server. */
    public boolean works(int type, Direction d) {
        return isOpen(type, d) && level != null && settings(slotOf(type), d).active(level, worldPosition);
    }

    /** Steht an Seite d ein Tank, den die Wasserleitung füllen und leeren kann (nicht nur Kühlkreislauf)? */
    public boolean tankAt(Direction d) {
        return (sides & 1 << d.ordinal() + 6) != 0;
    }

    private void dropUpgrade(@Nullable ConnectorSettings s) {
        if (s != null && level != null) Block.popResource(level, worldPosition, s.items.get(ConnectorSettings.UPGRADE));
    }

    /** Steckt die Leitung hier und ist sie an Seite d nicht abgeklemmt? */
    public boolean isOpen(int type, Direction d) {
        return has(type) && ConduitGeometry.blocked(blocked, slotOf(type), d) != ConduitGeometry.OFF;
    }

    /** Anschluss der Leitung an Seite d einstellen: Summe aus NO_INSERT und NO_EXTRACT, 0 = alles erlaubt. */
    public void setBlocked(int type, Direction d, int value) {
        if (!has(type)) return;
        blocked = ConduitGeometry.withBlocked(blocked, slotOf(type), d, value & ConduitGeometry.OFF);
        changed();
        if (type == ConduitTypes.REDSTONE && level instanceof ServerLevel sl) RedstoneNetworks.wake(sl, worldPosition, d);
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

    /** Strom, Items und Flüssigkeiten im Netz verteilen (rechnet nur auf dem ersten Bündel). */
    public static void serverTick(Level level, BlockPos pos, BlockState state, ConduitBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (be.has(ConduitTypes.POWER)) PowerNetworks.tick(sl, pos);
        if (be.has(ConduitTypes.REDSTONE)) RedstoneNetworks.tick(sl, pos, be);
        be.checkSignal();
        // Anschlüsse anderer Mods können auch ohne Blockänderung kommen und gehen: einmal pro Sekunde nachsehen
        if ((sl.getGameTime() + pos.asLong()) % 20 == 0) be.refreshSides();
        if (be.has(ConduitTypes.ITEMS)) Transport.items(sl, pos);
        if (be.has(ConduitTypes.WATER)) Transport.fluids(sl, pos);
    }

    @Override
    public void onLoad() {   // kommt ein Nachbarchunk dazu, geht das Netz dort weiter
        super.onLoad();
        if (level instanceof ServerLevel) WiredNetworks.invalidate();
    }

    @Override
    public void onChunkUnloaded() {
        if (level instanceof ServerLevel) WiredNetworks.invalidate();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        silence();
        if (level != null && !noDrops) {
            for (int t : ConduitTypes.ordered(types)) {
                Block.popResource(level, pos, new ItemStack(ModItems.CONDUITS.get(t).get()));
            }
        }
        for (Direction d : Direction.values()) removeAdapter(d, true);
        settings.values().forEach(this::dropUpgrade);
        settings.clear();
        WiredNetworks.invalidate();
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public ModelData getModelData() {
        return ModelData.builder().with(CONTENT, types).with(SLOTS, slots).with(BLOCKED, blocked).with(HANDLER_SIDES, sides).with(ADAPTERS, adapters).build();
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Types", types);
        out.putLong("Blocked", blocked);
        out.putInt("Slots", slots);
        if (signalPower != 0) out.putInt("Signal", signalPower);
        if (sides != 0) out.putInt("ItemSides", sides);
        if (adapters != 0) out.putLong("Adapters", adapters);
        settings.values().removeIf(ConnectorSettings::isDefault);
        if (settings.isEmpty()) return;
        ValueOutput.ValueOutputList list = out.childrenList("Connectors");
        settings.forEach((k, v) -> {
            ValueOutput o = list.addChild();
            o.putInt("At", k);
            v.save(o);
        });
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        int oldTypes = types, oldSlots = slots, oldSides = sides;
        long oldBlocked = blocked, oldAdapters = adapters;
        types = in.getIntOr("Types", 0);
        slots = in.getIntOr("Slots", 0);
        sides = in.getIntOr("ItemSides", 0);
        signalPower = in.getIntOr("Signal", 0);
        slots = ConduitGeometry.fixedSlots(types);
        blocked = in.getLongOr("Blocked", 0);
        adapters = in.getLongOr("Adapters", 0);
        settings.clear();
        for (ValueInput i : in.childrenListOrEmpty("Connectors")) settings.put(i.getIntOr("At", 0), ConnectorSettings.load(i));
        blocked = ConduitGeometry.withDisabled(blocked, in.getIntOr("Disabled", 0));   // Stand bis 0.1.0: ganze Seiten abgeklemmt
        if (level != null && level.isClientSide() && (oldTypes != types || oldBlocked != blocked || oldSlots != slots || oldSides != sides
                || oldAdapters != adapters)) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        tag.remove("Connectors");   // braucht nur das Fenster, und das bekommt sie über seine Plätze
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
