package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.plan.BuildPlan;
import de.marcel1853.crazypc.plan.PlanException;
import de.marcel1853.crazypc.plan.PlanMaterials;
import de.marcel1853.crazypc.plan.PlanReader;
import de.marcel1853.crazypc.plan.PlanStore;
import de.marcel1853.crazypc.plan.PlanWriter;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

/** Spieltests für Baupläne: Dateiformate, Materialliste, Ablage. */
final class PlanTests {
    private PlanTests() {
    }

    /** Datenversion von Minecraft 1.20.1: Dort hieß „short_grass“ noch „grass“. */
    private static final int OLD = 3465;

    private static byte[] pack(CompoundTag tag) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            NbtIo.writeCompressed(tag, out);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return out.toByteArray();
    }

    private static BuildPlan read(CompoundTag tag) {
        try {
            return PlanReader.read(pack(tag));
        } catch (PlanException e) {
            throw new IllegalStateException(e);
        }
    }

    private static CompoundTag state(String name, String... properties) {
        CompoundTag t = new CompoundTag(), p = new CompoundTag();
        t.putString("Name", name);
        for (int i = 0; i < properties.length; i += 2) p.putString(properties[i], properties[i + 1]);
        if (properties.length > 0) t.put("Properties", p);
        return t;
    }

    private static ListTag ints(int... v) {
        ListTag l = new ListTag();
        for (int i : v) l.add(IntTag.valueOf(i));
        return l;
    }

    private static CompoundTag xyz(int x, int y, int z) {
        CompoundTag t = new CompoundTag();
        t.putInt("x", x);
        t.putInt("y", y);
        t.putInt("z", z);
        return t;
    }

    /** Konstruktionsblock: Stein, Gras aus 1.20.1 und ein Block, den es nicht gibt. */
    private static CompoundTag structure() {
        CompoundTag t = new CompoundTag();
        t.putInt("DataVersion", OLD);
        t.put("size", ints(3, 2, 1));
        ListTag palette = new ListTag(), blocks = new ListTag();
        palette.add(state("minecraft:stone"));
        palette.add(state("minecraft:grass"));
        palette.add(state("gibtsnicht:block"));
        int[][] at = {{0, 0, 0, 0}, {0, 1, 0, 1}, {2, 0, 0, 2}};
        for (int[] a : at) {
            CompoundTag b = new CompoundTag();
            b.put("pos", ints(a[0], a[1], a[2]));
            b.putInt("state", a[3]);
            blocks.add(b);
        }
        t.put("palette", palette);
        t.put("blocks", blocks);
        return t;
    }

    /** Litematica: 5 Zustände = 3 Bit je Block, 5 × 5 × 1 Blöcke laufen über die long-Grenze; Maße in x negativ. */
    private static CompoundTag litematic(int blocks) {
        ListTag palette = new ListTag();
        palette.add(state("minecraft:air"));
        for (String n : new String[]{"stone", "dirt", "glass"}) palette.add(state("minecraft:" + n));
        palette.add(state("minecraft:oak_stairs", "facing", "west", "half", "top"));
        long[] packed = new long[2];
        for (int i = 0; i < 25; i++) {
            long v = i % 5;
            int bit = i * 3;
            packed[bit / 64] |= v << bit % 64;
            if (bit % 64 > 61) packed[bit / 64 + 1] |= v >>> 64 - bit % 64;
        }
        CompoundTag region = new CompoundTag(), regions = new CompoundTag(), t = new CompoundTag();
        region.put("Position", xyz(10, 0, 0));
        region.put("Size", xyz(-5, blocks, 1));
        region.put("BlockStatePalette", palette);
        region.putLongArray("BlockStates", packed);
        regions.put("Haus", region);
        t.put("Regions", regions);
        t.putInt("MinecraftDataVersion", OLD);
        return t;
    }

    static void formate(GameTestHelper h) {
        BuildPlan s = read(structure());
        h.assertTrue(s.width == 3 && s.height == 2 && s.length == 1 && s.blocks() == 2, "Maße aus .nbt");
        h.assertTrue(s.get(0, 0, 0).is(Blocks.STONE) && s.get(0, 1, 0).is(Blocks.SHORT_GRASS), "Blöcke aus .nbt, alter Name umgerechnet");
        h.assertTrue(s.unknown.equals(Map.of("gibtsnicht:block", 1)), "unbekannter Block gezählt: " + s.unknown);

        BuildPlan l = read(litematic(5));
        h.assertTrue(l.width == 5 && l.height == 5 && l.blocks() == 20, "Maße aus .litematic");
        for (int y = 0; y < 5; y++) {
            h.assertTrue(l.get(0, y, 0).isAir() && l.get(1, y, 0).is(Blocks.STONE) && l.get(3, y, 0).is(Blocks.GLASS) && l.get(4, y, 0).is(Blocks.OAK_STAIRS), "Reihe " + y);
        }
        h.assertTrue(l.get(4, 2, 0).getValue(BlockStateProperties.HORIZONTAL_FACING) == net.minecraft.core.Direction.WEST, "Treppe schaut nach Westen");

        try {   // .schem: was wir schreiben, lesen wir gleich wieder
            BuildPlan w = PlanReader.read(PlanWriter.write(l));
            for (int y = 0; y < 5; y++) for (int x = 0; x < 5; x++) h.assertTrue(w.get(x, y, 0) == l.get(x, y, 0), "gleich nach .schem: " + x + ", " + y);
            String id = PlanStore.save(h.getLevel().getServer(), l);
            PlanStore.forgetAll();
            BuildPlan again = PlanStore.load(h.getLevel().getServer(), id);
            h.assertTrue(again != null && again.blocks() == l.blocks(), "aus der Ablage geladen");
        } catch (IOException | PlanException e) {
            throw new IllegalStateException(e);
        }
        h.assertTrue(PlanStore.load(h.getLevel().getServer(), "../../level") == null, "Kennung darf kein Pfad sein");

        bad(h, new byte[]{1, 2, 3}, "Die Datei ist beschädigt");
        bad(h, pack(new CompoundTag()), "Dieses Dateiformat geht nicht");
        bad(h, pack(litematic(200)), "Die Datei ist beschädigt");   // weniger Daten als angekündigt
        bad(h, pack(litematic(5000)), "Das Bauwerk ist zu groß");
        h.succeed();
    }

    private static void bad(GameTestHelper h, byte[] file, String message) {
        try {
            PlanReader.read(file);
        } catch (PlanException e) {
            h.assertTrue(message.equals(e.getMessage()), message + " erwartet, war: " + e.getMessage());
            return;
        }
        throw new IllegalStateException("müsste scheitern: " + message);
    }

    static void material(GameTestHelper h) {
        same(h, Map.of(Items.STONE, 1), PlanMaterials.of(Blocks.STONE.defaultBlockState()));
        same(h, Map.of(Items.OAK_SLAB, 2), PlanMaterials.of(Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.DOUBLE)));
        same(h, Map.of(Items.TORCH, 1), PlanMaterials.of(Blocks.WALL_TORCH.defaultBlockState()));
        same(h, Map.of(Items.SNOW, 5), PlanMaterials.of(Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, 5)));
        same(h, Map.of(Items.WATER_BUCKET, 1), PlanMaterials.of(Blocks.WATER.defaultBlockState()));
        same(h, Map.of(Items.FLOWER_POT, 1, Items.DANDELION, 1), PlanMaterials.of(Blocks.POTTED_DANDELION.defaultBlockState()));
        same(h, Map.of(), PlanMaterials.of(Blocks.OAK_DOOR.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER)));
        h.assertTrue(!PlanMaterials.possible(Blocks.FIRE.defaultBlockState()) && PlanMaterials.possible(Blocks.PISTON_HEAD.defaultBlockState()), "Feuer geht nicht, Kolbenkopf kommt mit");
        same(h, Map.of(Items.STONE, 5, Items.DIRT, 5, Items.GLASS, 5, Items.OAK_STAIRS, 5), PlanMaterials.of(read(litematic(5))));
        h.succeed();
    }

    private static void same(GameTestHelper h, Map<Item, Integer> want, Map<Item, Integer> is) {
        h.assertTrue(want.equals(is), want + " erwartet, war: " + is);
    }
}
