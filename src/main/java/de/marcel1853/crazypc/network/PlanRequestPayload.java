package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.plan.PlanDownloads;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client → Server: Bitte um Stück index des Bauplans in der Hand. Antwort: {@link PlanPartPayload}. */
public record PlanRequestPayload(String id, int index) implements CustomPacketPayload {
    public static final Type<PlanRequestPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "plan_request"));
    public static final StreamCodec<ByteBuf, PlanRequestPayload> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(32), PlanRequestPayload::id,
            ByteBufCodecs.VAR_INT, PlanRequestPayload::index, PlanRequestPayload::new);

    static void handle(PlanRequestPayload p, IPayloadContext ctx) {
        if (ctx.player() instanceof ServerPlayer player) PlanDownloads.request(player, p.id, p.index);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
