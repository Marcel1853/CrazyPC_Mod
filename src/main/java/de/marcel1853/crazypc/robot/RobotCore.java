package de.marcel1853.crazypc.robot;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.DirMount;
import de.marcel1853.crazypc.computer.FileSystem;
import de.marcel1853.crazypc.computer.Hardware;
import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.computer.ProgramHost;
import de.marcel1853.crazypc.computer.ProgramMedia;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.item.Media;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.List;

/**
 * Alles, was beim Fahren mit umzieht: Inventar, Steckplätze, Gesicht und die Aufträge aus dem Lua-Programm.
 * Der Block verschwindet und entsteht einen Platz weiter neu, dieses Objekt bleibt dasselbe. Nur auf dem Server-Thread benutzen.
 */
public final class RobotCore implements ProgramHost {
    private static final int ERROR = 14;
    public static final int ITEMS = 16, LEFT = 0, RIGHT = 1, BACK = 2, GEAR = 3;
    /** Ticks je Block oder Drehung. */
    public static final int DURATION = 8;
    public static final int MOVE_ENERGY = 40, TURN_ENERGY = 10, DIG_ENERGY = 60, WORK_ENERGY = 10;

    /** Ein Auftrag aus dem Programm; die Nummer kommt im Ereignis robot_done zurück. */
    record Order(int id, String what, @Nullable String direction, int count, @Nullable String item) {
        boolean moves() {
            return RobotApi.MOVES.contains(what);
        }
    }

    /** Letzte Bewegung für die Anzeige: turn 0 = gefahren (from = Richtung), sonst 1 rechts oder −1 links herum. */
    record Motion(int id, int direction, int turn, long since) {
    }

    volatile RobotBlockEntity be;
    public final SimpleContainer items = new SimpleContainer(ITEMS) {
        @Override
        public void setChanged() {
            super.setChanged();
            be.setChanged();
        }
    };
    public final SimpleContainer gear = new SimpleContainer(GEAR) {
        @Override
        public void setChanged() {
            super.setChanged();
            be.gearChanged();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return fits(slot, stack);
        }
    };
    /** Speichermedium mit dem Programm; ohne es hält der Roboter an. */
    public final SimpleContainer medium = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            be.setChanged();
            if (isEmpty() && be.getLevel() != null && be.getComputer().isOn()) stop();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return Media.of(stack) != Media.NONE;
        }
    };
    /** Der Bauplan, nach dem er baut. */
    public final SimpleContainer sheet = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            be.setChanged();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return isPlan(stack);
        }
    };
    public final RobotLog log = new RobotLog();
    /** Das letzte Programm endete mit einem Fehler. */
    volatile boolean failed;
    int selected;
    RobotFace face = RobotFace.AUTO;
    /** Was gerade zu sehen ist, wenn der Roboter selbst entscheidet. */
    String mood = "off";
    Motion motion = new Motion(0, 0, 0, 0);

    private final ArrayDeque<Order> orders = new ArrayDeque<>();
    private @Nullable Order running;
    private @Nullable RobotWorker work;
    private int left, sinceWork = 100;
    final RobotRadio radio = new RobotRadio(this);
    final RobotChunks chunks = new RobotChunks(this);
    final RobotPlan plan = new RobotPlan(this);

    RobotCore(RobotBlockEntity be) {
        this.be = be;
    }

    /** Der Block, in dem er gerade steckt. */
    public RobotBlockEntity be() {
        return be;
    }

    /** Werkzeuge gehören nach links und rechts, Module passen überall. */
    public static boolean fits(int slot, ItemStack stack) {
        return stack.getItem() instanceof RobotModuleItem || slot != BACK && stack.has(DataComponents.TOOL);
    }

    static boolean isPlan(ItemStack stack) {
        return stack.has(ModComponents.PLAN.get());
    }

    public int modules(RobotModule kind) {
        int n = 0;
        for (int i = 0; i < GEAR; i++) if (gear.getItem(i).getItem() instanceof RobotModuleItem m && m.module == kind) n++;
        return n;
    }

    /** Hält das Chunk-Loader-Modul gerade Chunks geladen? */
    public boolean chunkLoading() {
        return chunks.anchor != null;
    }

    public int selected() {
        return selected;
    }

    public RobotFace face() {
        return face;
    }

    public String mood() {
        return mood;
    }

    // ------------------------------------------------------------------ Programm vom Medium

    /** Fest eingebaut. Der Kreativ-Kühler steht für: wird nicht warm. */
    public static final Hardware BUILT_IN = new Hardware(PartKind.CPU_1, List.of(PartKind.RAM_2), null, -1, List.of(PartKind.CREATIVE_COOLER),
            List.of(), List.of(), null, -1, List.of());

    @Override
    public Terminal screen() {
        return log.main();
    }

    @Override
    public void starting() {
        log.clear();
        failed = false;
    }

    @Override
    public void log(int color, String text) {
        log.line(color, text);
        if (color == ERROR) failed = true;
    }

    @Override
    public Hardware hardware() {
        return BUILT_IN;
    }

    @Override
    public @Nullable String problem() {
        return medium.isEmpty() ? "Kein Speichermedium eingesteckt" : null;
    }

    @Override
    public RobotRadio radio() {
        return radio;
    }

    @Override
    public FileSystem.Mount medium(MinecraftServer server) {
        ItemStack s = medium.getItem(0);
        return new DirMount(Ids.driveDir(server, ProgramMedia.idOf(server, s)), Media.of(s).capacity);
    }

    /** Start von Hand; die Texte kommen in der Sprache dieses Spielers. */
    public void start(@Nullable String language) {
        Computer c = be.getComputer();
        if (language != null) c.language = language;
        c.powerOn();
    }

    public void stop() {
        Computer c = be.getComputer();
        if (!c.isOn()) return;
        c.shutdown();
        log.line(8, Lang.tr(c.language, "Angehalten"));
    }

    void select(int slot) {
        selected = slot;
        be.setChanged();
    }

    void setFace(RobotFace f) {
        if (face.same(f)) return;
        face = f;
        be.lookChanged();
    }

    void order(Order o) {
        if (orders.size() < 16) orders.add(o);
        else done(o, tr("Zu viele Aufträge auf einmal"));
    }

    private void done(Order o, @Nullable String problem) {
        Computer c = be.getComputer();
        if (problem == null) c.queueEvent("robot_done", (double) o.id, true);
        else c.queueEvent("robot_done", (double) o.id, false, problem);
    }

    /** Ergebnis einer Arbeit: true, eine Anzahl oder der Grund, warum es nicht ging. */
    private void finish(Order o, Object result) {
        if (result instanceof String problem) done(o, problem);
        else if (result instanceof LuaTable t) be.getComputer().queueEvent("robot_done", (double) o.id, true, t);
        else if (result instanceof Integer n) be.getComputer().queueEvent("robot_done", (double) o.id, true, (double) n);
        else done(o, null);
    }

    /** Steckplatz des Werkzeugs, das gerade arbeitet (für die Anzeige), sonst −1. */
    int swinging() {
        return work == null ? -1 : work.side;
    }

    private void setWork(@Nullable RobotWorker w) {
        int before = swinging();
        work = w;
        if (before != swinging()) be.lookChanged();
    }

    void tick(ServerLevel level) {
        Computer c = be.getComputer();
        radio.tick();
        chunks.tick(level, be.unit().isOn());
        if (!c.isOn()) {
            orders.clear();
            running = null;
            if (work != null) {
                work.stop(level);
                setWork(null);
            }
            if (left > 0) left--;
            setFace(RobotFace.AUTO);
        } else if (work != null) {
            sinceWork = 0;
            Lang.with(() -> c.language, () -> work(level));
        } else if (left > 0) {
            left--;
            sinceWork = 0;
            if (left == 1 && running != null) {   // einen Tick früher melden, dann fährt er ohne Ruckeln weiter
                done(running, null);
                running = null;
            }
        } else if (!orders.isEmpty()) {
            Order o = orders.poll();
            Lang.with(() -> c.language, () -> start(level, o));
        } else if (sinceWork < 100) sinceWork++;
        if (level.getGameTime() % 4 == 0) updateMood(c);
    }

    private void work(ServerLevel level) {
        Object result = work.tick(level);
        if (result == null) return;
        setWork(null);
        finish(running, result);
        running = null;
    }

    private void start(ServerLevel level, Order o) {
        if (!o.moves()) {
            Object begun = RobotWorker.start(level, this, o);
            if (begun instanceof RobotWorker w) {
                running = o;
                setWork(w);
            } else finish(o, begun);
            return;
        }
        String problem = RobotMover.run(level, this, o.what);
        if (problem != null) {
            done(o, problem);
            return;
        }
        running = o;
        left = DURATION;
    }

    /** Zieht den Strom ab; false, wenn er nicht reicht. */
    boolean pay(int amount) {
        if (!CrazyConfig.energyEnabled()) return true;
        int now = be.energy.getAmountAsInt();
        if (now < amount) return false;
        be.energy.set(now - amount);
        return true;
    }

    private void updateMood(Computer c) {
        String now;
        if (failed) now = "error";
        else if (!c.isOn()) now = "off";
        else if (CrazyConfig.energyEnabled() && be.energy.getAmountAsInt() * 100L < be.energyCapacity() * 15L) now = "tired";
        else if (sinceWork < 30) now = "work";
        else now = "normal";
        if (now.equals(mood)) return;
        mood = now;
        be.lookChanged();
    }
}
