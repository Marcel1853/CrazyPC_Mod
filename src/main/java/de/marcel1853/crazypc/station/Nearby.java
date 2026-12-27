package de.marcel1853.crazypc.station;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/** Umkreis, in dem Geräte Spieler hören und sehen, und die Schreibweisen für Item- und Blockfilter. */
public final class Nearby {
    private Nearby() {
    }

    /** Gewünschter Umkreis, höchstens der vom Serverbesitzer erlaubte. */
    public static double range(double wanted) {
        if (!(wanted > 0)) throw new LuaError(tr("Der Umkreis muss größer als 0 sein"));
        return Math.min(wanted, CrazyConfig.stationRange());
    }

    static boolean near(BlockPos pos, Entity e, double range) {
        return Vec3.atCenterOf(pos).distanceToSqr(e.position()) <= range * range;
    }

    /** Zuschauer und unsichtbare Spieler bleiben unentdeckt. */
    static boolean visible(Player p) {
        return p.isAlive() && !p.isSpectator() && !p.isInvisible();
    }

    /** Ort relativ zum Gerät, gerundet auf ganze Blöcke. */
    static LuaTable place(BlockPos from, BlockPos at) {
        LuaTable t = new LuaTable();
        t.put("x", (double) at.getX() - from.getX());
        t.put("y", (double) at.getY() - from.getY());
        t.put("z", (double) at.getZ() - from.getZ());
        t.put("distance", Math.round(Math.sqrt(at.distSqr(from)) * 10) / 10.0);
        return t;
    }

    private static ResourceLocation id(String text) {
        ResourceLocation id = ResourceLocation.tryParse(text);
        if (id == null) throw new LuaError(tr("Ungültiger Name: ") + text);
        return id;
    }

    /** „stone“, „minecraft:stone“ oder ein Tag wie „#c:ores“. */
    public static Predicate<Item> item(String text) {
        if (text.startsWith("#")) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, id(text.substring(1)));
            return i -> i.getDefaultInstance().is(tag);
        }
        ResourceLocation id = id(text);
        return i -> BuiltInRegistries.ITEM.getKey(i).equals(id);
    }

    public static Predicate<BlockState> block(String text) {
        if (text.startsWith("#")) {
            TagKey<Block> tag = TagKey.create(Registries.BLOCK, id(text.substring(1)));
            return s -> s.is(tag);
        }
        Block b = BuiltInRegistries.BLOCK.getOptional(id(text)).orElseThrow(() -> new LuaError(tr("Unbekannter Block: ") + text));
        return s -> s.is(b);
    }

    static boolean online(ServerPlayer p) {
        return p != null && !p.hasDisconnected();
    }
}
