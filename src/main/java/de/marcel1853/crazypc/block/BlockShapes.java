package de.marcel1853.crazypc.block;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Umrisse der Blöcke (Auswahlrahmen und Kollision): wenige Kästen, die den Konturen des Modells folgen.
 * Angaben in Pixeln für das Modell mit Blick nach Norden, andere Richtungen werden gedreht.
 * Ob sie noch zu den Modellen passen, prüft tools/assets/check_shapes.py.
 */
public final class BlockShapes {
    private static final Map<String, double[]> BOXES = new HashMap<>();
    private static final Map<String, Map<Direction, VoxelShape>> CACHE = new ConcurrentHashMap<>();

    private BlockShapes() {
    }

    /** Je Kasten sechs Zahlen: x1, y1, z1, x2, y2, z2. */
    private static void add(String name, double... boxes) {
        BOXES.put(name, boxes);
    }

    static {
        // Computer und Bildschirme
        add("computer", 0, 0, 0, 16, 16, 3.5, 1.5, 1.5, 3.5, 14.5, 14.5, 8, 5.5, 6, 8, 10.5, 12, 9.5,
                4.5, 0, 3.5, 11.5, 1.25, 12.5, 7, 1.25, 8, 9, 6, 9.5);
        BOXES.put("advanced_computer", BOXES.get("computer"));
        add("tower", 1, 0.5, 0.25, 15, 15.5, 15.5);
        add("monitor", 0, 0, 0, 16, 16, 3.5, 2, 2, 3.5, 14, 14, 6, 5.5, 6, 6, 10.5, 12, 8);
        add("monitor_stand", 4.5, 0, 4, 11.5, 0.75, 12.5, 5.5, 0.75, 5, 10.5, 1.25, 11.5, 7, 1.25, 8, 9, 9, 9.5);
        add("monitor_wall", 0, 0, 0, 16, 16, 5.5);
        add("monitor_wall_stand", 2.5, 0, 4, 13.5, 1.25, 13, 4.75, 1.25, 5, 6.25, 5, 7.5, 4.75, 1.25, 7.5, 6.25, 3, 10,
                9.75, 1.25, 5, 11.25, 5, 7.5, 9.75, 1.25, 7.5, 11.25, 3, 10);
        add("keyboard", 5, 0, 4, 15.5, 1, 8.5, 5, 0, 8.5, 15.5, 1.5, 10.5, 9.75, 0.25, 10.5, 10.25, 0.5, 16, 0.5, 0, 3.5, 4.25, 0.25, 10.5, 1.25, 0.25, 5.5, 3.5, 1, 8.75);
        // Laufwerke und Ton
        add("disk_drive", 1, 0, 0.5, 15, 7.5, 15, 1, 7.5, 3, 15, 7.75, 13);
        add("floppy_array", 1, 0, 0.5, 15, 14.5, 15, 1, 14.5, 3, 15, 14.75, 13);
        add("usb_hub", 2, 0, 4, 14, 3.5, 12, 2.5, 3.5, 5, 13.5, 3.75, 11, 7.5, 0.25, 12, 8.5, 1, 16);
        add("speaker", 3, 0, 4, 13, 14.25, 12);
        add("subwoofer", 1.5, 0, 1.5, 14.5, 12.25, 14.5, 6.75, 12.25, 6.75, 9.25, 13.5, 9.25);
        add("radio", 1.5, 0, 4, 14.5, 9.75, 12, 2.75, 2.75, 3.25, 4.25, 4.25, 4, 5.75, 2.75, 3.25, 7.25, 4.25, 4,
                3, 9.75, 9.75, 4.25, 16, 11);
        // Strom und Wasser
        add("creative_energy", 0, 0, 0, 16, 3, 16, 0, 13, 0, 16, 16, 16, 1, 3, 1, 15, 13, 15, 0, 3, 0, 3, 13, 3,
                13, 3, 0, 16, 13, 3, 0, 3, 13, 3, 13, 16, 13, 3, 13, 16, 13, 16);
        add("generator", 0, 0, 0, 16, 2, 16, 1, 2, 1, 15, 13, 15, 0.25, 4.5, 3, 15.75, 11.25, 13, 0.5, 13, 0.5, 15.5, 14, 15.5,
                1.5, 14, 1.5, 14.5, 14.5, 14.5, 10, 14.5, 9, 13, 18, 12, 9.5, 18, 8.5, 13.5, 19, 12.5);
        add("solar_panel", 0, 5.5, 0, 16, 10.5, 16, 5, 0, 5, 11, 0.75, 11, 6.5, 0.75, 6.5, 9.5, 5.5, 9.5);
        add("crusher", 0, 0, 0, 16, 1.5, 16, 0.5, 1.5, 0.5, 15.5, 6.5, 15.5, 0, 6.5, 0, 16, 7.5, 16,
                1, 7.5, 1, 3, 12, 15, 13, 7.5, 1, 15, 12, 15, 3, 7.5, 13, 13, 12, 15, 3, 8, 4, 13, 11, 11.5,
                0.5, 12, 0.5, 15.5, 13, 3, 0.5, 12, 13, 15.5, 13, 15.5, 0.5, 12, 3, 3, 13, 13, 13, 12, 3, 15.5, 13, 13,
                1.5, 13, 1.5, 14.5, 16, 2.5, 1.5, 13, 13.5, 14.5, 16, 14.5, 1.5, 13, 2.5, 2.5, 16, 13.5, 13.5, 13, 2.5, 14.5, 16, 13.5);
        add("press", 0, 0, 0, 16, 1.5, 16, 0.5, 1.5, 0.5, 15.5, 6.5, 15.5, 0, 6.5, 0, 16, 7.5, 16,
                1, 7.5, 1, 3, 13, 3, 13, 7.5, 1, 15, 13, 3, 1, 7.5, 13, 3, 13, 15, 13, 7.5, 13, 15, 13, 15,
                0.5, 13, 0.5, 15.5, 16, 15.5, 3.5, 10.5, 3.5, 12.5, 12, 12.5, 6.5, 12, 6.5, 9.5, 13, 9.5, 4, 7.5, 4, 12, 8.25, 12);
        add("assembler", 0, 0, 0, 16, 1.5, 16, 0.5, 1.5, 0.5, 15.5, 6.5, 15.5, 0, 6.5, 0, 16, 7.5, 16,
                1, 7.5, 12.5, 15, 14.5, 15, 0.75, 14.5, 3, 15.25, 16, 15.25, 1, 7.5, 3, 2, 14.5, 4, 14, 7.5, 3, 15, 14.5, 4,
                3, 7.5, 2, 13, 8.5, 11, 2, 12, 5, 14, 14.25, 7.5, 9.5, 9.75, 5.5, 11, 12, 7);
        add("extractor", 0, 0, 0, 16, 1.5, 16, 0.5, 1.5, 0.5, 15.5, 6.5, 15.5, 0, 6.5, 0, 16, 7.5, 16,
                1, 7.5, 6, 3, 14, 10, 13, 7.5, 6, 15, 14, 10, 0.5, 14, 5.5, 15.5, 16, 10.5, 4, 7.5, 4, 12, 13.5, 12, 7, 13.5, 7, 9, 17.5, 9,
                5, 7.5, 0.5, 11, 8.75, 3.75);
        add("pump", 0.5, 0, 2, 15.5, 1.5, 14, 8.5, 1.5, 3.5, 14.5, 2.5, 12.5, 7.5, 2, 4, 15.5, 10.75, 12, 10, 10.5, 6, 13.5, 12.5, 10,
                6, 4, 5.5, 7.5, 9, 10.5, 2, 1.5, 4, 6, 11.5, 12, 2, 2.5, 3, 6, 10.5, 13, 0.75, 4, 5.5, 2, 9, 10.5, 0, 3.5, 5, 0.75, 9.5, 11,
                2.25, 11.5, 6.25, 5.75, 15, 9.75, 1.25, 15, 5.25, 6.75, 16, 10.75);
        add("radiator", 0, 0, 0, 16, 14, 16, 3, 14, 0, 13, 15.5, 16, -0.5, 3, 6, 0, 7, 10, 16, 3, 6, 16.5, 7, 10);
        add("chunk_anchor", 0, 0, 0, 16, 4, 16, 0.5, 4, 0.5, 15.5, 5, 15.5, 2, 5, 2, 14, 6, 14, 1.5, 6, 1.5, 3.5, 12, 3.5,
                12.5, 6, 1.5, 14.5, 12, 3.5, 1.5, 6, 12.5, 3.5, 12, 14.5, 12.5, 6, 12.5, 14.5, 12, 14.5, 4.5, 6, 4.5, 11.5, 12, 11.5,
                1, 12, 1, 15, 13, 15, 2.5, 13, 2.5, 13.5, 14.5, 13.5, 6, 14.5, 6, 10, 15.25, 10, 3, 14.5, 3, 3.75, 16.75, 3.75,
                12.25, 14.5, 3, 13, 16.75, 3.75, 3, 14.5, 12.25, 3.75, 16.75, 13, 12.25, 14.5, 12.25, 13, 16.75, 13);
        // Netzwerk
        add("network_switch", 0.5, 0, 1, 15.5, 11, 15, 0, 1, 2, 0.5, 10, 3.5, 15.5, 1, 2, 16, 10, 3.5);
        BOXES.put("network_router", BOXES.get("network_switch"));
        BOXES.put("network_storage", BOXES.get("network_switch"));
        add("network_bridge", 0.5, 0, 1, 15.5, 11, 15, 0, 1, 2, 0.5, 10, 3.5, 15.5, 1, 2, 16, 10, 3.5,
                2, 11, 11.5, 3.5, 11.75, 13, 2.25, 11.75, 11.75, 3.25, 16, 12.75, 12.5, 11, 11.5, 14, 11.75, 13, 12.75, 11.75, 11.75, 13.75, 16, 12.75);
        add("adapter", 4.5, 4.5, 0, 11.5, 11.5, 1, 6, 6, 1, 10, 10, 4, 4.75, 5.5, 4, 11.25, 10.5, 11, 5.5, 4.75, 4, 10.5, 11.25, 11,
                6.5, 6.5, 11, 9.5, 9.5, 11.75, 7.5, 4.5, 5.25, 8.5, 11.5, 9.75);
        add("security_block", 0, 0, 1, 16, 1.5, 16, 1, 1.5, 3, 15, 13, 15, 1.5, 2, 1.75, 14.5, 12.5, 3, 2, 13, 4, 14, 13.75, 14,
                6, 13.75, 7, 10, 14.25, 11, 6.75, 14.25, 7.75, 9.25, 15.75, 10.25);
        add("server_rack", 0, 0, 1, 16, 16, 16, 0, 0, 0, 1.75, 16, 1, 14.25, 0, 0, 16, 16, 1);
        add("server_console", 0, 0, 0, 1, 16, 16, 15, 0, 0, 16, 16, 16, 1, 0, 1, 15, 6.75, 15.5, 1, 6.75, 8.5, 15, 13.25, 15.5, 1, 13.25, 1, 15, 16, 15.5);
        add("holo_console", 3, 0, 3, 13, 4.5, 13, 2, 1, 4, 14, 4.5, 12, 4, 1, 2, 12, 4.5, 14, 7, 4.5, 7, 9, 5.5, 9);
        // Hologramme: anklickbar, aber nicht fest
        add("holo_screens", 2, 6.5, 7.75, 14, 15.5, 8.25, 0.5, 8, 4.75, 4.5, 12, 5.25, 11.5, 8, 4.75, 15.5, 12, 5.25);
        // Funk
        add("radio_modem", 3, 0, 4.25, 13, 3.25, 11.75, 4.25, 3.25, 10.99, 5.25, 4.71, 12.2, 4.25, 4.71, 10.39, 5.25, 6.18, 11.59, 4.25, 6.18, 9.78, 5.25, 7.64, 10.99,
                4.25, 7.64, 9.17, 5.25, 9.11, 10.38, 4.25, 9.11, 8.57, 5.25, 10.57, 9.77, 4.25, 10.57, 7.96, 5.25, 12.04, 9.17, 4.25, 12.04, 7.35, 5.25, 13.5, 8.56,
                10.75, 3.25, 10.99, 11.75, 4.71, 12.2, 10.75, 4.71, 10.39, 11.75, 6.18, 11.59, 10.75, 6.18, 9.78, 11.75, 7.64, 10.99, 10.75, 7.64, 9.17, 11.75, 9.11, 10.38,
                10.75, 9.11, 8.57, 11.75, 10.57, 9.77, 10.75, 10.57, 7.96, 11.75, 12.04, 9.17, 10.75, 12.04, 7.35, 11.75, 13.5, 8.56);
        add("radio_antenna", 2, 0, 2, 14, 1, 14, 4.5, 1, 4.5, 11.5, 6, 8.5, 7.25, 1.5, 2, 8.75, 3, 4.5, 7, 1, 8.25, 9, 11.75, 10.5,
                7.5, 12, 1, 8.5, 13, 16, 6.5, 11.75, 8, 9.5, 13.25, 10.5, 5, 12.25, 1.5, 11, 12.75, 2, 4.5, 12.25, 4, 11.5, 12.75, 4.5,
                4, 12.25, 6.5, 12, 12.75, 7, 4, 12.25, 9.75, 12, 12.75, 11.25, 2.5, 12.25, 12, 13.5, 12.75, 12.5);
        add("radio_mast", 0, 0, 0, 16, 1.5, 16, 2, 1.5, 2, 14, 12.5, 14, 1.5, 12.5, 1.5, 14.5, 13.25, 14.5, 3.5, 13.25, 3.5, 12.5, 14, 12.5,
                13.5, 3, 7, 15, 16, 9, 3.25, 14, 3.25, 5, 16, 5, 11, 14, 3.25, 12.75, 16, 5, 3.25, 14, 11, 5, 16, 12.75, 11, 14, 11, 12.75, 16, 12.75);
        add("radio_mast_segment", 3.5, 0, 3.5, 12.5, 16, 12.5, 6, 0, 2.5, 10, 16, 3.5);
        add("radio_mast_top", 3.5, 0, 3.5, 12.5, 5, 12.5, 6, 0, 2.5, 10, 5, 3.5, 2, 5, 2, 14, 5.75, 14,
                2, 7.5, 2, 14, 8, 2.5, 2, 7.5, 13.5, 14, 8, 14, 2, 7.5, 2, 2.5, 8, 14, 13.5, 7.5, 2, 14, 8, 14,
                2, 5.75, 2, 2.5, 7.5, 2.5, 13.5, 5.75, 2, 14, 7.5, 2.5, 2, 5.75, 13.5, 2.5, 7.5, 14, 13.5, 5.75, 13.5, 14, 7.5, 14,
                7.25, 5.75, 7.25, 8.75, 15, 8.75, 6.5, 8.5, 4.5, 9.5, 14.5, 5.5, 10.5, 8.5, 6.5, 11.5, 14.5, 9.5, 4.5, 8.5, 6.5, 5.5, 14.5, 9.5,
                5.5, 11, 7.5, 10.5, 12, 8.5, 7.5, 11, 5.5, 8.5, 12, 7.25, 6, 7, 9.5, 10, 11, 10.5, 7.5, 8.5, 8.75, 8.5, 9.5, 9.5,
                6.75, 15, 6.75, 9.25, 16.75, 9.25);
        add("ender_transmitter", 0, 0, 0, 16, 3, 16, 1, 3, 1, 15, 4, 15, 3, 4, 3, 13, 5, 13, 5, 6, 5, 11, 13, 11, 7.5, 5, 7.5, 8.5, 14, 8.5,
                1.75, 4, 1.75, 2.75, 14, 2.75, 13.25, 4, 1.75, 14.25, 14, 2.75, 1.75, 4, 13.25, 2.75, 14, 14.25, 13.25, 4, 13.25, 14.25, 14, 14.25,
                1.25, 4, 1.25, 3.25, 5, 3.25, 12.75, 4, 1.25, 14.75, 5, 3.25, 1.25, 4, 12.75, 3.25, 5, 14.75, 12.75, 4, 12.75, 14.75, 5, 14.75,
                2, 14, 2, 14, 15, 14, 4, 15, 4, 12, 15.5, 12, 7.25, 15.5, 7.25, 8.75, 17.5, 8.75);
    }

    /** Umriss eines Blocks nach Name und Blickrichtung; ohne Eintrag ein voller Block. */
    public static VoxelShape of(BlockState state) {
        return get(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), facing(state));
    }

    static Direction facing(BlockState state) {
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return state.hasProperty(BlockStateProperties.FACING) ? state.getValue(BlockStateProperties.FACING) : Direction.NORTH;
    }

    public static VoxelShape get(String name, Direction facing) {
        return CACHE.computeIfAbsent(name, n -> {
            Map<Direction, VoxelShape> all = new EnumMap<>(Direction.class);
            for (Direction d : Direction.values()) all.put(d, build(BOXES.get(n), d));
            return all;
        }).get(facing);
    }

    private static VoxelShape build(double[] b, Direction facing) {
        if (b == null) return Shapes.block();
        VoxelShape shape = Shapes.empty();
        for (int i = 0; i < b.length; i += 6) {
            double[] p = turn(b[i], b[i + 1], b[i + 2], facing), q = turn(b[i + 3], b[i + 4], b[i + 5], facing);
            shape = Shapes.or(shape, Block.box(Math.min(p[0], q[0]), Math.min(p[1], q[1]), Math.min(p[2], q[2]),
                    Math.max(p[0], q[0]), Math.max(p[1], q[1]), Math.max(p[2], q[2])));
        }
        return shape;
    }

    /** Punkt drehen wie die Blockzustände: y = 90 je Schritt, oben x = 270, unten x = 90. */
    private static double[] turn(double x, double y, double z, Direction facing) {
        return switch (facing) {
            case NORTH -> new double[]{x, y, z};
            case EAST -> new double[]{16 - z, y, x};
            case SOUTH -> new double[]{16 - x, y, 16 - z};
            case WEST -> new double[]{z, y, 16 - x};
            case UP -> new double[]{x, 16 - z, y};
            case DOWN -> new double[]{x, z, 16 - y};
        };
    }
}
