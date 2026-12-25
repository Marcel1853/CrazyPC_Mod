package de.marcel1853.crazypc.port.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

/** Vierteldrehungen. */
public enum Quadrant {
    R0, R90, R180, R270;

    public static final Codec<Quadrant> CODEC = Codec.INT.comapFlatMap(
            i -> i % 90 == 0 && i >= 0 && i < 360 ? DataResult.success(values()[i / 90]) : DataResult.error(() -> "Keine Vierteldrehung: " + i), q -> q.ordinal() * 90);
}
