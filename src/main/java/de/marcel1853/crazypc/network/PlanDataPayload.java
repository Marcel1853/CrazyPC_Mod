package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.plan.PlanUploads;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client → Server: Stück index einer Bauplan-Datei. Gedruckt wird sie danach mit {@link FsRequestPayload#PRINT_PLAN}. */
public record PlanDataPayload(int index, byte[] data) implements CustomPacketPayload {
    public static final Type<PlanDataPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "plan_data"));
    public static final StreamCodec<ByteBuf, PlanDataPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, PlanDataPayload::index,
            ByteBufCodecs.byteArray(PlanUploads.CHUNK), PlanDataPayload::data, PlanDataPayload::new);

    static void handle(PlanDataPayload p, IPayloadContext ctx) {
        PlanUploads.receive(ctx.player().getUUID(), p.index(), p.data());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
