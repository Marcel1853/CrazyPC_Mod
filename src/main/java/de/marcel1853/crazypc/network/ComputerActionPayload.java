package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client → Server: Eingabe am Terminal (Taste, Zeichen, Maus, Ein/Aus …). */
public record ComputerActionPayload(BlockPos pos, int slot, int action, int a, int b, int c, String text) implements CustomPacketPayload {
    public static final int KEY = 0, KEY_UP = 1, CHAR = 2, PASTE = 3, TERMINATE = 4, REBOOT = 5, SHUTDOWN = 6,
            TURN_ON = 7, CLOSE = 8, MOUSE_CLICK = 9, MOUSE_UP = 10, MOUSE_SCROLL = 11, MOUSE_DRAG = 12, RUN = 13;

    public static final Type<ComputerActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "computer_action"));
    public static final StreamCodec<ByteBuf, ComputerActionPayload> CODEC = de.marcel1853.crazypc.port.PortCodecs.composite(
            BlockPos.STREAM_CODEC, ComputerActionPayload::pos,
            ByteBufCodecs.VAR_INT, ComputerActionPayload::slot,
            ByteBufCodecs.VAR_INT, ComputerActionPayload::action,
            ByteBufCodecs.VAR_INT, ComputerActionPayload::a,
            ByteBufCodecs.VAR_INT, ComputerActionPayload::b,
            ByteBufCodecs.VAR_INT, ComputerActionPayload::c,
            ByteBufCodecs.stringUtf8(4096), ComputerActionPayload::text,
            ComputerActionPayload::new);

    public static ComputerActionPayload simple(BlockPos pos, int slot, int action) {
        return new ComputerActionPayload(pos, slot, action, 0, 0, 0, "");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
