package de.marcel1853.crazypc.holo;

/** Die beiden Hologramm-Geräte: Größe in Blöcken, Unterkante über dem Gerät und Verbrauch aus dem Computer. */
public enum HoloKind {
    TABLE(0.5f, 1, 0.9f, 13.5f / 16, 0), PROJECTOR(1, 16, 3, 6.5f / 16, 12);

    public final float minSize, maxSize, size, base, maxHeight;

    HoloKind(float minSize, float maxSize, float size, float base, float maxHeight) {
        this.minSize = minSize;
        this.maxSize = maxSize;
        this.size = size;
        this.base = base;
        this.maxHeight = maxHeight;
    }

    public double power(float now) {
        return this == TABLE ? 2 : 3 + now;
    }
}
