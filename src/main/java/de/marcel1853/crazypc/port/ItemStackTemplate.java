package de.marcel1853.crazypc.port;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/** Unveränderliche Vorlage für einen Stapel. */
public record ItemStackTemplate(ItemStack stack) {
    public static final Codec<ItemStackTemplate> CODEC = ItemStack.STRICT_CODEC.xmap(ItemStackTemplate::new, ItemStackTemplate::stack);
    public static final StreamCodec<RegistryFriendlyByteBuf, ItemStackTemplate> STREAM_CODEC = ItemStack.STREAM_CODEC.map(ItemStackTemplate::new, ItemStackTemplate::stack);

    public ItemStack create() {
        return stack.copy();
    }
}
