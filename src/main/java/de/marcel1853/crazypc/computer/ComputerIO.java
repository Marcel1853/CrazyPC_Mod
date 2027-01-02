package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.security.NetGuard;
import de.marcel1853.crazypc.security.ReadOnlyPeripheral;
import de.marcel1853.crazypc.security.SecurityLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicIntegerArray;

/** Redstone und Peripherie eines Computers (Oberklasse von {@link Computer}). */
public abstract class ComputerIO {
    public static final String[] SIDES = {"bottom", "top", "back", "front", "left", "right"};

    public final ComputerHost host;
    /** Sprache dessen, der den Computer zuletzt geöffnet hat; null = Sprache des Spiels. */
    public volatile String language;

    // Redstone (Index = Seitennummer aus SIDES)
    protected final AtomicIntegerArray rsOut = new AtomicIntegerArray(6);
    protected final AtomicIntegerArray rsIn = new AtomicIntegerArray(6);
    protected volatile boolean rsOutDirty;

    // Peripherie
    protected final Map<String, Peripheral> peripherals = new ConcurrentHashMap<>();
    protected final Map<Peripheral, String> diskMounts = new ConcurrentHashMap<>();

    /** Musik über angeschlossene Boxen. */
    public final de.marcel1853.crazypc.music.MusicPlayer music = new de.marcel1853.crazypc.music.MusicPlayer((Computer) this);

    /** Wessen Programme hier laufen und ob sie ins Internet dürfen. */
    public final de.marcel1853.crazypc.web.WebTrust trust = new de.marcel1853.crazypc.web.WebTrust((Computer) this);

    /** Alle Geräte an den Seiten und am Kabel. */
    public java.util.Collection<Peripheral> attachedPeripherals() {
        return peripherals.values();
    }

    /** Festplatte, ROM und – mit Soundkarte – der Musikordner der Welt unter /musik und mit Voice-Chat die Lieder der Spieler unter /spieler, das Laufwerk im Erweiterungsblock unter /platte2. */
    static FileSystem createFileSystem(Hardware hw, net.minecraft.server.MinecraftServer server) {
        FileSystem fs = new FileSystem();
        boolean disk = hw.storage() != null && hw.storageId() >= 0;
        fs.mount("", disk ? new DirMount(Ids.driveDir(server, hw.storageId()), hw.storage().capacity) : new EmptyMount());
        fs.mount("rom", RomMount.get());
        if (hw.storage2Id() >= 0) fs.mount("platte2", new DirMount(Ids.driveDir(server, hw.storage2Id()), hw.storage2().capacity));
        if (hw.sound() != null) fs.mount("musik", DirMount.readOnly(Ids.baseDir(server).resolve("musik")));
        if (hw.sound() != null && de.marcel1853.crazypc.music.PlayerMusic.installed()) fs.mount("spieler", new PlayerMusicMount());
        return fs;
    }

    protected ComputerIO(ComputerHost host) {
        this.host = host;
    }

    /** Sein Block ist entladen; Geräte in anderen Chunks vergessen ihn dann (siehe Attachments). */
    private volatile boolean gone;

    public boolean isGone() {
        return gone;
    }

    public void unload() {
        gone = true;
        ((Computer) this).killThread();
    }

    public abstract boolean isOn();

    public abstract void queueEvent(Object... ev);

    public abstract FileSystem fileSystem();

    // ==================================================================
    // Redstone
    // ==================================================================

    public static int sideIndex(String side) {
        for (int i = 0; i < SIDES.length; i++) if (SIDES[i].equals(side)) return i;
        throw new LuaError(tr("Ungültige Seite: ") + side + " (top, bottom, left, right, front, back)");
    }

    /** Wandelt eine relative Seite in eine Weltrichtung um. */
    public static Direction toWorld(Direction facing, int side) {
        return switch (side) {
            case 0 -> Direction.DOWN;
            case 1 -> Direction.UP;
            case 2 -> facing.getOpposite();
            case 3 -> facing;
            case 4 -> facing.getClockWise();
            default -> facing.getCounterClockWise();
        };
    }

    /** Weltrichtung einer Seite dieses Computers; beim Roboter sind links und rechts seine eigenen. */
    private Direction worldSide(int side) {
        return toWorld(host.getFacing(), host.ownView() && side >= 4 ? 9 - side : side);
    }

    public int getOutput(int side) {
        return rsOut.get(side);
    }

    public void setOutput(int side, int value) {
        value = Math.max(0, Math.min(15, value));
        if (rsOut.getAndSet(side, value) != value) rsOutDirty = true;
    }

    public int getInput(int side) {
        return rsIn.get(side);
    }

    /** Ausgangssignal für eine Weltrichtung (vom Block abgefragt). */
    public int getOutputTowards(Direction world) {
        if (!isOn()) return 0;
        for (int i = 0; i < 6; i++) if (worldSide(i) == world) return rsOut.get(i);
        return 0;
    }

    protected void flushRedstone() {
        if (!rsOutDirty) return;
        rsOutDirty = false;
        host.notifyRedstoneChanged();
    }

    protected void updateRedstoneInputs(boolean fireEvent) {
        Level level = host.getLevel();
        if (level == null || !host.hasSides()) return;
        BlockPos pos = host.getBlockPos();
        boolean changed = false;
        for (int i = 0; i < 6; i++) {
            Direction d = worldSide(i);
            int v = level.getSignal(pos.relative(d), d);
            if (rsIn.getAndSet(i, v) != v) changed = true;
        }
        if (changed && fireEvent) queueEvent("redstone");
    }

    // ==================================================================
    // Peripherie
    // ==================================================================

    public Peripheral getPeripheral(String side) {
        return peripherals.get(side);
    }

    public Map<String, Peripheral> getPeripherals() {
        return peripherals;
    }

    public void scanPeripherals(boolean fireEvents) {
        Level level = host.getLevel();
        if (level == null) return;
        if (host.hasSides()) {
            for (int i = 0; i < 6; i++) {
                Direction d = worldSide(i);
                Peripheral now = null;
                SecurityLevel may = level instanceof net.minecraft.server.level.ServerLevel ? NetGuard.touch(level, host.getBlockPos(), host.getBlockPos().relative(d)) : SecurityLevel.USE;
                if (may == SecurityLevel.BLOCKED) {
                    now = null;   // Gerät eines geschützten Netzes, fremder Computer
                } else if (level.getBlockEntity(host.getBlockPos().relative(d)) instanceof PeripheralProvider pp) {
                    now = pp.getPeripheral(d.getOpposite());
                } else {   // Kiste, Tank, Stromspeicher … auch aus anderen Mods
                    now = de.marcel1853.crazypc.world.BlockPeripheral.at(level, host.getBlockPos().relative(d), d.getOpposite(), false);
                }
                setPeripheral(SIDES[i], now != null && may == SecurityLevel.VIEW ? new ReadOnlyPeripheral(now) : now, fireEvents);
            }
        }
        if (host.wired()) scanNetwork(level, fireEvents);
    }

    private void setPeripheral(String name, Peripheral now, boolean fireEvents) {
        Peripheral old = peripherals.get(name);
        if (old == now || old instanceof ReadOnlyPeripheral && old.equals(now)) return;
        if (old != null) {
            peripherals.remove(name);
            old.detach((Computer) this, name);
            if (fireEvents) queueEvent("peripheral_detach", name);
        }
        if (now != null) {
            peripherals.put(name, now);
            now.attach((Computer) this, name);
            if (fireEvents) queueEvent("peripheral", name);
        }
    }

    // ==================================================================
    // Netzwerk (Kabel)
    // ==================================================================

    private long netVersion = -1;
    private int netTicks;
    protected volatile WiredNetworks.View network = WiredNetworks.View.EMPTY;

    public WiredNetworks.View network() {
        return network;
    }

    /** Geräte im Netzwerk unter ihrem Namen anhängen; nur neu suchen, wenn sich Leitungen geändert haben. */
    private void scanNetwork(Level level, boolean fireEvents) {
        long v = WiredNetworks.version();
        if (v == netVersion && ++netTicks < 10) return;
        netVersion = v;
        netTicks = 0;
        WiredNetworks.View view = WiredNetworks.view(level, host.getBlockPos(), (Computer) this);
        network = view;
        for (String name : java.util.List.copyOf(peripherals.keySet())) {
            if (isSide(name)) continue;
            if (!view.peripherals().containsKey(name)) setPeripheral(name, null, fireEvents);
        }
        for (Map.Entry<String, Peripheral> e : view.peripherals().entrySet()) {
            if (isSide(e.getKey())) continue;
            setPeripheral(e.getKey(), e.getValue(), fireEvents);
        }
    }

    /** Nach dem Ein- oder Ausschalten: Netzwerk beim nächsten Suchen ganz neu aufbauen. */
    protected void resetNetwork() {
        netVersion = -1;
        network = WiredNetworks.View.EMPTY;
    }

    /** Alle Gerätenamen: erst die Seiten, dann die Netzwerkgeräte alphabetisch. */
    public java.util.List<String> peripheralNames() {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String s : SIDES) if (peripherals.containsKey(s)) out.add(s);
        java.util.List<String> net = new java.util.ArrayList<>();
        for (String n : peripherals.keySet()) if (!isSide(n)) net.add(n);
        net.sort(null);
        out.addAll(net);
        return out;
    }

    public static boolean isSide(String name) {
        for (String s : SIDES) if (s.equals(name)) return true;
        return false;
    }

    /** Hängt eine Diskette ein und liefert den Einhängepunkt ("disk", "disk2" …). */
    public String mountDisk(Peripheral drive, FileSystem.Mount mount) {
        unmountDisk(drive);
        String name = "disk";
        int i = 2;
        while (fileSystem().isMounted(name)) name = "disk" + i++;
        fileSystem().mount(name, mount);
        diskMounts.put(drive, name);
        return name;
    }

    public void unmountDisk(Peripheral drive) {
        String name = diskMounts.remove(drive);
        if (name != null && fileSystem() != null) fileSystem().unmount(name);
    }

    public String getDiskMount(Peripheral drive) {
        return diskMounts.get(drive);
    }
}
