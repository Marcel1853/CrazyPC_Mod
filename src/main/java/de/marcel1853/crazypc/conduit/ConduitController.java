package de.marcel1853.crazypc.conduit;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.NetName;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.lua.LuaError;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Mini-PCs in den Anschlüssen einer Leitung. Alle Mini-PCs einer Leitung sind im Netzwerk zusammen ein Gerät, für das einer
 * antwortet ({@link #lead}). Durch seinen Leitungsblock muss auch ein Netzwerkkabel zum Computer laufen.
 * Jeder angeschlossene Block hat einen Namen wie „chest_1“, der gespeichert bleibt.
 */
abstract class ConduitController implements Peripheral {
    /** Bezeichnet in den Lua-Befehlen alle Anschlüsse. */
    public static final String ANY = "*";

    protected final ConduitBlockEntity be;
    /** Leitungsart, zu der der Mini-PC gehört. */
    final int type;
    private final NetName netName = new NetName();
    private final Map<Long, String> names = new LinkedHashMap<>();

    ConduitController(ConduitBlockEntity be, int type) {
        this.be = be;
        this.type = type;
    }

    /** Die Mini-PCs dieses Leitungsblocks, je Leitungsart einer. */
    static List<ConduitController> of(ConduitBlockEntity c) {
        return Stream.of(c.pipes, c.redstone).filter(m -> c.hasController(m.type)).toList();
    }

    /** Wer von beiden für die Leitung antwortet: der mit der kleineren Nummer, damit der Gerätename gleich bleibt. */
    static ConduitController lead(ConduitController a, ConduitController b) {
        int x = a.netName.id(), y = b.netName.id();
        if (x != y) return y < 0 || x >= 0 && x < y ? a : b;
        return a.be.getBlockPos().compareTo(b.be.getBlockPos()) <= 0 ? a : b;
    }

    /** Alle Mini-PCs dieser Leitung in fester Reihenfolge, auch solche ohne Verbindung zum Computer. */
    List<ConduitController> all(ServerLevel level) {
        return WiredNetworks.net(level, be.getBlockPos(), type).controllers().stream().sorted()
                .map(p -> level.getBlockEntity(p) instanceof ConduitBlockEntity c ? of(c).stream().filter(m -> m.type == type).findFirst().orElse(null) : null)
                .filter(Objects::nonNull).toList();
    }

    ServerLevel level() {
        if (be.isRemoved() || !(be.getLevel() instanceof ServerLevel l) || !be.hasController(type)) throw new LuaError(tr("Der Mini-PC ist nicht mehr da"));
        return l;
    }

    /** Anschlüsse mit Mini-PC, die übers Netzwerkkabel erreichbar sind; known bekommt die bekannten Namen. */
    List<WiredNetworks.Link> links(ServerLevel level, Map<Long, String> known) {
        Map<BlockPos, Integer> reach = WiredNetworks.explore(level, List.of(be.getBlockPos()));
        List<WiredNetworks.Link> links = new ArrayList<>();
        for (WiredNetworks.Link l : WiredNetworks.net(level, be.getBlockPos(), type).links()) {
            if ((reach.getOrDefault(l.conduit(), 0) & WiredNetworks.DEVICES) == 0) continue;
            ConnectorSettings set = l.active(level);
            if (set != null && set.controller()) links.add(l);
        }
        // Jeder Mini-PC merkt sich die Namen seiner Blöcke; doppelte (zwei Leitungen verbunden) werden neu vergeben
        for (ConduitController c : all(level)) c.names.forEach((pos, name) -> {
            if (!known.containsValue(name)) known.putIfAbsent(pos, name);
        });
        // Neue Blöcke vom Mini-PC aus durchzählen: der nächste bekommt die kleinste Nummer
        if (links.stream().anyMatch(l -> !known.containsKey(l.pos().asLong())))
            links.sort(Comparator.comparingDouble((WiredNetworks.Link l) -> l.pos().distSqr(be.getBlockPos())).thenComparing(WiredNetworks.Link::pos));
        return links;
    }

    static String name(ServerLevel level, WiredNetworks.Link link, Map<Long, String> known, int type) {
        BlockPos pos = link.pos();
        String old = known.get(pos.asLong());
        if (old != null) return old;
        String base = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getPath().replace('/', '_');
        int n = 1;
        while (known.containsValue(base + "_" + n)) n++;
        known.put(pos.asLong(), base + "_" + n);
        store(level, link, base + "_" + n, type);
        return base + "_" + n;
    }

    private static void store(ServerLevel level, WiredNetworks.Link link, String name, int type) {
        if (!(level.getBlockEntity(link.conduit()) instanceof ConduitBlockEntity c)) return;
        (type == ConduitTypes.ITEMS ? c.pipes : c.redstone).names.put(link.pos().asLong(), name);
        c.setChanged();
    }

    /** Gibt dem Block am Anschluss link einen neuen Namen. */
    void rename(WiredNetworks.Link link, String old, String to) {
        if (to.isEmpty() || to.length() > 32 || to.equals(ANY)) throw new LuaError(tr("Der Name braucht 1 bis 32 Zeichen"));
        List<ConduitController> all = all(level());
        if (!to.equals(old) && all.stream().anyMatch(o -> o.names.containsValue(to))) throw new LuaError(tr("Den Namen gibt es schon: ") + to);
        for (ConduitController o : all) if (o.names.remove(link.pos().asLong()) != null) o.be.setChanged();
        store(level(), link, to, type);
    }

    @Override
    public String networkName() {
        return netName.get(be, getPeripheralType());
    }

    @Override
    public double busPower() {
        return 2;
    }

    void save(ValueOutput out) {
        netName.save(out);
        if (names.isEmpty()) return;
        ValueOutput.ValueOutputList list = out.childrenList("PipeNames");
        names.forEach((pos, name) -> {
            ValueOutput o = list.addChild();
            o.putLong("Pos", pos);
            o.putString("Name", name);
        });
    }

    void load(ValueInput in) {
        netName.load(in);
        names.clear();
        for (ValueInput i : in.childrenListOrEmpty("PipeNames")) names.put(i.getLongOr("Pos", 0), i.getStringOr("Name", "?"));
    }
}
