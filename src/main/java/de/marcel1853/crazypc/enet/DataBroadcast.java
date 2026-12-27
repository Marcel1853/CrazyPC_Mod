package de.marcel1853.crazypc.enet;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetworkApi;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.security.Security;
import net.minecraft.core.BlockPos;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Daten (Text, Tabellen, Bilder) auf einer Frequenz: ohne Empfangsgarantie. Bis zur halben Reichweite kommt alles
 * sauber an, danach rauscht es immer stärker. Relais frischen das Signal auf. Bleibt in der Dimension.
 */
public final class DataBroadcast {
    public static final String PROTOCOL = "broadcast";
    /** Höchstgröße einer Nachricht und wie viele Frequenzen ein Computer gleichzeitig abhört. */
    public static final int MAX_BYTES = 16 * 1024, MAX_OPEN = 8;
    /** Am Rand der Reichweite: Anteil verlorener Nachrichten und gestörter Zeichen. */
    private static final double MAX_LOSS = 0.3;
    private static final String HEX = "0123456789abcdef";

    /** Zustand je Computer: abgehörte Frequenzen und bis wann (Spielzeit) die Leitung belegt ist. */
    static final class State {
        final Set<Integer> open = ConcurrentHashMap.newKeySet();
        double busyUntil;
    }

    private static final Map<Computer, State> STATES = Collections.synchronizedMap(new WeakHashMap<>());

    private DataBroadcast() {
    }

    static State reset(Computer c) {
        State s = new State();
        STATES.put(c, s);
        return s;
    }

    /** Bytes pro Sekunde des schnellsten Funkgeräts am Computer (0 = keins mit Strom). */
    static int bandwidth(Computer c) {
        return EnetNetwork.radiosOf(c).stream().mapToInt(r -> r.kind().bandwidth).max().orElse(0);
    }

    /** Belegt die Leitung für {@code bytes}; false = gerade noch besetzt. */
    static boolean reserve(State s, long now, int bytes, int bandwidth) {
        if (now < s.busyUntil) return false;
        s.busyUntil = Math.max(s.busyUntil, now - 1) + bytes * 20.0 / bandwidth;
        return true;
    }

    /** An alle Computer in Reichweite, die die Frequenz abhören: Ereignis broadcast_message. */
    static void send(Computer from, int frequency, Object data, Random random) {
        Collection<RadioBlockEntity> own = EnetNetwork.radiosOf(from);
        EnetNetwork.Message m = EnetNetwork.message(from.getId(), -1, null, PROTOCOL, EnetState.of(from).key);
        List<RadioBlockEntity> reached = EnetNetwork.reach(own, m, false);
        List<RadioBlockEntity> senders = reached.stream().filter(r -> own.contains(r) || r.forwards(m)).toList();
        senders.forEach(RadioBlockEntity::markOnAir);
        Map<Computer, Double> best = new HashMap<>();
        List<de.marcel1853.crazypc.security.SecurityBlockEntity> locks = EnetCrypt.locks(from);
        for (RadioBlockEntity r : reached) {
            for (Computer c : r.computers()) {
                State st = STATES.get(c);
                if (c == from || !c.isOn() || st == null || !st.open.contains(frequency)) continue;
                if (!Security.hears(r.getLevel(), locks, c.host.getBlockPos(), Security.ownerOf(r.getLevel(), c.host.getBlockPos()))) continue;
                double q = 0;
                for (RadioBlockEntity s : senders) {
                    if (s != r) q = Math.max(q, quality(s.kind(), s.getBlockPos(), s.range(), r.kind(), r.getBlockPos()));
                }
                // Beide Computer hängen am selben Funkgerät
                if (own.contains(r)) q = 1;
                best.merge(c, q, Math::max);
            }
        }
        best.forEach((c, q) -> {
            if (random.nextDouble() < (1 - q) * MAX_LOSS) return;   // ganz verloren
            Object copy = damage(NetworkApi.copy(data), (1 - q) * MAX_LOSS, random);
            c.queueEvent("broadcast_message", (double) frequency, copy, Math.round(q * 100) / 100.0, (double) from.getId());
        });
    }

    /** Signalqualität 0–1: bis zur halben Reichweite 1, am Rand 0. */
    public static double quality(RadioKind fromKind, BlockPos from, int range, RadioKind toKind, BlockPos to) {
        if (!EnetNetwork.reaches(fromKind, from, range, toKind, to)) return 0;
        double part = Math.sqrt(from.distSqr(to)) / range;
        if (part > 1) return 1;   // Ender-Sender untereinander
        return Math.min(1, 2 - 2 * part);
    }

    /** Größe auf der Leitung: Text je Zeichen 1 Byte, Zahl 8, Wahrheitswert 1, je Tabelleneintrag 2 extra. */
    public static int size(Object v) {
        return size(v, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    private static int size(Object v, Set<Object> seen) {
        if (v instanceof String s) return s.length();
        if (v instanceof Boolean) return 1;
        if (v instanceof Double) return 8;
        if (!(v instanceof LuaTable t) || !seen.add(t)) return 0;
        int n = 0;
        for (Object[] e = t.next(null); e != null; e = t.next(e[0])) {
            n += 2 + (e[0] instanceof String s ? s.length() : 0) + size(e[1], seen);
        }
        return n;
    }

    /** Rauschen: Zeichen in Texten zufällig ersetzen (Bildzeilen bleiben Bildzeilen); Zahlen bleiben heil. */
    public static Object damage(Object v, double loss, Random random) {
        return loss <= 0 ? v : damage(v, loss, random, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    private static Object damage(Object v, double loss, Random random, Set<Object> seen) {
        if (v instanceof String s) {
            char[] c = s.toCharArray();
            for (int i = 0; i < c.length; i++) {
                if (random.nextDouble() >= loss) continue;
                c[i] = HEX.indexOf(c[i]) >= 0 ? HEX.charAt(random.nextInt(16)) : (char) (33 + random.nextInt(94));
            }
            return new String(c);
        }
        if (v instanceof LuaTable t && seen.add(t)) {
            for (Object[] e = t.next(null); e != null; e = t.next(e[0])) {
                Object now = damage(e[1], loss, random, seen);
                if (now != e[1]) t.set(e[0], now);
            }
        }
        return v;
    }
}
