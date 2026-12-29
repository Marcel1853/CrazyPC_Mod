package de.marcel1853.crazypc.train;

import com.mojang.serialization.MapCodec;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.config.CrazyConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.Set;

/**
 * Elektrische Züge sind Beta und lassen sich in den Einstellungen abschalten. Aus heißt: keine Rezepte, nirgends aufgelistet,
 * nichts Neues aufstellen, vorhandene Züge bleiben stehen. Gelöscht wird nichts.
 */
public final class TrainSwitch {
    /** Alles, was nur für die Züge da ist. */
    public static final Set<String> ITEMS = Set.of("locomotive", "auto_locomotive", "wagon", "coupler", "train_control", "station_rail", "electric_rail",
            "fast_rail", "cart_loader", "cart_unloader", "electromagnet", "electric_motor", "current_collector");

    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS = DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, CrazyPC.MODID);
    private static final int CHECK = 20;

    /** Mit diesem Stand wurden die Rezepte zuletzt geladen; beim Weltstart sind die Einstellungen da noch nicht gelesen. */
    private static volatile boolean loaded = true;
    private static boolean differs;

    private TrainSwitch() {
    }

    /** Bedingung „crazypc:trains_enabled“ in Rezepten und Erfolgen. */
    public record Condition() implements ICondition {
        public static final MapCodec<Condition> CODEC = MapCodec.unit(new Condition());

        @Override
        public boolean test(IContext context) {
            return loaded = on();
        }

        @Override
        public MapCodec<? extends ICondition> codec() {
            return CODEC;
        }
    }

    static {
        CONDITIONS.register("trains_enabled", () -> Condition.CODEC);
    }

    public static void register(IEventBus bus) {
        CONDITIONS.register(bus);
        NeoForge.EVENT_BUS.addListener(TrainSwitch::tick);
        NeoForge.EVENT_BUS.addListener(TrainSwitch::onBlock);
        NeoForge.EVENT_BUS.addListener(TrainSwitch::onItem);
        NeoForge.EVENT_BUS.addListener(TrainSwitch::tooltip);
    }

    public static boolean on() {
        return CrazyConfig.trainsEnabled();
    }

    public static boolean isTrainItem(ItemStack s) {
        var id = BuiltInRegistries.ITEM.getKey(s.getItem());
        return id.getNamespace().equals(CrazyPC.MODID) && ITEMS.contains(id.getPath());
    }

    /** Umgeschaltet: Rezepte neu laden. Erst beim zweiten Blick, dann haben auch alle Spieler die neue Einstellung. */
    private static void tick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % CHECK != 0) return;
        boolean before = differs;
        differs = on() != loaded;
        if (!differs || !before) return;
        differs = false;
        loaded = on();
        server.reloadResources(server.getPackRepository().getSelectedIds()).exceptionally(t -> {
            CrazyPC.LOGGER.warn("Rezepte nach dem Umschalten der Züge nicht neu geladen", t);
            return null;
        });
    }

    private static void onBlock(PlayerInteractEvent.RightClickBlock e) {
        if (on() || !isTrainItem(e.getItemStack())) return;
        e.setUseItem(TriState.FALSE);   // Kisten und Knöpfe gehen weiter auf
        say(e.getEntity());
    }

    private static void onItem(PlayerInteractEvent.RightClickItem e) {
        if (on() || !isTrainItem(e.getItemStack())) return;
        e.setCanceled(true);
        say(e.getEntity());
    }

    static void say(Player p) {
        if (p instanceof ServerPlayer sp) sp.displayClientMessage(Component.translatable("message.crazypc.trains_off"), true);
    }

    private static void tooltip(ItemTooltipEvent e) {
        if (!isTrainItem(e.getItemStack())) return;
        e.getToolTip().add(Component.translatable(on() ? "tooltip.crazypc.beta" : "message.crazypc.trains_off").withStyle(on() ? ChatFormatting.GOLD : ChatFormatting.RED));
    }
}
