package de.marcel1853.crazypc.robot;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.block.ComputerUnit;
import de.marcel1853.crazypc.computer.Apis;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.enet.NetId;
import de.marcel1853.crazypc.gps.GpsNetwork;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.Nearby;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Lua-API {@code robot}; es gibt sie nur auf Robotern. Das Warten auf das Ende einer Bewegung steht in rom/apis/robot.lua. */
public final class RobotApi {
    static final List<String> MOVES = List.of("forward", "back", "up", "down", "turnLeft", "turnRight");
    private static final List<String> WORK = List.of("dig", "place", "put", "take", "drop", "collect", "attack", "scan", "build");
    private static final List<String> SIDES = List.of("left", "right", "back");
    private static final AtomicInteger NEXT = new AtomicInteger();

    private RobotApi() {
    }

    public static void install(LuaTable globals, Computer c) {
        if (c.host instanceof ComputerUnit u && u.owner() instanceof RobotBlockEntity) globals.put("robot", create(c));
    }

    private static RobotCore core(Computer c) {
        return ((RobotBlockEntity) ((ComputerUnit) c.host).owner()).core();
    }

    private static LuaTable create(Computer c) {
        LuaTable api = new LuaTable();
        api.put("start", LuaFunction.of("start", (s, a) -> {
            String what = checkString(a, 0, "start");
            if (!MOVES.contains(what) && !WORK.contains(what)) throw new LuaError(tr("Diese Bewegung gibt es nicht: ") + what);
            if (what.equals("scan")) {
                String wanted = optString(a, 1, what, "#c:ores");
                int radius = optInt(a, 2, what, RobotSensor.MAX), id = NEXT.incrementAndGet();
                Nearby.block(wanted);   // falschen Namen sofort melden
                if (radius < 1 || radius > RobotSensor.MAX) throw new LuaError(tr("Umkreis der Suche: 1 bis ") + RobotSensor.MAX);
                c.runMain(() -> core(c).order(new RobotCore.Order(id, what, wanted, radius, null)));
                return ret((double) id);
            }
            String dir = MOVES.contains(what) || what.equals("collect") ? null : optString(a, 1, what, "front");
            if (dir != null) direction(Direction.NORTH, dir);   // falsche Richtung sofort melden
            boolean build = what.equals("build");
            int count = Math.max(1, optInt(a, 2, what, build ? 1 : 64)), id = NEXT.incrementAndGet();
            if (build && count > 2) throw new LuaError(tr("Er baut höchstens 2 Blöcke weit"));
            String item = what.equals("take") ? optString(a, 3, what, null) : null;
            String name = item == null || item.contains(":") ? item : "minecraft:" + item;
            c.runMain(() -> core(c).order(new RobotCore.Order(id, what, dir, count, name)));
            return ret((double) id);
        }));
        api.put("openTab", LuaFunction.of("openTab", (s, a) -> ret(Apis.termApi(core(c).log.open(checkString(a, 0, "tab")).screen()))));
        api.put("finish", LuaFunction.of("finish", (s, a) -> {
            core(c).failed = !checkBoolean(a, 0, "finish");
            return ret();
        }));
        BlockMethods.main(api, c, "isFree", a -> {
            RobotBlockEntity be = core(c).be;
            BlockPos to = be.getBlockPos().relative(direction(be.getFacing(), optString(a, 0, "isFree", "front")));
            String problem = RobotMover.blocked((ServerLevel) be.getLevel(), to);
            return problem == null ? ret(true) : ret(false, problem);
        });
        BlockMethods.main(api, c, "inspect", a -> {
            RobotBlockEntity be = core(c).be;
            BlockPos at = be.getBlockPos().relative(direction(be.getFacing(), optString(a, 0, "inspect", "front")));
            return ret(!be.getLevel().isLoaded(at) || be.getLevel().getBlockState(at).isAir() ? null : BlockMethods.describe(be.getLevel(), at));
        });
        BlockMethods.main(api, c, "getEntities", a -> {
            RobotCore core = core(c);
            Object found = RobotSensor.entities((ServerLevel) core.be.getLevel(), core, Nearby.range(optNumber(a, 0, "getEntities", RobotSensor.RANGE)), optString(a, 1, "getEntities", null));
            return found instanceof String ? ret(false, found) : ret(found);
        });
        BlockMethods.main(api, c, "getPlan", a -> core(c).plan.info((ServerLevel) core(c).be.getLevel()));
        BlockMethods.main(api, c, "getPlanLayer", a -> core(c).plan.layer((ServerLevel) core(c).be.getLevel(), checkInt(a, 0, "getPlanLayer")));
        BlockMethods.main(api, c, "getStatus", a -> ret(status(c)));
        BlockMethods.main(api, c, "getNet", a -> ret(core(c).radio.net()));
        BlockMethods.main(api, c, "setNet", a -> {
            core(c).radio.net = a.length == 0 || a[0] == null ? null : NetId.clean(checkString(a, 0, "setNet"));
            core(c).be.setChanged();
            return ret();
        });
        BlockMethods.main(api, c, "isChunkLoaded", a -> ret(core(c).chunks.active()));
        BlockMethods.main(api, c, "getFacing", a -> ret(core(c).be.getFacing().getName()));
        BlockMethods.main(api, c, "getEnergy", a -> ret(energy(core(c))));
        BlockMethods.main(api, c, "getMaxEnergy", a -> ret((double) core(c).be.energyCapacity()));
        BlockMethods.main(api, c, "select", a -> {
            core(c).select(slot(a, 0, "select"));
            return ret(true);
        });
        BlockMethods.main(api, c, "getSelected", a -> ret(core(c).selected + 1.0));
        BlockMethods.main(api, c, "getItem", a -> ret(item(core(c).items.getItem(a.length > 0 && a[0] != null ? slot(a, 0, "getItem") : core(c).selected))));
        BlockMethods.main(api, c, "getEquipment", a -> ret(item(core(c).gear.getItem(side(a, "getEquipment")))));
        BlockMethods.main(api, c, "equip", a -> {
            String problem = equip(core(c), side(a, "equip"));
            return problem == null ? ret(true) : ret(false, problem);
        });
        BlockMethods.main(api, c, "face", a -> {
            core(c).setFace(arg(a, 0) instanceof LuaTable rows ? RobotFace.own(rows, arg(a, 1) == null ? null : checkTable(a, 1, "face"))
                    : RobotFace.named(optString(a, 0, "face", "auto")));
            return ret();
        });
        api.put("getFaces", LuaFunction.of("getFaces", (s, a) -> {
            LuaTable t = new LuaTable();
            t.set(1, "auto");
            for (int i = 0; i < RobotFace.NAMES.size(); i++) t.set(i + 2, RobotFace.NAMES.get(i));
            return ret(t);
        }));
        return api;
    }

    /** Ist Strom in den Einstellungen abgeschaltet, gilt der Akku als voll; sonst warten Programme für immer. */
    private static double energy(RobotCore core) {
        return CrazyConfig.energyEnabled() ? core.be.getEnergyStored() : core.be.energyCapacity();
    }

    /** Alles Wichtige auf einmal, z. B. zum Funken; der Standort nur mit GPS-Empfang. */
    private static LuaTable status(Computer c) {
        RobotCore core = core(c);
        LuaTable t = new LuaTable();
        int used = 0;
        for (int i = 0; i < RobotCore.ITEMS; i++) if (!core.items.getItem(i).isEmpty()) used++;
        t.put("id", (double) c.getId());
        t.put("energy", energy(core));
        t.put("maxEnergy", (double) core.be.energyCapacity());
        t.put("facing", core.be.getFacing().getName());
        t.put("usedSlots", (double) used);
        t.put("mood", core.mood);
        GpsNetwork.Fix f = GpsNetwork.locate(c);
        if (f == null) return t;
        t.put("x", (double) f.x());
        t.put("y", (double) f.y());
        t.put("z", (double) f.z());
        t.put("error", (double) f.error());
        return t;
    }

    private static int slot(Object[] a, int i, String fname) {
        int n = checkInt(a, i, fname);
        if (n < 1 || n > RobotCore.ITEMS) throw new LuaError(tr("Der Roboter hat die Fächer 1 bis 16"));
        return n - 1;
    }

    private static int side(Object[] a, String fname) {
        int i = SIDES.indexOf(checkString(a, 0, fname));
        if (i < 0) throw new LuaError(tr("Steckplätze: left, right, back"));
        return i;
    }

    static Direction direction(Direction facing, String name) {
        return switch (name) {
            case "front" -> facing;
            case "back" -> facing.getOpposite();
            case "up" -> Direction.UP;
            case "down" -> Direction.DOWN;
            default -> throw new LuaError(tr("Richtungen: front, back, up, down"));
        };
    }

    private static @Nullable LuaTable item(ItemStack s) {
        if (s.isEmpty()) return null;
        LuaTable t = new LuaTable();
        t.put("name", BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
        t.put("displayName", s.getHoverName().getString());
        t.put("count", (double) s.getCount());
        t.put("maxCount", (double) s.getMaxStackSize());
        if (s.isDamageableItem()) {
            t.put("durability", (double) (s.getMaxDamage() - s.getDamageValue()));
            t.put("maxDurability", (double) s.getMaxDamage());
        }
        return t;
    }

    /** Tauscht den Steckplatz mit dem gewählten Fach; ist das Fach leer, wird nur herausgenommen. */
    private static @Nullable String equip(RobotCore core, int side) {
        SimpleContainer items = core.items, gear = core.gear;
        ItemStack hand = items.getItem(core.selected), old = gear.getItem(side);
        if (hand.isEmpty() && old.isEmpty()) return tr("Das gewählte Fach ist leer");
        if (!hand.isEmpty() && !RobotCore.fits(side, hand)) return tr("Das passt nicht in diesen Steckplatz");
        if (hand.getCount() > 1 && !old.isEmpty() && !items.canAddItem(old)) return tr("Kein Platz im Inventar");
        ItemStack in = hand.isEmpty() ? ItemStack.EMPTY : items.removeItem(core.selected, 1);
        gear.setItem(side, in);
        if (old.isEmpty()) return null;
        if (items.getItem(core.selected).isEmpty()) items.setItem(core.selected, old);
        else items.addItem(old);
        return null;
    }
}
