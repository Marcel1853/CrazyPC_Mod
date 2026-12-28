package de.marcel1853.crazypc.rail;

import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Zählt vorbeifahrende Loren und meldet sie als Ereignis „rail_cart“ und „rail_cart_left“. */
public class RailSensor extends StationBlockEntity {
    private record Seen(String id, String name, long at) {
    }

    private final Map<UUID, Seen> here = new HashMap<>();
    private int count;

    public RailSensor(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RAIL_SENSOR.get(), "rail_sensor", pos, state);
    }

    /** Jeden Tick, solange die Lore auf der Schiene ist. */
    void seen(AbstractMinecart cart) {
        Seen s = new Seen(id(cart), name(cart), server().getGameTime());
        if (here.put(cart.getUUID(), s) != null) return;
        count++;
        setChanged();
        setLamp(true);
        event("rail_cart", s.id, s.name, kind(cart), direction(cart), speed(cart));
    }

    @Override
    protected void tick() {
        if (here.isEmpty()) {
            setLamp(false);
            return;
        }
        long now = server().getGameTime();
        here.values().removeIf(s -> {
            if (now - s.at < 3) return false;
            event("rail_cart_left", s.id, s.name);
            return true;
        });
    }

    @Override
    protected void use(ServerPlayer p) {
        p.sendOverlayMessage(Component.translatable("message.crazypc.rail_sensor", count));
    }

    /** Kurze Kennung, an der ein Programm dieselbe Lore wiedererkennt. */
    public static String id(AbstractMinecart c) {
        return c.getUUID().toString().substring(0, 8);
    }

    public static String name(AbstractMinecart c) {
        return c.hasCustomName() ? c.getCustomName().getString() : "";
    }

    /** „minecart“, „chest_minecart“ …; bei anderen Mods mit deren Namen davor. */
    private static String kind(AbstractMinecart c) {
        var id = BuiltInRegistries.ENTITY_TYPE.getKey(c.getType());
        return id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
    }

    private static Object direction(AbstractMinecart c) {
        Vec3 v = c.getDeltaMovement();
        return v.horizontalDistanceSqr() < 1.0e-6 ? "" : Direction.getApproximateNearest(v.x, 0, v.z).getName();
    }

    /** Blöcke je Sekunde, eine Nachkommastelle. */
    private static double speed(AbstractMinecart c) {
        return Math.round(c.getDeltaMovement().horizontalDistance() * 200) / 10.0;
    }

    public static LuaTable describe(AbstractMinecart c) {
        LuaTable t = new LuaTable();
        t.put("id", id(c));
        t.put("name", name(c));
        t.put("kind", kind(c));
        t.put("direction", direction(c));
        t.put("speed", speed(c));
        if (c.getFirstPassenger() instanceof Player p) t.put("player", p.getScoreboardName());
        if (c instanceof Container box) {
            int items = 0;
            for (int i = 0; i < box.getContainerSize(); i++) items += box.getItem(i).getCount();
            t.put("items", (double) items);
        }
        return t;
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "getCarts", a -> {
            LuaTable t = new LuaTable();
            int i = 1;
            for (AbstractMinecart cart : Track.carts(level, worldPosition)) t.set(i++, describe(cart));
            return ret(t);
        });
        BlockMethods.main(m, c, "isOccupied", a -> ret(!Track.carts(level, worldPosition).isEmpty()));
        BlockMethods.main(m, c, "getCount", a -> ret((double) count));
        BlockMethods.main(m, c, "resetCount", a -> {
            count = 0;
            setChanged();
            return ret();
        });
        return m;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Count", count);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        count = in.getIntOr("Count", 0);
    }
}
