package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server → Client: Radio oder Box an pos spielt das Lied key ab Stelle offsetMs (key leer = Stille; bass 1–3 = Subwoofer; tone = Klangregler). */
public record RadioPayload(BlockPos pos, String key, String title, long offsetMs, int bass, int tone) implements CustomPacketPayload {
    public static final Type<RadioPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "music_radio"));
    public static final StreamCodec<ByteBuf, RadioPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RadioPayload::pos,
            ByteBufCodecs.stringUtf8(64), RadioPayload::key,
            ByteBufCodecs.stringUtf8(128), RadioPayload::title,
            ByteBufCodecs.VAR_LONG, RadioPayload::offsetMs,
            ByteBufCodecs.VAR_INT, RadioPayload::bass,
            ByteBufCodecs.VAR_INT, RadioPayload::tone,
            RadioPayload::new);

    public static RadioPayload stop(BlockPos pos) {
        return new RadioPayload(pos, "", "", 0, 0, 0);
    }

    /** Nur die Klangregler ändern ({@link #offsetMs} -1), das Lied läuft weiter. */
    public static RadioPayload tone(BlockPos pos, int tone) {
        return new RadioPayload(pos, "", "", -1, 0, tone);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
