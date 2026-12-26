package de.marcel1853.crazypc.enet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Welches Item zu welcher Welt gehört (Ziel und Treibstoff des Ender-Senders), aus Datenpaketen: {@code data/<ns>/crazypc/enet_fuel/*.json}.
 * <pre>{"dimension": "minecraft:the_nether", "item": "minecraft:blaze_rod", "count": 1, "messages": 16}</pre>
 * {@code count} Stück reichen für {@code messages} Nachrichten, {@code count} 0 = wird nicht verbraucht. Jedes Item steht für
 * genau eine Welt. Der Dimensionssplitter geht für jede Welt; wie weit er reicht, legt {@code "dimension": "*"} fest.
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
            return count == 0;
        }
    }

    /** Sorte Treibstoff: ein Item, beim Dimensionssplitter dazu seine Welt. */
    public record Kind(Item item, @Nullable ResourceKey<Level> bound) {
        public ItemStack stack(int count) {
            ItemStack s = new ItemStack(item, count);
            if (bound != null) s.set(ModComponents.DIMENSION.get(), bound);
            return s;
        }
    }

    private static final String ANY = "*";
    private static final Rule SHARD = new Rule(ANY, Items.AIR, 1, 16);
    private static volatile Map<Item, Rule> rules = defaults();
    private static volatile Rule shard = SHARD;

    private EnetFuel() {
        super(Rule.CODEC, FileToIdConverter.json("crazypc/enet_fuel"));
    }

    public static void register(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "enet_fuel"), new EnetFuel());
    }

    /** Bis die Datenpakete geladen sind, und auf Clients, die mit einem Server verbunden sind. */
    private static Map<Item, Rule> defaults() {
        Map<Item, Rule> m = new HashMap<>();
        m.put(Items.BLAZE_ROD, new Rule("minecraft:the_nether", Items.BLAZE_ROD, 1, 16));
        m.put(Items.ENDER_PEARL, new Rule("minecraft:the_end", Items.ENDER_PEARL, 1, 16));
        m.put(Items.GRASS_BLOCK, new Rule("minecraft:overworld", Items.GRASS_BLOCK, 1, 16));
        return m;
    }

    /** Steht ein Item in mehreren Dateien, gewinnt ein fremdes Datenpaket vor CrazyPC, sonst der spätere Name. */
    @Override
    protected void apply(Map<Identifier, Rule> loaded, ResourceManager manager, ProfilerFiller profiler) {
        Map<Item, Rule> m = new LinkedHashMap<>();
        Rule any = SHARD;
        List<Identifier> order = loaded.keySet().stream().sorted(Comparator.comparing((Identifier id) -> !id.getNamespace().equals(CrazyPC.MODID))
                .thenComparing(Identifier::toString)).toList();
        for (Identifier id : order) {
            Rule r = loaded.get(id);
            if (r.dimension().equals(ANY)) {
                if (r.item() == ModItems.DIMENSION_SHARD.get()) any = r;
                else CrazyPC.LOGGER.warn("enet_fuel {}: \"*\" gilt nur noch für crazypc:dimension_shard und wird übergangen", id);
                continue;
            }
            if (r.item() == Items.AIR || Identifier.tryParse(r.dimension()) == null) continue;
            Rule old = m.put(r.item(), r);
            if (old != null && !old.dimension().equals(r.dimension())) {
                CrazyPC.LOGGER.warn("enet_fuel {}: {} steht jetzt für {} statt für {}", id, r.item(), r.dimension(), old.dimension());
            }
        }
        rules = m;
        shard = any;
    }

    /** Sorte dieses Stapels oder null, wenn er für keine Welt steht (auch: Splitter ohne Welt). */
    public static @Nullable Kind kind(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.is(ModItems.DIMENSION_SHARD.get())) {
            ResourceKey<Level> dim = stack.get(ModComponents.DIMENSION.get());
            return dim == null ? null : new Kind(stack.getItem(), dim);
        }
        return rules.containsKey(stack.getItem()) ? new Kind(stack.getItem(), null) : null;
    }

    /** Welt, für die diese Sorte steht; null, wenn es die Regel nicht mehr gibt. */
    public static @Nullable ResourceKey<Level> target(Kind k) {
        if (k.bound() != null) return k.bound();
        Rule r = rules.get(k.item());
        return r == null ? null : DimensionNames.key(r.dimension());
    }

    static Rule rule(Kind k) {
        return k.bound() != null ? shard : rules.getOrDefault(k.item(), SHARD);
    }
}
