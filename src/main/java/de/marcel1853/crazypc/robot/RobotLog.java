package de.marcel1853.crazypc.robot;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.lua.LuaError;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Ausgaben von Roboter und Automatik-Lok: der Tab „Log“ und alle, die das Programm aufmacht. Nur zum Ansehen, ohne Eingabe. */
public final class RobotLog {
    public static final int WIDTH = 52, HEIGHT = 17, HISTORY = 80, MAX = 6, NAME = 20;

    public record Tab(String name, Terminal screen) {
    }

    private final List<Tab> tabs = new CopyOnWriteArrayList<>(List.of(create("Log")));

    private static Tab create(String name) {
        return new Tab(name, new Terminal(WIDTH, HEIGHT, true, HISTORY));
    }

    public List<Tab> tabs() {
        return tabs;
    }

    public Terminal main() {
        return tabs.getFirst().screen;
    }

    public void clear() {
        while (tabs.size() > 1) tabs.removeLast();
        main().reset();
    }

    /** Tab mit diesem Namen; neu, wenn es ihn noch nicht gibt. */
    public synchronized Tab open(String name) {
        if (name.isBlank() || name.length() > NAME) throw new LuaError(tr("Ein Tab-Name hat 1 bis 20 Zeichen"));
        for (Tab t : tabs) if (t.name.equals(name)) return t;
        if (tabs.size() >= MAX) throw new LuaError(tr("Mehr als 6 Tabs gehen nicht"));
        Tab t = create(name);
        tabs.add(t);
        return t;
    }

    /** Meldung des Geräts selbst, immer in eine eigene Zeile. */
    public void line(int color, String text) {
        Terminal t = main();
        if (t.getCursorX() > 0) newline(t);
        int before = t.getTextColor();
        t.setTextColor(color);
        t.write(text);
        t.setTextColor(before);
        newline(t);
    }

    private static void newline(Terminal t) {
        if (t.getCursorY() + 1 < HEIGHT) t.setCursorPos(0, t.getCursorY() + 1);
        else {
            t.scroll(1);
            t.setCursorPos(0, HEIGHT - 1);
        }
    }

    /** Nummer der letzten beschriebenen Zeile im Log, -1 = leer. */
    int lastLine() {
        for (int y = HEIGHT - 1; y >= 0; y--) if (!main().getLine(y).isBlank()) return y;
        return -1;
    }
}
