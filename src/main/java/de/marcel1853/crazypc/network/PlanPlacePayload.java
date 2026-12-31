package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.plan.BuildPlanItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client → Server: Bauplan in der Hand festsetzen, verschieben, drehen oder wieder lösen. */
public record PlanPlacePayload(boolean offhand, boolean fixed, BlockPos at, int turn) implements CustomPacketPayload {
    public static final Type<PlanPlacePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "plan_place"));
    public static final StreamCodec<ByteBuf, PlanPlacePayload> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, PlanPlacePayload::offhand,
            ByteBufCodecs.BOOL, PlanPlacePayload::fixed, BlockPos.STREAM_CODEC, PlanPlacePayload::at, ByteBufCodecs.VAR_INT, PlanPlacePayload::turn, PlanPlacePayload::new);

    static void handle(PlanPlacePayload p, IPayloadContext ctx) {
        BuildPlanItem.place(ctx.player(), p.offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, p.fixed ? p.at : null, p.turn);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
