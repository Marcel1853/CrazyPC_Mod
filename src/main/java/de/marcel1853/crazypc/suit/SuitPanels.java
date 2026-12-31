package de.marcel1853.crazypc.suit;

import de.marcel1853.crazypc.lua.LuaError;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static de.marcel1853.crazypc.Lang.tr;

/** Was ein Programm im Visier zeigt: bis zu acht Felder, dazu die ausgeblendeten Anzeigen von Minecraft. Server-Thread. */
final class SuitPanels {
    static final int MAX = 8, LINES = 10, TEXT = 48;
    /** Dieses Feld gibt es immer; oben steht der Akku. */
    static final String MAIN = "main";
    /** Reihenfolge = Bit im Paket. */
    static final List<String> PARTS = List.of("health", "food", "armor", "air", "experience", "hotbar", "battery");
    static final List<String> ANCHORS = List.of("topleft", "top", "topright", "left", "center", "right", "bottomleft", "bottom", "bottomright");
    private static final SuitPayloads.Place START = new SuitPayloads.Place(0, 6, 6, 0, 100, true);

    private static final class Panel {
        SuitPayloads.Place place;
        final SuitPayloads.Line[] lines = new SuitPayloads.Line[LINES];

        Panel(SuitPayloads.Place place) {
            this.place = place;
            Arrays.fill(lines, SuitPayloads.Line.EMPTY);
        }

        /** Bis zur letzten benutzten Zeile. */
        List<SuitPayloads.Line> used() {
            int n = LINES;
            while (n > 0 && lines[n - 1].equals(SuitPayloads.Line.EMPTY)) n--;
            return List.of(Arrays.copyOf(lines, n));
        }
    }

    private final Map<String, Panel> panels = new LinkedHashMap<>();
    /** Seit dem letzten Senden geändert oder entfernt. */
    private final Set<String> changed = new LinkedHashSet<>();
    private int hidden;
    private boolean dirty;

    SuitPanels() {
        reset();
    }

    /** Alles wie ohne Programm: Herzen und Hunger sind wieder da. */
    void reset() {
        changed.addAll(panels.keySet());
        changed.add(MAIN);
        panels.clear();
        panels.put(MAIN, new Panel(START));
        hidden = 0;
        dirty = true;
    }

    void place(String name, SuitPayloads.Place place) {
        Panel p = panels.get(name);
        if (p == null) {
            if (panels.size() >= MAX) return;
            panels.put(name, p = new Panel(place));
        } else if (p.place.equals(place)) return;
        p.place = place;
        change(name);
    }

    void remove(String name) {
        if (name.equals(MAIN)) clear(MAIN);
        else if (panels.remove(name) != null) change(name);
    }

    void line(String name, int n, SuitPayloads.Line line) {
        Panel p = panels.get(name);
        if (p == null || p.lines[n].equals(line)) return;
        p.lines[n] = line;
        change(name);
    }

    void clear(String name) {
        for (int i = 0; i < LINES; i++) line(name, i, SuitPayloads.Line.EMPTY);
    }

    void hide(int mask, boolean hide) {
        int now = hide ? hidden | mask : hidden & ~mask;
        if (now == hidden) return;
        hidden = now;
        dirty = true;
    }

    private void change(String name) {
        changed.add(name);
        dirty = true;
    }

    /** Nur das Geänderte; null, wenn alles beim Alten ist. */
    SuitPayloads.@Nullable Hud poll() {
        if (!dirty) return null;
        List<SuitPayloads.Panel> out = new ArrayList<>();
        for (String name : changed) {
            Panel p = panels.get(name);
            out.add(p == null ? new SuitPayloads.Panel(name, START, List.of(), true) : new SuitPayloads.Panel(name, p.place, p.used(), false));
        }
        changed.clear();
        dirty = false;
        return new SuitPayloads.Hud(hidden, out);
    }

    int hidden() {
        return hidden;
    }

    List<SuitPayloads.Line> lines(String name) {
        Panel p = panels.get(name);
        return p == null ? List.of() : p.used();
    }

    static int mask(Object[] names) {
        int mask = 0;
        for (Object o : names) {
            int i = PARTS.indexOf(String.valueOf(o));
            if (i < 0) throw new LuaError(tr("Diese Anzeige gibt es nicht: ") + o + " (" + String.join(", ", PARTS) + ")");
            mask |= 1 << i;
        }
        return names.length == 0 ? (1 << PARTS.size()) - 1 : mask;   // ohne Namen: alle
    }

    static int anchor(String name) {
        int i = ANCHORS.indexOf(name);
        if (i < 0) throw new LuaError(tr("Diesen Platz gibt es nicht: ") + name + " (" + String.join(", ", ANCHORS) + ")");
        return i;
    }
}
