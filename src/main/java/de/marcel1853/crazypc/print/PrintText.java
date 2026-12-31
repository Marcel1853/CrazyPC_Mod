package de.marcel1853.crazypc.print;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.marcel1853.crazypc.core.init.ModEntities;
import de.marcel1853.crazypc.computer.Unicode;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/** Text auf einem Ausdruck: fertige Zeilen, Größe 1–4 und Farbe. Gezeichnet wird er mit der Schrift des Spielers. */
public record PrintText(List<String> lines, int size, int color) {
    /** Bedruckbare Breite in schmalen Zeichen und Höhe in Zeilen bei Größe 1. */
    public static final int COLUMNS = 20, ROWS = 13, MAX_SIZE = 4;
    private static final int MAX_CHARS = 100;

    public static final Codec<PrintText> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.string(0, 128).listOf(0, ROWS).fieldOf("lines").forGetter(PrintText::lines),
            Codec.intRange(1, MAX_SIZE).optionalFieldOf("size", 1).forGetter(PrintText::size),
            Codec.INT.optionalFieldOf("color", 0xFF111111).forGetter(PrintText::color)).apply(i, PrintText::new));
    public static final StreamCodec<ByteBuf, PrintText> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(128).apply(ByteBufCodecs.list(ROWS)), PrintText::lines,
            ByteBufCodecs.VAR_INT, PrintText::size, ByteBufCodecs.INT, PrintText::color, PrintText::new);

    /** Nur Client: welcher Text zu welcher gerade gezeichneten Karte gehört. */
    private static final Map<MapItemSavedData, PrintText> SHOWN = new WeakHashMap<>();

    static void bind(MapItemSavedData data, PrintText text) {
        SHOWN.put(data, text);
        // Als „Kartensymbol“ anhängen, das der Client statt eines Bildes als Text zeichnet
        List<MapDecoration> marks = new ArrayList<>();
        data.getDecorations().forEach(marks::add);
        if (marks.stream().anyMatch(m -> m.type().is(ModEntities.PRINT_TEXT))) return;
        marks.add(new MapDecoration(ModEntities.PRINT_TEXT, (byte) 0, (byte) 0, (byte) 0, Optional.empty()));
        data.addClientSideDecorations(marks);
    }

    public static @Nullable PrintText of(MapItemSavedData data) {
        return SHOWN.get(data);
    }

    /** Bricht Text an Wortgrenzen um und verteilt ihn auf höchstens {@code maxPages} Seiten. */
    static List<List<String>> pages(String text, int size, int maxPages) {
        int columns = COLUMNS / size, rows = ROWS / size;
        List<String> lines = new ArrayList<>();
        for (String line : text.replace("\r", "").replace("\t", "  ").split("\n", -1)) {
            wrap(line, columns, lines);
            if (lines.size() >= rows * maxPages) break;
        }
        while (!lines.isEmpty() && lines.getLast().isBlank()) lines.removeLast();
        List<List<String>> out = new ArrayList<>();
        for (int i = 0; i < lines.size() && out.size() < maxPages; i += rows) out.add(List.copyOf(lines.subList(i, Math.min(lines.size(), i + rows))));
        return out;
    }

    private static void wrap(String line, int columns, List<String> out) {
        int start = 0, space = -1, used = 0;
        for (int i = 0; i < line.length(); ) {
            int cp = line.codePointAt(i), w = Unicode.width(cp);
            if (used + w > columns || i - start >= MAX_CHARS) {   // unsichtbare Zeichen sind null Felder breit, brauchen aber Platz
                boolean word = space > start;
                out.add(line.substring(start, word ? space : i));
                start = word ? space + 1 : cp == ' ' ? i + 1 : i;
                i = start;
                used = 0;
                space = -1;
                continue;
            }
            if (cp == ' ') space = i;
            used += w;
            i += Character.charCount(cp);
        }
        out.add(line.substring(start));
    }
}
