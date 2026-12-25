package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server → Client: Tippmodus für den Computer an {@code pos} starten (Rechtsklick auf eine Tastatur). */
public record KeyboardPayload(BlockPos pos, int slot) implements CustomPacketPayload {
    public static final Type<KeyboardPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "keyboard"));
    public static final StreamCodec<ByteBuf, KeyboardPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, KeyboardPayload::pos,
            net.minecraft.network.codec.ByteBufCodecs.VAR_INT, KeyboardPayload::slot,
            KeyboardPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
