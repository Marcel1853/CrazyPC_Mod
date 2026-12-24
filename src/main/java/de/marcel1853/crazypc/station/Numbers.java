package de.marcel1853.crazypc.station;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.enet.EnetNetwork;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Rufnummern von Druckern (Fax) und Telefonen. Zwei Geräte erreichen sich, wenn ein laufender Computer beide im Kabelnetz
 * hat oder wenn die Computer an beiden Enden über Funkgeräte verbunden sind. Nur Server-Thread.
 */
public final class Numbers<T extends StationBlockEntity> {
    private final String kind;
    private final int first;
    private final Map<Integer, T> devices = new HashMap<>();

    public Numbers(String kind, int first) {
        this.kind = kind;
        this.first = first;
    }

    /** Meldet das Gerät an und liefert seine Nummer; eine neue, wenn es noch keine hat oder ein anderes sie schon benutzt. */
    public int register(T self, int number) {
        T other = devices.get(number);
        if (number < 0 || other != null && other != self && alive(other, self.server())) number = first + Ids.next(self.server().getServer(), kind);
        devices.put(number, self);
        return number;
    }

    /** Das Gerät mit dieser Nummer, wenn es geladen ist. */
    public @Nullable T find(int number, StationBlockEntity from) {
        T t = devices.get(number);
        return t != null && alive(t, from.server()) ? t : null;
    }

    public static boolean alive(StationBlockEntity b, ServerLevel near) {
        return !b.isRemoved() && b.getLevel() instanceof ServerLevel l && l.getServer() == near.getServer()
                && l.isLoaded(b.getBlockPos()) && l.getBlockEntity(b.getBlockPos()) == b;
    }

    public static boolean connected(StationBlockEntity from, StationBlockEntity to, String protocol) {
        for (Computer c : from.computers.keySet()) if (c.isOn() && to.computers.containsKey(c)) return true;
        for (Computer c : from.computers.keySet()) {
            if (!c.isOn()) continue;
            for (Computer other : EnetNetwork.linked(c, protocol)) if (to.computers.containsKey(other)) return true;
        }
        return false;
    }
}
