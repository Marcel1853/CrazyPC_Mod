package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Server → Client: Ausgaben des Roboters für das offene Fenster. screen ist leer, solange die Logs nicht aufgeklappt sind. */
public record RobotLogPayload(int menu, List<String> tabs, int shown, byte[] screen, String last, int color) implements CustomPacketPayload {
    public static final Type<RobotLogPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "robot_log"));
    public static final StreamCodec<ByteBuf, RobotLogPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RobotLogPayload::menu,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), RobotLogPayload::tabs,
            ByteBufCodecs.VAR_INT, RobotLogPayload::shown,
            ByteBufCodecs.BYTE_ARRAY, RobotLogPayload::screen,
            ByteBufCodecs.STRING_UTF8, RobotLogPayload::last,
            ByteBufCodecs.VAR_INT, RobotLogPayload::color,
            RobotLogPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
