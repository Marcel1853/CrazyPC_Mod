package de.marcel1853.crazypc.conduit;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Attachments;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Mini-PCs in einer Redstone-Leitung: Ihr Anschluss gehört nur dem Computer. Er gibt dort ein eigenes Signal aus oder liest das
 * des Blocks, unabhängig vom Signal der Leitung und von allen anderen Anschlüssen.
 */
public final class RedstoneController extends ConduitController {
    private static final int MAX_PLACES = 256, MAX_PULSE = 1200;

    private final Attachments attached = new Attachments();
    /** Ein Nachbar hat sich gemeldet: Eingänge neu lesen. */
    boolean dirty = true;
    /** Zahl der Anschlüsse, deren Impuls noch läuft. */
    private int pulses;

    RedstoneController(ConduitBlockEntity be) {
        super(be, ConduitTypes.REDSTONE);
    }

    private record End(WiredNetworks.Link link, ConduitBlockEntity conduit, ConnectorSettings set) {
        Direction side() {
            return link.side().getOpposite();
        }

        int input(ServerLevel level) {
            return (link.rights() & WiredNetworks.EXTRACT) == 0 ? 0 : RedstoneNetworks.input(level, conduit, side());
        }
    }

    /** Ein Block am Netz mit allen seinen Anschlüssen. */
    private record Place(String name, List<End> ends) {
        boolean can(int right) {
            return ends.stream().anyMatch(e -> (e.link.rights() & right) != 0);
        }
    }

    private Map<String, Place> places() {
        ServerLevel level = level();
        Map<String, Place> out = new TreeMap<>();
        Map<Long, String> known = new java.util.LinkedHashMap<>();
        for (WiredNetworks.Link l : links(level, known)) {
            if (out.size() >= MAX_PLACES || !(level.getBlockEntity(l.conduit()) instanceof ConduitBlockEntity c)) continue;
            out.computeIfAbsent(name(level, l, known, type), n -> new Place(n, new ArrayList<>())).ends.add(new End(l, c, c.editSettings(type, l.side().getOpposite())));
        }
        return out;
    }

    private static Place place(Map<String, Place> all, String name) {
        Place p = all.get(name);
        if (p == null) throw new LuaError(tr("An dieser Redstone-Leitung gibt es keinen Anschluss mit Mini-PC namens „") + name + "“");
        return p;
    }

    /** Ein Name, „*“ für alle oder eine Liste von Namen. */
    private Collection<Place> targets(Object[] a, String fn) {
        Map<String, Place> all = places();
        if (a.length > 0 && a[0] instanceof LuaTable t) {
            List<Place> out = new ArrayList<>();
            for (int i = 1; i <= t.length(); i++) out.add(place(all, String.valueOf(t.get((double) i))));
            return out;
        }
        String name = checkString(a, 0, fn);
        return name.equals(ANY) ? all.values() : List.of(place(all, name));
    }

    /** Signal der Anschlüsse setzen; ticks > 0 = danach von selbst wieder aus. */
    private void write(Collection<Place> places, int power, int ticks) {
        ServerLevel level = level();
        for (Place p : places) for (End e : p.ends) {
            boolean ran = e.set.until > 0;
            e.set.until = ticks > 0 ? level.getGameTime() + ticks : 0;
            e.conduit.redstone.pulses += (ticks > 0 ? 1 : 0) - (ran ? 1 : 0);
            e.conduit.redstone.emit(level, e.set, e.side(), Math.max(0, Math.min(15, power)));
        }
    }

    private void emit(ServerLevel level, ConnectorSettings set, Direction side, int power) {
        if (set.power == power) return;
        set.power = power;
        be.setChanged();
        RedstoneNetworks.wake(level, be.getBlockPos(), side);
    }

    /** Jeden Tick: Impulse beenden und geänderte Eingänge melden. */
    void tick(ServerLevel level) {
        if (!dirty && pulses <= 0) return;
        boolean look = dirty;
        dirty = false;
        pulses = 0;
        int slot = be.slotOf(type);
        for (Direction d : Direction.values()) {
            ConnectorSettings s = be.settings(slot, d);
            if (!s.controller()) continue;
            if (s.until > 0 && level.getGameTime() >= s.until) {
                s.until = 0;
                emit(level, s, d, 0);
            } else if (s.until > 0) pulses++;
            int now = look && be.accepted(type, d) ? RedstoneNetworks.input(level, be, d) : s.input;
            if (now == s.input) continue;
            if (s.input >= 0) for (ConduitController c : all(level)) ((RedstoneController) c).attached.eachName((pc, name) -> pc.queueEvent("redstone", name));
            s.input = now;
        }
    }

    // ------------------------------------------------------------------ Peripherie

    @Override
    public String getPeripheralType() {
        return "redstone_conduit";
    }

    @Override
    public void attach(Computer c, String name) {
        attached.add(c, name);
    }

    @Override
    public void detach(Computer c, String name) {
        attached.remove(c, name);
    }

    private static int input(ServerLevel level, Place p) {
        return p.ends.stream().mapToInt(e -> e.input(level)).max().orElse(0);
    }

    private static int output(Place p) {
        return p.ends.stream().mapToInt(e -> e.set.power).max().orElse(0);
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
                e.put("block", BuiltInRegistries.BLOCK.getKey(level().getBlockState(p.ends.getFirst().link.pos()).getBlock()).toString());
                e.put("input", (double) input(level(), p));
                e.put("output", (double) output(p));
                e.put("canInput", p.can(WiredNetworks.EXTRACT));
                e.put("canOutput", p.can(WiredNetworks.INSERT));
                t.set(i++, e);
            }
            return ret(t);
        });
        BlockMethods.main(m, c, "setName", a -> {
            Place p = place(places(), checkString(a, 0, "setName"));
            rename(p.ends.getFirst().link, p.name, checkString(a, 1, "setName").strip());
            return ret();
        });
        BlockMethods.main(m, c, "setOutput", a -> {
            write(targets(a, "setOutput"), checkBoolean(a, 1, "setOutput") ? 15 : 0, 0);
            return ret();
        });
        BlockMethods.main(m, c, "setAnalogOutput", a -> {
            write(targets(a, "setAnalogOutput"), checkInt(a, 1, "setAnalogOutput"), 0);
            return ret();
        });
        BlockMethods.main(m, c, "pulse", a -> {
            write(targets(a, "pulse"), 15, (int) Math.max(2, Math.min(MAX_PULSE, Math.round(optNumber(a, 1, "pulse", 0.1) * 20))));
            return ret();
        });
        BlockMethods.main(m, c, "getInput", a -> ret(input(level(), place(places(), checkString(a, 0, "getInput"))) > 0));
        BlockMethods.main(m, c, "getAnalogInput", a -> ret((double) input(level(), place(places(), checkString(a, 0, "getAnalogInput")))));
        BlockMethods.main(m, c, "getOutput", a -> ret(output(place(places(), checkString(a, 0, "getOutput"))) > 0));
        BlockMethods.main(m, c, "getAnalogOutput", a -> ret((double) output(place(places(), checkString(a, 0, "getAnalogOutput")))));
        return m;
    }
}
