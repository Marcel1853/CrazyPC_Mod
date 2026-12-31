package de.marcel1853.crazypc.suit;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client → Server: eine Taste der Rüstung. value: Nummer der Programmtaste (negativ beim Loslassen) oder des Moduls. */
public record SuitActionPayload(int action, int value) implements CustomPacketPayload {
    public static final int VISOR = 0, PROGRAM = 1, KEY = 2, MODULE = 3;
    /** So viele Tasten kann ein Programm benutzen. */
    public static final int KEYS = 6;
    public static final Type<SuitActionPayload> TYPE = new Type<>(Suit.id("suit_action"));
    public static final StreamCodec<ByteBuf, SuitActionPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, SuitActionPayload::action,
            ByteBufCodecs.VAR_INT, SuitActionPayload::value, SuitActionPayload::new);

    public static void handle(SuitActionPayload p, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;
        if (p.action == VISOR) SuitPower.toggleVisor(player);
        if (p.action == MODULE && p.value >= 0 && p.value < SuitModule.ALL.length) SuitModules.key(player, SuitModule.ALL[p.value]);
        SuitSession s = SuitSession.of(player);
        if (s == null) return;
        if (p.action == PROGRAM) s.toggle();
        else if (p.action == KEY && p.value != 0 && Math.abs(p.value) <= KEYS) s.key(Math.abs(p.value), p.value > 0);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
