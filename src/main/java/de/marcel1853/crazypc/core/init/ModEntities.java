package de.marcel1853.crazypc.core.init;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.print.Poster;
import de.marcel1853.crazypc.train.Locomotive;
import de.marcel1853.crazypc.train.Wagon;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Lok, Poster an der Wand und die Kennung, unter der ihr Text auf der Karte gezeichnet wird. */
public final class ModEntities {
    private ModEntities() {
    }

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, CrazyPC.MODID);
    private static final DeferredRegister<MapDecorationType> DECORATIONS = DeferredRegister.create(Registries.MAP_DECORATION_TYPE, CrazyPC.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Poster>> POSTER = ENTITIES.register("poster", id -> EntityType.Builder.<Poster>of(Poster::new, MobCategory.MISC)
            .noLootTable().sized(0.5f, 0.5f).eyeHeight(0).clientTrackingRange(10).updateInterval(Integer.MAX_VALUE).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredHolder<EntityType<?>, EntityType<Locomotive>> LOCOMOTIVE = ENTITIES.register("locomotive", id -> EntityType.Builder.<Locomotive>of(Locomotive::new, MobCategory.MISC)
            .noLootTable().sized(0.98f, 0.9f).passengerAttachments(0.45f).clientTrackingRange(10).updateInterval(3).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<Locomotive>> AUTO_LOCOMOTIVE = ENTITIES.register("auto_locomotive", id -> EntityType.Builder.<Locomotive>of(Locomotive::new, MobCategory.MISC)
            .noLootTable().sized(0.98f, 0.8f).clientTrackingRange(10).updateInterval(3).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredHolder<EntityType<?>, EntityType<Wagon>> WAGON = ENTITIES.register("wagon", id -> EntityType.Builder.<Wagon>of(Wagon::new, MobCategory.MISC)
            .noLootTable().sized(0.98f, 0.9f).passengerAttachments(0.45f).clientTrackingRange(10).updateInterval(3).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredHolder<MapDecorationType, MapDecorationType> PRINT_TEXT = DECORATIONS.register("print_text",
            () -> new MapDecorationType(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "print_text"), true, false));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        DECORATIONS.register(bus);
    }
}
