package de.marcel1853.crazypc.holo;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Ein Teil eines Hologramms. Der Raum ist 16 Felder breit, tief und hoch: x und z von -8 bis 8, y von 0 (unten) bis 16.
 * {@code a b c}: Maße des Quaders, bei Linien der Weg zum Ende, sonst ist a die Größe. {@code text}: Schrift oder Blockname.
 */
public record HoloShape(int kind, float x, float y, float z, float a, float b, float c, int color, String text) {
    /** FRAME und RING sind nur Kanten, BOX und BALL haben dazu durchsichtige Flächen. */
    public static final int FRAME = 0, BOX = 1, RING = 2, BALL = 3, LINE = 4, TEXT = 5, BLOCK = 6;
    public static final int MAX_TEXT = 64;

    public static final StreamCodec<ByteBuf, HoloShape> CODEC = StreamCodec.of((buf, s) -> {
        buf.writeByte(s.kind);
        for (float f : new float[]{s.x, s.y, s.z, s.a, s.b, s.c}) buf.writeFloat(f);
        buf.writeMedium(s.color);
        if (s.named()) ByteBufCodecs.STRING_UTF8.encode(buf, s.text);
    }, buf -> {
        int kind = buf.readByte();
        float[] f = new float[6];
        for (int i = 0; i < 6; i++) f[i] = buf.readFloat();
        int color = buf.readUnsignedMedium();
        return new HoloShape(kind, f[0], f[1], f[2], f[3], f[4], f[5], color, kind == TEXT || kind == BLOCK ? ByteBufCodecs.STRING_UTF8.decode(buf) : "");
    });

    private boolean named() {
        return kind == TEXT || kind == BLOCK;
    }

    public boolean round() {
        return kind == RING || kind == BALL;
    }

    HoloShape at(float nx, float ny, float nz) {
        return new HoloShape(kind, nx, ny, nz, a, b, c, color, text);
    }

    HoloShape colored(int rgb) {
        return new HoloShape(kind, x, y, z, a, b, c, rgb, text);
    }

    HoloShape says(String t) {
        return new HoloShape(kind, x, y, z, a, b, c, color, t);
    }
}
