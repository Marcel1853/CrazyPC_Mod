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
 * Server → Client: Bildschirminhalt und Werte eines Computers (slot: -1 = Computerblock, 0–3 = Einschub im Server-Rack).
 * stats = [Zustand, Temperatur·10, CPU‰, RAM‰, Energie, Kapazität, Verbrauch·10, Hitze an, Energie an, Oberflächen, Hochfahren‰+1 (0 = fertig), nur ansehen]
 */
public record TerminalPayload(BlockPos pos, int slot, boolean open, byte[] term, List<Integer> stats, String label) implements CustomPacketPayload {
    public static final Type<TerminalPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "terminal"));
    public static final StreamCodec<ByteBuf, TerminalPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, TerminalPayload::pos,
            ByteBufCodecs.VAR_INT, TerminalPayload::slot,
            ByteBufCodecs.BOOL, TerminalPayload::open,
            ByteBufCodecs.BYTE_ARRAY, TerminalPayload::term,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), TerminalPayload::stats,
            ByteBufCodecs.STRING_UTF8, TerminalPayload::label,
            TerminalPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
