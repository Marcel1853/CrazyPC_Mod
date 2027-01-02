package de.marcel1853.crazypc.holo;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server → Client: neues Bild eines Hologramms ({@link HoloView}). */
public record HoloPayload(BlockPos pos, byte[] view) implements CustomPacketPayload {
    public static final Type<HoloPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "hologram"));
    public static final StreamCodec<ByteBuf, HoloPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, HoloPayload::pos,
            ByteBufCodecs.BYTE_ARRAY, HoloPayload::view, HoloPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
