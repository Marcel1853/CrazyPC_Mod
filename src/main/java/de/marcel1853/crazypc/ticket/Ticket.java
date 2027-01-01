package de.marcel1853.crazypc.ticket;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.marcel1853.crazypc.security.PlayerRef;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Was auf einem Fahrschein steht: wer ihn verkauft hat, Name der Sorte, Bereiche (mit Komma getrennt, leer = keiner) und
 * bis zu welchem Tick der Welt er gilt (0 = Einzelfahrt, verschwindet beim Einlösen).
 */
public record Ticket(PlayerRef seller, String name, String area, long until) {
    public static final int DAY = 24000;

    public static final Codec<Ticket> CODEC = RecordCodecBuilder.create(i -> i.group(
            PlayerRef.CODEC.fieldOf("seller").forGetter(Ticket::seller), Codec.STRING.fieldOf("name").forGetter(Ticket::name),
            Codec.STRING.optionalFieldOf("area", "").forGetter(Ticket::area), Codec.LONG.optionalFieldOf("until", 0L).forGetter(Ticket::until)).apply(i, Ticket::new));
    public static final StreamCodec<ByteBuf, Ticket> STREAM_CODEC = StreamCodec.composite(PlayerRef.STREAM_CODEC, Ticket::seller,
            ByteBufCodecs.STRING_UTF8, Ticket::name, ByteBufCodecs.STRING_UTF8, Ticket::area, ByteBufCodecs.VAR_LONG, Ticket::until, Ticket::new);

    public boolean day() {
        return until > 0;
    }

    /** „Zone 1, Zone 2“ als Liste ohne Leeres und Doppeltes. */
    public static List<String> areas(String text) {
        return Arrays.stream(text.split(",")).map(String::strip).filter(s -> !s.isEmpty()).distinct().toList();
    }

    /** Gilt er in einem dieser Bereiche? Ohne Bereiche gilt jeder; Groß- und Kleinschreibung ist egal. */
    public boolean covers(List<String> wanted) {
        if (wanted.isEmpty()) return true;
        List<String> mine = areas(area.toLowerCase(Locale.ROOT));
        return wanted.stream().anyMatch(w -> mine.contains(w.toLowerCase(Locale.ROOT)));
    }
}
