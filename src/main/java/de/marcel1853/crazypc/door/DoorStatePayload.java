package de.marcel1853.crazypc.door;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Server → Client: Stand eines Türschlosses. Der Code selbst wird nie verschickt, die Karten sieht nur der Besitzer. */
public record DoorStatePayload(int menu, int flags, int seconds, int waiting, List<Integer> computers, List<Card> cards, String last) implements CustomPacketPayload {
    public static final int KEYPAD = 1, MINE = 2, HAS_CODE = 4, OPEN = 8, DENIED = 16, GUESTS = 32, SECURITY = 64, ONLINE = 128;

    public record Card(int id, String name, String owner) {
        static final StreamCodec<ByteBuf, Card> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Card::id, ByteBufCodecs.STRING_UTF8, Card::name, ByteBufCodecs.STRING_UTF8, Card::owner, Card::new);
    }

    public static final Type<DoorStatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "door_state"));
    public static final StreamCodec<ByteBuf, DoorStatePayload> CODEC = de.marcel1853.crazypc.port.PortCodecs.composite(
            ByteBufCodecs.VAR_INT, DoorStatePayload::menu, ByteBufCodecs.VAR_INT, DoorStatePayload::flags, ByteBufCodecs.VAR_INT, DoorStatePayload::seconds,
            ByteBufCodecs.VAR_INT, DoorStatePayload::waiting,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(256)), DoorStatePayload::computers, Card.CODEC.apply(ByteBufCodecs.list(CardReader.MAX_CARDS)), DoorStatePayload::cards, ByteBufCodecs.STRING_UTF8, DoorStatePayload::last, DoorStatePayload::new);

    public boolean is(int flag) {
        return (flags & flag) != 0;
    }

    static DoorStatePayload of(ServerPlayer viewer, DoorLock be, int menu) {
        boolean mine = be.manages(viewer);
        Keypad pad = be instanceof Keypad k ? k : null;
        int f = (pad != null ? KEYPAD : 0) | (mine ? MINE : 0) | (pad != null && pad.hasCode() ? HAS_CODE : 0) | (be.isOpen() ? OPEN : 0) | (be.isDenied() ? DENIED : 0)
                | (be.guests() ? GUESTS : 0) | (be.hasSecurity() ? SECURITY : 0) | (be.online() ? ONLINE : 0);
        List<Card> cards = new ArrayList<>();
        if (mine && be instanceof CardReader r) r.cards().forEach((id, c) -> cards.add(new Card(id, c.name(), c.owner())));
        return new DoorStatePayload(menu, f, be.seconds(), pad == null ? 0 : pad.waiting(), mine ? be.computerIds().stream().limit(256).toList() : List.of(), cards, mine ? be.last() : "");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
