package de.marcel1853.crazypc.plan;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Wo ein Bauplan festgesetzt ist: Welt, Ecke mit den kleinsten Koordinaten und Vierteldrehungen. */
public record PlanPlace(ResourceKey<Level> level, BlockPos at, int turn) {
    public static final Codec<PlanPlace> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(Registries.DIMENSION).fieldOf("level").forGetter(PlanPlace::level),
            BlockPos.CODEC.fieldOf("at").forGetter(PlanPlace::at),
            Codec.intRange(0, 3).fieldOf("turn").forGetter(PlanPlace::turn)).apply(i, PlanPlace::new));
    public static final StreamCodec<ByteBuf, PlanPlace> STREAM_CODEC = StreamCodec.composite(
            ResourceKey.streamCodec(Registries.DIMENSION), PlanPlace::level, BlockPos.STREAM_CODEC, PlanPlace::at,
            ByteBufCodecs.VAR_INT, PlanPlace::turn, PlanPlace::new);

    /** Ecke für ein Bauwerk, das vor dem Spieler beginnt und sich in Blickrichtung erstreckt. */
    public static BlockPos ahead(BlockPos base, Direction look, int width, int length) {
        return switch (look) {
            case NORTH -> base.offset(-width / 2, 0, 1 - length);
            case EAST -> base.offset(0, 0, -length / 2);
            case WEST -> base.offset(1 - width, 0, -length / 2);
            default -> base.offset(-width / 2, 0, 0);
        };
    }

    /** Eine Vierteldrehung weiter, die Mitte bleibt, wo sie ist. */
    public PlanPlace turned(PlanInfo info) {
        boolean side = (turn & 1) != 0;
        int w = side ? info.length() : info.width(), l = side ? info.width() : info.length();
        int d = (w - l) / 2;   // rundet zur Null hin: nach vier Drehungen steht es genau wieder da
        return new PlanPlace(level, at.offset(d, 0, -d), turn + 1 & 3);
    }
}
