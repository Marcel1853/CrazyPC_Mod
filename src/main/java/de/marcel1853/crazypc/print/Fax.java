package de.marcel1853.crazypc.print;

import de.marcel1853.crazypc.station.Numbers;
import net.minecraft.world.item.ItemStack;

/** Faxe zwischen Druckern. */
public final class Fax {
    private Fax() {
    }

    /** Ergebnisse, auch für das Fenster. */
    public static final int SENT = 1, UNREACHABLE = 2, REFUSED = 3, BUSY = 4, SELF = 5, COPIED = 6;
    static final String[] NAMES = {"", "sent", "unreachable", "refused", "busy", "self", "copied"};
    static final Numbers<Printer> PRINTERS = new Numbers<>("printer", 100);

    static int send(Printer from, int number, ItemStack page) {
        if (number == from.number()) return SELF;
        Printer to = PRINTERS.find(number, from);
        if (to == null || !Numbers.connected(from, to, "fax")) return UNREACHABLE;
        if (!to.faxes()) return REFUSED;
        if (!to.hasRoom(1)) return BUSY;
        to.receive(page, from.number());
        return SENT;
    }
}
