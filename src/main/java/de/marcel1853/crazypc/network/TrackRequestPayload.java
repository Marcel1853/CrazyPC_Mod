package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.music.TrackServer;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client → Server: „Schick mir die Musikdatei mit diesem Schlüssel“ (der Client hat sie noch nicht). */
public record TrackRequestPayload(String key) implements CustomPacketPayload {
    public static final Type<TrackRequestPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "track_request"));
    public static final StreamCodec<ByteBuf, TrackRequestPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), TrackRequestPayload::key, TrackRequestPayload::new);

    static void handle(TrackRequestPayload p, IPayloadContext ctx) {
        if (ctx.player() instanceof ServerPlayer sp) TrackServer.request(sp, p.key());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
