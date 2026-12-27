package de.marcel1853.crazypc.station;

import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** Suche nach Blöcken, Tieren und Monstern rund um eine Stelle: für Sensor-Station und Roboter. */
public final class SensorScan {
    private static final int MAX_RESULTS = 256, MAX_ENTITIES = 100;

    private SensorScan() {
    }

    private static String kind(Entity e) {
        return e instanceof Enemy ? "monster" : e instanceof Animal ? "animal" : e instanceof ItemEntity ? "item" : e instanceof LivingEntity ? "other" : "object";
    }

    /** Tiere, Monster und Gegenstände, die nächsten zuerst; Spieler gibt es nur über getPlayers. */
    public static LuaTable entities(ServerLevel level, BlockPos center, double range, String only) {
        double r = Nearby.range(range);
        List<Entity> all = level.getEntities((Entity) null, new AABB(center).inflate(r),
                e -> !(e instanceof Player) && !e.isInvisible() && Nearby.near(center, e, r) && (only == null || only.equals(kind(e)) || only.equals(id(e))));
        all.sort(Comparator.comparingDouble(e -> e.distanceToSqr(Vec3.atCenterOf(center))));
        LuaTable t = new LuaTable();
        int i = 1;
        for (Entity e : all.subList(0, Math.min(all.size(), MAX_ENTITIES))) {
            LuaTable x = Nearby.place(center, e.blockPosition());
            x.put("name", id(e));
            x.put("kind", kind(e));
            x.put("displayName", e.getDisplayName().getString());
            if (e instanceof LivingEntity l) {
                x.put("health", (double) l.getHealth());
                x.put("maxHealth", (double) l.getMaxHealth());
                x.put("baby", l.isBaby());
            }
            if (e instanceof ItemEntity item) x.put("count", (double) item.getItem().getCount());
            t.set(i++, x);
        }
        return t;
    }

    private static String id(Entity e) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
    }

    /** Würfel absuchen; nur geladene Chunks, die nächsten Treffer zuerst. */
    public static List<BlockPos> find(ServerLevel level, BlockPos center, int radius, Predicate<BlockState> wanted) {
        List<BlockPos> found = new ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                p.setWithOffset(center, x, 0, z);
                if (!level.isLoaded(p)) continue;
                for (int y = -radius; y <= radius; y++) {
                    p.setWithOffset(center, x, y, z);
                    if (!p.equals(center) && wanted.test(level.getBlockState(p))) found.add(p.immutable());
                }
            }
        }
        found.sort(Comparator.comparingDouble(q -> q.distSqr(center)));
        return found;
    }

    /** Liste für Lua: Ort relativ zur Mitte, Entfernung und Name. */
    public static LuaTable table(ServerLevel level, BlockPos center, List<BlockPos> found) {
        LuaTable t = new LuaTable();
        for (int i = 0; i < Math.min(found.size(), MAX_RESULTS); i++) {
            LuaTable e = Nearby.place(center, found.get(i));
            e.put("name", BuiltInRegistries.BLOCK.getKey(level.getBlockState(found.get(i)).getBlock()).toString());
            t.set(i + 1, e);
        }
        return t;
    }
}
