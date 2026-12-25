package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server → Client: ein Stück einer Musikdatei (index von total). */
public record TrackDataPayload(String key, int index, int total, byte[] data) implements CustomPacketPayload {
    public static final Type<TrackDataPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "track_data"));
    public static final StreamCodec<ByteBuf, TrackDataPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), TrackDataPayload::key,
            ByteBufCodecs.VAR_INT, TrackDataPayload::index,
            ByteBufCodecs.VAR_INT, TrackDataPayload::total,
            ByteBufCodecs.byteArray(300 * 1024), TrackDataPayload::data,
            TrackDataPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
