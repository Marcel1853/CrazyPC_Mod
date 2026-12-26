package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Server → Client: Die Membranen dieser Boxen bewegen sich zum Lied. id = Musikquelle (ersetzt deren vorige Angabe),
 * strength = Hub je Box 0–100, beats = {@link de.marcel1853.crazypc.music.BeatMap} (leer = unverändert). Ohne Boxen: Stillstand.
 */
public record BoxMotionPayload(int id, List<BlockPos> boxes, byte[] strength, long offsetMs, byte[] beats) implements CustomPacketPayload {
    public static final int MAX_BOXES = 1024;
    public static final Type<BoxMotionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "box_motion"));
    public static final StreamCodec<ByteBuf, BoxMotionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BoxMotionPayload::id,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_BOXES)), BoxMotionPayload::boxes,
            ByteBufCodecs.byteArray(MAX_BOXES), BoxMotionPayload::strength,
            ByteBufCodecs.VAR_LONG, BoxMotionPayload::offsetMs,
            ByteBufCodecs.byteArray(de.marcel1853.crazypc.music.BeatMap.MAX_MAP), BoxMotionPayload::beats,
            BoxMotionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
