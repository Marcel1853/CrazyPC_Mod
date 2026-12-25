package de.marcel1853.crazypc.showcase;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.computer.Ids;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Gegenstationen für den Endersender der Ausstellung: im Nether am Zielportal, im End neben der Ankunftsplattform.
 * Gebaut wird nur in unberührtem Gelände, abgeräumt nur, was hier gebaut und gemerkt wurde.
 */
public final class Stations {
    /** Netherportal der Ausstellung, vom Eingang aus gezählt. */
    private static final BlockPos PORTAL = new BlockPos(-11, 0, -70);
    /** Mitte der Ankunftsplattform im End (steht bei Minecraft immer dort). */
    private static final BlockPos END = new BlockPos(100, 49, 0);
    private static final int[] HEIGHTS = {64, 80, 48, 96};
    private static final int FLAGS = Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS;

    /** So viele Ticks bleibt eine neue Station geladen, bis Computer und Chunk-Anker laufen. */
    private static final int START = 300;
    private static final List<Runnable> RELEASE = new ArrayList<>();
    private static int wait;

    private Stations() {
    }

    static void tick() {
        if (wait > 0 && --wait == 0) release();
    }

    static void release() {
        RELEASE.forEach(Runnable::run);
        RELEASE.clear();
        wait = 0;
    }

    private static void hold(ServerLevel l, Box b) {
        ChunkPos.rangeClosed(new ChunkPos(b.from), new ChunkPos(b.to)).forEach(c -> {
            if (l.setChunkForced(c.x, c.z, true)) RELEASE.add(() -> l.setChunkForced(c.x, c.z, false));
        });
        wait = START;
    }

    private record Box(BlockPos from, BlockPos to) {
        static Box of(ResourceKey<Level> dim, BlockPos p) {
            return dim == Level.NETHER ? new Box(p.offset(-5, -1, -3), p.offset(6, 6, 9)) : new Box(p.offset(3, -1, -3), p.offset(8, 5, 8));
        }
    }

    static void build(ServerLevel home, BlockPos at, UnaryOperator<String> fill) {
        if (home.dimension() != Level.OVERWORLD) return;
        List<String> built = new ArrayList<>();
        ServerLevel nether = home.getServer().getLevel(Level.NETHER), end = home.getServer().getLevel(Level.END);
        if (nether != null) {
            BlockPos p = netherSpot(nether, at);
            if (p != null) built.add(place(nether, p, "nether", fill));
        }
        if (end != null && free(end, END)) built.add(place(end, END, "end", fill));
        write(home, at, built);
    }

    /** Platz für das Zielportal, oder null: Dort steht schon ein Portal oder etwas Gebautes. */
    private static BlockPos netherSpot(ServerLevel nether, BlockPos at) {
        BlockPos p = at.offset(PORTAL), t = new BlockPos(Math.floorDiv(p.getX(), 8), 64, Math.floorDiv(p.getZ(), 8));
        nether.getPoiManager().ensureLoadedAndValid(nether, t, 16);
        if (nether.getPoiManager().getInSquare(h -> h.is(PoiTypes.NETHER_PORTAL), t, 16, PoiManager.Occupancy.ANY).findAny().isPresent()) return null;
        for (int y : HEIGHTS) if (free(nether, t.atY(y))) return t.atY(y);
        return null;
    }

    private static boolean free(ServerLevel l, BlockPos p) {
        Box b = Box.of(l.dimension(), p);
        for (BlockPos q : BlockPos.betweenClosed(b.from, b.to)) if (!natural(l.getBlockState(q))) return false;
        return true;
    }

    private static boolean natural(BlockState s) {
        return s.isAir() || s.canBeReplaced() || s.is(BlockTags.BASE_STONE_NETHER) || s.is(BlockTags.NYLIUM) || s.is(BlockTags.SOUL_FIRE_BASE_BLOCKS) || !s.getFluidState().isEmpty() || s.is(Blocks.END_STONE) || s.is(Blocks.GLOWSTONE)
                || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.GRAVEL) || s.is(Blocks.NETHER_QUARTZ_ORE) || s.is(Blocks.NETHER_GOLD_ORE) || s.is(Blocks.ANCIENT_DEBRIS);
    }

    /** Baut nach showcase_nether.txt oder showcase_end.txt; danach hält der Chunk-Anker das Gebiet geladen. */
    private static String place(ServerLevel l, BlockPos p, String plan, UnaryOperator<String> fill) {
        hold(l, Box.of(l.dimension(), p));
        var source = l.getServer().createCommandSourceStack().withLevel(l).withPosition(Vec3.atLowerCornerOf(p)).withSuppressedOutput();
        for (String line : Showcase.resource("/data/crazypc/showcase_" + plan + ".txt").strip().split("\n"))
            de.marcel1853.crazypc.port.StrictCommands.run(source, fill.apply(line), () -> {
                if (!line.endsWith("minecraft:air")) CrazyPC.LOGGER.warn("Gegenstation {}: ging nicht: {}", plan, line);
            });
        return l.dimension().location() + " " + p.getX() + " " + p.getY() + " " + p.getZ();
    }

    static void remove(ServerLevel home, BlockPos at) {
        Path file = file(home, at);
        if (!Files.exists(file)) return;
        try {
            for (String line : Files.readAllLines(file)) {
                String[] v = line.split(" ");
                for (ResourceKey<Level> dim : List.of(Level.NETHER, Level.END)) {
                    ServerLevel l = home.getServer().getLevel(dim);
                    if (l != null && v.length == 4 && v[0].equals(dim.location().toString()))
                        clear(l, new BlockPos(Integer.parseInt(v[1]), Integer.parseInt(v[2]), Integer.parseInt(v[3])));
                }
            }
            Files.delete(file);
        } catch (IOException e) {
            CrazyPC.LOGGER.warn("Gegenstationen konnten nicht abgeräumt werden", e);
        }
    }

    private static void clear(ServerLevel l, BlockPos p) {
        Box b = Box.of(l.dimension(), p);
        BlockState with = (l.dimension() == Level.NETHER ? Blocks.NETHERRACK : Blocks.AIR).defaultBlockState();
        for (BlockPos q : BlockPos.betweenClosed(b.from, b.to)) l.setBlock(q, with, FLAGS);
        for (Display d : l.getEntitiesOfClass(Display.class, AABB.encapsulatingFullBlocks(b.from, b.to), d -> d.getTags().contains("crazypc_showcase"))) d.discard();
        Showcase.litter(l, AABB.encapsulatingFullBlocks(b.from, b.to));
    }

    private static Path file(ServerLevel home, BlockPos at) {
        return Ids.baseDir(home.getServer()).resolve("showcase_stations_" + at.getX() + "_" + at.getY() + "_" + at.getZ() + ".txt");
    }

    private static void write(ServerLevel home, BlockPos at, List<String> built) {
        if (built.isEmpty()) return;
        try {
            Files.write(file(home, at), built);
        } catch (IOException e) {
            CrazyPC.LOGGER.warn("Gegenstationen konnten nicht gemerkt werden", e);
        }
    }
}
