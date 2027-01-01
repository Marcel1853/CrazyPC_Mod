package de.marcel1853.crazypc.conduit;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.Nearby;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * Mini-PCs in einer Item-Pipe: Jeder meldet dem Computer den Behälter an seinem Anschluss, damit der Items gezielt hin und her schickt.
 * Behälter ohne Mini-PC bleiben unsichtbar.
 * Einfügen/Entnehmen, Filter und Redstone der Anschlüsse gelten weiter.
 */
public final class PipeController extends ConduitController {
    /** Items je {@link Transport#INTERVAL} Ticks, mal Upgrade am Anschluss der Quelle. */
    public static final int SPEED = 64;
    private static final int MAX_PLACES = 256;

    private boolean auto = true;
    private long window;
    private int moved;

    PipeController(ConduitBlockEntity be) {
        super(be, ConduitTypes.ITEMS);
    }

    /** Ein Behälter am Netz mit allen Anschlüssen, die gerade arbeiten. */
    private record Place(String name, BlockPos pos, List<End> ends) {
        boolean can(int right) {
            return ends.stream().anyMatch(e -> (e.link.rights() & right) != 0);
        }
    }

    private record End(WiredNetworks.Link link, ConnectorSettings set, ResourceHandler<ItemResource> items) {
    }

    /** Lassen alle Mini-PCs dieses Netzes die Pipe auch von selbst arbeiten? */
    static boolean auto(ServerLevel level, WiredNetworks.Net net) {
        for (BlockPos p : net.controllers()) if (level.getBlockEntity(p) instanceof ConduitBlockEntity c && c.hasController(ConduitTypes.ITEMS) && !c.pipes.auto) return false;
        return true;
    }

    /** Alle Behälter mit Mini-PC, die übers Netzwerkkabel erreichbar sind; neue bekommen einen Namen wie „chest_1“, der gespeichert bleibt. */
    private Map<String, Place> places() {
        ServerLevel level = level();
        Map<String, Place> out = new TreeMap<>();
        Map<Long, String> known = new LinkedHashMap<>();
        for (WiredNetworks.Link l : links(level, known)) {
            ConnectorSettings set = l.active(level);
            ResourceHandler<ItemResource> h = set == null ? null : level.getCapability(Capabilities.Item.BLOCK, l.pos(), l.side());
            if (h == null || out.size() >= MAX_PLACES) continue;
            String name = name(level, l, known, type);
            out.computeIfAbsent(name, n -> new Place(n, l.pos(), new ArrayList<>())).ends.add(new End(l, set, h));
        }
        return out;
    }

    private Place place(Map<String, Place> all, String name) {
        Place p = all.get(name);
        if (p == null) throw new LuaError(tr("An dieser Pipe gibt es keinen Behälter mit Mini-PC namens „") + name + "“");
        return p;
    }

    private static Predicate<Item> filter(Object[] a, int i, String fn) {
        String s = optString(a, i, fn, null);
        return s == null || s.equals(ANY) ? x -> true : Nearby.item(s);
    }

    private static int count(ResourceHandler<ItemResource> h, Predicate<Item> want) {
        long n = 0;
        for (int i = 0; i < h.size(); i++) if (h.getAmountAsLong(i) > 0 && want.test(h.getResource(i).getItem())) n += h.getAmountAsLong(i);
        return (int) Math.min(Integer.MAX_VALUE, n);
    }

    // ------------------------------------------------------------------ Bewegen

    /** So viele Items darf diese Quelle im laufenden Zeitfenster noch schicken. */
    private int budget(ServerLevel level, Place from) {
        long now = level.getGameTime() / Transport.INTERVAL;
        if (now != window) {
            window = now;
            moved = 0;
        }
        return SPEED * from.ends.stream().mapToInt(e -> e.set.factor()).max().orElse(1) - moved;
    }

    private int transfer(ServerLevel level, Place from, Place to, Predicate<Item> want, int max) {
        if (from.pos.equals(to.pos)) return 0;
        int sum = 0;
        for (End a : from.ends) {
            if ((a.link.rights() & WiredNetworks.EXTRACT) == 0) continue;
            for (End b : to.ends) {
                int left = Math.min(max - sum, budget(level, from));
                if (left <= 0) return sum;
                if ((b.link.rights() & WiredNetworks.INSERT) == 0) continue;
                int n = ResourceHandlerUtil.moveStacking(a.items, b.items, r -> want.test(r.getItem()) && a.set.allows(r) && b.set.allows(r), left, null);
                sum += n;
                moved += n;
            }
        }
        return sum;
    }

    /** move(von, nach, item, höchstens); „*“ als Quelle = irgendwoher, als Ziel = erst dorthin, wo das Item schon liegt. */
    private int move(Object[] a) {
        ServerLevel level = level();
        String from = checkString(a, 0, "move"), to = checkString(a, 1, "move");
        Predicate<Item> want = filter(a, 2, "move");
        int max = Math.max(0, optInt(a, 3, "move", Integer.MAX_VALUE)), sum = 0;
        Map<String, Place> all = places();
        if (from.equals(ANY) && to.equals(ANY)) throw new LuaError(tr("„*“ geht nur auf einer Seite"));
        if (from.equals(ANY)) {
            Place dst = place(all, to);
            for (Place p : all.values()) if (sum < max && p.can(WiredNetworks.EXTRACT)) sum += transfer(level, p, dst, want, max - sum);
            return sum;
        }
        Place src = place(all, from);
        if (!to.equals(ANY)) return transfer(level, src, place(all, to), want, max);
        ResourceHandler<ItemResource> content = src.ends.getFirst().items;
        List<Item> kinds = new ArrayList<>();
        for (int i = 0; i < content.size(); i++) {
            Item item = content.getResource(i).getItem();
            if (content.getAmountAsLong(i) > 0 && want.test(item) && !kinds.contains(item)) kinds.add(item);
        }
        for (Item item : kinds) {
            for (boolean known : new boolean[]{true, false}) {
                for (Place p : all.values()) {
                    if (sum >= max || budget(level, src) <= 0) return sum;
                    if (p.can(WiredNetworks.INSERT) && count(p.ends.getFirst().items, item::equals) > 0 == known) sum += transfer(level, src, p, item::equals, max - sum);
                }
            }
        }
        return sum;
    }

    // ------------------------------------------------------------------ Peripherie

    @Override
    public String getPeripheralType() {
        return "item_pipe";
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "getPlaces", a -> {
            LuaTable t = new LuaTable();
            int i = 1;
            for (Place p : places().values()) {
                LuaTable e = new LuaTable();
                e.put("name", p.name);
                e.put("block", BuiltInRegistries.BLOCK.getKey(level().getBlockState(p.pos).getBlock()).toString());
                e.put("size", (double) p.ends.getFirst().items.size());
                e.put("insert", p.can(WiredNetworks.INSERT));
                e.put("extract", p.can(WiredNetworks.EXTRACT));
                t.set(i++, e);
            }
            return ret(t);
        });
        BlockMethods.main(m, c, "setName", a -> {
            Place p = place(places(), checkString(a, 0, "setName"));
            rename(p.ends.getFirst().link, p.name, checkString(a, 1, "setName").strip());
            return ret();
        });
        BlockMethods.main(m, c, "list", a -> ret(BlockMethods.list(place(places(), checkString(a, 0, "list")).ends.getFirst().items)));
        // Alles zusammen: {["minecraft:stone"] = 128, …}
        BlockMethods.main(m, c, "getItems", a -> {
            Map<String, Double> sum = new TreeMap<>();
            for (Place p : places().values()) {
                ResourceHandler<ItemResource> h = p.ends.getFirst().items;
                for (int i = 0; i < h.size(); i++) if (h.getAmountAsLong(i) > 0) sum.merge(BuiltInRegistries.ITEM.getKey(h.getResource(i).getItem()).toString(), (double) h.getAmountAsLong(i), Double::sum);
            }
            LuaTable t = new LuaTable();
            sum.forEach(t::put);
            return ret(t);
        });
        BlockMethods.main(m, c, "count", a -> {
            Predicate<Item> want = filter(a, 0, "count");
            String at = optString(a, 1, "count", ANY);
            Map<String, Place> all = places();
            if (!at.equals(ANY)) return ret((double) count(place(all, at).ends.getFirst().items, want));
            return ret(all.values().stream().mapToDouble(p -> count(p.ends.getFirst().items, want)).sum());
        });
        BlockMethods.main(m, c, "find", a -> {
            Predicate<Item> want = Nearby.item(checkString(a, 0, "find"));
            LuaTable t = new LuaTable();
            places().forEach((n, p) -> {
                int k = count(p.ends.getFirst().items, want);
                if (k > 0) t.put(n, (double) k);
            });
            return ret(t);
        });
        BlockMethods.main(m, c, "move", a -> ret((double) move(a)));
        BlockMethods.main(m, c, "setAuto", a -> {
            boolean on = checkBoolean(a, 0, "setAuto");
            for (ConduitController o : all(level())) {
                ((PipeController) o).auto = on;
                o.be.setChanged();
            }
            return ret();
        });
        BlockMethods.main(m, c, "isAuto", a -> ret(auto(level(), WiredNetworks.net(level(), be.getBlockPos(), ConduitTypes.ITEMS))));
        return m;
    }

    @Override
    void save(ValueOutput out) {
        super.save(out);
        if (!auto) out.putBoolean("PipeManual", true);
    }

    @Override
    void load(ValueInput in) {
        super.load(in);
        auto = !in.getBooleanOr("PipeManual", false);
    }
}
