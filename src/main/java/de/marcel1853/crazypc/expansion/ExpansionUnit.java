package de.marcel1853.crazypc.expansion;

import static de.marcel1853.crazypc.lua.Args.ret;

import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.block.ComputerUnit;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.computer.ProgramMedia;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.item.PartItem;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

/**
 * Erweiterungsblock: zusätzliche Karten für genau einen Computer, direkt daneben oder am Netzwerkkabel. Der Computer liest
 * sie beim Einschalten; wer Karten tauscht oder das Kabel trennt, während er läuft, schaltet ihn aus (wie bei seinen eigenen Teilen).
 */
public class ExpansionUnit extends StationBlockEntity {
    /** Plätze: 2 × RAM, Grafikkarte, 2 × Soundkarte, Laufwerk, Kühlung. */
    public static final int RAM = 0, GPU = 2, SOUND = 3, STORAGE = 5, COOLING = 6, SIZE = 7;
    /** Zustände fürs Fenster. */
    static final int FREE = 0, OFF = 1, ACTIVE = 2, RESTART = 3, TAKEN = 4;

    public final SimpleContainer cards = new SimpleContainer(SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            cardsChanged();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return fits(slot, stack);
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= 64;
        }
    };
    /** Nummer des Computers, zu dem der Block gehört, oder −1. */
    private int bound = -1;
    private List<ItemStack> before = List.of();

    public ExpansionUnit(BlockPos pos, BlockState state) {
        super(ModBlockEntities.EXPANSION_UNIT.get(), "expansion", pos, state);
    }

    public static boolean fits(int slot, ItemStack stack) {
        if (!(stack.getItem() instanceof PartItem p)) return false;
        return p.kind.slot == switch (slot) {
            case RAM, RAM + 1 -> PartKind.Slot.RAM;
            case GPU -> PartKind.Slot.GPU;
            case SOUND, SOUND + 1 -> PartKind.Slot.SOUND;
            case STORAGE -> PartKind.Slot.STORAGE;
            default -> PartKind.Slot.COOLING;
        } && p.kind != PartKind.WATER_BLOCK;   // hier kommt keine Wasserleitung an
    }

    // ------------------------------------------------------------------ Karten

    /** Eingebaute Karten der Plätze from bis to (ohne to). */
    public List<PartKind> kinds(int from, int to) {
        List<PartKind> out = new ArrayList<>();
        for (int i = from; i < to; i++) if (cards.getItem(i).getItem() instanceof PartItem p) out.add(p.kind);
        return out;
    }

    /** Ordnernummer des Laufwerks (wird bei Bedarf vergeben) oder −1. */
    public int driveId() {
        if (!(level instanceof ServerLevel sl) || cards.getItem(STORAGE).isEmpty()) return -1;
        int id = ProgramMedia.idOf(sl.getServer(), cards.getItem(STORAGE));
        before = snapshot();
        setChanged();
        return id;
    }

    /** Alles, was nur ein ausgeschalteter Computer verträgt; die Kühlung darf man jederzeit wechseln. */
    private List<ItemStack> snapshot() {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < COOLING; i++) out.add(cards.getItem(i).copy());
        return out;
    }

    private void cardsChanged() {
        setChanged();
        if (!(level instanceof ServerLevel)) return;
        List<ItemStack> now = snapshot();
        boolean same = before.size() == now.size();
        for (int i = 0; same && i < now.size(); i++) same = ItemStack.matches(before.get(i), now.get(i));
        before = now;
        if (!same) disconnect("Karten im Erweiterungsblock getauscht.");
    }

    // ------------------------------------------------------------------ Welcher Computer?

    /** Sucht beim Einschalten den Erweiterungsblock dieses Computers; ein freier gehört ab jetzt ihm. */
    public static @Nullable ExpansionUnit find(ComputerUnit unit) {
        int id = unit.getComputerId();
        if (id < 0 || !(unit.getLevel() instanceof ServerLevel level)) return null;
        BlockPos pos = unit.getBlockPos();
        List<BlockPos> from = level.getBlockEntity(pos) instanceof WiredNetworks.ComputerContainer cc ? cc.connectors(pos) : List.of(pos);
        ExpansionUnit free = null;
        for (BlockPos p : around(level, pos, from, unit.hasSides())) {
            if (!(level.getBlockEntity(p) instanceof ExpansionUnit e)) continue;
            if (e.bound == id) return e;
            if (free == null && (e.bound < 0 || !e.reachable().containsKey(e.bound))) free = e;
        }
        if (free != null) free.bind(id);
        return free;
    }

    /** Nachbarn und alles am Kabel; Funkbrücken zählen nicht, Karten brauchen eine echte Leitung. */
    private static Set<BlockPos> around(ServerLevel level, BlockPos pos, List<BlockPos> from, boolean sides) {
        Set<BlockPos> out = new LinkedHashSet<>();
        if (sides) for (Direction d : Direction.values()) if (level.isLoaded(pos.relative(d))) out.add(pos.relative(d));
        WiredNetworks.explore(level, pos, from, false).forEach((p, perms) -> {
            if ((perms & WiredNetworks.DEVICES) != 0 && level.isLoaded(p)) out.add(p);
        });
        return out;
    }

    /** Computer, die diesen Block benutzen könnten, nach Nummer. */
    private TreeMap<Integer, Computer> reachable() {
        TreeMap<Integer, Computer> out = new TreeMap<>();
        for (BlockPos p : around(server(), worldPosition, List.of(worldPosition), true)) {
            if (!(server().getBlockEntity(p) instanceof WiredNetworks.ComputerContainer cc)) continue;
            boolean beside = p.distManhattan(worldPosition) == 1;
            for (Computer c : cc.networkComputers())
                if (c.getId() >= 0 && (!beside || c.host.hasSides() || computers.containsKey(c))) out.put(c.getId(), c);
        }
        return out;
    }

    private void bind(int id) {
        bound = id;
        setChanged();
    }

    /** Knopf im Fenster: zum nächsten Computer wechseln. */
    void next() {
        List<Integer> ids = List.copyOf(reachable().keySet());
        if (ids.isEmpty()) return;
        int id = ids.get((ids.indexOf(bound) + 1) % ids.size());
        if (id == bound) return;
        disconnect("Erweiterungsblock getrennt.");
        bind(id);
    }

    int bound() {
        return bound;
    }

    /** Der laufende Computer, der die Karten gerade benutzt. */
    private @Nullable Computer user() {
        for (Computer c : computers.keySet()) if (c.isOn() && c.host instanceof ComputerUnit u && u.expansion() == this) return c;
        return null;
    }

    /** Ist der Block für diesen Computer noch da und angeschlossen? */
    public boolean serves(Computer c) {
        return !isRemoved() && bound == c.getId() && computers.containsKey(c);
    }

    private void disconnect(String why) {
        Computer c = user();
        if (c != null) stop(c, why);
    }

    /** Schaltet den Computer aus und schreibt den Grund auf den Bildschirm. */
    public static void stop(Computer c, String why) {
        c.shutdown();
        c.terminal.setTextColor(14);
        c.terminal.setCursorPos(1, 1);
        c.terminal.write(Lang.tr(c.language, why));
    }

    int state() {
        if (bound < 0) return FREE;
        for (Computer c : computers.keySet()) {
            if (c.getId() != bound || !c.isOn() || !(c.host instanceof ComputerUnit u)) continue;
            return u.expansion() == this ? ACTIVE : u.expansion() == null ? RESTART : TAKEN;
        }
        return OFF;
    }

    // ------------------------------------------------------------------ Gerät

    @Override
    protected void tick() {
        if (server().getGameTime() % 10 == 0) setLamp(user() != null);
    }

    @Override
    protected void use(ServerPlayer p) {
        ExpansionMenu.open(p, this);
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "getComputer", a -> ret(bound < 0 ? null : (double) bound));
        BlockMethods.main(m, c, "isActive", a -> ret(user() != null));
        BlockMethods.main(m, c, "getParts", a -> ret(names(kinds(0, SIZE))));
        return m;
    }

    /** Liste der Teilenamen für Lua. */
    public static LuaTable names(List<PartKind> kinds) {
        LuaTable t = new LuaTable();
        for (int i = 0; i < kinds.size(); i++) t.set(i + 1, kinds.get(i).luaName());
        return t;
    }

    @Override
    public double busPower() {
        return 1;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        disconnect("Erweiterungsblock getrennt.");
        if (level != null) Containers.dropContents(level, pos, cards);
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, cards.getItems());
        out.putInt("Computer", bound);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        cards.getItems().clear();
        ContainerHelper.loadAllItems(in, cards.getItems());
        before = snapshot();
        bound = in.getIntOr("Computer", -1);
    }
}
