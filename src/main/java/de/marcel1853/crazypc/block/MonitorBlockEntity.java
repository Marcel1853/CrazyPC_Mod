package de.marcel1853.crazypc.block;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Apis;
import de.marcel1853.crazypc.computer.Attachments;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.Gpu;
import de.marcel1853.crazypc.computer.PixelBuffer;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.Args;
import de.marcel1853.crazypc.lua.Lua;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.network.MonitorPayload;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Monitor (normal = Graustufen, erweitert = Farben + Touch). Benachbarte Monitore gleicher Art
 * und Ausrichtung bilden ein Rechteck (max. 8×6) mit gemeinsamem Bildschirm im „Ursprung“ (oben links).
 */
public class MonitorBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity implements PeripheralProvider, Peripheral {
    public static final int MAX_W = 8, MAX_H = 6;
    public static final double BORDER = 1.0 / 16.0;
    /** Zeichengröße in Blöcken bei Textgröße 1. */
    public static final double CELL_W = 1.0 / 16.0, CELL_H = 1.5 / 16.0;
    /** Für das Blockmodell: Außenkanten dieses Blocks im Verbund (Bit 0 oben, 1 unten, 2 links, 3 rechts). */
    public static final ModelProperty<Integer> EDGES = new ModelProperty<>();
    public static final int ALL_EDGES = 15;
    /** Für das Modell: Standfuß angebracht (Zubehör-Item). */
    public static final ModelProperty<Boolean> STAND = new ModelProperty<>();
    private boolean stand;

    // Position im Verbund (0,0 = oben links) und Verbundgröße
    public int xIndex, yIndex, width = 1, height = 1;
    public double textScale = 1.0;
    public @Nullable Terminal terminal; // nur im Ursprung
    private final Attachments attached = new Attachments();
    private int syncCooldown;
    private boolean needsReform = true;

    public MonitorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MONITOR.get(), pos, state);
    }

    public boolean isAdvanced() {
        return getBlockState().getBlock() instanceof MonitorBlock m && m.advanced;
    }

    public Direction getFacing() {
        BlockState s = getBlockState();
        return s.hasProperty(MonitorBlock.FACING) ? s.getValue(MonitorBlock.FACING) : Direction.NORTH;
    }

    public boolean hasStand() { return stand; }

    /** Standfuß an- oder abbauen (vom Standfuß-Item); beim Abbau des Monitors fällt er heraus. */
    public void setStand(boolean on) {
        stand = on;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (stand && level != null) Block.popResource(level, pos, de.marcel1853.crazypc.core.init.ModItems.MONITOR_STAND.toStack());
        super.preRemoveSideEffects(pos, state);
    }

    /** Außenkanten im Verbund, siehe {@link #EDGES}. */
    public int edges() {
        return (yIndex == 0 ? 1 : 0) | (yIndex == height - 1 ? 2 : 0) | (xIndex == 0 ? 4 : 0) | (xIndex == width - 1 ? 8 : 0);
    }

    @Override
    public ModelData getModelData() {
        return ModelData.builder().with(EDGES, edges()).with(STAND, stand).build();
    }

    public boolean isOrigin() {
        return xIndex == 0 && yIndex == 0;
    }

    /** Richtung „rechts“ aus Sicht des Betrachters vor dem Monitor. */
    public static Direction rightOf(Direction facing) {
        return facing.getCounterClockWise();
    }

    public BlockPos originPos() {
        Direction right = rightOf(getFacing());
        return worldPosition.relative(right, -xIndex).above(yIndex);
    }

    public @Nullable MonitorBlockEntity getOrigin() {
        if (isOrigin()) return this;
        if (level == null) return null;
        return level.getBlockEntity(originPos()) instanceof MonitorBlockEntity m && m.isOrigin() ? m : null;
    }

    // ---- Verbund bilden ----

    public static void reform(Level level, BlockPos start, @Nullable BlockPos excluded) {
        if (!(level.getBlockEntity(start) instanceof MonitorBlockEntity first) || start.equals(excluded)) return;
        Block block = first.getBlockState().getBlock();
        if (!(block instanceof MonitorBlock mb && mb.expandable)) {   // einfache Monitore bleiben einzeln
            first.applyFormation(0, 0, 1, 1);
            return;
        }
        Direction facing = first.getFacing();
        Direction right = rightOf(facing);

        List<MonitorBlockEntity> group = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(start);
        while (!todo.isEmpty() && group.size() <= MAX_W * MAX_H) {
            BlockPos p = todo.poll();
            if (!seen.add(p) || p.equals(excluded)) continue;
            if (!(level.getBlockEntity(p) instanceof MonitorBlockEntity m)) continue;
            if (m.getBlockState().getBlock() != block || m.getFacing() != facing) continue;
            group.add(m);
            todo.add(p.above());
            todo.add(p.below());
            todo.add(p.relative(right));
            todo.add(p.relative(right.getOpposite()));
        }
        int minR = Integer.MAX_VALUE, maxR = Integer.MIN_VALUE, minU = Integer.MAX_VALUE, maxU = Integer.MIN_VALUE;
        for (MonitorBlockEntity m : group) {
            int r = coordR(m.worldPosition, right), u = m.worldPosition.getY();
            minR = Math.min(minR, r);
            maxR = Math.max(maxR, r);
            minU = Math.min(minU, u);
            maxU = Math.max(maxU, u);
        }
        int w = maxR - minR + 1, h = maxU - minU + 1;
        boolean rect = group.size() == w * h && w <= MAX_W && h <= MAX_H;
        for (MonitorBlockEntity m : group) {
            if (rect) {
                m.applyFormation(coordR(m.worldPosition, right) - minR, maxU - m.worldPosition.getY(), w, h);
            } else {
                m.applyFormation(0, 0, 1, 1);
            }
        }
    }

    private static int coordR(BlockPos p, Direction right) {
        return p.getX() * right.getStepX() + p.getZ() * right.getStepZ();
    }

    private void applyFormation(int x, int y, int w, int h) {
        boolean changed = x != xIndex || y != yIndex || w != width || h != height;
        xIndex = x;
        yIndex = y;
        width = w;
        height = h;
        needsReform = false;
        if (isOrigin()) {
            if (terminal == null) terminal = new Terminal(1, 1, isAdvanced());
            resizeTerminal();
        } else {
            terminal = null;
        }
        if (changed) {
            attached.eachName((c, name) -> c.queueEvent("monitor_resize", name));
            if (!isOrigin()) attached.clear();
        }
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public static int termWidth(int blocks, double scale) {
        return Math.max(1, (int) Math.floor((blocks - 2 * BORDER) / (CELL_W * scale)));
    }

    public static int termHeight(int blocks, double scale) {
        return Math.max(1, (int) Math.floor((blocks - 2 * BORDER) / (CELL_H * scale)));
    }

    private void resizeTerminal() {
        if (terminal == null) return;
        terminal.resize(termWidth(width, textScale), termHeight(height, textScale));
        updateColor();
    }

    // ---- Tick (nur Ursprung sendet) ----

    private final MonitorSync sync = new MonitorSync();

    public static void serverTick(Level level, BlockPos pos, BlockState state, MonitorBlockEntity be) {
        if (be.needsReform) reform(level, pos, null);
        if (!be.isOrigin() || be.terminal == null) return;
        MonitorTouch.tick((ServerLevel) level, pos);
        if (be.syncCooldown > 0) {
            be.syncCooldown--;
            return;
        }
        if (be.terminal.pollDirty()) {
            be.syncCooldown = 1;
            be.setChanged();
            ChunkPos chunk = new ChunkPos(pos);
            if (((ServerLevel) level).getChunkSource().chunkMap.getPlayers(chunk, false).isEmpty()) {
                be.sync.reset();   // niemand schaut zu: nichts packen
                return;
            }
            byte[] bytes = be.sync.next(be.terminal);
            if (bytes == null) return;
            MonitorPayload picture = new MonitorPayload(pos, bytes);
            for (ServerPlayer p : ((ServerLevel) level).getChunkSource().chunkMap.getPlayers(chunk, false)) {
                if (p.connection.hasChannel(MonitorPayload.TYPE)) PacketDistributor.sendToPlayer(p, picture);   // sonst stürzt der Server beim Senden ab
            }
        }
    }

    /** Alle angeschlossenen Computer mit der Seite, an der sie diesen Monitor sehen. */
    void eachComputer(java.util.function.BiConsumer<Computer, String> action) {
        attached.eachName(action);
    }

    public Set<Computer> getAttachedComputers() {
        MonitorBlockEntity o = getOrigin();
        return o == null ? Set.of() : o.attached.keySet();
    }

    // ==================================================================
    // Peripherie
    // ==================================================================

    @Override
    public @Nullable Peripheral getPeripheral(Direction side) {
        MonitorBlockEntity o = getOrigin();
        // Frisch gesetzt und noch ohne eigenen Tick: Programme sollen ihn gleich nach dem Ereignis „peripheral“ benutzen können
        if (o != null && o.terminal == null && o.isOrigin()) o.terminal = new Terminal(termWidth(o.width, o.textScale), termHeight(o.height, o.textScale), o.isAdvanced());
        return o;
    }

    /** Verliert der Monitor im Verbund seinen Bildschirm und bekommt später einen neuen, brauchen Programme neue Methoden. */
    @Override
    public @Nullable Object identity() {
        return terminal;
    }

    private final de.marcel1853.crazypc.computer.NetName netName = new de.marcel1853.crazypc.computer.NetName();

    @Override
    public String networkName() {
        return netName.get(this, "monitor");
    }

    @Override
    public double busPower() {
        return (isAdvanced() ? 1 : 0.5) * width * height;
    }

    @Override
    public String getPeripheralType() {
        return "monitor";
    }

    @Override
    public void attach(Computer computer, String side) {
        attached.add(computer, side);
        updateColor();
    }

    @Override
    public void detach(Computer computer, String side) {
        attached.remove(computer, side);
        updateColor();
    }

    /** Farben nur auf dem erweiterten Monitor und nur, wenn ein angeschlossener Computer eine Grafikkarte hat. */
    private void updateColor() {
        if (terminal == null || level != null && level.isClientSide()) return;   // der Client bekommt die Farbe vom Server
        boolean gpu = attached.keySet().stream().anyMatch(c -> c.gpu.tier() > 0);
        terminal.setColor(isAdvanced() && gpu);
    }

    @Override
    public LuaTable createMethods(Computer computer, String side) {
        Terminal t = terminal;
        if (t == null) throw new LuaError(tr("Monitor nicht bereit"));
        try {
            Gpu.checkMonitorAllowed(computer, side);
        } catch (LuaError limit) {
            // Über der Grenze der Grafikkarte: jede Methode meldet den Grund
            LuaTable blocked = new LuaTable(), all = Apis.termApi(t);
            for (Object[] e = all.next(null); e != null; e = all.next(e[0])) {
                blocked.set(e[0], LuaFunction.of(String.valueOf(e[0]), (s, a) -> { throw new LuaError(limit.getMessage()); }));
            }
            return blocked;
        }
        LuaTable m = Apis.termApi(t);
        m.put("setTextScale", LuaFunction.of("setTextScale", (s, a) -> {
            double scale = Args.checkNumber(a, 0, "setTextScale");
            if (scale < 0.5 || scale > 5) throw new LuaError(tr("Textgröße muss zwischen 0.5 und 5 liegen"));
            double rounded = Math.round(scale * 2) / 2.0;
            // Warten, bis der Server-Thread die Größe übernommen hat: getTextScale/getSize stimmen danach sofort
            computer.callMain(() -> {
                MonitorBlockEntity o = getOrigin() != null ? getOrigin() : this;   // im Verbund zählt der Ursprung
                o.textScale = rounded;
                o.resizeTerminal();
                o.setChanged();
                if (level != null) level.sendBlockUpdated(o.worldPosition, o.getBlockState(), o.getBlockState(), Block.UPDATE_CLIENTS);
                return null;
            });
            return Lua.NONE;
        }));
        m.put("getTextScale", LuaFunction.of("getTextScale", (s, a) -> Args.ret(getOrigin() != null ? getOrigin().textScale : textScale)));
        return m;
    }

    // ---- Speichern / Sync ----

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        netName.save(out);
        out.putInt("X", xIndex);
        out.putInt("Y", yIndex);
        out.putInt("W", width);
        out.putInt("H", height);
        out.putBoolean("Stand", stand);
        out.putDouble("Scale", textScale);
        if (terminal != null && isOrigin()) {
            out.putString("Term", terminal.toSaveString());
            PixelBuffer px = terminal.getPixels();
            if (px != null) {
                FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                px.write(buf);
                byte[] bytes = new byte[buf.readableBytes()];
                buf.readBytes(bytes);
                out.putString("Pixels", java.util.Base64.getEncoder().encodeToString(bytes));
            }
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        netName.load(in);
        xIndex = in.getIntOr("X", 0);
        yIndex = in.getIntOr("Y", 0);
        width = in.getIntOr("W", 1);
        height = in.getIntOr("H", 1);
        stand = in.getBooleanOr("Stand", false);
        textScale = in.getDoubleOr("Scale", 1.0);
        if (level != null && level.isClientSide()) {
            requestModelDataUpdate();   // Ränder im Verbund evtl. geändert → neu zeichnen
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        if (isOrigin()) {
            if (terminal == null) terminal = new Terminal(termWidth(width, textScale), termHeight(height, textScale), isAdvanced());
            in.getString("Term").ifPresent(terminal::fromSaveString);
            in.getString("Pixels").ifPresentOrElse(b64 -> {
                try {
                    PixelBuffer px = terminal.enablePixels(1, 1);
                    px.read(new FriendlyByteBuf(Unpooled.wrappedBuffer(java.util.Base64.getDecoder().decode(b64))));
                } catch (RuntimeException e) {
                    terminal.disablePixels();
                }
            }, terminal::disablePixels);
            resizeTerminal();
        } else {
            terminal = null;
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
