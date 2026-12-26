package de.marcel1853.crazypc.box;

import net.minecraft.world.level.block.state.BlockState;

/**
 * Bauarten der Boxen: Reichweite in Blöcken, Zuwachs je weiterem Block im Verbund, größter Verbund (Breite × Höhe) und
 * Klangfarbe (Bass und Höhen, 0 = neutral, wird auf die Regler aufgeschlagen).
 */
public enum BoxKind {
    SPEAKER(48, 0, 1, 1, 0, 0),
    SHELF(24, 0, 1, 1, -4, 0),
    STUDIO(32, 0, 1, 1, 0, 6),
    PANEL(24, 0, 1, 1, -12, 0),
    HORN(72, 0, 1, 1, -50, 12),
    AMP(40, 0, 1, 1, 8, -10),
    SOUNDBAR(24, 8, 3, 1, -8, 4),
    TOWER(40, 10, 1, 4, 4, 2),
    ARRAY(48, 10, 1, 6, -4, 4),
    STAGE(48, 4, 4, 4, 4, 0),
    SUBWOOFER(8, 0, 1, 1, 0, 0),
    STAGE_SUB(12, 3, 4, 2, 0, 0);

    /** Weiter hört man keine Box. */
    public static final int MAX_RANGE = 96;

    public final int width, height, bass, treble;
    private final int range, more;

    BoxKind(int range, int more, int width, int height, int bass, int treble) {
        this.range = range;
        this.more = more;
        this.width = width;
        this.height = height;
        this.bass = bass;
        this.treble = treble;
    }

    public boolean sub() {
        return this == SUBWOOFER || this == STAGE_SUB;
    }

    public boolean stacks() {
        return width * height > 1;
    }

    /** Hörweite eines Verbunds aus so vielen Blöcken; beim Subwoofer der Umkreis, in dem er ohne Kabel mitspielt. */
    public int range(int blocks) {
        return Math.min(MAX_RANGE, range + more * (blocks - 1));
    }

    /** Alle Boxen-Blöcke. */
    public interface Holder {
        BoxKind boxKind();
    }

    public static BoxKind of(BlockState state) {
        return state.getBlock() instanceof Holder h ? h.boxKind() : SPEAKER;
    }
}
