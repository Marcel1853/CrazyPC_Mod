package de.marcel1853.crazypc.enet;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetworkApi;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.security.SecurityBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Das Ender-Netz: alle geladenen Funkgeräte je Dimension und die Weitergabe von Nachrichten.
 * <p>
 * Eine Nachricht startet bei den Funkgeräten des sendenden Computers. Jedes Gerät erreicht alle anderen Geräte in
 * seiner Reichweite (die Reichweite zählt beim Sender). Antenne, Mast und Ender-Sender leiten weiter, wenn ihre
 * Einstellungen (Relais an, Protokollfilter, Passwort) es erlauben. Ender-Sender erreichen alle anderen Ender-Sender
 * derselben Dimension und – gegen Treibstoff – die Ender-Sender anderer Dimensionen.
 * Verbunden sind immer nur Geräte mit derselben Netz-ID, siehe {@link NetId}.
 * Alles hier läuft auf dem Server-Thread.
 */
public final class EnetNetwork {
    private EnetNetwork() {
    }

    private static final Map<ResourceKey<Level>, Set<RadioBlockEntity>> RADIOS = new ConcurrentHashMap<>();
    private static final AtomicLong NEXT_ID = new AtomicLong();

    /** Eine Nachricht; {@code target} &lt; 0 = an alle. */
    public record Message(long id, int sender, int target, @Nullable Object payload, @Nullable String protocol,
                          @Nullable String key, List<SecurityBlockEntity> locks) {
        public boolean encrypted() {
            return key != null || !locks.isEmpty();
        }
    }

    public static Message message(int sender, int target, @Nullable Object payload, @Nullable String protocol, @Nullable String key) {
        return new Message(NEXT_ID.incrementAndGet(), sender, target, payload, protocol, key, List.of());
    }

    /** Nachricht eines Computers mit seinem Schlüssel und dem Schutz seines Sicherheitsblocks. */
    static Message message(Computer from, int target, @Nullable Object payload, @Nullable String protocol) {
        return new Message(NEXT_ID.incrementAndGet(), from.getId(), target, payload, protocol, EnetState.of(from).key, EnetCrypt.locks(from));
    }

    static void add(RadioBlockEntity r) {
        RADIOS.computeIfAbsent(r.dimension(), k -> ConcurrentHashMap.newKeySet()).add(r);
    }

    static void remove(RadioBlockEntity r) {
        Set<RadioBlockEntity> set = RADIOS.get(r.dimension());
        if (set != null) set.remove(r);
    }

    /** Andere laufende Ender-Sender dieses Netzes in allen Dimensionen (geladene). */
    static int otherEnders(RadioBlockEntity self) {
        int n = 0;
        for (Set<RadioBlockEntity> set : RADIOS.values()) for (RadioBlockEntity r : set) if (r != self && r.kind() == RadioKind.ENDER && r.isActive() && r.net().equals(self.net())) n++;
        return n;
    }

    /** Andere laufende Funkgeräte dieses Netzes in Reichweite (gleiche Dimension). */
    static int inRange(RadioBlockEntity self) {
        int n = 0;
        double max = (double) self.range() * self.range();
        for (RadioBlockEntity r : RADIOS.getOrDefault(self.dimension(), Set.of())) {
            if (r != self && r.isActive() && r.net().equals(self.net()) && r.getBlockPos().distSqr(self.getBlockPos()) <= max) n++;
        }
        return n;
    }

    /** Aktive Funkgeräte, die an einem Computer hängen (an einer Seite oder übers Kabel). */
    public static List<RadioBlockEntity> radiosOf(Computer c) {
        Set<RadioBlockEntity> out = new LinkedHashSet<>();
        for (Peripheral p : c.getPeripherals().values()) {
            if (p instanceof RadioBlockEntity r && !r.isRemoved() && r.isActive()) out.add(r);
        }
        return new ArrayList<>(out);
    }

    /** Erreicht das Gerät {@code from} das Gerät {@code to}? (gleiche Dimension vorausgesetzt) */
    public static boolean reaches(RadioKind fromKind, BlockPos from, int range, RadioKind toKind, BlockPos to) {
        if (fromKind == RadioKind.ENDER && toKind == RadioKind.ENDER) return true;
        return from.distSqr(to) <= (double) range * range;
    }

    /** Alle Geräte, die die Nachricht erreicht, in der Reihenfolge, in der sie sie bekommen (Startgeräte zuerst). */
    public static List<RadioBlockEntity> reach(Collection<RadioBlockEntity> origins, Message m) {
        return reach(origins, m, true);
    }

    /** Wie oben; {@code otherDims} false = in der Dimension bleiben (kostet dann nie Treibstoff). */
    public static List<RadioBlockEntity> reach(Collection<RadioBlockEntity> origins, Message m, boolean otherDims) {
        List<RadioBlockEntity> out = new ArrayList<>();
        Set<RadioBlockEntity> seen = new HashSet<>();
        Set<ResourceKey<Level>> dims = new HashSet<>();
        ArrayDeque<RadioBlockEntity> queue = new ArrayDeque<>();
        for (RadioBlockEntity o : origins) {
            if (o.isActive() && seen.add(o)) {
                queue.add(o);
                dims.add(o.dimension());
            }
        }
        ArrayDeque<RadioBlockEntity> gates = new ArrayDeque<>();   // Ender-Sender, die noch in ihre Zielwelt senden dürfen
        while (true) {
            if (queue.isEmpty()) {
                // Erst wenn in den erreichten Welten nichts mehr zu tun ist, kostet es Treibstoff
                if (gates.isEmpty() || arrived(seen, m)) break;
                otherWorld(gates.poll(), dims, seen, queue);
                continue;
            }
            RadioBlockEntity r = queue.poll();
            out.add(r);
            if (!origins.contains(r) && !r.forwards(m)) continue;
            Set<RadioBlockEntity> here = RADIOS.get(r.dimension());
            if (here != null) {
                for (RadioBlockEntity o : here) {
                    if (seen.contains(o) || !o.isActive() || !o.net().equals(r.net())) continue;
                    if (!reaches(r.kind(), r.getBlockPos(), r.range(), o.kind(), o.getBlockPos())) continue;
                    seen.add(o);
                    queue.add(o);
                }
            }
            if (otherDims && r.kind() == RadioKind.ENDER) gates.add(r);
        }
        return out;
    }

    /** Hat eine Nachricht an einen bestimmten Computer ihn schon erreicht? */
    private static boolean arrived(Set<RadioBlockEntity> seen, Message m) {
        if (m.target() < 0) return false;
        for (RadioBlockEntity r : seen) for (Computer c : r.computers()) if (accepts(c, m)) return true;
        return false;
    }

    /** Ein Ender-Sender sendet in seine Zielwelt: einmal Treibstoff je Nachricht, und nur, wenn dort jemand empfängt. */
    private static void otherWorld(RadioBlockEntity r, Set<ResourceKey<Level>> dims, Set<RadioBlockEntity> seen, ArrayDeque<RadioBlockEntity> queue) {
        ResourceKey<Level> target = r.target();
        if (target == null || dims.contains(target)) return;
        List<RadioBlockEntity> enders = new ArrayList<>();
        for (RadioBlockEntity o : RADIOS.getOrDefault(target, Set.of())) if (o.kind() == RadioKind.ENDER && o.isActive() && o.net().equals(r.net())) enders.add(o);
        if (enders.isEmpty() || !r.payFuel()) return;
        dims.add(target);
        for (RadioBlockEntity o : enders) if (seen.add(o)) queue.add(o);
    }

    /** Nimmt der Computer diese Nachricht an? (an, enet geöffnet, Empfänger passt, kann sie entschlüsseln) */
    static boolean accepts(Computer c, Message m) {
        return c.isOn() && EnetState.of(c).open && (m.target() < 0 || c.getId() == m.target()) && EnetCrypt.readable(m, c);
    }

    /**
     * Schickt die Nachricht los und stellt sie allen erreichten Computern zu (Ereignis {@code enet_message}).
     * Kommt eine Nachricht an einen bestimmten Computer nicht an, hebt sie der letzte Sendemast oder Ender-Sender
     * auf dem Weg in seinem Briefkasten auf (nur wenn {@code store}).
     *
     * @return Anzahl der Computer, die sie bekommen haben
     */
    public static int transmit(@Nullable Computer from, Collection<RadioBlockEntity> origins, Message m, boolean store) {
        List<RadioBlockEntity> reached = reach(origins, m);
        Set<Computer> got = new HashSet<>();
        boolean toTarget = false;
        for (RadioBlockEntity r : reached) {
            for (Computer c : r.computers()) {
                if (c == from || !accepts(c, m) || !got.add(c)) continue;
                c.queueEvent("enet_message", (double) m.sender(), NetworkApi.copy(m.payload()), m.protocol(), m.encrypted());
                if (c.getId() == m.target()) toTarget = true;
            }
        }
        if (store && m.target() >= 0 && !toTarget) {
            RadioBlockEntity box = null;
            for (RadioBlockEntity r : reached) {
                if (r.kind().chunkLoader && (origins.contains(r) || r.forwards(m))) box = r;
            }
            if (box != null) box.storeMail(m);
        }
        return got.size();
    }

    /** Laufende Computer, die dieser gerade über Funk erreicht und die ihn lesen dürfen (Schlüssel, Sicherheitsblock). */
    public static Set<Computer> linked(Computer from, String protocol) {
        Message m = message(from, -1, null, protocol);
        Set<Computer> out = new HashSet<>();
        for (RadioBlockEntity r : reach(radiosOf(from), m)) {
            for (Computer c : r.computers()) if (c != from && c.isOn() && EnetCrypt.readable(m, c)) out.add(c);
        }
        return out;
    }

    /** Computer in Reichweite, die das Protokoll anbieten (enet.host); hostname null = alle. */
    public static List<Integer> lookup(Computer from, Collection<RadioBlockEntity> origins, Message m, @Nullable String hostname) {
        List<Integer> out = new ArrayList<>();
        Set<Computer> seen = new HashSet<>();
        for (RadioBlockEntity r : reach(origins, m)) {
            for (Computer c : r.computers()) {
                if (c == from || !c.isOn() || !seen.add(c)) continue;
                EnetState st = EnetState.of(c);
                String name = st.hosts.get(m.protocol());
                if (st.open && name != null && EnetCrypt.readable(m, c) && (hostname == null || hostname.equals(name))) out.add(c.getId());
            }
        }
        out.sort(null);
        return out;
    }
}
