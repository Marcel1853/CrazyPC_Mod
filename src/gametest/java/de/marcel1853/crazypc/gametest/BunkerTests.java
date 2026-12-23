package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ChunkAnchorBlock;
import de.marcel1853.crazypc.block.ChunkAnchorBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootTable;

/** Spieltests für Chunk-Anker und Datenbunker. */
final class BunkerTests {
    private BunkerTests() {
    }

    /** Mit Strom läuft der Anker (leuchtet) und braucht 500 FE/t. */
    static void chunkAnker(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos.east(), ModBlocks.CREATIVE_ENERGY.get());
        h.setBlock(pos, ModBlocks.CHUNK_ANCHOR.get());
        h.succeedWhen(() -> {
            ChunkAnchorBlockEntity be = h.getBlockEntity(pos, ChunkAnchorBlockEntity.class);
            h.assertTrue(be.isActive(), "Anker läuft nicht");
            h.assertTrue(h.getBlockState(pos).getValue(ChunkAnchorBlock.ON), "leuchtet nicht");
        });
    }

    /** Ohne Strom bleibt er aus. */
    static void chunkAnkerOhneStrom(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, ModBlocks.CHUNK_ANCHOR.get());
        h.runAfterDelay(20, () -> {
            h.assertFalse(h.getBlockEntity(pos, ChunkAnchorBlockEntity.class).isActive(), "läuft ohne Strom");
            h.succeed();
        });
    }

    /** Vorlage, Struktur und Beutetabellen des Bunkers sind geladen. */
    static void datenbunker(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        StructureTemplate t = server.getStructureTemplateManager().get(Identifier.fromNamespaceAndPath("crazypc", "data_bunker"))
                .orElseThrow(() -> h.assertionException(net.minecraft.network.chat.Component.literal("Vorlage fehlt")));
        h.assertTrue(t.getSize().equals(new Vec3i(17, 20, 16)), "Größe: " + t.getSize());
        h.assertTrue(server.registryAccess().lookupOrThrow(Registries.STRUCTURE)
                .get(ResourceKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath("crazypc", "data_bunker"))).isPresent(), "Struktur fehlt");
        for (String name : new String[]{"bunker_vault", "bunker_storage"}) {
            LootTable lt = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                    Identifier.fromNamespaceAndPath("crazypc", "chests/" + name)));
            h.assertTrue(lt != LootTable.EMPTY, "Beutetabelle fehlt: " + name);
        }
        h.succeed();
    }
}
