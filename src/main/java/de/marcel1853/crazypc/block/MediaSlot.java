package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.DirMount;
import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.ProgramMedia;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.item.Media;
import de.marcel1853.crazypc.item.MediaItem;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Ein Schacht eines Mehrfach-Laufwerks (Disketten-Array, USB-Hub). Dient beim Computer auch als Schlüssel für den
 * Einhängepunkt, damit jeder Schacht als eigene Disk ("disk", "disk2" …) erscheint.
 */
final class MediaSlot implements Peripheral {
    ItemStack stack = ItemStack.EMPTY;
    volatile int id = -1;
    volatile @Nullable String label;
    volatile Media media = Media.NONE;
    /** Von Computer-Threads gesetzt, wenn auf das Medium zugegriffen wird. */
    volatile boolean accessed;
    int busyTicks;

    boolean isEmpty() {
        return stack.isEmpty();
    }

    void put(ServerLevel level, ItemStack in) {
        stack = in.copyWithCount(1);
        ProgramMedia.idOf(level.getServer(), stack);
        cache();
    }

    ItemStack take() {
        ItemStack out = stack;
        stack = ItemStack.EMPTY;
        cache();
        return out;
    }

    void cache() {
        Integer i = stack.isEmpty() ? null : stack.get(ModComponents.DRIVE_ID.get());
        id = i == null ? -1 : i;
        Component name = stack.isEmpty() ? null : stack.get(DataComponents.CUSTOM_NAME);
        label = name == null ? null : name.getString();
        media = stack.getItem() instanceof MediaItem m ? m.media : Media.NONE;
    }

    void mountOn(Computer c, ServerLevel level) {
        if (id < 0 || c.fileSystem() == null) return;
        c.mountDisk(this, new DirMount(Ids.driveDir(level.getServer(), id), media.capacity, () -> accessed = true));
    }

    /** LED: 0 = aus, 1 = an, 2 = Zugriff (blinkt). */
    int led(long gameTime) {
        if (isEmpty()) return 0;
        return busyTicks > 0 && (gameTime / 4) % 2 == 0 ? 2 : 1;
    }

    @Override
    public String getPeripheralType() {
        return "drive_slot";
    }

    @Override
    public LuaTable createMethods(Computer computer, String side) {
        return new LuaTable();
    }
}
