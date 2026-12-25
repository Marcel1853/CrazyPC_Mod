package de.marcel1853.crazypc.phone;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.music.VoiceBridge;
import de.marcel1853.crazypc.security.Security;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** Server → Client: Stand eines Telefons. Den Text sieht nur, wer selbst den Hörer hält. */
public record PhoneStatePayload(int menu, int number, int flags, int partner, String name, List<Entry> recent, List<Entry> lines) implements CustomPacketPayload {
    /** Bits 0–1 = Zustand, Bits 8–11 = Meldung. */
    public static final int MINE = 4, QUIET = 8, HOLDING = 16, VOICE = 32;

    /** Anrufliste: Nummer, Name, "!" = verpasst. Gespräch: Nummer des Sprechers, Name, Text. */
    public record Entry(int number, String name, String text) {
        static final StreamCodec<ByteBuf, Entry> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Entry::number, ByteBufCodecs.STRING_UTF8, Entry::name,
                ByteBufCodecs.STRING_UTF8, Entry::text, Entry::new);
    }

    public static final Type<PhoneStatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "phone_state"));
    public static final StreamCodec<ByteBuf, PhoneStatePayload> CODEC = de.marcel1853.crazypc.port.PortCodecs.composite(
            ByteBufCodecs.VAR_INT, PhoneStatePayload::menu, ByteBufCodecs.VAR_INT, PhoneStatePayload::number, ByteBufCodecs.VAR_INT, PhoneStatePayload::flags,
            ByteBufCodecs.VAR_INT, PhoneStatePayload::partner, ByteBufCodecs.STRING_UTF8, PhoneStatePayload::name,
            Entry.CODEC.apply(ByteBufCodecs.list(16)), PhoneStatePayload::recent, Entry.CODEC.apply(ByteBufCodecs.list(Call.MAX_LINES)), PhoneStatePayload::lines, PhoneStatePayload::new);

    public boolean is(int flag) {
        return (flags & flag) != 0;
    }

    public int state() {
        return flags & 3;
    }

    public int message() {
        return flags >> 8 & 15;
    }

    static boolean manages(ServerPlayer p, Phone be) {
        return be.owner().is(p.getUUID()) || Security.bypass(p);
    }

    static PhoneStatePayload of(ServerPlayer viewer, Phone be, int menu) {
        Call c = be.call();
        Phone other = c == null ? null : c.other(be);
        boolean holding = viewer.getUUID().equals(be.user());
        ServerPlayer there = other == null ? null : other.holder();
        boolean voice = c != null && c.talking && there != null && VoiceBridge.hears(viewer) && VoiceBridge.hears(there);
        int f = be.state() | (manages(viewer, be) ? MINE : 0) | (be.quiet() ? QUIET : 0) | (holding ? HOLDING : 0) | (voice ? VOICE : 0) | be.message << 8;
        return new PhoneStatePayload(menu, Math.max(0, be.number()), f, other == null ? 0 : other.number(), other == null ? "" : other.displayName(),
                be.recent().stream().map(r -> new Entry(r.number(), r.name(), r.missed() ? "!" : "")).toList(),
                c == null || !holding ? List.of() : c.lines.stream().map(l -> new Entry(l.from(), l.name(), l.text())).toList());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
