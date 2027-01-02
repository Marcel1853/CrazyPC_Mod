package de.marcel1853.crazypc.suit;

import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.ComputerHost;
import de.marcel1853.crazypc.computer.DirMount;
import de.marcel1853.crazypc.computer.FileSystem;
import de.marcel1853.crazypc.computer.Hardware;
import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.computer.ProgramHost;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.item.Media;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Laufende Rüstung eines Spielers: eingebauter Rechner mit dem Programm von der NVMe, Gesicht und Einblendung.
 * Gibt es nur, solange er die Brustplatte oder einen Helm trägt. Server-Thread.
 */
public final class SuitSession implements ComputerHost, ProgramHost {
    /** Verbrauch je Tick, solange das Programm läuft. */
    static final int PROGRAM_USE = 4;
    /** So oft gehen Gesicht und Einblendung höchstens hinaus. */
    private static final int SEND = 4;
    private static final int ERROR = 14;
    /** Fest eingebaut. Der Kreativ-Kühler steht für: wird nicht warm. */
    private static final Hardware BUILT_IN = new Hardware(PartKind.CPU_2, List.of(PartKind.RAM_3), null, -1, List.of(PartKind.CREATIVE_COOLER),
            List.of(), List.of(), null, -1, List.of());
    private static final Map<UUID, SuitSession> ALL = new HashMap<>();

    volatile ServerPlayer player;
    private final Computer computer;
    private final Terminal screen = new Terminal(Computer.TERM_WIDTH, Computer.TERM_HEIGHT, true);
    final SuitPanels panels = new SuitPanels();
    public final SuitShield shield = new SuitShield();
    int nextScan;
    /** Laufwerk, für das der Start schon versucht wurde; −1 = noch keins. */
    private int drive = -1;
    private boolean failed;
    private int age;
    private String problem = "";
    /** Ergebnis des beendeten Programms, vom Lua-Thread gemeldet. */
    volatile @Nullable Boolean ended;
    SuitFace face = SuitFace.AUTO;
    private SuitFace sent = SuitFace.AUTO;

    private SuitSession(ServerPlayer player) {
        this.player = player;
        computer = new Computer(this);
        computer.language = player.clientInformation().language();
    }

    // ------------------------------------------------------------------ Verwaltung

    public static @Nullable SuitSession of(ServerPlayer p) {
        return ALL.get(p.getUUID());
    }

    public static void tick(ServerPlayer p) {
        SuitSession s = ALL.get(p.getUUID());
        if (s != null) s.run(p);
    }

    /** Jede Sekunde: Rechner starten oder anhalten, je nachdem, was der Spieler trägt. */
    public static void check(ServerPlayer p) {
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        boolean wears = Suit.isChest(chest) || Suit.wears(p, EquipmentSlot.HEAD);
        SuitSession s = ALL.get(p.getUUID());
        if (!wears) {
            if (s != null) close(p);
            return;
        }
        if (s == null) ALL.put(p.getUUID(), s = new SuitSession(p));
        s.player = p;
        s.computer.language = p.clientInformation().language();
        int now = Suit.powered(p) ? SuitDrive.id(p.level().getServer(), chest) : -1;
        s.shield.second(p);
        if (now == s.drive) return;
        s.stop();
        s.drive = now;
        if (now >= 0) s.computer.turnOn();
    }

    /** Ausgezogen oder abgemeldet. */
    public static void close(ServerPlayer p) {
        SuitSession s = ALL.remove(p.getUUID());
        if (s == null) return;
        s.stop();
        s.computer.killThread();
        if (!p.hasDisconnected()) send(p, s.panels.poll());
    }

    public static void forgetAll() {
        ALL.values().forEach(s -> s.computer.killThread());
        ALL.clear();
    }

    /** Jemand kommt in Sichtweite und braucht das aktuelle Gesicht. */
    static void show(ServerPlayer wearer, ServerPlayer viewer) {
        SuitSession s = of(wearer);
        if (s != null && s.sent != SuitFace.AUTO) send(viewer, new SuitPayloads.Face(wearer.getId(), s.sent));
    }

    /** Testspieler haben keine echte Verbindung, sie bekommen nichts. */
    static void send(ServerPlayer p, CustomPacketPayload what) {
        if (p.connection.hasChannel(what.type())) PacketDistributor.sendToPlayer(p, what);
    }

    // ------------------------------------------------------------------ Betrieb

    private void run(ServerPlayer p) {
        player = p;
        if (computer.isOn()) Lang.with(() -> computer.language, computer::tick);
        Boolean ok = ended;
        if (ok != null) {
            ended = null;
            finish(ok);
        }
        if (++age % SEND != 0) return;
        if (Suit.wears(p, EquipmentSlot.HEAD)) {
            SuitFace now = face == SuitFace.AUTO ? SuitFace.named(mood()) : face;
            if (!now.equals(sent)) {
                sent = now;
                for (ServerPlayer near : p.serverLevel().getChunkSource().chunkMap.getPlayers(p.chunkPosition(), false)) send(near, new SuitPayloads.Face(p.getId(), now));
            }
        }
        SuitPayloads.Hud hud = panels.poll();
        if (hud != null) send(p, hud);
    }

    static String cut(String text) {
        String s = text.replace('\n', ' ');
        return s.length() > SuitPanels.TEXT ? s.substring(0, s.offsetByCodePoints(0, Math.min(SuitPanels.TEXT - 1, s.codePointCount(0, s.length())))) + "…" : s;
    }

    /** Gesicht nach Lage, wenn das Programm keins vorgibt. */
    private String mood() {
        if (failed) return "error";
        if (!Suit.powered(player)) return "off";
        if (player.getHealth() <= player.getMaxHealth() * 0.3f) return "scared";
        if (player.isSleeping() || Suit.percent(player.getItemBySlot(EquipmentSlot.CHEST)) < 10) return "tired";
        int now = player.tickCount;
        boolean fight = player.getLastHurtMob() != null && now - player.getLastHurtMobTimestamp() < 100 || player.getLastHurtByMob() != null && now - player.getLastHurtByMobTimestamp() < 100;
        return fight ? "angry" : "normal";
    }

    /** Taste „Programm starten oder anhalten“. */
    void toggle() {
        if (computer.isOn()) stop();
        else if (drive >= 0) computer.turnOn();
    }

    public void key(int n, boolean down) {
        computer.queueEvent(down ? "suit_key" : "suit_key_up", (double) n);
    }

    void hurt(float damage) {
        computer.queueEvent("suit_hurt", (double) damage);
    }

    boolean running() {
        return computer.isOn();
    }

    private void stop() {
        if (computer.isOn()) computer.shutdown();
        failed = false;
        face = SuitFace.AUTO;
        panels.reset();
    }

    /** Für Tests: der eingebaute Rechner. */
    public Computer computer() {
        return computer;
    }

    public SuitFace shown() {
        return sent;
    }

    /** Für Tests: Zeilen eines Feldes und ausgeblendete Anzeigen. */
    public List<SuitPayloads.Line> shownLines(String panel) {
        return panels.lines(panel);
    }

    public int hidden() {
        return panels.hidden();
    }

    /** Das Programm ist zu Ende (aus bios.lua): alles wie vorher, nach einem Fehler steht dessen Text im Visier. */
    private void finish(boolean ok) {
        failed = !ok;
        if (failed && problem.isEmpty()) problem = lastText();
        face = SuitFace.AUTO;
        panels.reset();
        if (failed) panels.line(SuitPanels.MAIN, 0, new SuitPayloads.Line(cut(problem), 0xFFFF6B6B, -1));
    }

    /** Die Fehlermeldung steht in den letzten Ausgaben; lange sind umbrochen, vorn steht die Datei. */
    private String lastText() {
        String last = "?";
        for (int y = screen.getHeight() - 1; y >= 0; y--) {
            String s = screen.getLine(y).strip();
            if (s.contains(".lua:")) return s;
            if (!s.isEmpty() && last.equals("?")) last = s;
        }
        return last;
    }

    // ------------------------------------------------------------------ ProgramHost

    @Override
    public de.marcel1853.crazypc.security.PlayerRef placedBy() {
        return de.marcel1853.crazypc.security.PlayerRef.of(player);
    }

    @Override
    public Terminal screen() {
        return screen;
    }

    @Override
    public void starting() {
        screen.reset();
        ended = null;
        problem = "";
        failed = false;
        face = SuitFace.AUTO;
        panels.reset();
    }

    @Override
    public void log(int color, String text) {
        if (color != ERROR) return;
        problem = text;
        ended = false;
    }

    @Override
    public Hardware hardware() {
        return BUILT_IN;
    }

    @Override
    public @Nullable String problem() {
        return drive < 0 ? "Keine NVMe eingesteckt" : null;
    }

    @Override
    public FileSystem.Mount medium(MinecraftServer server) {
        return new DirMount(Ids.driveDir(server, drive), Media.of(SuitDrive.get(player.getItemBySlot(EquipmentSlot.CHEST))).capacity);
    }

    // ------------------------------------------------------------------ ComputerHost

    @Override
    public ProgramHost program() {
        return this;
    }

    @Override
    public Level getLevel() {
        return player.level();
    }

    @Override
    public BlockPos getBlockPos() {
        return player.blockPosition();
    }

    @Override
    public Direction getFacing() {
        return player.getDirection();
    }

    /** Rechner gibt es nur mit Laufwerk, dessen Nummer genügt. Der große Abstand hält sie von echten Computern fern. */
    @Override
    public int getComputerId() {
        return 1_000_000 + drive;
    }

    @Override
    public @Nullable String getLabel() {
        return null;
    }

    @Override
    public void setLabel(@Nullable String label) {
    }

    @Override
    public Hardware readHardware() {
        return BUILT_IN;
    }

    @Override
    public boolean hasEnergyFor(double perTick) {
        return !CrazyConfig.energyEnabled() || Suit.powered(player);
    }

    @Override
    public boolean isOverheated() {
        return false;
    }

    @Override
    public void onComputerStateChanged() {
    }

    /** Leiser als ein Computer im Zimmer. */
    @Override
    public void playSound(SoundEvent sound) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.15f, 1.4f);
    }

    @Override
    public void notifyRedstoneChanged() {
    }

    @Override
    public double getTemperature() {
        return 20;
    }

    @Override
    public int getEnergyStored() {
        return Suit.get(player.getItemBySlot(EquipmentSlot.CHEST));
    }

    @Override
    public int getEnergyCapacity() {
        return Suit.CAPACITY;
    }

    @Override
    public double getEnergyUsage() {
        return PROGRAM_USE;
    }

    @Override
    public int hostSlot() {
        return -1;
    }

    @Override
    public boolean wired() {
        return false;
    }

    @Override
    public boolean hasSides() {
        return false;
    }
}
