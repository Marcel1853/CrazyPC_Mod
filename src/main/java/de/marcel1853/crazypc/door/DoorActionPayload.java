package de.marcel1853.crazypc.door;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client → Server: Eingabe im offenen Fenster eines Türschlosses. Welches gemeint ist, weiß der Server selbst. */
public record DoorActionPayload(int action, int value, String text) implements CustomPacketPayload {
    /** CODE darf jeder, alles andere nur, wer das Schloss verwaltet. */
    public static final int CODE = 0, NEW_CODE = 1, TIME = 2, GUESTS = 3, REMOVE = 4, OPEN = 5, COUPLE = 6;

    public static final Type<DoorActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "door_action"));
    public static final StreamCodec<ByteBuf, DoorActionPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, DoorActionPayload::action,
            ByteBufCodecs.VAR_INT, DoorActionPayload::value, ByteBufCodecs.stringUtf8(Keypad.MAX), DoorActionPayload::text, DoorActionPayload::new);

    public static void handle(DoorActionPayload p, IPayloadContext ctx) {
        if (ctx.player() instanceof ServerPlayer sp) apply(sp, p);
    }

    public static void apply(ServerPlayer sp, DoorActionPayload p) {
        if (!(sp.containerMenu instanceof DoorMenu menu) || !menu.stillValid(sp) || !(sp.level().getBlockEntity(menu.pos) instanceof DoorLock be)) return;
        if (p.action() == CODE) {
            if (be instanceof Keypad k) {
                k.enter(sp, p.text());
                menu.typed = true;
            }
        } else if (be.manages(sp)) {
            switch (p.action()) {
                case NEW_CODE -> {
                    if (be instanceof Keypad k) k.setCode(p.text());
                }
                case TIME -> be.setSeconds(p.value());
                case GUESTS -> be.toggleGuests();
                case COUPLE -> be.recouple();
                case REMOVE -> {
                    if (be instanceof CardReader r) r.remove(p.value());
                }
                case OPEN -> be.open(Math.max(1, be.seconds()));
                default -> {
                }
            }
        }
        menu.refresh();
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
