package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.core.init.ModResources;
import de.marcel1853.crazypc.machine.MachineBlockEntity;
import de.marcel1853.crazypc.machine.MachineKind;
import de.marcel1853.crazypc.nature.RubberLogBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Spieltests für Maschinen, Gummibaum und Weltgenerierung. */
final class MachineTests {
    private MachineTests() {
    }

    private static final BlockPos P = new BlockPos(2, 1, 2);

    private static Item item(String name) {
        return ModResources.MATERIALS.get(name).get();
    }

    private static MachineBlockEntity place(GameTestHelper h, BlockPos pos, MachineKind kind, int energy) {
        h.setBlock(pos, ModResources.MACHINES.get(kind).get());
        MachineBlockEntity be = de.marcel1853.crazypc.gametest.PortTests.be(h, pos, MachineBlockEntity.class);
        be.energy.set(energy);
        return be;
    }

    private static void expect(GameTestHelper h, MachineBlockEntity be, Item item, int count) {
        ItemStack out = be.getItem(be.kind().inputs);
        h.assertTrue(out.is(item) && out.getCount() == count, "Ausgang: " + out + ", Fortschritt " + be.progress() + ", Strom " + be.energy.getAmountAsInt());
    }

    /** Verdoppelt Erz, verbraucht genau den angegebenen Strom und hält ohne Strom an. */
    static void mahlwerk(GameTestHelper h) {
        MachineBlockEntity be = place(h, P, MachineKind.CRUSHER, 160 * 20 + 50 * 20);
        be.setItem(0, new ItemStack(Items.RAW_IRON, 2));
        h.runAfterDelay(170, () -> expect(h, be, item("iron_dust"), 2));
        h.runAfterDelay(260, () -> {
            h.assertTrue(be.progress() == 50 && be.energy.getAmountAsInt() == 0, "ohne Strom: Fortschritt " + be.progress() + ", Strom " + be.energy.getAmountAsInt());
            be.energy.set(20_000);
        });
        h.runAfterDelay(380, () -> {
            expect(h, be, item("iron_dust"), 4);
            h.assertTrue(be.getItem(0).isEmpty() && be.energy.getAmountAsInt() == 20_000 - 110 * 20, "Verbrauch falsch: " + be.energy.getAmountAsInt());
            h.succeed();
        });
    }

    /** Ein Kohlegenerator direkt daneben versorgt die Presse. */
    static void presse(GameTestHelper h) {
        MachineBlockEntity be = place(h, P, MachineKind.PRESS, 0);
        h.setBlock(P.east(), ModBlocks.GENERATOR.get());
        de.marcel1853.crazypc.gametest.PortTests.be(h, P.east(), de.marcel1853.crazypc.block.GeneratorBlockEntity.class).setItem(0, new ItemStack(Items.COAL));
        be.setItem(0, new ItemStack(Items.COPPER_INGOT));
        h.runAfterDelay(110, () -> {
            expect(h, be, item("copper_wire"), 3);
            h.succeed();
        });
    }

    /** Reihenfolge egal, Fremdes blockiert, voller Ausgang hält an, zu wenig von einer Zutat reicht nicht. */
    static void montage(GameTestHelper h) {
        MachineBlockEntity be = place(h, P, MachineKind.ASSEMBLER, 20_000);
        be.setItem(5, new ItemStack(item("microchip"), 2));
        be.setItem(0, new ItemStack(item("solder")));
        be.setItem(3, new ItemStack(item("circuit_board_1")));
        be.setItem(1, new ItemStack(Items.DIRT));
        h.runAfterDelay(20, () -> {
            h.assertTrue(be.progress() == 0, "läuft trotz Erde");
            be.setItem(1, ItemStack.EMPTY);
        });
        h.runAfterDelay(200, () -> {
            expect(h, be, ModItems.PARTS.get(de.marcel1853.crazypc.computer.PartKind.CPU_1).get(), 1);
            h.assertTrue(be.isEmpty() || be.getItem(5).isEmpty() && be.getItem(0).isEmpty() && be.getItem(3).isEmpty(), "Zutaten nicht verbraucht");
            be.setItem(0, new ItemStack(item("solder")));
            be.setItem(1, new ItemStack(item("microchip"), 1));
            be.setItem(2, new ItemStack(item("circuit_board_1")));
        });
        h.runAfterDelay(230, () -> {
            h.assertTrue(be.progress() == 0, "läuft mit nur einem Chip");
            be.setItem(1, new ItemStack(item("microchip"), 2));
            be.setItem(6, new ItemStack(Items.STONE, 64));
        });
        h.runAfterDelay(260, () -> {
            h.assertTrue(be.progress() == 0, "läuft trotz vollem Ausgang");
            h.succeed();
        });
    }

    /** Trichter: Zutaten hinein (je Art nur ein Platz), Fremdes nicht, unten kommt nur das Ergebnis heraus. */
    static void trichter(GameTestHelper h) {
        MachineBlockEntity be = place(h, P, MachineKind.ASSEMBLER, 0);
        ItemStack chip = new ItemStack(item("microchip"));
        h.assertTrue(be.canPlaceItemThroughFace(0, chip, Direction.UP) && !be.canPlaceItemThroughFace(0, new ItemStack(Items.DIRT), Direction.UP), "Filter falsch");
        be.setItem(2, chip.copy());
        h.assertTrue(be.canPlaceItemThroughFace(2, chip, Direction.UP) && !be.canPlaceItemThroughFace(0, chip, Direction.UP), "Chip belegt mehrere Plätze");
        h.assertTrue(!be.canTakeItemThroughFace(2, chip, Direction.DOWN) && be.canTakeItemThroughFace(6, chip, Direction.DOWN), "Entnahme falsch");
        MachineBlockEntity press = place(h, P.east(3), MachineKind.PRESS, 20_000);
        h.setBlock(P.east(3).above(), Blocks.HOPPER);
        de.marcel1853.crazypc.gametest.PortTests.be(h, P.east(3).above(), net.minecraft.world.level.block.entity.HopperBlockEntity.class).setItem(0, new ItemStack(Items.IRON_INGOT));
        h.runAfterDelay(120, () -> {
            expect(h, press, item("iron_plate"), 1);
            h.succeed();
        });
    }

    /** Harz zapfen, nachlaufen lassen, ohne Messer passiert nichts. */
    static void gummibaum(GameTestHelper h) {
        BlockState full = ModResources.RUBBER_LOG.get().defaultBlockState().setValue(RubberLogBlock.RESIN, RubberLogBlock.Resin.FULL);
        h.setBlock(P, full);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.getAbilities().instabuild = false;
        BlockPos at = h.absolutePos(P);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        full.useItemOn(p.getMainHandItem(), h.getLevel(), p, InteractionHand.MAIN_HAND, hit);
        h.assertBlockState(P, s -> s.getValue(RubberLogBlock.RESIN) == RubberLogBlock.Resin.FULL, () -> "Stock zapft Harz");
        ItemStack knife = new ItemStack(ModResources.RESIN_KNIFE.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, knife);
        full.useItemOn(knife, h.getLevel(), p, InteractionHand.MAIN_HAND, hit);
        h.assertItemEntityPresent(ModResources.RUBBER_RESIN.get(), P, 3);
        BlockState empty = h.getBlockState(P);
        h.assertTrue(empty.getValue(RubberLogBlock.RESIN) == RubberLogBlock.Resin.EMPTY && knife.getDamageValue() == 1 && empty.isRandomlyTicking(), "nicht leer: " + empty);
        RubberLogBlock.refill(empty, h.getLevel(), at);
        h.assertTrue(h.getBlockState(P).getValue(RubberLogBlock.RESIN) == RubberLogBlock.Resin.FULL, "läuft nicht nach");
        glueck(h, p, full, hit);
        h.assertFalse(ModResources.RUBBER_LOG.get().defaultBlockState().isRandomlyTicking(), "gesetzter Stamm tickt unnötig");
        h.succeed();
    }

    /** Glück III bringt 1 bis 6 Harz und im Mittel deutlich mehr als 2; Behutsamkeit nimmt das Messer nicht an. */
    private static void glueck(GameTestHelper h, ServerPlayer p, BlockState full, BlockHitResult hit) {
        var enchantments = h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var fortune = enchantments.getOrThrow(Enchantments.FORTUNE);
        ItemStack knife = new ItemStack(ModResources.RESIN_KNIFE.get());
        h.assertTrue(knife.isEnchantable() && knife.supportsEnchantment(fortune) && knife.isPrimaryItemFor(fortune)
                && !knife.supportsEnchantment(enchantments.getOrThrow(Enchantments.SILK_TOUCH)), "Verzauberung falsch");
        var area = new net.minecraft.world.phys.AABB(h.absolutePos(P)).inflate(3);
        h.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
        knife.enchant(fortune, 3);
        p.setItemInHand(InteractionHand.MAIN_HAND, knife);
        int sum = 0, max = 0;
        for (int i = 0; i < 100; i++) {
            full.useItemOn(knife, h.getLevel(), p, InteractionHand.MAIN_HAND, hit);
            int n = h.getLevel().getEntitiesOfClass(ItemEntity.class, area).stream().mapToInt(e -> e.getItem().getCount()).sum();
            h.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
            h.assertTrue(n >= 1 && n <= 6, "Harz mit Glück: " + n);
            sum += n;
            max = Math.max(max, n);
        }
        h.setBlock(P, full);
        h.assertTrue(sum > 270 && max > 3, "Glück wirkt nicht: " + sum + " aus 100");
    }

    /** Harzpresse: jeder Stamm gibt genau ein Harz, andere Hölzer nimmt sie nicht. */
    static void harzpresse(GameTestHelper h) {
        MachineBlockEntity be = place(h, P, MachineKind.EXTRACTOR, 20_000);
        ItemStack log = new ItemStack(ModResources.RUBBER_LOG.get(), 2);
        h.assertTrue(be.canPlaceItemThroughFace(0, log, Direction.UP) && !be.canPlaceItemThroughFace(0, new ItemStack(Items.OAK_LOG), Direction.UP), "Filter falsch");
        be.setItem(0, log);
        var registries = h.getLevel().registryAccess();
        h.runAfterDelay(50, () -> {                            // Angaben für die Bewegung beim Client
            var tag = be.getUpdateTag(registries);
            h.assertTrue(tag.getInt("ShowTime") == 160 && tag.getInt("Progress") > 40 && tag.contains("ShowInput") && tag.contains("ShowResult")
                    && !tag.contains("Items"), "Angaben zur Bewegung: " + tag);
        });
        h.runAfterDelay(335, () -> {
            h.assertTrue(be.getUpdateTag(registries).isEmpty(), "bewegt sich ohne Arbeit");
            expect(h, be, ModResources.RUBBER_RESIN.get(), 2);
            h.assertTrue(be.energy.getAmountAsInt() == 20_000 - 320 * 20, "Verbrauch: " + be.energy.getAmountAsInt());
            h.succeed();
        });
    }

    /** Der Baum wächst samt Harzstellen, Erze und Bäume sind in den Biomen angemeldet, alte Silberbarren bleiben erhalten. */
    static void welt(GameTestHelper h) {
        var level = h.getLevel();
        var features = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE);
        h.setBlock(P.below(), Blocks.GRASS_BLOCK);
        ResourceLocation tree = ResourceLocation.fromNamespaceAndPath("crazypc", "rubber_tree");
        int logs = 0, resin = 0, tapped = 0;
        for (int i = 0; i < 60; i++) {
            int before = resin;
            features.getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, tree)).value()
                    .place(level, level.getChunkSource().getGenerator(), level.getRandom(), h.absolutePos(P));
            for (int y = 0; y < 12; y++) {
                BlockState s = h.getBlockState(P.above(y));
                if (s.getBlock() instanceof RubberLogBlock) {
                    logs++;
                    if (s.getValue(RubberLogBlock.RESIN) == RubberLogBlock.Resin.FULL) resin++;
                }
            }
            if (resin > before) tapped++;
            for (BlockPos b : BlockPos.betweenClosed(P.offset(-3, 0, -3), P.offset(3, 13, 3))) h.setBlock(b, Blocks.AIR);
        }
        // Im Mittel 18 von 60 Bäumen, zusammen etwa 40 Harzstellen
        String found60 = "Stämme " + logs + ", Harzstellen " + resin + ", Bäume mit Harz " + tapped + " von 60";
        de.marcel1853.crazypc.CrazyPC.LOGGER.info("Gummibäume: {}", found60);
        h.assertTrue(logs >= 360 && tapped >= 5 && tapped <= 33 && resin < logs / 4, found60);
        // Aus dem Setzling wächst ein Baum
        BlockState sapling = ModResources.RUBBER_SAPLING.get().defaultBlockState().setValue(net.minecraft.world.level.block.SaplingBlock.STAGE, 1);
        h.setBlock(P, sapling);
        ModResources.RUBBER_SAPLING.get().advanceTree(level, h.absolutePos(P), sapling, level.getRandom());
        h.assertTrue(h.getBlockState(P).is(ModResources.RUBBER_LOG.get()), "Setzling wächst nicht");
        for (BlockPos b : BlockPos.betweenClosed(P.offset(-3, 0, -3), P.offset(3, 13, 3))) h.setBlock(b, Blocks.AIR);
        var biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
        for (String[] c : new String[][]{{"plains", "tin_ore"}, {"savanna", "rubber_trees_sparse"}, {"desert", "silver_ore"}, {"swamp", "nickel_ore"}, {"taiga", "titanium_ore"}, {"jungle", "rubber_trees_jungle"}, {"forest", "rubber_trees"}}) {
            var biome = biomes.getOrThrow(ResourceKey.create(Registries.BIOME, ResourceLocation.withDefaultNamespace(c[0]))).value();
            boolean found = biome.getGenerationSettings().features().stream().flatMap(net.minecraft.core.HolderSet::stream)
                    .anyMatch(f -> f.unwrapKey().map(k -> k.location().toString().equals("crazypc:" + c[1])).orElse(false));
            h.assertTrue(found, c[1] + " fehlt im Biom " + c[0]);
        }
        h.assertTrue(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("crazypc", "silber")) == item("silver_ingot"), "alter Silberbarren verloren");
        h.succeed();
    }

    /** Echtes Gelände erzeugen (eigene Test-Dimensionen) und nachzählen, ob Erze und Gummibäume in brauchbarer Menge vorkommen. */
    static void gelaende(GameTestHelper h) {
        for (String biome : new String[]{"jungle", "forest", "plains"}) {
            var level = h.getLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("crazypc", "test_" + biome)));
            h.assertTrue(level != null, "Test-Dimension fehlt");
            int size = biome.equals("plains") ? 14 : 7, n = size * size, tin = 0, silver = 0, nickel = 0, titanium = 0, diamond = 0, logs = 0;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int c = 0; c < n; c++) {
                var chunk = level.getChunk(c % size, c / size);
                for (int y = level.getMinBuildHeight(); y < 160; y++) {
                    for (int i = 0; i < 256; i++) {
                        BlockState s = chunk.getBlockState(p.set(chunk.getPos().getMinBlockX() + i % 16, y, chunk.getPos().getMinBlockZ() + i / 16));
                        if (s.is(ModResources.TIN_ORE.get()) || s.is(ModResources.DEEPSLATE_TIN_ORE.get())) tin++;
                        else if (s.is(ModResources.SILVER_ORE.get()) || s.is(ModResources.DEEPSLATE_SILVER_ORE.get())) silver++;
                        else if (s.is(ModResources.NICKEL_ORE.get()) || s.is(ModResources.DEEPSLATE_NICKEL_ORE.get())) nickel++;
                        else if (s.is(ModResources.TITANIUM_ORE.get()) || s.is(ModResources.DEEPSLATE_TITANIUM_ORE.get())) titanium++;
                        else if (s.is(Blocks.DIAMOND_ORE) || s.is(Blocks.DEEPSLATE_DIAMOND_ORE)) diamond++;
                        else if (s.is(ModResources.RUBBER_LOG.get())) logs++;
                    }
                }
            }
            // Ein Baum hat 6 bis 9 Stämme
            String count = biome + " je Chunk: Zinn " + tin / n + ", Silber " + silver / n + ", Nickel " + nickel / n + ", Titan in allen " + titanium + " (Diamant " + diamond + "); Gummibäume in " + n + " Chunks etwa " + logs / 7;
            de.marcel1853.crazypc.CrazyPC.LOGGER.info("Gelände {}", count);
            h.assertTrue(tin / n >= 20 && silver / n >= 8 && nickel / n >= 8 && nickel < tin && silver < tin && titanium > 0 && titanium <= diamond * 2 && logs / 7 >= 3 && logs / 7 <= n * 2, count);
        }
        h.succeed();
    }
}
