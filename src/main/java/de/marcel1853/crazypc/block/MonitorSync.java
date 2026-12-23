package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.computer.PixelBuffer;
import de.marcel1853.crazypc.computer.Terminal;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

/**
 * Überträgt einen Monitor sparsam: Text nur bei Änderung, von der Pixelebene nur die geänderten Zeilen.
 * Wer später dazukommt, bekommt das volle Bild mit dem Chunk; die Änderungen danach passen immer dazu.
 */
public final class MonitorSync {
    private static final int TEXT = 1, NO_PIXELS = 2, PIXELS = 4;

    private byte @Nullable [] text;
    private final PixelBuffer.Sent pixels = new PixelBuffer.Sent();
    private boolean hadPixels;

    /** Alles vergessen: das nächste Paket enthält wieder das ganze Bild. */
    public void reset() {
        text = null;
        hadPixels = true;
        pixels.clear();
    }

    /** Paket mit allem, was sich seit dem letzten Aufruf geändert hat; null = nichts zu senden. */
    public byte @Nullable [] next(Terminal t) {
        byte[] now = bytes(t::writeText);
        boolean newText = !Arrays.equals(now, text);
        PixelBuffer px = t.getPixels();
        byte[] rows = px == null ? null : px.writeChanges(pixels);
        boolean gone = px == null && hadPixels;
        if (gone) pixels.clear();
        hadPixels = px != null;
        text = now;
        if (!newText && rows == null && !gone) return null;
        return bytes(buf -> {
            buf.writeByte((newText ? TEXT : 0) | (gone ? NO_PIXELS : 0) | (rows != null ? PIXELS : 0));
            if (newText) buf.writeBytes(now);
            if (rows != null) buf.writeBytes(rows);
        });
    }

    /** Client: ein Paket von {@link #next} übernehmen. */
    public static void apply(Terminal t, byte[] data) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        int flags = buf.readByte();
        if ((flags & TEXT) != 0) t.readText(buf);
        if ((flags & NO_PIXELS) != 0) t.disablePixels();
        if ((flags & PIXELS) != 0) {
            PixelBuffer px = t.getPixels();
            (px != null ? px : t.enablePixels(1, 1)).readChanges(buf);
        }
    }

    private static byte[] bytes(java.util.function.Consumer<FriendlyByteBuf> writer) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        writer.accept(buf);
        byte[] out = new byte[buf.readableBytes()];
        buf.readBytes(out);
        return out;
    }
}
