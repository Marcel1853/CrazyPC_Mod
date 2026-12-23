package de.marcel1853.crazypc.enet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.marcel1853.crazypc.CrazyPC;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Treibstoff des Ender-Senders je Zieldimension, aus Datenpaketen: {@code data/<ns>/crazypc/enet_fuel/*.json}.
 * <pre>{"dimension": "minecraft:the_nether", "item": "minecraft:blaze_rod", "count": 1, "messages": 16}</pre>
 * {@code count} Stück reichen für {@code messages} Nachrichten. {@code "dimension": "*"} gilt für alle
 * Dimensionen ohne eigene Regel; {@code count} 0 = kostenlos.
 */
public final class EnetFuel extends SimpleJsonResourceReloadListener<EnetFuel.Rule> {
    public record Rule(String dimension, Item item, int count, int messages) {
        static final Codec<Rule> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("dimension").forGetter(Rule::dimension),
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Rule::item),
                Codec.intRange(0, 64).optionalFieldOf("count", 1).forGetter(Rule::count),
                Codec.intRange(1, 10_000).optionalFieldOf("messages", 16).forGetter(Rule::messages)
        ).apply(i, Rule::new));

        public boolean free() {
            return count == 0 || item == Items.AIR;
        }
    }

    /** Falls kein Datenpaket etwas festlegt. */
    private static final Rule FALLBACK = new Rule("*", Items.ENDER_PEARL, 1, 8);
    private static volatile Map<String, Rule> rules = defaults();

    private EnetFuel() {
        super(Rule.CODEC, FileToIdConverter.json("crazypc/enet_fuel"));
    }

    public static void register(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "enet_fuel"), new EnetFuel());
    }

    private static Map<String, Rule> defaults() {
        Map<String, Rule> m = new HashMap<>();
        m.put("minecraft:the_nether", new Rule("minecraft:the_nether", Items.BLAZE_ROD, 1, 16));
        m.put("minecraft:the_end", new Rule("minecraft:the_end", Items.ENDER_PEARL, 1, 16));
        m.put("*", FALLBACK);
        return m;
    }

    @Override
    protected void apply(Map<Identifier, Rule> loaded, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Rule> m = defaults();
        for (Rule r : loaded.values()) m.put(r.dimension(), r);
        rules = m;
    }

    public static Rule rule(ResourceKey<Level> dim) {
        Map<String, Rule> m = rules;
        Rule r = m.get(dim.identifier().toString());
        return r != null ? r : m.getOrDefault("*", FALLBACK);
    }

    /** Taugt das Item für irgendeine Dimension als Treibstoff? */
    public static boolean isFuel(Item item) {
        for (Rule r : rules.values()) if (!r.free() && r.item() == item) return true;
        return false;
    }
}
