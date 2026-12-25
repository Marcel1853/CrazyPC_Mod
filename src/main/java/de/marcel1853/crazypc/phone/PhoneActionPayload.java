package de.marcel1853.crazypc.phone;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client → Server: Eingabe im offenen Fenster eines Telefons. */
public record PhoneActionPayload(int action, int number, String text) implements CustomPacketPayload {
    public static final int MAX_TEXT = Phone.MAX_TEXT;
    public static final int DIAL = 0, ACCEPT = 1, HANG_UP = 2, SAY = 3, QUIET = 4;

    public static final Type<PhoneActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "phone_action"));
    public static final StreamCodec<ByteBuf, PhoneActionPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, PhoneActionPayload::action,
            ByteBufCodecs.VAR_INT, PhoneActionPayload::number, ByteBufCodecs.stringUtf8(Phone.MAX_TEXT), PhoneActionPayload::text, PhoneActionPayload::new);

    public static void handle(PhoneActionPayload p, IPayloadContext ctx) {
        if (ctx.player() instanceof ServerPlayer sp) apply(sp, p);
    }

    public static void apply(ServerPlayer sp, PhoneActionPayload p) {
        if (!(sp.containerMenu instanceof PhoneMenu menu) || !menu.stillValid(sp) || !(sp.level().getBlockEntity(menu.pos) instanceof Phone be)) return;
        boolean holding = sp.getUUID().equals(be.user());
        switch (p.action()) {
            case DIAL -> be.dial(p.number(), sp);
            case ACCEPT -> be.accept(sp);
            // Ein fremdes Gespräch beendet nur, wer spricht oder wem das Telefon gehört
            case HANG_UP -> {
                if (holding || be.state() == Phone.RINGING || PhoneStatePayload.manages(sp, be)) be.hangUp();
            }
            case SAY -> {
                if (holding) be.say(p.text(), sp.getScoreboardName());
            }
            case QUIET -> {
                if (PhoneStatePayload.manages(sp, be)) be.toggleQuiet();
            }
            default -> {
            }
        }
        menu.refresh();
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
