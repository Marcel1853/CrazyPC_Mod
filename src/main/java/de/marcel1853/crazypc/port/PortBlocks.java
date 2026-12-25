package de.marcel1853.crazypc.port;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Function;
import java.util.function.UnaryOperator;

/** Anmeldung von Blöcken mit Eigenschaften als Funktion, wie in neueren NeoForge-Versionen. */
public final class PortBlocks extends DeferredRegister.Blocks {
    public PortBlocks(String modid) {
        super(modid);
    }

    public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> make, UnaryOperator<BlockBehaviour.Properties> props) {
        return register(name, () -> make.apply(props.apply(BlockBehaviour.Properties.of())));
    }
}
