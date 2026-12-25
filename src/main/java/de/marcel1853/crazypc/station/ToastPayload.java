package de.marcel1853.crazypc.station;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server → Client: kleine Einblendung oben rechts vom Chat-Gerät. */
public record ToastPayload(String title, String text) implements CustomPacketPayload {
    public static final Type<ToastPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "toast"));
    public static final StreamCodec<ByteBuf, ToastPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(ChatStation.MAX_TITLE * 2), ToastPayload::title, ByteBufCodecs.stringUtf8(ChatStation.MAX_TEXT), ToastPayload::text, ToastPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
