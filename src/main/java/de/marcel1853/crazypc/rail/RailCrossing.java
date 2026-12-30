package de.marcel1853.crazypc.rail;

import static de.marcel1853.crazypc.lua.Args.*;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Schranke am Bahnübergang. Sie sucht nichts: Geschlossen wird nur durch ein Redstone-Signal oder ein Programm, und
 * „geschlossen“ gewinnt. Erst blinkt und läutet sie, dann senkt sich der Balken.
 */
public class RailCrossing extends StationBlockEntity implements DevicePanel {
    /** Größte Balkenlänge in Blöcken. */
    public static final int MAX = 6;
    /** Ticks Warnung vor der Bewegung und Ticks für die Bewegung selbst. */
    static final int WARN = 30, MOVE = 40;

    /** Ein Programm will sie zu haben. */
    private boolean ordered;
    private boolean bell = true;
    private int length = 3;

    /** Läuft auf Server und Client gleich: Balken von 0 (oben) bis MOVE (unten); -1 = gerade geladen. */
    private int down = -1, before, warned;
    /** Nur Server: Steht die unsichtbare Sperre? null = nach dem Laden noch nicht nachgesehen. */
    private @Nullable Boolean barred;
    private boolean unfinished;

    public RailCrossing(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RAIL_CROSSING.get(), "rail_crossing", pos, state);
    }

    private boolean closed() {
        return getBlockState().getValue(StationBlock.ON);
    }

    public int length() {
        return length;
    }

    /** 0 = Balken oben, 1 = unten. */
    public float lowered(float partialTick) {
        return down < 0 ? closed() ? 1 : 0 : (before + (down - before) * partialTick) / MOVE;
    }

    /** Blinkt sie? Auch noch, solange der Balken hochgeht. */
    public boolean warning() {
        return closed() || down > 0;
    }

    /** Redstone-Signal oder Programm hat sich geändert. */
    void refresh() {
        setLamp(ordered || level.hasNeighborSignal(worldPosition));
    }

    @Override
    protected void tick() {
        boolean server = !level.isClientSide(), on = closed();
        if (down < 0) {
            down = on ? MOVE : 0;
            warned = WARN;
            if (server) refresh();
        }
        before = down;
        if (!on) {
            warned = 0;
            if (down > 0) down--;
        } else if (down > 0 || warned >= WARN) down = Math.min(MOVE, down + 1);
        else warned++;
        if (!server) return;
        long now = level.getGameTime();
        if (on && bell && down < MOVE && now % 10 == 0) level.playSound(null, worldPosition, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.5f, 1.7f);
        bar(on && down == MOVE, now);
    }

    /** Stellt die Sperre auf oder nimmt sie weg, aber nur beim Wechsel. */
    private void bar(boolean want, long now) {
        boolean change = barred == null || barred != want;
        if (!change && !(unfinished && now % 20 == 0)) return;
        unfinished = !place(want, getBlockState());
        if (change && barred != null) event("rail_crossing", want);
        barred = want;
    }

    /** Setzt die unsichtbaren Stücke nur in Luft; false, wenn dort noch etwas nicht geladen ist. */
    private boolean place(boolean want, BlockState state) {
        Direction to = RailCrossingBlock.arm(state);
        boolean all = true;
        for (int i = 1; i <= length; i++) {
            BlockPos p = worldPosition.relative(to, i);
            if (!level.isLoaded(p)) {
                all = false;
                continue;
            }
            BlockState s = level.getBlockState(p);
            if (want && s.isAir()) level.setBlock(p, ModBlocks.RAIL_CROSSING_ARM.get().defaultBlockState()
                    .setValue(RailCrossingArmBlock.FACING, to).setValue(RailCrossingArmBlock.DISTANCE, i), Block.UPDATE_ALL);
            else if (!want && s.is(ModBlocks.RAIL_CROSSING_ARM.get()) && RailCrossingArmBlock.crossing(s, p).equals(worldPosition)) level.removeBlock(p, false);
        }
        return all;
    }

    /** Gehört die Sperre an dieser Stelle noch zu dieser Schranke? */
    boolean covers(BlockPos p) {
        return barred == null || barred && p.distManhattan(worldPosition) <= length;
    }

    private void setLength(int n) {
        n = Math.clamp(n, 1, MAX);
        if (n == length) return;
        place(false, getBlockState());
        length = n;
        barred = null;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    private void setBell(boolean on) {
        bell = on;
        setChanged();
    }

    private void order(boolean close) {
        ordered = close;
        setChanged();
        refresh();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !level.isClientSide()) place(false, state);
        super.preRemoveSideEffects(pos, state);
    }

    // ------------------------------------------------------------------ Fenster

    @Override
    protected void use(ServerPlayer p) {
        DeviceMenu.open(p, this);
    }

    @Override
    public String wikiPage() {
        return "eisenbahn";
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        r.text("Schließt bei einem Redstone-Signal oder wenn ein Programm es sagt, und öffnet erst, wenn beides aus ist.");
        r.word("Schranke", closed() ? down == MOVE ? "geschlossen" : "schließt" : down > 0 ? "öffnet" : "offen");
        r.word("Redstone-Signal", level.hasNeighborSignal(worldPosition) ? "an" : "aus");
        r.word("Programm", ordered ? "geschlossen" : "offen");
        r.step(1, "Länge des Balkens", length + " m");
        r.toggle(2, "Glocke", bell);
        computerRow(r);
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        if (id == 1) setLength(length + stepOf(value));
        else if (id == 2) setBell(!bell);
    }

    // ------------------------------------------------------------------ Lua

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "close", a -> {
            order(true);
            return ret();
        });
        BlockMethods.main(m, c, "open", a -> {
            order(false);
            return ret(!closed());
        });
        BlockMethods.main(m, c, "isClosed", a -> ret(closed()));
        BlockMethods.main(m, c, "isDown", a -> ret(closed() && down == MOVE));
        BlockMethods.main(m, c, "getLength", a -> ret((double) length));
        BlockMethods.main(m, c, "setLength", a -> {
            setLength(checkInt(a, 0, "setLength"));
            return ret((double) length);
        });
        BlockMethods.main(m, c, "setBell", a -> {
            setBell(checkBoolean(a, 0, "setBell"));
            return ret();
        });
        return m;
    }

    // ------------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Length", length);
        out.putBoolean("Closed", ordered);
        out.putBoolean("Bell", bell);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        length = Math.clamp(in.getIntOr("Length", 3), 1, MAX);
        ordered = in.getBooleanOr("Closed", false);
        bell = in.getBooleanOr("Bell", true);
    }

    /** Der Client braucht nur die Länge zum Zeichnen. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Length", length);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
