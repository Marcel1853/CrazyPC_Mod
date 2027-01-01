package de.marcel1853.crazypc.plan;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ein Bauwerk als Bauplan: nur Blöcke, keine Kisteninhalte und keine Tiere. Die Ecke mit den kleinsten Koordinaten ist 0, 0, 0.
 * Fertige Pläne ändern sich nicht mehr und dürfen deshalb von mehreren Threads gelesen werden.
 */
public final class BuildPlan {
    public static final int MAX_SIDE = 256, MAX_VOLUME = 2_000_000, MAX_STATES = 4096;

    public final int width, height, length;
    private final List<BlockState> palette;
    private final short[] cells;   // Stelle in der Palette, 0 = Luft
    private final int blocks;
    /** Blöcke, die diese Minecraft-Version oder Mod-Auswahl nicht kennt: Name → Anzahl. */
    public final Map<String, Integer> unknown;

    private BuildPlan(Builder b) {
        width = b.width;
        height = b.height;
        length = b.length;
        palette = List.copyOf(b.palette);
        cells = b.cells;
        unknown = Map.copyOf(b.unknown);
        int n = 0;
        for (short c : cells) if (c != 0) n++;
        blocks = n;
    }

    /** Zahl der Blöcke ohne Luft. */
    public int blocks() {
        return blocks;
    }

    public boolean inside(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < width && y < height && z < length;
    }

    public BlockState get(int x, int y, int z) {
        return inside(x, y, z) ? palette.get(cells[index(x, y, z)]) : Blocks.AIR.defaultBlockState();
    }

    public BlockState get(BlockPos p) {
        return get(p.getX(), p.getY(), p.getZ());
    }

    private int index(int x, int y, int z) {
        return (y * length + z) * width + x;
    }

    List<BlockState> palette() {
        return palette;
    }

    int cell(int index) {
        return cells[index];
    }

    int volume() {
        return cells.length;
    }

    /** Wie oft kommt jeder Blockzustand vor (ohne Luft)? */
    public Map<BlockState, Integer> count() {
        int[] n = new int[palette.size()];
        for (short c : cells) n[c]++;
        Map<BlockState, Integer> out = new LinkedHashMap<>();
        for (int i = 1; i < n.length; i++) if (n[i] > 0) out.put(palette.get(i), n[i]);
        return out;
    }

    /** Setzt einen Plan zusammen. Zu große Maße melden sich als {@link PlanException}. */
    static final class Builder {
        final int width, height, length;
        private final List<BlockState> palette = new ArrayList<>(List.of(Blocks.AIR.defaultBlockState()));
        private final Map<BlockState, Short> known = new java.util.HashMap<>();
        private final short[] cells;
        private final Map<String, Integer> unknown = new LinkedHashMap<>();

        Builder(int width, int height, int length) throws PlanException {
            if (width < 1 || height < 1 || length < 1) throw new PlanException("Die Datei enthält kein Bauwerk");
            if (width > MAX_SIDE || height > MAX_SIDE || length > MAX_SIDE || (long) width * height * length > MAX_VOLUME) {
                throw new PlanException("Das Bauwerk ist zu groß");
            }
            this.width = width;
            this.height = height;
            this.length = length;
            cells = new short[width * height * length];
        }

        void set(int x, int y, int z, BlockState state) throws PlanException {
            if (x < 0 || y < 0 || z < 0 || x >= width || y >= height || z >= length) throw new PlanException("Die Datei ist beschädigt");
            if (state.isAir() || state.is(Blocks.STRUCTURE_VOID) || state.is(Blocks.STRUCTURE_BLOCK) || state.is(Blocks.JIGSAW)) return;   // nur Werkzeug
            if (state.getBlock() instanceof LiquidBlock && !state.getFluidState().isSource()) return;   // fließt von selbst wieder hin
            Short id = known.get(state);
            if (id == null) {
                if (palette.size() >= MAX_STATES) throw new PlanException("Das Bauwerk hat zu viele verschiedene Blöcke");
                id = (short) palette.size();
                palette.add(state);
                known.put(state, id);
            }
            cells[(y * length + z) * width + x] = id;
        }

        boolean empty() {
            return palette.size() == 1;
        }

        void unknown(String name) {
            if (unknown.size() < 100 || unknown.containsKey(name)) unknown.merge(name, 1, Integer::sum);
        }

        BuildPlan build() throws PlanException {
            BuildPlan p = new BuildPlan(this);
            if (p.blocks == 0) throw new PlanException(unknown.isEmpty() ? "Die Datei enthält kein Bauwerk" : "Alle Blöcke des Bauwerks sind hier unbekannt");
            return p;
        }
    }
}
