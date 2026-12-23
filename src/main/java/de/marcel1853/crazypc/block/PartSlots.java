package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.item.PartItem;
import net.minecraft.world.item.ItemStack;

import static de.marcel1853.crazypc.block.ComputerUnit.*;

/** Welches Teil passt in welchen Steckplatz eines Computers oder Server-Blades? */
public final class PartSlots {
    private PartSlots() {
    }

    /** Platz der Soundkarte je nach Größe (Computer 7, Blade 9). */
    public static int soundSlot(int size) {
        return size >= BLADE_SLOTS ? 9 : 7;
    }

    public static boolean isValidPart(int slot, int size, ItemStack stack) {
        if (!(stack.getItem() instanceof PartItem p)) return false;
        if (slot == soundSlot(size)) return p.kind.slot == PartKind.Slot.SOUND;
        return switch (slot) {
            case SLOT_CPU -> p.kind.slot == PartKind.Slot.CPU;
            case SLOT_RAM1, SLOT_RAM2, SLOT_RAM3, SLOT_RAM4 -> p.kind.slot == PartKind.Slot.RAM;
            case SLOT_STORAGE -> p.kind.slot == PartKind.Slot.STORAGE;
            case SLOT_GPU -> p.kind.slot == PartKind.Slot.GPU;
            default -> p.kind.slot == PartKind.Slot.COOLING;
        };
    }
}
