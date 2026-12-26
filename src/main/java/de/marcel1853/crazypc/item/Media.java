package de.marcel1853.crazypc.item;

import de.marcel1853.crazypc.computer.PartKind;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/** Was im Laufwerk steckt: nichts, eine Diskette, ein USB-Stick (3 Größen) oder eine Festplatte zum Umziehen. Auch Blockzustand des Laufwerks. */
public enum Media implements StringRepresentable {
    NONE("none", 0, ""),
    FLOPPY("floppy", 128L * 1024, "floppy"),
    USB_1("usb_1", 512L * 1024, "usb"),
    USB_2("usb_2", 2L * 1024 * 1024, "usb"),
    USB_3("usb_3", 8L * 1024 * 1024, "usb"),
    HDD("hdd", PartKind.HDD.capacity, "hdd"),
    SSD("ssd", PartKind.SSD.capacity, "ssd"),
    NVME("nvme", PartKind.NVME.capacity, "nvme");

    private final String name;
    public final long capacity;
    /** Art für Lua: "floppy", "usb", "hdd", "ssd" oder "nvme". */
    public final String type;

    Media(String name, long capacity, String type) {
        this.name = name;
        this.capacity = capacity;
        this.type = type;
    }

    /** Was dieses Item im Laufwerk wäre; NONE = passt nicht hinein. */
    public static Media of(ItemStack stack) {
        if (stack.getItem() instanceof MediaItem m) return m.media;
        if (!(stack.getItem() instanceof PartItem p)) return NONE;
        return p.kind == PartKind.HDD ? HDD : p.kind == PartKind.SSD ? SSD : p.kind == PartKind.NVME || p.kind == PartKind.CREATIVE_STORAGE ? NVME : NONE;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
