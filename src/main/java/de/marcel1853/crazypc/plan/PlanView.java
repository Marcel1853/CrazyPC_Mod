package de.marcel1853.crazypc.plan;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.List;
import java.util.Set;

/** Ein Bauplan, um Vierteldrehungen im Uhrzeigersinn gedreht. Auch gedreht ist die Ecke mit den kleinsten Koordinaten 0, 0, 0. */
public final class PlanView {
    /** Nur diese Eigenschaften zählen beim Vergleich: Verbindungen, Strom oder offene Türen ergeben sich im Spiel von selbst. */
    private static final Set<String> SHOWN = Set.of("facing", "axis", "half", "type", "rotation", "hinge", "face", "part", "layers", "candles", "pickles",
            "orientation", "attachment", "flower_amount", "segment_amount", "slope");

    public final BuildPlan plan;
    /** Vierteldrehungen, 0 bis 3. */
    public final int turn;
    public final int width, height, length;
    private final BlockState[] states;
    private final boolean[] full;

    public PlanView(BuildPlan plan, int turn) {
        this.plan = plan;
        this.turn = turn & 3;
        boolean side = (turn & 1) != 0;
        width = side ? plan.length : plan.width;
        height = plan.height;
        length = side ? plan.width : plan.length;
        List<BlockState> palette = plan.palette();
        states = new BlockState[palette.size()];
        full = new boolean[states.length];
        for (int i = 0; i < states.length; i++) {
            states[i] = palette.get(i).rotate(Rotation.values()[this.turn]);
            full[i] = states[i].canOcclude() && states[i].isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        }
    }

    /** Zahl aller Zellen, auch der leeren. */
    public int cells() {
        return plan.volume();
    }

    /** Zahl der verschiedenen Blockzustände, 0 = Luft. */
    public int kinds() {
        return states.length;
    }

    /** Welcher Blockzustand steckt in dieser Zelle? 0 = Luft. */
    public int kind(int cell) {
        return plan.cell(cell);
    }

    public BlockState state(int kind) {
        return states[kind];
    }

    /** Füllt der Block seinen Platz ganz aus und verdeckt damit die Seiten seiner Nachbarn? */
    public boolean full(int kind) {
        return full[kind];
    }

    /** Ort einer Zelle im gedrehten Bauwerk. Die Zellen laufen von unten nach oben. */
    public BlockPos.MutableBlockPos pos(int cell, BlockPos.MutableBlockPos out) {
        int x = cell % plan.width, z = cell / plan.width % plan.length, y = cell / (plan.width * plan.length);
        return switch (turn) {
            case 1 -> out.set(plan.length - 1 - z, y, x);
            case 2 -> out.set(plan.width - 1 - x, y, plan.length - 1 - z);
            case 3 -> out.set(z, y, plan.width - 1 - x);
            default -> out.set(x, y, z);
        };
    }

    /** Blockzustand an einem Ort im gedrehten Bauwerk, außerhalb 0. */
    public int kind(int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= width || y >= height || z >= length) return 0;
        int px = turn == 1 ? z : turn == 2 ? plan.width - 1 - x : turn == 3 ? plan.width - 1 - z : x;
        int pz = turn == 1 ? plan.length - 1 - x : turn == 2 ? plan.length - 1 - z : turn == 3 ? x : z;
        return plan.cell((y * plan.length + pz) * plan.width + px);
    }

    /** Seiten, die kein voller Nachbar verdeckt, als Bits in der Reihenfolge von {@link Direction}. */
    public int openSides(int x, int y, int z) {
        int bits = 0;
        for (Direction d : Direction.values()) if (!full[kind(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ())]) bits |= 1 << d.ordinal();
        return bits;
    }

    /** Steht hier schon der richtige Block? */
    public static boolean same(BlockState want, BlockState is) {
        if (want == is) return true;
        if (want.is(Blocks.GRASS_BLOCK) || want.is(Blocks.DIRT)) return is.is(Blocks.GRASS_BLOCK) || is.is(Blocks.DIRT);   // Gras kommt und geht
        if (!want.is(is.getBlock())) return false;
        for (Property<?> p : want.getProperties()) {
            if (SHOWN.contains(p.getName()) && !want.getValue(p).equals(is.getValue(p))) return false;
        }
        return true;
    }
}
