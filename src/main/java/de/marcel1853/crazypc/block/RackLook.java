package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.computer.PartKind;
import org.jspecify.annotations.Nullable;

/**
 * Was man von einem Einschub sieht, gepackt in eine Zahl (je 2 Bit): CPU-Stufe, 4 × RAM-Stufe, GPU-Stufe,
 * Speicher (1 = HDD, 2 = SSD, 3 = NVMe) und zwei Kühler (1 = Lüfter, 2 = Kühlkörper, 3 = Wasserkühler).
 * 0 heißt jeweils „leer“. Wird an den Client geschickt und vom Rack-Modell gelesen.
 */
public final class RackLook {
    private RackLook() {
    }

    private static final int[] RAM_SLOTS = {ComputerUnit.SLOT_RAM1, ComputerUnit.SLOT_RAM2, ComputerUnit.SLOT_RAM3, ComputerUnit.SLOT_RAM4};

    public static int of(@Nullable ComputerUnit u) {
        if (u == null) return 0;
        int l = tier(u.kindIn(ComputerUnit.SLOT_CPU));
        for (int i = 0; i < 4; i++) l |= tier(u.kindIn(RAM_SLOTS[i])) << (2 + 2 * i);
        l |= tier(u.kindIn(ComputerUnit.SLOT_GPU)) << 10;
        l |= tier(u.kindIn(ComputerUnit.SLOT_STORAGE)) << 12;   // HDD/SSD/NVMe haben die Stufen 1/2/3
        l |= cooler(u.kindIn(ComputerUnit.SLOT_COOL1)) << 14;
        l |= cooler(u.kindIn(ComputerUnit.SLOT_COOL2)) << 16;
        return l | 1 << 20;                                      // Merker: Einschub steckt
    }

    /** Alle Schächte eines Racks. */
    static int[] all(ServerRackBlockEntity rack) {
        int[] out = new int[ServerRackBlockEntity.BAYS];
        for (int i = 0; i < out.length; i++) out[i] = rack.device(i) != null ? of(rack.device(i)) : of(rack.unit(i));
        return out;
    }

    /** Netzwerkgerät im Schacht: Merker in Bit 21, Art ab Bit 22, eingebaute Festplatten ab Bit 24. */
    public static int of(de.marcel1853.crazypc.netdev.NetDevice d) {
        int l = 1 << 21 | d.kind.ordinal() << 22;
        for (int i = 0; i < d.disks.getContainerSize(); i++) if (!d.disks.getItem(i).isEmpty()) l |= 1 << 24 + i;
        return l;
    }

    /** Art des Netzwerkgeräts oder −1. */
    public static int netKind(int l) {
        return (l & 1 << 21) == 0 ? -1 : l >>> 22 & 3;
    }

    private static int tier(@Nullable PartKind k) {
        return k == null ? 0 : Math.min(3, k.tier);
    }

    private static int cooler(@Nullable PartKind k) {
        if (k == null) return 0;
        return switch (k) {
            case FAN -> 1;
            case HEATSINK -> 2;
            case WATER_BLOCK -> 3;
            default -> 0;
        };
    }

    public static int cpu(int l) {
        return l & 3;
    }

    public static int ram(int l, int i) {
        return l >>> (2 + 2 * i) & 3;
    }

    public static int gpu(int l) {
        return l >>> 10 & 3;
    }

    public static int storage(int l) {
        return l >>> 12 & 3;
    }

    public static int cool1(int l) {
        return l >>> 14 & 3;
    }

    public static int cool2(int l) {
        return l >>> 16 & 3;
    }
}
