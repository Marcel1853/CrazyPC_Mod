package de.marcel1853.crazypc.computer;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * Welche Computer ein Gerät benutzen und unter welchem Namen. Ein Gerät kann am selben Computer mehrfach hängen:
 * direkt an einer Seite („top“) und zugleich über eine Leitung („monitor_0“).
 */
public final class Attachments {
    private final Map<Computer, List<String>> names = new ConcurrentHashMap<>();

    /** Liefert true, wenn der Computer vorher noch gar nicht angeschlossen war. */
    public boolean add(Computer c, String name) {
        prune();
        List<String> now = names.merge(c, List.of(name), (a, b) -> a.contains(name) ? a
                : java.util.stream.Stream.concat(a.stream(), b.stream()).toList());
        return now.size() == 1;
    }

    /** Liefert true, wenn der Computer jetzt gar nicht mehr angeschlossen ist. */
    public boolean remove(Computer c, String name) {
        return names.computeIfPresent(c, (k, a) -> {
            List<String> left = a.stream().filter(n -> !n.equals(name)).toList();
            return left.isEmpty() ? null : left;
        }) == null;
    }

    /** Computer, deren Chunk entladen wurde, melden sich nie ab; beim nächsten Laden kommen sie als neue zurück. */
    private void prune() {
        names.keySet().removeIf(Computer::isGone);
    }

    public void clear() {
        names.clear();
    }

    public boolean isEmpty() {
        prune();
        return names.isEmpty();
    }

    public boolean containsKey(Computer c) {
        return names.containsKey(c);
    }

    public Set<Computer> keySet() {
        prune();
        return names.keySet();
    }

    /** Jeder Computer genau einmal, mit dem Namen, unter dem er das Gerät zuerst gesehen hat. */
    public void forEach(BiConsumer<Computer, String> action) {
        names.forEach((c, a) -> action.accept(c, a.getFirst()));
    }

    /** Jeder Computer mit jedem Namen: für Ereignisse, bei denen Programme den Namen vergleichen (z. B. monitor_touch). */
    public void eachName(BiConsumer<Computer, String> action) {
        names.forEach((c, a) -> a.forEach(n -> action.accept(c, n)));
    }
}
