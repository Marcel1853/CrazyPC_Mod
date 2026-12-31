package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.plan.PlanDownloads;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server → Client: Stück index eines Bauplans. total = Größe der ganzen Datei, 0 = den Plan gibt es nicht mehr. */
public record PlanPartPayload(String id, int index, int total, byte[] data) implements CustomPacketPayload {
    public static final Type<PlanPartPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "plan_part"));
    public static final StreamCodec<ByteBuf, PlanPartPayload> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(32), PlanPartPayload::id,
            ByteBufCodecs.VAR_INT, PlanPartPayload::index, ByteBufCodecs.VAR_INT, PlanPartPayload::total,
            ByteBufCodecs.byteArray(PlanDownloads.PART), PlanPartPayload::data, PlanPartPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
