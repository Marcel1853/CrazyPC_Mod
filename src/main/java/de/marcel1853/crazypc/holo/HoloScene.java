package de.marcel1853.crazypc.holo;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.lua.LuaError;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/** Die Teile eines Hologramms. Programme ändern sie direkt von ihrem Thread aus, der Server holt sich höchstens einmal je Tick den Stand. */
public final class HoloScene {
    /** Kugeln haben viele Flächen, deshalb gibt es davon weniger. */
    public static final int MAX = 256, MAX_BALLS = 32;

    private final Map<Integer, HoloShape> shapes = new LinkedHashMap<>();
    private int next = 1;
    private boolean held, dirty = true;

    public synchronized int add(HoloShape s) {
        if (shapes.size() >= MAX) throw new LuaError(tr("Das Hologramm ist voll, höchstens so viele Teile: ") + MAX);
        if (s.round() && shapes.values().stream().filter(HoloShape::round).count() >= MAX_BALLS) throw new LuaError(tr("Zu viele Kugeln, höchstens: ") + MAX_BALLS);
        shapes.put(next, s);
        dirty = true;
        return next++;
    }

    /** false, wenn es das Teil nicht gibt. */
    public synchronized boolean change(int id, UnaryOperator<HoloShape> how) {
        HoloShape old = shapes.get(id);
        if (old == null) return false;
        HoloShape now = how.apply(old);
        if (!now.equals(old)) dirty = true;
        shapes.put(id, now);
        return true;
    }

    public synchronized boolean remove(int id) {
        boolean gone = shapes.remove(id) != null;
        dirty |= gone;
        return gone;
    }

    public synchronized void clear() {
        dirty |= !shapes.isEmpty();
        shapes.clear();
    }

    public synchronized int size() {
        return shapes.size();
    }

    /** Solange gehalten wird, sehen die Spieler das alte Bild. */
    public synchronized void hold(boolean on) {
        held = on;
    }

    public synchronized void touch() {
        dirty = true;
    }

    /** Alle Teile, wenn es etwas Neues zu zeigen gibt, sonst null. */
    synchronized @org.jspecify.annotations.Nullable List<HoloShape> poll() {
        if (!dirty || held) return null;
        dirty = false;
        return List.copyOf(shapes.values());
    }
}
