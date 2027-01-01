package de.marcel1853.crazypc.suit;

import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.computer.ProgramMedia;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.item.PartItem;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.List;

/** NVMe-Steckplatz der Brustplatte. Andere Laufwerke sind für die Rüstung zu langsam. */
public final class SuitDrive {
    private SuitDrive() {
    }

    public static boolean fits(ItemStack s) {
        return s.getItem() instanceof PartItem p && (p.kind == PartKind.NVME || p.kind == PartKind.CREATIVE_STORAGE);
    }

    public static ItemStack get(ItemStack chest) {
        return chest.getOrDefault(ModComponents.SUIT_DRIVE.get(), ItemContainerContents.EMPTY).copyOne();
    }

    public static void set(ItemStack chest, ItemStack drive) {
        if (drive.isEmpty()) chest.remove(ModComponents.SUIT_DRIVE.get());
        else chest.set(ModComponents.SUIT_DRIVE.get(), ItemContainerContents.fromItems(List.of(drive)));
    }

    /** Nummer des Laufwerks; ein neues bekommt hier seine erste. −1 = Steckplatz leer. */
    static int id(MinecraftServer server, ItemStack chest) {
        ItemStack drive = get(chest);
        if (drive.isEmpty()) return -1;
        Integer known = drive.get(ModComponents.DRIVE_ID.get());
        if (known != null) return known;
        int id = ProgramMedia.idOf(server, drive);
        set(chest, drive);
        return id;
    }

    /** Rechtsklick im Inventar: NVMe oder Modul aus der Hand einstecken; leere Hand nimmt erst die Module, dann die NVMe heraus. */
    static boolean click(ItemStack piece, ItemStack held, Slot slot, Player p, SlotAccess hand) {
        if (!slot.allowModification(p)) return false;
        boolean out = held.isEmpty();
        if (out) {
            ItemStack got = SuitModules.removeLast(piece);
            if (got.isEmpty() && Suit.isChest(piece)) {
                got = get(piece);
                set(piece, ItemStack.EMPTY);
            }
            if (got.isEmpty()) return false;
            hand.set(got);
        } else if (Suit.isChest(piece) && fits(held)) {
            if (!get(piece).isEmpty()) return true;   // besetzt: nichts tun statt die Teile zu tauschen
            set(piece, held.split(1));
        } else if (SuitModule.of(held) == null) return false;
        else if (!SuitModules.insert(piece, held)) return true;
        slot.setChanged();
        p.playSound(out ? SoundEvents.ITEM_FRAME_REMOVE_ITEM : SoundEvents.ITEM_FRAME_ADD_ITEM, 0.6f, 1.5f);
        return true;
    }
}
