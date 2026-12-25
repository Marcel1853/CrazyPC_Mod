package de.marcel1853.crazypc.port;

import com.mojang.datafixers.util.Function7;
import com.mojang.datafixers.util.Function8;
import com.mojang.datafixers.util.Function9;
import net.minecraft.network.codec.StreamCodec;

import java.util.function.Function;

/** Zusammengesetzte Paket-Codecs mit 7 bis 9 Feldern; Minecraft 1.21.1 kennt höchstens 6. */
public final class PortCodecs {
    private PortCodecs() {
    }

    public static <B, C, A1, A2, A3, A4, A5, A6, A7> StreamCodec<B, C> composite(
            StreamCodec<? super B, A1> c1, Function<C, A1> g1, StreamCodec<? super B, A2> c2, Function<C, A2> g2, StreamCodec<? super B, A3> c3, Function<C, A3> g3,
            StreamCodec<? super B, A4> c4, Function<C, A4> g4, StreamCodec<? super B, A5> c5, Function<C, A5> g5, StreamCodec<? super B, A6> c6, Function<C, A6> g6,
            StreamCodec<? super B, A7> c7, Function<C, A7> g7, Function7<A1, A2, A3, A4, A5, A6, A7, C> make) {
        return StreamCodec.of((b, v) -> {
            c1.encode(b, g1.apply(v));
            c2.encode(b, g2.apply(v));
            c3.encode(b, g3.apply(v));
            c4.encode(b, g4.apply(v));
            c5.encode(b, g5.apply(v));
            c6.encode(b, g6.apply(v));
            c7.encode(b, g7.apply(v));
        }, b -> make.apply(c1.decode(b), c2.decode(b), c3.decode(b), c4.decode(b), c5.decode(b), c6.decode(b), c7.decode(b)));
    }

    public static <B, C, A1, A2, A3, A4, A5, A6, A7, A8> StreamCodec<B, C> composite(
            StreamCodec<? super B, A1> c1, Function<C, A1> g1, StreamCodec<? super B, A2> c2, Function<C, A2> g2, StreamCodec<? super B, A3> c3, Function<C, A3> g3,
            StreamCodec<? super B, A4> c4, Function<C, A4> g4, StreamCodec<? super B, A5> c5, Function<C, A5> g5, StreamCodec<? super B, A6> c6, Function<C, A6> g6,
            StreamCodec<? super B, A7> c7, Function<C, A7> g7, StreamCodec<? super B, A8> c8, Function<C, A8> g8, Function8<A1, A2, A3, A4, A5, A6, A7, A8, C> make) {
        return StreamCodec.of((b, v) -> {
            c1.encode(b, g1.apply(v));
            c2.encode(b, g2.apply(v));
            c3.encode(b, g3.apply(v));
            c4.encode(b, g4.apply(v));
            c5.encode(b, g5.apply(v));
            c6.encode(b, g6.apply(v));
            c7.encode(b, g7.apply(v));
            c8.encode(b, g8.apply(v));
        }, b -> make.apply(c1.decode(b), c2.decode(b), c3.decode(b), c4.decode(b), c5.decode(b), c6.decode(b), c7.decode(b), c8.decode(b)));
    }

    public static <B, C, A1, A2, A3, A4, A5, A6, A7, A8, A9> StreamCodec<B, C> composite(
            StreamCodec<? super B, A1> c1, Function<C, A1> g1, StreamCodec<? super B, A2> c2, Function<C, A2> g2, StreamCodec<? super B, A3> c3, Function<C, A3> g3,
            StreamCodec<? super B, A4> c4, Function<C, A4> g4, StreamCodec<? super B, A5> c5, Function<C, A5> g5, StreamCodec<? super B, A6> c6, Function<C, A6> g6,
            StreamCodec<? super B, A7> c7, Function<C, A7> g7, StreamCodec<? super B, A8> c8, Function<C, A8> g8, StreamCodec<? super B, A9> c9, Function<C, A9> g9,
            Function9<A1, A2, A3, A4, A5, A6, A7, A8, A9, C> make) {
        return StreamCodec.of((b, v) -> {
            c1.encode(b, g1.apply(v));
            c2.encode(b, g2.apply(v));
            c3.encode(b, g3.apply(v));
            c4.encode(b, g4.apply(v));
            c5.encode(b, g5.apply(v));
            c6.encode(b, g6.apply(v));
            c7.encode(b, g7.apply(v));
            c8.encode(b, g8.apply(v));
            c9.encode(b, g9.apply(v));
        }, b -> make.apply(c1.decode(b), c2.decode(b), c3.decode(b), c4.decode(b), c5.decode(b), c6.decode(b), c7.decode(b), c8.decode(b), c9.decode(b)));
    }
}
