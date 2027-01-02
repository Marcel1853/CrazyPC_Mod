package de.marcel1853.crazypc.train;

import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.ComputerHeat;
import de.marcel1853.crazypc.computer.ComputerHost;
import de.marcel1853.crazypc.computer.DirMount;
import de.marcel1853.crazypc.computer.FileSystem;
import de.marcel1853.crazypc.computer.Hardware;
import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.computer.ProgramHost;
import de.marcel1853.crazypc.computer.ProgramMedia;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.item.Media;
import de.marcel1853.crazypc.robot.RobotCore;
import de.marcel1853.crazypc.robot.RobotLog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Bordrechner der Automatik-Lok: führt train.lua vom eingesteckten Medium aus und fährt mit ihr mit. */
public final class LocoComputer implements ComputerHost, ProgramHost {
    private static final int ERROR = 14, INFO = 8;

    final Locomotive loco;
    public final RobotLog log = new RobotLog();
    public final SimpleContainer medium = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            if (isEmpty() && isOn()) stop();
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
    private @Nullable Computer computer;
    private int id = -1;
    /** Lief vor dem Speichern: startet nach dem Laden wieder. */
    private boolean resume;
    private double usage, debt;

    LocoComputer(Locomotive loco) {
        this.loco = loco;
    }

    public Computer computer() {
        if (computer == null) computer = new Computer(this);
        return computer;
    }

    public boolean isOn() {
        return computer != null && computer.isOn();
    }

    /** Start von Hand; die Texte kommen in der Sprache dieses Spielers. Ab jetzt fährt nur noch das Programm. */
    public void start(@Nullable String language) {
        Computer c = computer();
        if (language != null) c.language = language;
        if (id < 0 && loco.level().getServer() != null) id = Ids.next(loco.level().getServer(), "computer");
        c.powerOn();
        if (c.isOn()) loco.driver.stop();
    }

    public void stop() {
        if (!isOn()) return;
        computer.shutdown();
        loco.driver.stop();
        log.line(INFO, Lang.tr(computer.language, "Angehalten"));
    }

    void tick() {
        if (resume) {
            resume = false;
            computer().turnOn();
        }
        if (!isOn()) {
            usage = 0;
            return;
        }
        Computer c = computer;
        Lang.with(() -> c.language, c::tick);
        if (!c.isOn() || c.hardware() == null || !Train.powered()) return;
        usage = c.hardware().energyPerTick(c.getCpuLoadForEnergy());
        debt += usage;
        int whole = (int) debt;
        debt -= whole;
        if (loco.energy() < whole) {
            c.shutdown();
            log(ERROR, Lang.tr(c.language, "Kein Strom mehr."));
        }
        loco.setEnergy(loco.energy() - whole);
    }

    /** Lok entladen oder abgebaut: nur den Thread beenden, Gespeichertes bleibt. */
    void unload() {
        if (computer != null) computer.killThread();
    }

    void event(Object... event) {
        if (isOn()) computer.queueEvent(event);
    }

    void save(ValueOutput out) {
        out.putInt("ComputerId", id);
        out.putBoolean("On", isOn() || resume);
        if (computer != null && computer.language != null) out.putString("Language", computer.language);
        if (!medium.isEmpty()) out.store("Medium", ItemStack.CODEC, medium.getItem(0));
    }

    void load(ValueInput in) {
        id = in.getIntOr("ComputerId", -1);
        medium.setItem(0, in.read("Medium", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        in.getString("Language").ifPresent(l -> computer().language = l);
        resume = in.getBooleanOr("On", false);
    }

    // ------------------------------------------------------------------ Programm vom Medium

    @Override
    public Terminal screen() {
        return log.main();
    }

    @Override
    public void starting() {
        log.clear();
    }

    @Override
    public void log(int color, String text) {
        log.line(color, text);
    }

    @Override
    public Hardware hardware() {
        return RobotCore.BUILT_IN;
    }

    @Override
    public @Nullable String problem() {
        return medium.isEmpty() ? "Kein Speichermedium eingesteckt" : null;
    }

    @Override
    public FileSystem.Mount medium(MinecraftServer server) {
        ItemStack s = medium.getItem(0);
        return new DirMount(Ids.driveDir(server, ProgramMedia.idOf(server, s)), Media.of(s).capacity);
    }

    // ------------------------------------------------------------------ Rechner

    @Override
    public de.marcel1853.crazypc.security.PlayerRef placedBy() {
        return loco.owner();
    }

    @Override
    public ProgramHost program() {
        return this;
    }

    @Override
    public Level getLevel() {
        return loco.level();
    }

    @Override
    public BlockPos getBlockPos() {
        return loco.blockPosition();
    }

    @Override
    public Direction getFacing() {
        return Direction.fromYRot(loco.getYRot());
    }

    @Override
    public int getComputerId() {
        return id;
    }

    @Override
    public String getLabel() {
        return loco.label();
    }

    @Override
    public void setLabel(@Nullable String label) {
        loco.setCustomName(label == null || label.isBlank() ? null : Component.literal(label.substring(0, Math.min(label.length(), StationRail.MAX_NAME))));
    }

    @Override
    public Hardware readHardware() {
        return hardware();
    }

    @Override
    public boolean hasEnergyFor(double perTick) {
        return !Train.powered() || loco.energy() >= Math.ceil(perTick);
    }

    @Override
    public boolean isOverheated() {
        return false;
    }

    @Override
    public void onComputerStateChanged() {
    }

    @Override
    public void playSound(SoundEvent sound) {
        loco.level().playSound(null, loco.blockPosition(), sound, SoundSource.BLOCKS, 0.6f, 1);
    }

    @Override
    public void notifyRedstoneChanged() {
    }

    @Override
    public double getTemperature() {
        return ComputerHeat.AMBIENT;
    }

    @Override
    public int getEnergyStored() {
        return loco.energy();
    }

    @Override
    public int getEnergyCapacity() {
        return Locomotive.CAPACITY;
    }

    @Override
    public double getEnergyUsage() {
        return usage;
    }

    @Override
    public int hostSlot() {
        return -1;
    }

    @Override
    public boolean hasSides() {
        return false;
    }

    /** Im Vorbeifahren steckt sich die Lok an kein Netzwerkkabel. */
    @Override
    public boolean wired() {
        return false;
    }
}
