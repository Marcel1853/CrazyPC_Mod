package de.marcel1853.crazypc.world;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mehr Werte für Blöcke der Mod Powah: Reaktor, Öfen, Thermogenerator, Solarpanel und Speicher. Fragt nur öffentliche
 * Funktionen über ihren Namen ab – ohne Powah oder nach einem Umbau dort fehlen einfach diese Befehle.
 */
final class Powah {
    private Powah() {
    }

    private static final String PACKAGE = "owmii.powah.";
    private static final Map<Class<?>, Map<String, Optional<Method>>> METHODS = new ConcurrentHashMap<>();
    /** Eigener Typ → Teil des Klassennamens. */
    private static final Map<String, String> KINDS = Map.of("reactor", ".Reactor", "furnator", ".Furnator", "magmator", ".Magmator",
            "thermo_generator", ".Thermo", "solar_generator", ".Solar");

    /** Die Blockdaten von Powah an dieser Stelle; bei einem Teil des Reaktors die seines Kerns. */
    private static @Nullable Object machine(@Nullable BlockEntity be) {
        if (be == null || !be.getClass().getName().startsWith(PACKAGE)) return null;
        Object core = call(be, "core");
        return core instanceof Optional<?> o ? o.orElse(null) : be;
    }

    static List<String> types(@Nullable BlockEntity be) {
        Object m = machine(be);
        if (m == null) return List.of();
        String name = m.getClass().getName();
        for (Map.Entry<String, String> k : KINDS.entrySet()) if (name.contains(k.getValue())) return List.of("powah_" + k.getKey(), "power_plant");
        return List.of();
    }

    private static @Nullable Object call(Object on, String name, Object... args) {
        Method m = METHODS.computeIfAbsent(on.getClass(), c -> new ConcurrentHashMap<>()).computeIfAbsent(name, n -> {
            for (Method x : on.getClass().getMethods()) if (x.getName().equals(n) && x.getParameterCount() == args.length && !x.isBridge()) return Optional.of(x);
            return Optional.empty();
        }).orElse(null);
        if (m == null) return null;
        try {
            return m.invoke(on, args);
        } catch (ReflectiveOperationException | IllegalArgumentException e) {
            return null;
        }
    }

    private static @Nullable Object field(Object on, String name) {
        try {
            return on.getClass().getField(name).get(on);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private static @Nullable Double number(@Nullable Object v) {
        return v instanceof Number n ? n.doubleValue() : null;
    }

    /** Vorrat (Brennstoff, Kohle …) in Prozent, bei der Temperatur der Wert selbst. */
    private static @Nullable Double ticker(@Nullable Object t, String what) {
        return t == null ? null : number(call(t, what));
    }

    private static void put(LuaTable t, String key, @Nullable Object v) {
        if (v != null) t.put(key, v);
    }

    private static Object need(BlockPeripheral b) {
        Level l = b.level();
        Object m = machine(l.getBlockEntity(b.pos()));
        if (m == null) throw new LuaError(tr("Der Reaktor ist nicht fertig gebaut"));
        return m;
    }

    /** Was Powah nicht direkt verrät: Leistung von Öfen und Solarpanels (voll oder gar nicht) und der Brennstoff der Öfen. */
    private static void derive(LuaTable t, Object m) {
        if (t.get("running") == null && t.get("seesSky") != null && m instanceof BlockEntity be && be.getLevel() != null) {
            boolean light = Boolean.TRUE.equals(t.get("seesSky")) && be.getLevel().isBrightOutside();
            t.put("running", (light || Boolean.TRUE.equals(call(m, "hasLensOfEnder"))) && !Boolean.FALSE.equals(call(m, "checkRedstone")));
        }
        if (t.get("generation") == null && t.get("running") != null && t.get("maxGeneration") != null) {
            boolean room = !(t.get("energy") instanceof Double e && t.get("capacity") instanceof Double c && e >= c);
            t.put("generation", room && Boolean.TRUE.equals(t.get("running")) ? t.get("maxGeneration") : (Object) 0.0);
        }
        if (t.get("fuel") != null) return;
        if (t.get("carbon") != null) t.put("fuel", t.get("carbon"));
        else if (m.getClass().getName().contains(".Magmator") && t.get("fluid") instanceof Double f && t.get("fluidCapacity") instanceof Double c && c > 0) t.put("fuel", 100 * f / c);
    }

    /** Alles auf einmal, damit ein Programm nur einmal fragen muss; was es an dem Block nicht gibt, fehlt. */
    private static LuaTable status(Object m) {
        LuaTable t = new LuaTable();
        Object running = call(m, "isRunning");
        put(t, "running", running != null ? running : call(m, "isBurning"));
        put(t, "built", call(m, "isBuilt"));
        Object energy = call(m, "getEnergy");
        if (energy != null) {
            put(t, "energy", number(call(energy, "getStored")));
            put(t, "capacity", number(call(energy, "getCapacity")));
        }
        Object most = call(m, "getEnergyGeneration");   // heißt in Powah für 1.21.1 getGeneration
        put(t, "maxGeneration", number(most != null ? most : call(m, "getGeneration")));
        // laufende Leistung: Reaktor und Thermogenerator kennen sie genau
        Double now = number(call(m, "calcProduction"));
        if (now != null && !Boolean.TRUE.equals(running)) now = 0.0;
        put(t, "generation", now != null ? now : number(field(m, "generating")));
        put(t, "temperature", ticker(field(m, "temp"), "getTicks"));
        put(t, "maxTemperature", ticker(field(m, "temp"), "getMax"));
        put(t, "fuel", ticker(field(m, "fuel"), "perCent"));
        Object carbon = field(m, "carbon");
        put(t, "carbon", ticker(carbon != null ? carbon : call(m, "getCarbon"), "perCent"));
        put(t, "redstone", ticker(field(m, "redstone"), "perCent"));
        put(t, "solidCoolant", ticker(field(m, "solidCoolant"), "perCent"));
        Object tank = call(m, "getTank");
        if (tank != null) {
            put(t, "fluid", number(call(tank, "getFluidAmount")));
            put(t, "fluidCapacity", number(call(tank, "getCapacity")));
        }
        put(t, "autoMode", call(m, "isGenModeOn"));
        put(t, "seesSky", call(m, "canSeeSky"));
        derive(t, m);
        put(t, "allowed", call(m, "checkRedstone"));
        return t;
    }

    static void add(LuaTable t, BlockPeripheral b, Computer c) {
        BlockMethods.main(t, c, "getStatus", a -> ret(status(need(b))));
        BlockMethods.main(t, c, "isRunning", a -> ret(Boolean.TRUE.equals(status(need(b)).get("running"))));
        BlockMethods.main(t, c, "getGeneration", a -> ret(status(need(b)).get("generation")));
        BlockMethods.main(t, c, "getTemperature", a -> ret(status(need(b)).get("temperature")));
        BlockMethods.main(t, c, "getFuel", a -> ret(status(need(b)).get("fuel")));
        // Schalter über die Redstone-Einstellung des Blocks: aus = läuft nur noch mit Redstone-Signal
        BlockMethods.main(t, c, "setActive", a -> {
            Object m = need(b), old = call(m, "getRedstoneMode");
            boolean on = checkBoolean(a, 0, "setActive");
            if (!(old instanceof Enum<?> mode)) return ret(false);
            for (Object v : mode.getDeclaringClass().getEnumConstants()) if (((Enum<?>) v).name().equals(on ? "IGNORE" : "ON")) call(m, "setRedstoneMode", v);
            call(m, "sync");
            return ret(Boolean.valueOf(on).equals(call(m, "checkRedstone")));
        });
        // Automatik des Reaktors: pausiert bei vollem Speicher
        BlockMethods.main(t, c, "setAutoMode", a -> {
            Object m = need(b);
            boolean on = checkBoolean(a, 0, "setAutoMode");
            if (call(m, "isGenModeOn") == null) return ret(false);
            call(m, "setGenModeOn", on);
            call(m, "sync");
            return ret(true);
        });
    }
}
