package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.netdev.NetDevice;
import de.marcel1853.crazypc.netdev.NetDeviceKind;
import de.marcel1853.crazypc.security.NetGuard;
import de.marcel1853.crazypc.security.NetOwner;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.security.ReadOnlyPeripheral;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Findet heraus, was über Leitungen verbunden ist. Ein Netz ist alles, was über Leitungen derselben Art
 * (gleiche Kabelfarbe bzw. Wasser) zusammenhängt. Ergebnisse werden zwischengespeichert, bis sich irgendwo
 * eine Leitung oder ein Nachbar einer Leitung ändert ({@link #invalidate()}). Nur auf dem Server-Thread benutzen.
 */
public final class WiredNetworks {
    private WiredNetworks() {
    }

    /** Größtes Netz, das durchsucht wird (Schutz vor riesigen Leitungsfeldern). */
    public static final int MAX_CONDUITS = 4096;

    private static final AtomicLong VERSION = new AtomicLong(1);

    public static long version() {
        return VERSION.get();
    }

    public static void invalidate() {
        VERSION.incrementAndGet();
    }

    /** Rechte an einem Geräteanschluss: Leitung darf ins Gerät einfügen bzw. aus ihm entnehmen. */
    static final int INSERT = 1, EXTRACT = 2;

    /** Ein einzelner Anschluss: Gerät, angeschlossene Seite des Geräts, Rechte; dazu Leitungsblock und Platz der Leitung. */
    record Link(BlockPos pos, Direction side, int rights, BlockPos conduit, int slot) {
        /** Einstellungen des Anschlusses oder null, wenn er gerade nicht arbeitet (Redstone, nicht geladen). */
        @Nullable ConnectorSettings active(Level level) {
            if (!level.isLoaded(pos) || !level.isLoaded(conduit) || !(level.getBlockEntity(conduit) instanceof ConduitBlockEntity c)) return null;
            ConnectorSettings s = c.settings(slot, side.getOpposite());
            return s.active(level, conduit) ? s : null;
        }
    }

    /** Farbadapter am Rand eines Netzes: Block und Farbe, in der es dahinter weitergeht. */
    record Join(BlockPos pos, int type) {
    }

    /** Ein Netz: alle angeschlossenen Geräte (Positionen der Geräteblöcke) mit den Rechten ihrer Anschlüsse; controllers = Leitungsblöcke mit Mini-PC. */
    record Net(Map<BlockPos, Integer> access, List<Link> links, List<Join> joins, List<BlockPos> controllers, long[] members, long leader) {
        Set<BlockPos> devices() {
            return access.keySet();
        }

        // Netze vergleichen sich über ihre Identität – sonst würde jedes Mal die ganze Geräteliste verglichen
        @Override
        public boolean equals(Object o) {
            return this == o;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(this);
        }
    }

    private static long cacheVersion = -1;
    private static final Map<Level, Map<Long, Net[]>> CACHE = new WeakHashMap<>();
    /** Nachbarchunks, in die ein bekanntes Netz hineinreicht: Kommen oder gehen sie, ändern sich seine Geräte. */
    private static final Map<Level, Set<Long>> EDGES = new WeakHashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ChunkEvent.Load.class, e -> chunkChanged(e.getLevel(), e.getChunk().getPos()));
        NeoForge.EVENT_BUS.addListener(ChunkEvent.Unload.class, e -> chunkChanged(e.getLevel(), e.getChunk().getPos()));
    }

    public static void chunkChanged(LevelAccessor level, ChunkPos chunk) {
        if (level instanceof ServerLevel sl && EDGES.getOrDefault(sl, Set.of()).contains(chunkKey(chunk.x(), chunk.z()))) invalidate();
    }

    private static long chunkKey(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    static Net net(Level level, BlockPos start, int type) {
        if (cacheVersion != version()) {
            CACHE.clear();
            EDGES.clear();
            cacheVersion = version();
        }
        Map<Long, Net[]> byPos = CACHE.computeIfAbsent(level, l -> new HashMap<>());
        Net[] known = byPos.get(start.asLong());
        if (known != null && known[type] != null) return known[type];

        Map<BlockPos, Integer> devices = new LinkedHashMap<>();
        List<Link> links = new ArrayList<>();
        List<Join> joins = new ArrayList<>();
        List<BlockPos> controllers = new ArrayList<>();
        List<Long> members = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<Long> seen = new java.util.HashSet<>();
        queue.add(start);
        seen.add(start.asLong());
        while (!queue.isEmpty() && members.size() < MAX_CONDUITS) {
            BlockPos p = queue.poll();
            if (!(level.getBlockEntity(p) instanceof ConduitBlockEntity c) || !c.has(type)) continue;
            members.add(p.asLong());
            if (!ConduitController.of(c).isEmpty()) controllers.add(p.immutable());
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                int cx = n.getX() >> 4, cz = n.getZ() >> 4;
                if (cx != p.getX() >> 4 || cz != p.getZ() >> 4) EDGES.computeIfAbsent(level, l -> new java.util.HashSet<>()).add(chunkKey(cx, cz));
                if (!level.isLoaded(n)) continue;
                BlockEntity be = level.getBlockEntity(n);
                if (be instanceof ConduitBlockEntity o) {
                    if (o.has(type) && seen.add(n.asLong())) queue.add(n);
                    int to = Adapters.to(c, type, d);
                    if (to >= 0) joins.add(new Join(n.immutable(), to));
                } else if (c.isOpen(type, d) && c.accepted(type, d)) {
                    int rights = ~ConduitGeometry.blocked(c.blocked(), c.slotOf(type), d) & (INSERT | EXTRACT);
                    links.add(new Link(n.immutable(), d.getOpposite(), rights, p.immutable(), c.slotOf(type)));
                    if (c.works(type, d)) devices.merge(n.immutable(), rights, (a, b) -> a | b);
                }
            }
        }
        Net net = new Net(devices, links, joins, controllers, members.stream().mapToLong(Long::longValue).toArray(), members.isEmpty() ? start.asLong() : members.get(0));
        for (long m : members) byPos.computeIfAbsent(m, k -> new Net[ConduitTypes.COUNT])[type] = net;
        return net;
    }

    /** Alle Geräte, die ein Gerät an {@code pos} über Netzwerkkabel (water = false) bzw. Wasserleitungen erreicht. */
    public static Set<BlockPos> reachable(Level level, BlockPos pos, boolean water) {
        Set<BlockPos> out = new LinkedHashSet<>();
        if (water) {
            for (Direction d : Direction.values()) {
                BlockPos n = pos.relative(d);
                if (level.getBlockEntity(n) instanceof ConduitBlockEntity c && c.works(ConduitTypes.WATER, d.getOpposite())) out.addAll(net(level, n, ConduitTypes.WATER).devices());
            }
        } else {
            explore(level, List.of(pos)).forEach((p, perms) -> {
                if ((perms & DEVICES) != 0) out.add(p);
            });
        }
        out.remove(pos);
        return out;
    }

    // ------------------------------------------------------------------ Über Switch, Router und Funkbrücke hinweg

    /** Was ein Weg durchlässt – ein Router kann das einschränken. */
    public static final int MESSAGES = 1, DEVICES = 2, STORAGE = 4, ALL = 7;

    /** Ein angeschlossenes Kabelnetz mit seiner Farbe. */
    public record Port(int color, Object net) {
    }

    /**
     * Eine Server-Konsole, durch die der Weg führt. Kommt er über ein Kabel, geht er nur in derselben Farbe weiter;
     * color = −1: direkt aus einem Block daneben oder von der Konsole selbst, dann gelten alle Kabel.
     */
    private record Hub(BlockPos pos, int color) {
    }

    private static boolean isHub(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.getBlock() instanceof ConduitTarget t && t.passesNetwork(s);
    }

    /** Blöcke, die sich ohne Kabel mit einer Konsole daneben verbinden: Computer, Server-Racks, Netzwerkgeräte. */
    private static boolean joinsHub(@Nullable BlockEntity be) {
        return be instanceof ComputerContainer || be instanceof NetDeviceHolder;
    }

    /** Konsolen direkt neben den Blöcken {@code at}. */
    private static List<BlockPos> hubsBeside(Level level, Iterable<BlockPos> at) {
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos pos : at) {
            for (Direction d : Direction.values()) {
                BlockPos n = pos.relative(d);
                if (level.isLoaded(n) && isHub(level, n) && !out.contains(n)) out.add(n);
            }
        }
        return out;
    }

    /** Blöcke mit Netzwerkgeräten (eigener Block oder Server-Rack). */
    public interface NetDeviceHolder {
        List<NetDevice> netDevices();
    }

    /** Blöcke, die gleich mehrere Geräte ins Netz bringen (Adapter: sich selbst und den Block davor). */
    public interface MultiPeripheral {
        Map<String, Peripheral> netPeripherals();
    }

    /** Alle Kabelnetze, die an den Blöcken {@code at} hängen. */
    public static List<Port> ports(Level level, Iterable<BlockPos> at) {
        Set<Port> out = new LinkedHashSet<>();
        for (BlockPos pos : at) {
            for (Direction d : Direction.values()) {
                BlockPos n = pos.relative(d);
                if (!level.isLoaded(n) || !(level.getBlockEntity(n) instanceof ConduitBlockEntity c)) continue;
                for (int t = 0; t < 16; t++) if (c.works(t, d.getOpposite())) out.add(new Port(t, net(level, n, t)));
            }
        }
        return List.copyOf(out);
    }

    /**
     * Alles, was man von den Blöcken {@code from} aus über Kabel erreicht, mit den Rechten des besten Wegs. Netzwerkgeräte
     * unterwegs verbinden weitere Netze; jedes Netz wird höchstens einmal je neuem Recht besucht, Schleifen sind harmlos.
     */
    public static Map<BlockPos, Integer> explore(Level level, List<BlockPos> from) {
        return explore(level, from.get(0), from, true);
    }

    /** Dasselbe aus Sicht des Blocks self (bei einer Serverwand sind from alle Racks); was der Sicherheitsblock verbietet, fehlt. */
    public static Map<BlockPos, Integer> explore(Level level, BlockPos self, List<BlockPos> from, boolean wireless) {
        Map<BlockPos, Integer> out = trace(level, from, wireless);
        NetGuard.filter(level, self, out);
        return out;
    }

    /** Reiner Leitungsweg ohne Rechte, für den Sicherheitsblock selbst. wireless = false: Funkbrücken bleiben außen vor. */
    public static Map<BlockPos, Integer> trace(Level level, List<BlockPos> from, boolean wireless) {
        Map<BlockPos, Integer> out = new LinkedHashMap<>();
        Map<Object, Integer> seen = new HashMap<>();   // Schlüssel: Net (vergleicht sich über die Identität) oder Hub
        ArrayDeque<Port> queue = new ArrayDeque<>();
        java.util.function.BiConsumer<Port, Integer> offer = (p, perms) -> {
            int old = seen.getOrDefault(p.net(), 0);
            if ((old | perms) == old) return;
            seen.put(p.net(), old | perms);
            queue.add(p);
        };
        java.util.function.BiConsumer<BlockPos, Integer> visit = (p, perms) -> out.merge(p, perms, (a, b) -> a | b);
        java.util.function.BiConsumer<BlockPos, Integer> enter = (p, perms) -> offer.accept(new Port(-1, new Hub(p, -1)), perms);
        // Gegenstück einer Funkbrücke: auch Konsolen direkt daneben gehören dazu
        java.util.function.BiConsumer<BlockPos, Integer> far = (p, perms) -> {
            visit.accept(p, perms);
            List<BlockPos> all = level.getBlockEntity(p) instanceof ComputerContainer cc ? cc.connectors(p) : List.of(p);
            for (BlockPos hub : hubsBeside(level, all)) enter.accept(hub, perms);
        };
        BlockEntity first = level.getBlockEntity(from.get(0));
        if (isHub(level, from.get(0))) enter.accept(from.get(0), ALL);
        for (Port p : ports(level, from)) offer.accept(p, ALL);
        if (first instanceof ConduitBlockEntity c) for (int t = 0; t < 16; t++) if (c.has(t)) offer.accept(new Port(t, net(level, from.get(0), t)), ALL);   // Mini-PC in der Leitung selbst
        if (joinsHub(first)) for (BlockPos hub : hubsBeside(level, from)) enter.accept(hub, ALL);
        // Einschübe erreichen eine Funkbrücke im selben Rack auch ohne Kabel
        if (first instanceof ComputerContainer && first instanceof NetDeviceHolder h) {
            for (NetDevice d : h.netDevices()) if (wireless || d.kind != NetDeviceKind.BRIDGE) d.route(-1, ALL, offer, far);
        }
        while (!queue.isEmpty()) {
            Port p = queue.poll();
            int perms = seen.get(p.net());
            if (p.net() instanceof Hub hub) {
                visit.accept(hub.pos(), perms);
                for (Port q : ports(level, List.of(hub.pos()))) if (hub.color() < 0 || q.color() == hub.color()) offer.accept(q, perms);
                for (Direction dir : Direction.values()) {
                    BlockPos n = hub.pos().relative(dir);
                    if (!level.isLoaded(n)) continue;
                    if (isHub(level, n)) {
                        offer.accept(new Port(hub.color(), new Hub(n, hub.color())), perms);
                        continue;
                    }
                    BlockEntity be = level.getBlockEntity(n);
                    if (!joinsHub(be)) continue;
                    visit.accept(n, perms);
                    if (be instanceof NetDeviceHolder h) for (NetDevice d : h.netDevices()) if (wireless || d.kind != NetDeviceKind.BRIDGE) d.route(-1, perms, offer, far);
                }
                continue;
            }
            for (Join j : ((Net) p.net()).joins()) offer.accept(new Port(j.type(), net(level, j.pos(), j.type())), perms);
            for (BlockPos at : ((Net) p.net()).controllers()) visit.accept(at, perms);
            for (BlockPos at : ((Net) p.net()).devices()) {
                if (!level.isLoaded(at)) continue;   // nachsehen würde den Chunk laden
                visit.accept(at, perms);
                if (isHub(level, at)) offer.accept(new Port(p.color(), new Hub(at, p.color())), perms);
                if (level.getBlockEntity(at) instanceof NetDeviceHolder h) {
                    for (NetDevice d : h.netDevices()) if (wireless || d.kind != NetDeviceKind.BRIDGE) d.route(p.color(), perms, offer, far);
                }
            }
        }
        return out;
    }

    /** Hängt an {@code pos} überhaupt ein Netzwerkkabel? */
    public static boolean hasNetworkCable(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (!(level.getBlockEntity(pos.relative(d)) instanceof ConduitBlockEntity c)) continue;
            for (int t = 0; t < 16; t++) if (c.works(t, d.getOpposite())) return true;
        }
        return false;
    }

    /** Was ein Computer über das Netzwerk sieht: Geräte (nach Netzwerkname) und andere Computer. */
    public record View(Map<String, Peripheral> peripherals, List<Computer> computers, boolean connected) {
        public static final View EMPTY = new View(Map.of(), List.of(), false);
    }

    public static View view(Level level, BlockPos pos, @Nullable Computer self) {
        // Serverwand: ein Kabel an irgendeinem Rack der Wand gilt für alle
        List<BlockPos> from = level.getBlockEntity(pos) instanceof ComputerContainer own ? own.connectors(pos) : List.of(pos);
        boolean cable = false;
        for (BlockPos f : from) cable |= hasNetworkCable(level, f);
        cable |= joinsHub(level.getBlockEntity(pos)) && !hubsBeside(level, from).isEmpty();   // Konsole daneben ersetzt das Kabel
        // Blades im selben Rack sind immer miteinander verbunden (gemeinsame Rückwand)
        List<Computer> inside = level.getBlockEntity(pos) instanceof ComputerContainer own ? own.networkComputers() : List.of();
        List<NetDevice> own = level.getBlockEntity(pos) instanceof NetDeviceHolder holder ? holder.netDevices() : List.of();
        if (!cable && inside.size() <= 1 && own.isEmpty()) return View.EMPTY;
        Map<String, Peripheral> peripherals = new LinkedHashMap<>();
        Set<Computer> computers = new LinkedHashSet<>();   // Computer vergleichen sich über ihre Identität
        Set<Object> done = new java.util.HashSet<>();
        for (NetDevice d : own) peripherals.put(d.networkName(), d);
        Map<Net, ConduitController> minis = new LinkedHashMap<>();   // alle Mini-PCs einer Leitung sind zusammen ein Gerät
        Map<BlockPos, Integer> reach = trace(level, from, true);
        Set<BlockPos> readOnly = NetGuard.readOnly(level, pos, reach);
        Map<BlockPos, Integer> looks = new LinkedHashMap<>(reach);
        looks.keySet().retainAll(readOnly);
        NetGuard.filter(level, pos, reach);
        reach.putAll(looks);
        for (Map.Entry<BlockPos, Integer> e : reach.entrySet()) {
            BlockPos p = e.getKey();
            if (from.contains(p)) continue;   // sich selbst sieht man nicht als Nachbarn
            int perms = e.getValue();
            BlockEntity be = level.getBlockEntity(p);
            boolean look = readOnly.contains(p);
            java.util.function.BiConsumer<String, Peripheral> add = (n, per) -> peripherals.putIfAbsent(n, look ? new ReadOnlyPeripheral(per) : per);
            if ((perms & MESSAGES) != 0 && be instanceof ComputerContainer cc) {
                if (done.add(cc.connectors(p).get(0))) computers.addAll(cc.networkComputers());   // jede Wand nur einmal
            }
            if (be instanceof NetDeviceHolder h) {
                for (NetDevice d : h.netDevices()) {
                    if ((perms & (d.kind == NetDeviceKind.STORAGE ? STORAGE : DEVICES)) != 0) add.accept(d.networkName(), d);
                }
            } else if (!look && (perms & DEVICES) != 0 && be instanceof ConduitBlockEntity cb) {
                for (ConduitController m : ConduitController.of(cb)) minis.merge(net(level, p, m.type), m, ConduitController::lead);
            } else if ((perms & DEVICES) != 0 && be instanceof MultiPeripheral mp) {
                mp.netPeripherals().forEach(add);
            } else if ((perms & DEVICES) != 0 && be instanceof PeripheralProvider pp) {
                Peripheral per = pp.getPeripheral(Direction.UP);
                String name = per == null ? null : per.networkName();
                if (name != null) add.accept(name, per);
            }
        }
        for (ConduitController c : minis.values()) peripherals.putIfAbsent(c.networkName(), c);
        if (self != null) {
            computers.addAll(inside);
            computers.remove(self);
        }
        computers.removeIf(c -> !NetGuard.visible(level, pos, c.host.getBlockPos()));   // fremde Racks in derselben Wand
        return new View(peripherals, List.copyOf(computers), cable || !reach.isEmpty());
    }

    /** Für Blöcke mit Computern (Computerblock, Server-Rack): die Computer, die man über das Netzwerk erreicht. */
    public interface ComputerContainer {
        List<Computer> networkComputers();

        /** Blöcke, an denen ein Kabel für diese Computer gilt (Serverwand: alle Racks). */
        default List<BlockPos> connectors(BlockPos self) {
            return List.of(self);
        }

        /** Wer den Computer gesetzt hat. */
        NetOwner ownership();

        default PlayerRef netOwner() {
            return ownership().get();
        }

        default void setNetOwner(PlayerRef p) {
            ownership().set(p);
        }
    }
}
