package de.marcel1853.crazypc.showcase;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.computer.ProgramMedia;
import de.marcel1853.crazypc.security.PlayerRef;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.Container;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Baut die Ausstellung mit allen Blöcken, Teilen und Vorführ-Programmen nach dem Bauplan showcase.txt (aus gen_showcase.py)
 * oder räumt sie ab. Auf viele Ticks verteilt, damit der Server nicht stockt. Ersetzt, was im Weg steht; vor vollen Kisten
 * und fremden Geräten fragt es erst (force = trotzdem bauen).
 */
public final class Showcase {
    /** Fläche ab dem Eingang: links/rechts, nach Norden, nach Süden, Höhe. */
    public static final int SIDE = 40, NORTH = 157, SOUTH = 7, HEIGHT = 14;
    private static final int LINES = 40, FLAGS = Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS;
    private static final String TAG = "crazypc_showcase";
    private static final Pattern MARK = Pattern.compile("%(P|D|T|DRIVE|DISK|OWNER|CARD|LEVEL)([ :][^%]*)?%");
    private static @Nullable Showcase job;

    private final ServerLevel level;
    private final BlockPos at;
    private final PlayerRef owner;
    private final boolean remove, force;
    private final BiConsumer<String, Object[]> say;
    private final List<ChunkPos> chunks = new ArrayList<>();
    /** Nur die, die nicht schon vorher dauerhaft geladen waren. */
    private final List<ChunkPos> forced = new ArrayList<>();
    private final List<String> lines;
    private final int card;
    private int step, phase;
    /** Zeilen des Bauplans, die nicht geklappt haben. */
    public final List<String> failed = new ArrayList<>();
    public boolean done;

    public Showcase(ServerLevel level, BlockPos at, PlayerRef owner, boolean remove, boolean force, BiConsumer<String, Object[]> say) {
        this.level = level;
        this.at = at;
        this.owner = owner;
        this.remove = remove;
        this.force = force;
        this.say = say;
        for (int x = (at.getX() - SIDE) >> 4; x <= (at.getX() + SIDE) >> 4; x++)
            for (int z = (at.getZ() - NORTH) >> 4; z <= (at.getZ() + SOUTH) >> 4; z++) chunks.add(new ChunkPos(x, z));
        lines = remove ? List.of() : Arrays.asList(resource("/data/crazypc/showcase.txt").strip().split("\n"));
        card = remove ? 0 : Ids.next(level.getServer(), "keycard") + 1;
    }

    static boolean running() {
        return job != null;
    }

    public static void start(Showcase s) {
        job = s;
    }

    static void tick() {
        Stations.tick();
        if (job != null && job.work()) job = null;
    }

    static void stop() {
        Stations.release();
        if (job != null) job.release();
        job = null;
    }

    /** Ein Arbeitsschritt; true = fertig. */
    private boolean work() {
        if (phase < 2) {
            if (phase == 0 && step == 0 && !remove) {
                String no = !fitsHeight() ? "height" : overlaps() ? "overlap" : null;
                if (no != null) {
                    say(no);
                    return end();
                }
            }
            ChunkPos c = chunks.get(step++);
            if (phase == 0) {
                if (level.setChunkForced(c.x, c.z, true)) forced.add(c);
                level.getChunk(c.x, c.z);
                BlockPos bad = remove || force ? null : valuable(c);
                if (bad != null) {
                    say("ask", level.getBlockState(bad).getBlock().getName(), bad.getX(), bad.getY(), bad.getZ());
                    return end();
                }
            } else clear(c);
            if (step == chunks.size()) {
                step = 0;
                phase++;
            }
            return false;
        }
        if (remove) {
            Stations.remove(level, at);
            note(null);
            say("removed");
            return end();
        }
        CommandSourceStack source = level.getServer().createCommandSourceStack().withLevel(level).withPosition(Vec3.atLowerCornerOf(at)).withSuppressedOutput();
        for (int i = 0; i < LINES && step < lines.size(); i++) {
            String line = lines.get(step++);
            de.marcel1853.crazypc.port.StrictCommands.run(source, fill(line), () -> failed.add(line));
        }
        if (step < lines.size()) return false;
        if (!failed.isEmpty()) CrazyPC.LOGGER.warn("Ausstellung: {} Zeilen gingen nicht, zum Beispiel {}", failed.size(), failed.getFirst());
        note(at);
        Stations.build(level, at, this::fill);
        say("done", owner.isNone() ? "–" : owner.name());
        return end();
    }

    private void say(String key, Object... args) {
        say.accept(key, args);
    }

    private boolean end() {
        release();
        done = true;
        return true;
    }

    private void release() {
        for (ChunkPos c : forced) level.setChunkForced(c.x, c.z, false);
        forced.clear();
    }

    /** Alle Felder der Ausstellung in diesem Chunk, von unten nach oben. */
    private Iterable<BlockPos> area(ChunkPos c, int from, int to) {
        return BlockPos.betweenClosed(Math.max(at.getX() - SIDE, c.getMinBlockX()), at.getY() + from, Math.max(at.getZ() - NORTH, c.getMinBlockZ()),
                Math.min(at.getX() + SIDE, c.getMaxBlockX()), at.getY() + to, Math.min(at.getZ() + SOUTH, c.getMaxBlockZ()));
    }

    private boolean fitsHeight() {
        return at.getY() - 2 >= level.getMinBuildHeight() && at.getY() + HEIGHT <= level.getMaxBuildHeight() - 1;
    }

    /** Steht hier schon eine Ausstellung, die sich mit der neuen überschneidet? */
    private boolean overlaps() {
        for (BlockPos o : entrances(level))
            if (Math.abs(o.getX() - at.getX()) <= 2 * SIDE && Math.abs(o.getZ() - at.getZ()) <= NORTH + SOUTH && Math.abs(o.getY() - at.getY()) <= HEIGHT + 2) return true;
        return false;
    }

    /** Hier hat jemand etwas gelagert oder Geräte aufgebaut. Dorfkisten mit ungeöffneter Beute zählen nicht. */
    private @Nullable BlockPos valuable(ChunkPos c) {
        for (BlockPos p : area(c, -2, HEIGHT)) {
            if (!level.getBlockState(p).hasBlockEntity()) continue;
            BlockEntity be = level.getBlockEntity(p);
            if (be == null || be instanceof RandomizableContainer r && r.getLootTable() != null) continue;
            boolean vanilla = BuiltInRegistries.BLOCK.getKey(level.getBlockState(p).getBlock()).getNamespace().equals("minecraft");
            if (!vanilla || be instanceof Container box && !box.isEmpty()) return p.immutable();
        }
        return null;
    }

    /** Macht die Fläche eben: Gras auf Erde, darüber Luft. */
    private void clear(ChunkPos c) {
        if (remove) {
            BlockPos a = at.offset(-SIDE, -2, -NORTH), b = at.offset(SIDE, HEIGHT, SOUTH);
            AABB box = new AABB(Math.max(a.getX(), c.getMinBlockX()), a.getY(), Math.max(a.getZ(), c.getMinBlockZ()),
                    Math.min(b.getX(), c.getMaxBlockX()) + 1, b.getY(), Math.min(b.getZ(), c.getMaxBlockZ()) + 1);
            for (Entity e : level.getEntitiesOfClass(Entity.class, box, e -> e.getTags().contains(TAG) || e instanceof ItemEntity)) e.discard();
        }
        for (BlockPos p : area(c, 0, HEIGHT)) if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
        for (BlockPos p : area(c, -2, -1)) {
            BlockState s = level.getBlockState(p);
            if (remove || s.hasBlockEntity() || !s.isCollisionShapeFullBlock(level, p))
                level.setBlock(p, (p.getY() == at.getY() - 1 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), FLAGS);
        }
        // In 1.21.1 lassen Geräte beim Ersetzen ihren Inhalt fallen
        litter(level, new AABB(c.getMinBlockX(), at.getY() - 2, c.getMinBlockZ(), c.getMaxBlockX() + 1, at.getY() + HEIGHT + 1, c.getMaxBlockZ() + 1));
    }

    /** Löscht herausgefallene Gegenstände. */
    static void litter(ServerLevel l, AABB box) {
        for (ItemEntity e : l.getEntitiesOfClass(ItemEntity.class, box.inflate(1))) e.discard();
    }

    // ------------------------------------------------------------------ Bauplan

    /** Setzt Orte, Besitzer und frische Datenträger in eine Zeile des Bauplans ein. */
    private String fill(String line) {
        if (line.indexOf('%') < 0) return line;
        return MARK.matcher(line.replace("\\n", "\n")).replaceAll(m -> {
            String arg = m.group(2) == null ? "" : m.group(2).substring(1);
            return Matcher.quoteReplacement(switch (m.group(1)) {
                case "P", "D", "T" -> {
                    String[] v = arg.split(" ");
                    int x = at.getX() + Integer.parseInt(v[0]), y = at.getY() + Integer.parseInt(v[1]), z = at.getZ() + Integer.parseInt(v[2]);
                    if (m.group(1).equals("T")) yield "TileX:" + x + ",TileY:" + y + ",TileZ:" + z;
                    yield m.group(1).equals("P") ? x + "," + y + "," + z : (x + 0.5) + "d," + (y + 0.5) + "d," + (z + 0.5) + "d";
                }
                case "DRIVE" -> Integer.toString(drive(arg, true));
                case "DISK" -> Integer.toString(drive(arg, false));
                case "CARD" -> Integer.toString(card);
                case "LEVEL" -> level.dimension().location().toString();
                default -> "Owner:{id:[I;" + String.join(",", Arrays.stream(UUIDUtil.uuidToIntArray(owner.id())).mapToObj(Integer::toString).toList())
                        + "],name:\"" + owner.name() + "\"}";
            });
        });
    }

    /** Neuer Datenträger mit einem Programm; mit autostart läuft es, sobald der Computer angeht. */
    private int drive(String call, boolean autostart) {
        String[] part = call.split(" ");
        int id = Ids.next(level.getServer(), "drive");
        Path dir = Ids.driveDir(level.getServer(), id);
        try {
            Files.createDirectories(dir);
            // Die Demos gibt es nur hier und als Fund im Datenbunker, Programme aus rom/roboter liest der Roboter als robot.lua
            if (!ProgramMedia.install("demos", part[0], dir) && ProgramMedia.install("rom/roboter", part[0], dir)) Files.move(dir.resolve(part[0] + ".lua"), dir.resolve("robot.lua"));
            if (autostart) Files.writeString(dir.resolve("startup.lua"), "shell.run(\"" + String.join("\", \"", part) + "\")\n");
        } catch (IOException e) {
            CrazyPC.LOGGER.warn("Ausstellung: Programm {} konnte nicht auf das Laufwerk kopiert werden", call, e);
        }
        return id;
    }

    static String resource(String path) {
        try (InputStream in = Showcase.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ------------------------------------------------------------------ Wo stehen Ausstellungen?

    private static Path file(ServerLevel level) {
        return Ids.baseDir(level.getServer()).resolve("showcase.txt");
    }

    private static String line(ServerLevel level, BlockPos p) {
        return level.dimension().location() + " " + p.getX() + " " + p.getY() + " " + p.getZ();
    }

    private static List<String> known(ServerLevel level) {
        try {
            return Files.exists(file(level)) ? new ArrayList<>(Files.readAllLines(file(level))) : new ArrayList<>();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void note(@Nullable BlockPos built) {
        List<String> all = known(level);
        all.remove(line(level, at));
        if (built != null) all.add(line(level, built));
        try {
            Files.createDirectories(file(level).getParent());
            Files.write(file(level), all);
        } catch (IOException e) {
            CrazyPC.LOGGER.warn("Ausstellung konnte nicht gemerkt werden", e);
        }
    }

    /** Eingang der Ausstellung, auf deren Fläche p liegt. */
    static @Nullable BlockPos find(ServerLevel level, BlockPos p) {
        for (BlockPos at : entrances(level))
            if (Math.abs(p.getX() - at.getX()) <= SIDE && p.getZ() - at.getZ() <= SOUTH && at.getZ() - p.getZ() <= NORTH) return at;
        return null;
    }

    /** Eingänge aller Ausstellungen in dieser Dimension. */
    private static List<BlockPos> entrances(ServerLevel level) {
        List<BlockPos> out = new ArrayList<>();
        for (String l : known(level)) {
            String[] v = l.split(" ");
            if (v.length != 4 || !v[0].equals(level.dimension().location().toString())) continue;
            out.add(new BlockPos(Integer.parseInt(v[1]), Integer.parseInt(v[2]), Integer.parseInt(v[3])));
        }
        return out;
    }
}
