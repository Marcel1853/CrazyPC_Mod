package de.marcel1853.crazypc.port.model;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Flächen, sortiert nach der Seite, an der ein Nachbarblock sie verdeckt. */
public record QuadCollection(List<List<BakedQuad>> sides) {
    public List<BakedQuad> get(@Nullable Direction side) {
        return sides.get(side == null ? 6 : side.ordinal());
    }

    public static final class Builder {
        private final List<List<BakedQuad>> sides = new ArrayList<>();

        public Builder() {
            for (int i = 0; i < 7; i++) sides.add(new ArrayList<>());
        }

        public Builder addCulledFace(Direction d, BakedQuad q) {
            sides.get(d.ordinal()).add(q);
            return this;
        }

        public Builder addUnculledFace(BakedQuad q) {
            sides.get(6).add(q);
            return this;
        }

        public QuadCollection build() {
            return new QuadCollection(sides.stream().map(List::copyOf).toList());
        }
    }
}
