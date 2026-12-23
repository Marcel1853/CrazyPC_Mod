package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.MonitorTouch;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client → Server: Ziehen, Loslassen oder Scrollen auf einem erweiterten Monitor (Aktionen in {@link MonitorTouch}). */
public record MonitorInputPayload(BlockPos pos, Vec3 hit, int action, int amount) implements CustomPacketPayload {
    public static final Type<MonitorInputPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "monitor_input"));
    public static final StreamCodec<ByteBuf, MonitorInputPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, MonitorInputPayload::pos,
            Vec3.STREAM_CODEC, MonitorInputPayload::hit,
            ByteBufCodecs.VAR_INT, MonitorInputPayload::action,
            ByteBufCodecs.VAR_INT, MonitorInputPayload::amount,
            MonitorInputPayload::new);

    static void handle(MonitorInputPayload p, IPayloadContext ctx) {
        if (ctx.player() instanceof ServerPlayer sp) MonitorTouch.input(sp.level(), sp, p.pos(), p.hit(), p.action(), p.amount());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
