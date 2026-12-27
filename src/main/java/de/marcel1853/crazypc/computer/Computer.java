package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaKilled;
import de.marcel1853.crazypc.lua.LuaState;
import de.marcel1853.crazypc.lua.MemoryMeter;
import net.minecraft.server.level.ServerLevel;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * Laufzeit eines Computers auf dem Server. Lua läuft auf einem eigenen virtuellen Thread;
 * alles, was die Welt berührt, wird über {@link #callMain} auf dem Server-Thread erledigt.
 */
public final class Computer extends ComputerIO {
    public static final int TERM_WIDTH = 70, TERM_HEIGHT = 25;

    public enum State { OFF, RUNNING, CRASHED }

    public final Terminal terminal;
    /** Nur beim Roboter: statt CrazyOS läuft das Programm vom Medium. */
    private final ProgramHost program;
    public final Gpu gpu = new Gpu(this);
    private volatile State state = State.OFF;

    private Thread thread;
    private LuaState L;
    private Hardware hw;
    private FileSystem fs;

    private final LinkedBlockingQueue<Object[]> events = new LinkedBlockingQueue<>();
    private final ConcurrentLinkedQueue<Runnable> mainTasks = new ConcurrentLinkedQueue<>();

    // Timer
    private final Map<Integer, Integer> timers = new ConcurrentHashMap<>();
    private final AtomicInteger nextTimerId = new AtomicInteger(1);
    final ClockApi.Alarms alarms = new ClockApi.Alarms();

    // Rechenbudget
    private final Object budgetLock = new Object();
    private long tickCounter;
    private volatile int budgetPerTick = 1000;
    private final AtomicLong stepsUsed = new AtomicLong();
    private volatile double cpuUsage;
    private volatile long ramUsedEstimate;
    private long lastMemoryMeasure;
    private volatile long ticksRunning;

    // vom Server-Thread zwischengespeichert, für Lua lesbar
    volatile long dayTime;
    volatile int day;

    private volatile Boot boot;   // solange er hochfährt
    private int restartIn;            // nach einem Absturz der HDD
    private boolean pendingReboot;
    private boolean pendingShutdown;

    /** Alle laufenden Computer (zum Beenden beim Server-Stopp). */
    private static final java.util.Set<Computer> RUNNING = ConcurrentHashMap.newKeySet();

    public static void killAll() {
        for (Computer c : RUNNING) c.killThread();
        RUNNING.clear();
    }

    public Computer(ComputerHost host) {
        super(host);
        program = host.program();
        terminal = program == null ? new Terminal(TERM_WIDTH, TERM_HEIGHT, true) : program.screen();
    }

    public State getState() {
        return state;
    }

    @Override
    public boolean isOn() {
        return state != State.OFF;
    }

    public Hardware hardware() {
        return hw;
    }

    @Override
    public FileSystem fileSystem() {
        return fs;
    }

    public double getCpuUsage() {
        return state == State.RUNNING ? cpuUsage : 0;
    }

    public long getRamUsed() {
        return state == State.RUNNING ? ramUsedEstimate + music.ramBytes() : 0;
    }

    public long getTicksRunning() {
        return ticksRunning;
    }

    public int getId() {
        return host.getComputerId();
    }

    // ==================================================================
    // Ein- / Ausschalten (nur Server-Thread)
    // ==================================================================

    /** Einschalten mit Startphase (so schaltet ein Spieler ein). */
    public void powerOn() {
        start(true);
    }

    /** Sofort weiterlaufen, z. B. nach dem Laden der Welt. */
    public void turnOn() {
        start(false);
    }

    public boolean isBooting() {
        return boot != null;
    }

    /** Fortschritt beim Hochfahren in Promille, -1 wenn er nicht (mehr) hochfährt. */
    public int bootProgress() {
        Boot b = boot;
        return b == null ? -1 : b.progress();
    }

    private void start(boolean slowly) {
        if (state != State.OFF) return;
        if (program == null) terminal.reset();
        else program.starting();
        hw = host.readHardware();
        String[] problem = Boot.problem(host, hw);
        if (problem != null) {
            showMessage(problem[0], problem[1]);
            return;
        }
        if (program != null && program.problem() != null) {
            showMessage(program.problem(), null);
            return;
        }
        gpu.reset(hw);
        budgetPerTick = hw.stepsPerTick();
        fs = createFileSystem(hw, ((ServerLevel) host.getLevel()).getServer());
        if (program != null) fs.mount("", program.medium(((ServerLevel) host.getLevel()).getServer()));
        events.clear();
        timers.clear();
        alarms.clear();
        mainTasks.clear();
        diskMounts.clear();
        peripherals.clear();
        resetNetwork();
        stepsUsed.set(0);
        cpuUsage = 0;
        ramUsedEstimate = 0;
        ticksRunning = 0;
        lastMemoryMeasure = 0;
        for (int i = 0; i < 6; i++) rsOut.set(i, 0);
        rsOutDirty = true;
        updateRedstoneInputs(false);
        scanPeripherals(false);
        state = State.RUNNING;
        if (slowly && program == null && de.marcel1853.crazypc.config.CrazyConfig.bootTime()) boot = new Boot(this);
        else startSystem();
        host.onComputerStateChanged();
    }

    private void startSystem() {
        host.playSound(de.marcel1853.crazypc.core.init.ModSounds.COMPUTER_START.get());
        LuaState state = new LuaState(this::waitForBudget);
        state.maxTableSize = hw.tableLimit();
        state.maxStringLength = hw.stringLimit();
        state.maxCoroutines = hw.coroutineLimit();
        state.setRemaining(budgetPerTick);
        L = state;
        Apis.install(this, state);
        RUNNING.add(this);
        thread = Thread.ofVirtual().name("crazypc-computer-" + getId()).start(this::run);
    }

    private void showMessage(String line1, String line2) {
        if (program != null) {
            program.log(14, Lang.tr(language, line1));
            host.onComputerStateChanged();
            return;
        }
        terminal.reset();
        terminal.setTextColor(14);
        terminal.setCursorPos(1, 1);
        terminal.write(Lang.tr(language, line1));
        terminal.setTextColor(0);
        terminal.setCursorPos(1, 3);
        terminal.write(Lang.tr(language, line2));
        state = State.OFF;
        host.onComputerStateChanged();
    }

    private void run() {
        LuaState L = this.L;
        Lang.enter(() -> language);
        try {
            String bios = RomMount.get().read("bios.lua");
            L.call(L.load(bios, "bios", null));
            mainTasks.add(this::shutdown);
        } catch (LuaKilled ignored) {
            // ausgeschaltet
        } catch (LuaError e) {
            crash(e.getMessage());
        } catch (Throwable t) {
            CrazyPC.LOGGER.error("CrazyPC: Fehler im Computer {}", getId(), t);
            crash(tr("Java-Fehler: ") + t);
        }
    }

    private void crash(String msg) {
        if (L != null && L.killed) return;
        if (program != null) program.log(14, msg);
        else {
            terminal.setTextColor(14);
            terminal.setBackgroundColor(15);
            terminal.scroll(1);
            terminal.setCursorPos(0, TERM_HEIGHT - 1);
            terminal.write(msg);
            terminal.setCursorBlink(false);
        }
        state = State.CRASHED;
        mainTasks.add(host::onComputerStateChanged);
        mainTasks.add(music::reset);
    }

    /** Die HDD hängt: blauer Bildschirm, dann Neustart von selbst. */
    public void hddCrash() {
        killThread();
        HddCrash.show(terminal, language);
        state = State.CRASHED;
        restartIn = HddCrash.RESTART_TICKS;
        host.onComputerStateChanged();
        host.playSound(de.marcel1853.crazypc.core.init.ModSounds.HDD_CRASH.get());
        host.hddCrashed();
    }

    /** Schaltet sofort aus (Server-Thread). */
    public void shutdown() {
        if (state == State.OFF) return;
        killThread();
        boot = null;
        restartIn = 0;
        state = State.OFF;
        if (program == null) terminal.reset();
        for (int i = 0; i < 6; i++) rsOut.set(i, 0);
        rsOutDirty = true;
        flushRedstone();
        for (Map.Entry<String, Peripheral> e : peripherals.entrySet()) e.getValue().detach(this, e.getKey());
        peripherals.clear();
        resetNetwork();
        diskMounts.clear();
        timers.clear();
        alarms.clear();
        events.clear();
        cpuUsage = 0;
        host.onComputerStateChanged();
        host.playSound(de.marcel1853.crazypc.core.init.ModSounds.COMPUTER_SHUTDOWN.get());
    }

    public void reboot() {
        shutdown();
        powerOn();
    }

    /** Beendet den Lua-Thread, ohne Zustand zu ändern (z. B. beim Entladen des Chunks). */
    public void killThread() {
        RUNNING.remove(this);
        music.reset();
        LuaState l = L;
        if (l != null) l.kill();
        Thread t = thread;
        if (t != null) t.interrupt();
        synchronized (budgetLock) {
            budgetLock.notifyAll();
        }
        thread = null;
        L = null;
    }

    /** Vom Lua-Thread: Herunterfahren / Neustart anfordern. */
    public void requestShutdown(boolean reboot) {
        if (reboot) pendingReboot = true;
        else pendingShutdown = true;
    }

    // ==================================================================
    // Tick (Server-Thread)
    // ==================================================================

    public void tick() {
        if (pendingReboot) {
            pendingReboot = false;
            pendingShutdown = false;
            reboot();
            return;
        }
        if (pendingShutdown) {
            pendingShutdown = false;
            shutdown();
            return;
        }
        if (restartIn > 0 && --restartIn == 0) {
            reboot();
            return;
        }
        if (state == State.OFF) return;
        ServerLevel level = (ServerLevel) host.getLevel();
        dayTime = level.getOverworldClockTime();
        day = (int) (dayTime / 24000L);

        Runnable r;
        int n = 0;
        while (n++ < 256 && (r = mainTasks.poll()) != null) r.run();
        if (state != State.RUNNING) return;
        if (boot != null) {
            if (!boot.tick()) return;
            updateRedstoneInputs(false);
            scanPeripherals(false);
            boot = null;
            startSystem();
        }

        synchronized (budgetLock) {
            tickCounter++;
            budgetLock.notifyAll();
        }
        double used = Math.min(1.0, (stepsUsed.getAndSet(0) + music.cpuSteps()) / (double) Math.max(1, budgetPerTick));
        cpuUsage = cpuUsage * 0.9 + used * 0.1;
        gpu.tick();
        music.tick();
        ticksRunning++;
        if (HddCrash.due(hw, ticksRunning, level.getRandom())) {
            hddCrash();
            return;
        }

        for (Map.Entry<Integer, Integer> t : timers.entrySet()) {
            int left = t.getValue() - 1;
            if (left <= 0) {
                timers.remove(t.getKey());
                queueEvent("timer", (double) t.getKey());
            } else {
                t.setValue(left);
            }
        }
        alarms.tick(dayTime, id -> queueEvent("alarm", (double) id));
        flushRedstone();
        updateRedstoneInputs(true);
        if ((ticksRunning + getId()) % 10 == 0) scanPeripherals(true);   // versetzt, damit nicht alle im selben Tick suchen
    }

    public double getCpuLoadForEnergy() {
        return cpuUsage;
    }

    // ==================================================================
    // Rechenbudget (Lua-Thread)
    // ==================================================================

    private int waitForBudget() throws InterruptedException {
        stepsUsed.addAndGet(budgetPerTick);
        synchronized (budgetLock) {
            long t = tickCounter;
            while (tickCounter == t) {
                LuaState l = L;
                if (l == null || l.killed) throw new InterruptedException();
                budgetLock.wait();
            }
        }
        return Math.max(100, budgetPerTick - music.cpuSteps());   // Musik nimmt Rechenzeit weg
    }

    /** Blockiert bis zum nächsten Ereignis (Lua-Thread, nur außerhalb von Koroutinen). */
    public Object[] pullEvent(LuaState L) {
        int consumed = budgetPerTick - L.getRemaining();
        if (consumed > 0) stepsUsed.addAndGet(consumed);
        if (ticksRunning - lastMemoryMeasure > 100) {
            lastMemoryMeasure = ticksRunning;
            ramUsedEstimate = MemoryMeter.estimate(L, 200_000);
        }
        try {
            Object[] ev = events.take();
            L.setRemaining(budgetPerTick);
            return ev;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LuaKilled();
        }
    }

    @Override
    public void queueEvent(Object... ev) {
        if (state != State.RUNNING) return;
        if (boot != null && !Boot.keeps(ev[0])) return;
        if (events.size() < 256) events.add(ev);
    }

    public int startTimer(double seconds) {
        int id = nextTimerId.getAndIncrement();
        timers.put(id, Math.max(1, (int) Math.round(seconds * 20)));
        return id;
    }

    public void cancelTimer(int id) {
        timers.remove(id);
    }

    /** Führt etwas auf dem Server-Thread aus und wartet auf das Ergebnis (Lua-Thread). */
    public <T> T callMain(Supplier<T> task) {
        return MainCalls.call(mainTasks, this::ticks, task);
    }

    private long ticks() {
        synchronized (budgetLock) {
            return tickCounter;
        }
    }

    /** Führt etwas auf dem Server-Thread aus, ohne zu warten. */
    public void runMain(Runnable task) {
        mainTasks.add(task);
    }

    /** Kosten eines Datenträgerzugriffs (je nach HDD/SSD/NVMe). */
    public void diskAccess(LuaState L) {
        L.consume(hw.accessCost());
    }

    public LuaState lua() {
        return L;
    }
}
