package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server → Client: Bildschirminhalt eines Monitors. */
public record MonitorPayload(BlockPos pos, byte[] term) implements CustomPacketPayload {
    public static final Type<MonitorPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "monitor"));
    public static final StreamCodec<ByteBuf, MonitorPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, MonitorPayload::pos,
            ByteBufCodecs.BYTE_ARRAY, MonitorPayload::term,
            MonitorPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
