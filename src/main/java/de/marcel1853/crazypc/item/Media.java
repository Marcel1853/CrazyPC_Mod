package de.marcel1853.crazypc.item;

import net.minecraft.util.StringRepresentable;

/** Was im Laufwerk steckt: nichts, eine Diskette oder ein USB-Stick (3 Größen). Auch Blockzustand des Laufwerks. */
public enum Media implements StringRepresentable {
    NONE("none", 0, ""),
    FLOPPY("floppy", 128L * 1024, "floppy"),
    USB_1("usb_1", 512L * 1024, "usb"),
    USB_2("usb_2", 2L * 1024 * 1024, "usb"),
    USB_3("usb_3", 8L * 1024 * 1024, "usb");

    private final String name;
    public final long capacity;
    /** Art für Lua: "floppy" oder "usb". */
    public final String type;

    Media(String name, long capacity, String type) {
        this.name = name;
        this.capacity = capacity;
        this.type = type;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
