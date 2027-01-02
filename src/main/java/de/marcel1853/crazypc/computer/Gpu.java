package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.block.MonitorBlockEntity;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaKilled;
import de.marcel1853.crazypc.lua.LuaState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Grafikkarte eines Computers: Stufe, Pixelbudget pro Tick, Auslastung (für Strom und Hitze)
 * und das Ziel, auf das gezeichnet wird (eigener Bildschirm oder ein Monitor).
 */
public final class Gpu {
    /** Höchstzahl Pixel pro Bildschirm je Stufe (Index = Stufe). */
    private static final int[] MAX_PIXELS = {0, 64_000, 256_000, 512_000};
    /** Pixel pro Zelle, von fein nach grob – die feinste, die unter die Grenze passt, wird genommen. */
    private static final int[][] CELLS = {{6, 9}, {4, 6}, {2, 3}, {1, 1}};

    private final Computer computer;
    public final HoloBudget holo = new HoloBudget();
    private @Nullable PartKind kind;
    /** Pixel pro Tick aller Karten zusammen. */
    private volatile int budget;
    private final AtomicLong used = new AtomicLong();
    private final Object tickLock = new Object();
    private long tickCounter;
    private volatile double load;
    /** Gebundenes Ziel: null = eigener Bildschirm, sonst Seite/Name des Monitors. */
    private volatile @Nullable String bound;

    Gpu(Computer computer) {
        this.computer = computer;
    }

    void reset(Hardware hw) {
        kind = hw.gpu();
        holo.reset(hw);
        budget = Math.max(1, hw.pixelsPerTick());
        used.set(0);
        load = 0;
        bound = null;
        computer.terminal.setColor(kind != null);
    }

    public int tier() {
        PartKind k = kind;
        return k == null ? 0 : k.tier;
    }

    public double load() {
        return kind == null ? 0 : Math.min(1, load + holo.load());
    }

    /** Server-Tick: Auslastung messen, Budget erneuern, wartende Zeichenbefehle wecken. */
    void tick() {
        PartKind k = kind;
        if (k == null) return;
        double u = Math.min(1.0, used.getAndSet(0) / (double) budget);
        load = load * 0.85 + u * 0.15;
        synchronized (tickLock) {
            tickCounter++;
            tickLock.notifyAll();
        }
    }

    /** Lua-Thread: Pixel verbuchen; ist das Budget dieses Ticks verbraucht, auf den nächsten warten. */
    void charge(int pixels) {
        PartKind k = kind;
        if (k == null || pixels <= 0) return;
        while (used.get() >= budget) {
            synchronized (tickLock) {
                long t = tickCounter;
                while (tickCounter == t) {
                    LuaState L = computer.lua();
                    if (L == null || L.killed) throw new LuaKilled();
                    try {
                        tickLock.wait(100);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new LuaKilled();
                    }
                }
            }
        }
        used.addAndGet(pixels);
    }

    // ==================================================================
    // Ziel
    // ==================================================================

    PartKind requireKind() {
        PartKind k = kind;
        if (k == null) throw new LuaError(tr("Keine Grafikkarte eingebaut"));
        return k;
    }

    void bind(@Nullable String side) {
        if (side != null) monitorTerminal(side);   // prüft, ob es den Monitor gibt und ob er erlaubt ist
        bound = side;
    }

    @Nullable String bound() {
        return bound;
    }

    /** Terminal des gebundenen Ziels. */
    Terminal target() {
        String side = bound;
        return side == null ? computer.terminal : monitorTerminal(side);
    }

    private Terminal monitorTerminal(String side) {
        if (!(computer.getPeripheral(side) instanceof MonitorBlockEntity m)) throw new LuaError(tr("Kein Monitor an ") + side);
        checkMonitorAllowed(computer, side);
        Terminal t = m.terminal;
        if (t == null) throw new LuaError(tr("Monitor nicht bereit"));
        return t;
    }

    /** Pixelebene des Ziels (wird bei Bedarf angelegt, Auflösung nach Stufe). */
    PixelBuffer pixels() {
        PartKind k = requireKind();
        Terminal t = target();
        int[] cell = cellSize(k.tier, t.getWidth(), t.getHeight());
        PixelBuffer p = t.getPixels();
        if (p == null || p.cellW() != cell[0] || p.cellH() != cell[1]) p = t.enablePixels(cell[0], cell[1]);
        return p;
    }

    /** Größte Pixel-pro-Zelle-Stufe, die zur Grafikkarte passt und unter die Pixelgrenze fällt. */
    static int[] cellSize(int tier, int termW, int termH) {
        int maxCell = tier >= 3 ? 0 : tier == 2 ? 1 : 2;
        for (int i = maxCell; i < CELLS.length; i++) {
            int[] c = CELLS[i];
            long n = (long) termW * c[0] * termH * c[1];
            if (n <= MAX_PIXELS[tier] && termW * c[0] <= PixelBuffer.MAX_SIDE && termH * c[1] <= PixelBuffer.MAX_SIDE) return c;
        }
        return CELLS[CELLS.length - 1];
    }

    /** Nach dem Zeichnen: Bildschirm zum Senden markieren. */
    void changed() {
        target().markDirty();
    }

    // ==================================================================
    // Monitor-Grenze
    // ==================================================================

    /** Monitore an diesem Computer in fester Reihenfolge (erst Seiten, dann Netzwerkmonitore nach Namen). */
    static List<String> monitorSides(Computer c) {
        List<String> out = new ArrayList<>();
        for (String side : c.peripheralNames()) {
            if (c.getPeripheral(side) instanceof MonitorBlockEntity) out.add(side);
        }
        return out;
    }

    /** Wirft einen Fehler, wenn der Monitor über der Grenze der Grafikkarte liegt. */
    public static void checkMonitorAllowed(Computer c, String side) {
        Hardware hw = c.hardware();
        int max = hw == null ? 1 : hw.maxMonitors();
        int index = monitorSides(c).indexOf(side);
        if (index >= max) {
            throw new LuaError(max == 1
                    ? tr("Ohne Grafikkarte kann der Computer nur 1 Monitor ansteuern")
                    : tr("Die Grafikkarte schafft höchstens ") + max + tr(" Monitore"));
        }
    }
}
