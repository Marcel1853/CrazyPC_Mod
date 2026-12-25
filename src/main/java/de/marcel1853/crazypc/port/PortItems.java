package de.marcel1853.crazypc.port;

import net.minecraft.core.Holder;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Function;
import java.util.function.UnaryOperator;

/** Anmeldung von Items mit Eigenschaften als Funktion, wie in neueren NeoForge-Versionen. */
public final class PortItems extends DeferredRegister.Items {
    public PortItems(String modid) {
        super(modid);
    }

    public <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, ? extends I> make, UnaryOperator<Item.Properties> props) {
        return register(name, () -> make.apply(props.apply(new Item.Properties())));
    }

    public DeferredItem<BlockItem> registerSimpleBlockItem(Holder<Block> block, UnaryOperator<Item.Properties> props) {
        return register(block.unwrapKey().orElseThrow().location().getPath(), () -> new BlockItem(block.value(), props.apply(new Item.Properties())));
    }
}
