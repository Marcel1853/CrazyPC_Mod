package de.marcel1853.crazypc.gametest;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import de.marcel1853.crazypc.CrazyPC;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.model.BlockStateModelLoader;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceMetadata;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.InactiveProfiler;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.NamedRenderTypeManager;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.geometry.GeometryLoaderManager;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/** ./gradlew runData: baut alle Modelle der Mod wie der Client, aber ohne Fenster, und meldet, was fehlt. */
@EventBusSubscriber(modid = CrazyPC.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
final class ModelCheck {
    private ModelCheck() {
    }

    /** Bild ohne Atlas. */
    private static final class Sprite extends TextureAtlasSprite {
        Sprite(ResourceLocation id, NativeImage img) {
            super(id, new SpriteContents(id, new FrameSize(img.getWidth(), img.getWidth()), img, ResourceMetadata.EMPTY), img.getWidth(), img.getHeight(), 0, 0);
        }
    }

    /** Nur die eigenen Lader anmelden: die von NeoForge brauchen ein laufendes Spiel. */
    private static void loaders(ModContainer mod) throws ReflectiveOperationException {
        Map<ResourceLocation, IGeometryLoader<?>> all = new HashMap<>();
        var make = ModelEvent.RegisterGeometryLoaders.class.getDeclaredConstructor(Map.class);
        make.setAccessible(true);
        mod.getEventBus().post(make.newInstance(all));
        var field = GeometryLoaderManager.class.getDeclaredField("LOADERS");
        field.setAccessible(true);
        field.set(null, ImmutableMap.copyOf(all));
    }

    /** Jede Klasse der Mod einmal laden: findet Fehler, die sonst erst beim Öffnen eines Fensters oder beim ersten Tastendruck auffallen. */
    private static void classes(ModContainer mod) throws java.io.IOException {
        var root = mod.getModInfo().getOwningFile().getFile().findResource("de/marcel1853/crazypc");
        int ok = 0, bad = 0;
        List<java.nio.file.Path> all;
        try (var walk = java.nio.file.Files.walk(root)) {
            all = walk.filter(p -> p.toString().endsWith(".class")).toList();
        }
        for (var p : all) {
            String rel = root.relativize(p).toString().replace('/', '.');
            if (rel.startsWith("compat.") || rel.startsWith("music.voice.") || rel.startsWith("gametest.")) continue;   // andere Mods fehlen hier
            try {
                Class.forName("de.marcel1853.crazypc." + rel.substring(0, rel.length() - 6), true, ModelCheck.class.getClassLoader());
                ok++;
            } catch (Throwable x) {
                bad++;
                CrazyPC.LOGGER.error("Klasse {} lädt nicht", rel, x);
            }
        }
        for (int[] k : new int[][]{{InputConstants.KEY_A, 65}, {InputConstants.KEY_RETURN, 257}, {InputConstants.KEY_F1, 290}, {InputConstants.KEY_LSHIFT, 340}})
            if (de.marcel1853.crazypc.client.KeyCodes.toComputer(k[0]) != k[1]) bad++;
        CrazyPC.LOGGER.info("Klassenprüfung: {} geladen, {} Fehler", ok, bad);
    }

    @SubscribeEvent
    static void check(GatherDataEvent event) throws Exception {
        classes(event.getModContainer());
        var files = event.getResourceManager(PackType.CLIENT_RESOURCES);
        loaders(event.getModContainer());
        NamedRenderTypeManager.init();
        Map<ResourceLocation, BlockModel> models = new HashMap<>();
        for (var e : ModelBakery.MODEL_LISTER.listMatchingResources(files).entrySet())
            try (var in = e.getValue().openAsReader()) {
                models.put(e.getKey(), BlockModel.fromStream(in));
            } catch (Exception x) {
                CrazyPC.LOGGER.error("Modell {} ist nicht lesbar", e.getKey(), x);
            }
        Map<ResourceLocation, List<BlockStateModelLoader.LoadedJson>> states = new HashMap<>();
        for (var e : BlockStateModelLoader.BLOCKSTATE_LISTER.listMatchingResourceStacks(files).entrySet()) {
            var in = e.getValue().getLast();
            try (var r = in.openAsReader()) {
                states.put(e.getKey(), List.of(new BlockStateModelLoader.LoadedJson(in.sourcePackId(), JsonParser.parseReader(r))));
            }
        }
        var missing = new TreeSet<String>();
        Map<ResourceLocation, TextureAtlasSprite> sprites = new HashMap<>();
        ModelBakery bakery = new ModelBakery(new BlockColors(), InactiveProfiler.INSTANCE, models, states);
        bakery.bakeModels((model, m) -> sprites.computeIfAbsent(m.texture(), id -> {
            try {
                var res = files.getResource(id.withPath(p -> "textures/" + p + ".png"));
                if (res.isPresent()) try (var in = res.get().open()) {
                    return new Sprite(id, NativeImage.read(in));
                }
            } catch (Exception x) {
                CrazyPC.LOGGER.error("Bild {} ist nicht lesbar", id, x);
            }
            if (model.id().getNamespace().equals(CrazyPC.MODID)) missing.add(id + " in " + model);
            return new Sprite(MissingTextureAtlasSprite.getLocation(), new NativeImage(16, 16, true));
        }));
        var baked = bakery.getBakedTopLevelModels();
        var none = baked.get(ModelBakery.MISSING_MODEL_VARIANT);
        int own = 0, quads = 0;
        for (var e : baked.entrySet()) {
            if (!e.getKey().id().getNamespace().equals(CrazyPC.MODID)) continue;
            own++;
            if (e.getValue() == none) missing.add("Modell fehlt: " + e.getKey());
            RandomSource random = RandomSource.create(1);
            for (int i = -1; i < 6; i++)
                for (BakedQuad ignored : e.getValue().getQuads(null, i < 0 ? null : Direction.from3DDataValue(i), random, ModelData.EMPTY, null)) quads++;
        }
        for (var b : BuiltInRegistries.BLOCK)
            if (BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals(CrazyPC.MODID))
                for (var state : b.getStateDefinition().getPossibleStates())
                    if (!baked.containsKey(BlockModelShaper.stateToModelLocation(state))) missing.add("Block ohne Modell: " + state);
        for (var id : BuiltInRegistries.ITEM.keySet())
            if (id.getNamespace().equals(CrazyPC.MODID) && !baked.containsKey(ModelResourceLocation.inventory(id))) missing.add("Gegenstand ohne Modell: " + id);
        CrazyPC.LOGGER.info("Modellprüfung: {} Modelle mit {} Flächen, {} Mängel {}", own, quads, missing.size(), missing.stream().limit(40).toList());
    }
}
