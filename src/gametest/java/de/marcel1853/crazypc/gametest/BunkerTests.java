package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ChunkAnchorBlock;
import de.marcel1853.crazypc.block.ChunkAnchorBlockEntity;
import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.MonitorBlock;
import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.LuaCompiler;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.blueprint.NodeLibrary;
import de.marcel1853.crazypc.core.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;

/** Spieltests für Chunk-Anker und Datenbunker. */
final class BunkerTests {
    private BunkerTests() {
    }

    private static final BlockPos ANCHOR = new BlockPos(3, 1, 3);

    private static ChunkAnchorBlockEntity anchor(GameTestHelper h) {
        h.setBlock(ANCHOR, ModBlocks.CHUNK_ANCHOR.get());
        return de.marcel1853.crazypc.gametest.PortTests.be(h, ANCHOR, ChunkAnchorBlockEntity.class);
    }

    /** Neben einem Computer: Größe, einzelne Chunks und an/aus mit Lua und Bausteinen; ohne Computer geht er wieder aus. */
    static void chunkAnker(GameTestHelper h) {
        BlockPos pc = ANCHOR.west();
        ComputerBlockEntity be = TestRig.computer(h, pc, 9815);
        TestRig.power(h, pc);
        TestRig.power(h, ANCHOR);
        ChunkAnchorBlockEntity a = anchor(h);
        NodeLibrary lib = new NodeLibrary();
        Graph g = new Graph();
        Node start = g.add(lib.get("ev_start"), 0, 0), size = g.add(lib.get("ac_anchor_size"), 0, 0), on = g.add(lib.get("ac_anchor_on"), 0, 0);
        size.values.put("in.radius", "3");
        on.values.put("in.an", "false");
        g.connect(start, "then", size, "in");
        g.connect(size, "then", on, "in");
        TestRig.writeFile(h, 9815, "plan.lua", LuaCompiler.compile(g, "plan").lua());
        TestRig.script(h, 9815, """
                local a = peripheral.find("chunk_anchor")
                local function warte(an) for _ = 1, 40 do if a.isActive() == an then return end sleep(0.1) end error(a.getStatus()) end
                check("läuft", function() warte(true) assert(a.getChunkCount() == 9 and a.getEnergyUsage() == 540) end)
                check("Größe", function() assert(a.setRadius(2) == 25 and a.getEnergyUsage() == 1500 and a.getChunk(2, -2) and not a.getChunk(3, 0)) end)
                check("einzeln", function()
                  assert(a.setChunk(3, 0, true) == 26 and a.getChunk(3, 0) and a.setChunk(3, 0, false) == 25)
                  a.setRadius(0) assert(a.setChunk(0, 0, false) == 1, "eigener Chunk bleibt")
                end)
                check("Grenzen", function() assert(not pcall(a.setRadius, 4) and not pcall(a.setChunk, 4, 0, true)) end)
                check("Bausteine", function()
                  assert(loadfile("plan.lua"))()
                  assert(a.getChunkCount() == 49 and not a.isEnabled()) warte(false) assert(a.getStatus() == "aus")
                end)
                check("wieder an", function() a.setRadius(1) a.setEnabled(true) warte(true) end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        boolean[] stopped = {false};
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, 9815, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG"), "Kein Ergebnis: " + TestRig.screen(be.getComputer().terminal));
            h.assertFalse(res.contains("FEHLER"), res);
            if (!stopped[0]) {
                h.assertTrue(a.isActive() && h.getBlockState(ANCHOR).getValue(ChunkAnchorBlock.ON), "läuft nicht");
                stopped[0] = true;
                be.getComputer().shutdown();
            }
            h.assertFalse(a.isActive(), "läuft ohne Computer weiter");
            h.assertTrue(a.status() == ChunkAnchorBlockEntity.Status.NO_COMPUTER, "Zustand " + a.status());
        });
    }

    /** Computer nur über Netzwerkkabel; ohne Computer läuft er trotz Strom nicht. */
    static void chunkAnkerKabel(GameTestHelper h) {
        BlockPos pc = ANCHOR.west(2);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9816);
        TestRig.power(h, pc);
        TestRig.power(h, ANCHOR);
        NetTests.conduit(h, ANCHOR.west(), DyeColor.RED.getId());
        ChunkAnchorBlockEntity a = anchor(h);
        h.runAfterDelay(20, () -> {
            h.assertFalse(a.isActive(), "läuft ohne Computer");
            be.getComputer().turnOn();
            h.succeedWhen(() -> h.assertTrue(a.isActive() && a.status() == ChunkAnchorBlockEntity.Status.RUNNING, "Zustand " + a.status()));
        });
    }

    /** Ohne Strom bleibt er aus. */
    static void chunkAnkerOhneStrom(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, ANCHOR.west(), 9817);
        TestRig.power(h, ANCHOR.west());
        ChunkAnchorBlockEntity a = anchor(h);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        h.runAfterDelay(60, () -> {
            h.assertTrue(a.hasComputer() && !a.isActive() && a.status() == ChunkAnchorBlockEntity.Status.NO_POWER, "Zustand " + a.status());
            h.succeed();
        });
    }

    /** Umrisse: jeder Block hat einen, gedreht sitzt er auf der richtigen Seite, der Monitor ist flach. */
    static void umrisse(GameTestHelper h) {
        BlockPos p = new BlockPos(2, 1, 2);
        for (Block b : BuiltInRegistries.BLOCK) {
            if (!BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals("crazypc")) continue;
            if (b == ModBlocks.RAIL_CROSSING_ARM.get()) continue;   // unsichtbare Sperre, soll man nicht anklicken können
            for (BlockState s : b.getStateDefinition().getPossibleStates()) {
                h.assertFalse(s.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty(), "ohne Umriss: " + s);
            }
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            h.setBlock(p, ModBlocks.ADVANCED_EXPANDABLE_MONITOR.get().defaultBlockState().setValue(MonitorBlock.FACING, d));
            AABB box = h.getBlockState(p).getShape(h.getLevel(), h.absolutePos(p)).bounds();
            double depth = d.getAxis() == Direction.Axis.X ? box.getXsize() : box.getZsize();
            double front = switch (d) {
                case NORTH -> box.minZ;
                case SOUTH -> 1 - box.maxZ;
                case WEST -> box.minX;
                default -> 1 - box.maxX;
            };
            h.assertTrue(depth == 0.5 && front == 0, d + ": Tiefe " + depth + ", vorn " + front);
        }
        h.succeed();
    }

    /** Vorlage, Struktur und Beutetabellen des Bunkers sind geladen. */
    static void datenbunker(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        StructureTemplate t = server.getStructureManager().get(ResourceLocation.fromNamespaceAndPath("crazypc", "data_bunker"))
                .orElseThrow(() -> new net.minecraft.gametest.framework.GameTestAssertException("Vorlage fehlt"));
        h.assertTrue(t.getSize().equals(new Vec3i(17, 20, 16)), "Größe: " + t.getSize());
        h.assertTrue(server.registryAccess().lookupOrThrow(Registries.STRUCTURE)
                .get(ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("crazypc", "data_bunker"))).isPresent(), "Struktur fehlt");
        for (String name : new String[]{"bunker_vault", "bunker_storage"}) {
            LootTable lt = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                    ResourceLocation.fromNamespaceAndPath("crazypc", "chests/" + name)));
            h.assertTrue(lt != LootTable.EMPTY, "Beutetabelle fehlt: " + name);
        }
        h.succeed();
    }
}
