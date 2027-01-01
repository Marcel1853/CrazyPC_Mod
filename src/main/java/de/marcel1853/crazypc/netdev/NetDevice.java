package de.marcel1853.crazypc.netdev;

import de.marcel1853.crazypc.conduit.PowerUser;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.DirMount;
import de.marcel1853.crazypc.computer.FileSystem;
import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.ProgramMedia;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.conduit.WiredNetworks.Port;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.item.PartItem;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.security.PlayerRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * Ein Netzwerkgerät – egal ob als Block oder als Einschub im Server-Rack. Seine Anschlüsse sind die Kabelfarben, die
 * am Block (oder an der Serverwand) hängen. {@link WiredNetworks#explore} fragt {@link #route}, wohin es weitergeht.
 */
public final class NetDevice implements Peripheral, PowerUser {
    public static final int DISKS = 4;
    /** Reichweite der Funkbrücke in Blöcken. */
    public static final int BRIDGE_RANGE = 128;

    /** Block oder Rack, in dem das Gerät steckt. */
    public interface Owner {
        @Nullable Level netLevel();

        BlockPos netPos();

        /** Blöcke, an denen Kabel für dieses Gerät gelten (Serverwand: alle Racks). */
        List<BlockPos> netConnectors();

        void netChanged();

        /** Stromspeicher, aus dem das Gerät läuft (eigener im Block, im Rack der des Racks). */
        SimpleEnergyHandler netEnergy();
    }

    /** Alle geladenen Funkbrücken (nur Server-Thread). */
    private static final Set<NetDevice> BRIDGES = Collections.newSetFromMap(new WeakHashMap<>());

    public final NetDeviceKind kind;
    private final Owner owner;
    private volatile NetConfig config;
    private boolean active;
    private boolean powered;
    private final PoolMount pool = new PoolMount();
    private final Map<Integer, DirMount> mounts = new java.util.HashMap<>();
    private final Map<Computer, Integer> attached = new ConcurrentHashMap<>();
    public final SimpleContainer disks = new SimpleContainer(DISKS) {
        @Override
        public void setChanged() {
            super.setChanged();
            updatePool();
            owner.netChanged();
        }
    };

    public NetDevice(NetDeviceKind kind, Owner owner) {
        this.kind = kind;
        this.owner = owner;
        config = NetConfig.initial(kind);
    }

    public NetConfig config() {
        return config;
    }

    public void setConfig(NetConfig c) {
        if (c.equals(config)) return;
        config = c;
        WiredNetworks.invalidate();
        owner.netChanged();
    }

    public Owner owner() {
        return owner;
    }

    public PoolMount pool() {
        return pool;
    }

    // ------------------------------------------------------------------ Lebenszyklus

    /** Gerät ist in der Welt und bereit (Block geladen oder Einschub eingesetzt). */
    public void start() {
        if (!(owner.netLevel() instanceof ServerLevel)) return;
        active = true;
        if (config.id() >= 0) networkName();   // Namen belegen, bevor jemand den Block kopiert
        if (kind == NetDeviceKind.BRIDGE) BRIDGES.add(this);
        powered = hasEnergy(usage() * 20);
        updatePool();
        WiredNetworks.invalidate();
    }

    /** Verbrauch in FE/t: Grundverbrauch und die eingesetzten Festplatten. */
    public int usage() {
        return usage(kind, disks);
    }

    public static int usage(NetDeviceKind kind, Container disks) {
        double n = kind.usage;
        for (int i = 0; kind == NetDeviceKind.STORAGE && i < DISKS; i++) if (disks.getItem(i).getItem() instanceof PartItem p) n += p.kind.feIdle;
        return (int) Math.ceil(n);
    }

    private boolean hasEnergy(int amount) {
        return kind.usage == 0 || !CrazyConfig.energyEnabled() || owner.netEnergy().getAmountAsInt() >= amount;
    }

    /** Jeden Tick: Strom verbrauchen. Nach einem Ausfall geht es erst mit Vorrat für eine Sekunde weiter, sonst flackert das Netz. */
    public void tick() {
        if (kind.usage == 0) return;
        boolean now = hasEnergy(powered ? usage() : usage() * 20);
        if (now && CrazyConfig.energyEnabled()) owner.netEnergy().set(owner.netEnergy().getAmountAsInt() - usage());
        if (now == powered) return;
        powered = now;
        updatePool();   // ohne Strom ist der gemeinsame Ordner leer
        WiredNetworks.invalidate();
    }

    @Override
    public boolean powerOn() {
        return isPowered();
    }

    @Override
    public double powerUse() {
        return usage();
    }

    public boolean isPowered() {
        return kind.usage == 0 || powered;
    }

    public void stop() {
        active = false;
        BRIDGES.remove(this);
        for (Computer c : attached.keySet()) if (c.fileSystem() != null) c.fileSystem().unmount(mountName());
        attached.clear();
        WiredNetworks.invalidate();
    }

    // ------------------------------------------------------------------ Wege im Netz

    public List<Port> ports() {
        Level l = owner.netLevel();
        return l == null ? List.of() : WiredNetworks.ports(l, owner.netConnectors());
    }

    /**
     * Etwas kommt über ein Kabel der Farbe {@code color} herein (−1 = von den Einschüben desselben Racks): Welche
     * Netze werden dadurch erreicht, und mit welchen Rechten?
     */
    public void route(int color, int perms, BiConsumer<Port, Integer> out, BiConsumer<BlockPos, Integer> visit) {
        if (!isPowered()) return;
        NetConfig c = config;
        switch (kind) {
            case SWITCH -> {
                if (!c.on(color)) return;
                for (Port p : ports()) if (c.on(p.color())) out.accept(p, perms);
            }
            case ROUTER -> {
                int side = c.side(color);
                if (side == 0) return;
                for (Port p : ports()) {
                    int to = c.side(p.color());
                    int allowed = to == side ? perms : perms & c.rules();
                    if (to != 0 && allowed != 0) out.accept(p, allowed);
                }
            }
            case BRIDGE -> {
                NetDevice other = partner();
                if (other == null || !other.isPowered()) return;
                List<Port> theirs = other.ports();
                boolean any = color < 0 || single(theirs) && single(ports());   // nur je ein Kabel: Farbe egal
                for (Port p : theirs) if (any || p.color() == color) out.accept(p, perms);
                visit.accept(other.owner.netPos(), perms);
            }
            default -> {
            }
        }
    }

    private static boolean single(List<Port> ports) {
        return ports.stream().mapToInt(Port::color).distinct().count() == 1;
    }

    /** Gegenstück der Funkbrücke; null, wenn keines da ist oder der Code in Reichweite mehrfach vergeben wurde. */
    public @Nullable NetDevice partner() {
        List<NetDevice> mine = sameCode(true);
        if (mine.size() != 1) return null;
        List<NetDevice> theirs = mine.get(0).sameCode(true);
        return theirs.size() == 1 && theirs.get(0) == this ? mine.get(0) : null;
    }

    /** Brücken mit demselben Code in Reichweite: die, mit denen gekoppelt werden darf, oder (accepted = false) die gesperrten. */
    private List<NetDevice> sameCode(boolean accepted) {
        List<NetDevice> out = new ArrayList<>();
        if (!active || config.code() == 0) return out;
        for (NetDevice d : BRIDGES) {
            if (d != this && d.active && d.config.code() == config.code() && d.owner.netLevel() == owner.netLevel()
                    && d.owner.netPos().distSqr(owner.netPos()) <= (double) BRIDGE_RANGE * BRIDGE_RANGE
                    && BridgeAccess.accepts(this, d) == accepted) out.add(d);
        }
        // Eine private Verbindung geht vor: Fremde mit demselben Code stören sie nicht
        List<NetDevice> safe = out.size() < 2 ? List.of() : out.stream().filter(d -> config.locked() || d.config.locked()).toList();
        return safe.isEmpty() ? out : safe;
    }

    /** Entfernung zum Gegenstück, −1 = keines, −2 = Code mehrfach vergeben, −3 = Gegenstück gesperrt, −4 = Gegenstück ohne Strom. */
    public int distance() {
        NetDevice p = partner();
        if (p != null && !p.isPowered()) return -4;
        if (p != null) return (int) Math.round(Math.sqrt(p.owner.netPos().distSqr(owner.netPos())));
        return !sameCode(true).isEmpty() ? -2 : sameCode(false).isEmpty() ? -1 : -3;
    }

    /** Angeschlossene Kabelfarben als Bitmaske. */
    public int colors() {
        int m = 0;
        for (Port p : ports()) m |= 1 << p.color();
        return m;
    }

    /** Arbeitet das Gerät gerade (grüne Lämpchen)? */
    public boolean working() {
        if (!isPowered()) return false;
        int m = colors(), on = m & ~config.off();
        return switch (kind) {
            case SWITCH -> Integer.bitCount(on) >= 2;
            case ROUTER -> (on & config.sideB()) != 0 && (on & ~config.sideB()) != 0;
            case BRIDGE -> distance() >= 0;
            case STORAGE -> !disks.isEmpty();
        };
    }

    // ------------------------------------------------------------------ Festplatten

    public static boolean isDisk(ItemStack s) {
        return s.getItem() instanceof PartItem p && p.kind.slot == PartKind.Slot.STORAGE;
    }

    private void updatePool() {
        if (kind != NetDeviceKind.STORAGE || !(owner.netLevel() instanceof ServerLevel sl)) return;
        List<DirMount> now = new ArrayList<>();
        Set<Integer> ids = new java.util.HashSet<>();
        for (int i = 0; i < DISKS; i++) {
            ItemStack s = disks.getItem(i);
            if (!(s.getItem() instanceof PartItem p) || !isDisk(s)) continue;
            int id = ProgramMedia.idOf(sl.getServer(), s);
            if (ids.add(id)) now.add(mounts.computeIfAbsent(id, k -> new DirMount(Ids.driveDir(sl.getServer(), k), p.kind.capacity)));
        }
        mounts.keySet().retainAll(ids);
        pool.set(now, isPowered());
    }

    // ------------------------------------------------------------------ Peripherie

    @Override
    public String getPeripheralType() {
        return kind.type;
    }

    /** Fester Name im Netz, z. B. "nas_0" (Server-Thread vergibt die Nummer beim ersten Bedarf). */
    @Override
    public String networkName() {
        if (owner.netLevel() instanceof ServerLevel sl && (config.id() < 0 || copied())) {
            config = config.withId(Ids.next(sl.getServer(), "net_" + kind.prefix));
            copied();   // neuen Namen gleich belegen
            owner.netChanged();
        }
        return mountName();
    }

    /** Trägt schon ein anderer Block diesen Namen (kopiert mit /clone)? Sonst ist er ab jetzt belegt. */
    private boolean copied() {
        return owner instanceof net.minecraft.world.level.block.entity.BlockEntity be && de.marcel1853.crazypc.computer.NetName.taken(be, mountName());
    }

    private String mountName() {
        return kind.prefix + "_" + Math.max(0, config.id());
    }

    @Override
    public void attach(Computer c, String side) {
        String name = networkName();
        attached.keySet().removeIf(Computer::isGone);
        if (attached.merge(c, 1, Integer::sum) == 1 && kind == NetDeviceKind.STORAGE && c.fileSystem() != null) {
            c.fileSystem().mount(name, pool);
        }
    }

    @Override
    public void detach(Computer c, String side) {
        Integer left = attached.computeIfPresent(c, (k, n) -> n > 1 ? n - 1 : null);
        FileSystem fs = c.fileSystem();
        if (left == null && kind == NetDeviceKind.STORAGE && fs != null) fs.unmount(mountName());
    }

    @Override
    public LuaTable createMethods(Computer computer, String side) {
        return NetDeviceLua.methods(this, computer);
    }

    // ------------------------------------------------------------------ Speichern und Item

    public void save(ValueOutput out) {
        out.store("Config", NetConfig.CODEC, config);
        ContainerHelper.saveAllItems(out, disks.getItems());
    }

    public void load(ValueInput in) {
        config = in.read("Config", NetConfig.CODEC).orElse(NetConfig.initial(kind));
        ContainerHelper.loadAllItems(in, disks.getItems());
        updatePool();
    }

    /** Einstellungen und Festplatten vom Item übernehmen. */
    public void read(DataComponentGetter item) {
        NetConfig c = item.get(ModComponents.NET_CONFIG.get());
        config = c == null ? NetConfig.initial(kind) : c;
        ItemContainerContents parts = item.get(DataComponents.CONTAINER);
        (parts == null ? ItemContainerContents.EMPTY : parts).copyInto(disks.getItems());
        updatePool();
    }

    public @Nullable ItemContainerContents diskContents() {
        return disks.isEmpty() ? null : ItemContainerContents.fromItems(disks.getItems());
    }

    /** Nur geänderte Einstellungen ans Item, damit neue Geräte weiter stapeln. */
    public @Nullable NetConfig itemConfig() {
        NetConfig c = config.withOwner(PlayerRef.NONE);   // den Besitzer bestimmt, wer das Gerät neu setzt
        return c.equals(NetConfig.initial(kind)) ? null : c;
    }
}
