package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.core.init.ModTriggers;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.ComputerHeat;
import de.marcel1853.crazypc.computer.ComputerHost;
import de.marcel1853.crazypc.computer.Hardware;
import de.marcel1853.crazypc.computer.Interfaces;
import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.expansion.ExpansionUnit;
import de.marcel1853.crazypc.item.PartItem;
import de.marcel1853.crazypc.network.KeyboardPayload;
import de.marcel1853.crazypc.network.TerminalPayload;
import de.marcel1853.crazypc.security.Security;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Eine Recheneinheit: Teile, Computer, Temperatur und Zuschauer. Steckt in einem Computerblock
 * (Slots 0–6) oder als Einschub im Server-Rack (zusätzlich RAM 3 und 4, Slots 7–8).
 */
public final class ComputerUnit implements ComputerHost {
    public static final int SLOT_CPU = 0, SLOT_RAM1 = 1, SLOT_RAM2 = 2, SLOT_STORAGE = 3, SLOT_COOL1 = 4, SLOT_COOL2 = 5,
            SLOT_GPU = 6, SLOT_RAM3 = 7, SLOT_RAM4 = 8;
    /** Computer: 8 Plätze (7 = Soundkarte); Blade: 10 Plätze (7, 8 = RAM, 9 = Soundkarte). */
    public static final int COMPUTER_SLOTS = 8, BLADE_SLOTS = 10;
    private static final int[] RAM_SLOTS = {SLOT_RAM1, SLOT_RAM2, SLOT_RAM3, SLOT_RAM4};

    /** Was der Block (Computer oder Server-Rack) für eine Recheneinheit bereitstellt. */
    public interface Owner {
        @Nullable Level ownerLevel();

        BlockPos ownerPos();

        Direction ownerFacing();

        SimpleEnergyHandler energy();

        int energyCapacity();

        void markDirty();

        /** Der Computer wurde ein- oder ausgeschaltet (Blockzustand, Lämpchen). */
        void onRunningChanged(ComputerUnit unit, boolean on);

        void notifyRedstone();

        boolean hasSides();

        /** Kreativ-Computer: braucht keinen Strom und wird nicht warm. */
        default boolean creative() {
            return false;
        }

        /** Roboter: links und rechts aus seiner eigenen Sicht statt aus der des Betrachters. */
        default boolean ownView() {
            return false;
        }

        /** Roboter: führt nur das Programm vom Medium aus. */
        default de.marcel1853.crazypc.computer.@Nullable ProgramHost program() {
            return null;
        }

        /** Statt CrazyOS öffnet sich das eigene Fenster (nur mit {@link #program}). */
        default void openWindow(ServerPlayer player) {
        }

        /** Alle Wasserkühler im Block (ein Rack hat mehrere Einschübe). */
        default int totalWaterBlocks(ComputerUnit unit) {
            return unit.waterBlocks();
        }
    }

    volatile Owner owner;
    final int slot;
    private final SimpleContainer parts;

    int computerId = -1;
    private @Nullable String label;
    /** Installierte Oberflächen von CrazyOS (siehe Interfaces). */
    public int interfaces;
    boolean wasOn;
    double temperature = ComputerHeat.AMBIENT;
    volatile double energyUsage, energyDebt, busUsage;   // busUsage: davon für angeschlossene Geräte
    double envCooling, envHeat, ambient = ComputerHeat.AMBIENT, waterCooling;
    int tickCount;
    private boolean firstTick = true;
    /** Ticks bis zum Wiedereinschalten nach dem Laden: erst müssen Monitorverbund und Leitungen stehen. */
    private int resumeIn;
    boolean statsDirty = true;
    private PartKind @Nullable [] lastCoreParts;

    private @Nullable Computer computer;
    /** Erweiterungsblock, dessen Karten seit dem Einschalten mitzählen. */
    private @Nullable ExpansionUnit expansion;
    private final Set<UUID> viewers = new HashSet<>();
    private long netVersion;

    public ComputerUnit(Owner owner, int slot, int slotCount) {
        this.owner = owner;
        this.slot = slot;
        this.parts = new SimpleContainer(slotCount) {
            @Override
            public void setChanged() {
                super.setChanged();
                onPartsChanged();
            }

            @Override
            public boolean canPlaceItem(int index, ItemStack stack) {
                return PartSlots.isValidPart(index, getContainerSize(), stack);
            }
        };
    }

    public Owner owner() {
        return owner;
    }

    /** Der Roboter ist einen Block gefahren: Der laufende Computer zieht in den neuen Block um. */
    public void moveTo(Owner next) {
        owner = next;
    }

    // ------------------------------------------------------------------ ComputerHost

    public Computer getComputer() {
        if (computer == null) computer = new Computer(this);
        return computer;
    }

    @Override
    public @Nullable Level getLevel() {
        return owner.ownerLevel();
    }

    @Override
    public BlockPos getBlockPos() {
        return owner.ownerPos();
    }

    @Override
    public Direction getFacing() {
        return owner.ownerFacing();
    }

    @Override
    public int getComputerId() {
        return computerId;
    }

    public void setComputerId(int id) {
        computerId = id;
    }

    @Override
    public @Nullable String getLabel() {
        return label;
    }

    @Override
    public void setLabel(@Nullable String label) {
        if (label != null && label.length() > 32) label = label.substring(0, 32);
        this.label = label == null || label.isEmpty() ? null : label;
        owner.markDirty();
    }

    public SimpleContainer getParts() {
        return parts;
    }

    @Override
    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double celsius) {
        temperature = celsius;
    }

    @Override
    public int getEnergyStored() {
        return owner.energy().getAmountAsInt();
    }

    @Override
    public int getEnergyCapacity() {
        return owner.energyCapacity();
    }

    @Override
    public double getEnergyUsage() {
        return energyUsage;
    }

    @Override
    public double getDeviceUsage() {
        return busUsage;
    }

    @Override
    public boolean hasEnergyFor(double perTick) {
        return !CrazyConfig.energyEnabled() || owner.creative() || owner.energy().getAmountAsInt() >= Math.ceil(perTick);
    }

    @Override
    public boolean isOverheated() {
        return CrazyConfig.heatEnabled() && temperature >= ComputerHeat.DAMAGE_TEMP;
    }

    @Override
    public void playSound(SoundEvent sound) {
        Level level = owner.ownerLevel();
        if (level != null) level.playSound(null, owner.ownerPos(), sound, SoundSource.BLOCKS, 0.6f, 1.0f);
    }

    @Override
    public void onComputerStateChanged() {
        statsDirty = true;
        owner.markDirty();
    }

    @Override
    public void notifyRedstoneChanged() {
        owner.notifyRedstone();
    }

    @Override
    public int hostSlot() {
        return slot;
    }

    @Override
    public boolean hasSides() {
        return owner.hasSides();
    }

    @Override
    public boolean ownView() {
        return owner.ownView();
    }

    @Override
    public de.marcel1853.crazypc.computer.@Nullable ProgramHost program() {
        return owner.program();
    }

    public int getRedstoneOutput(Direction towards) {
        return computer == null ? 0 : computer.getOutputTowards(towards);
    }

    // ------------------------------------------------------------------ Teile

    @Nullable PartKind kindIn(int index) {
        if (index >= parts.getContainerSize()) return null;
        ItemStack s = parts.getItem(index);
        return s.getItem() instanceof PartItem p && PartSlots.isValidPart(index, parts.getContainerSize(), s) ? p.kind : null;
    }

    /** Wie viele Wasserkühler eingebaut sind. */
    public int waterBlocks() {
        int n = 0;
        if (kindIn(SLOT_COOL1) == PartKind.WATER_BLOCK) n++;
        if (kindIn(SLOT_COOL2) == PartKind.WATER_BLOCK) n++;
        return n;
    }

    /** Liest die eingebauten Teile; vergibt beim Speicher eine ID, falls nötig. */
    @Override
    public Hardware readHardware() {
        if (program() != null) return program().hardware();
        List<PartKind> ram = new ArrayList<>();
        for (int s : RAM_SLOTS) if (s != PartSlots.soundSlot(parts.getContainerSize()) && kindIn(s) != null) ram.add(kindIn(s));
        List<PartKind> cool = new ArrayList<>();
        if (kindIn(SLOT_COOL1) != null) cool.add(kindIn(SLOT_COOL1));
        if (kindIn(SLOT_COOL2) != null) cool.add(kindIn(SLOT_COOL2));
        PartKind storage = kindIn(SLOT_STORAGE);
        int storageId = -1;
        if (storage != null && owner.ownerLevel() instanceof ServerLevel sl) {
            storageId = de.marcel1853.crazypc.computer.ProgramMedia.idOf(sl.getServer(), parts.getItem(SLOT_STORAGE));
        }
        List<PartKind> gpus = new ArrayList<>(), sounds = new ArrayList<>(), extra = List.of();
        if (kindIn(SLOT_GPU) != null) gpus.add(kindIn(SLOT_GPU));
        PartKind sound = kindIn(PartSlots.soundSlot(parts.getContainerSize())), storage2 = null;
        if (sound != null) sounds.add(sound);
        int storage2Id = -1;
        ExpansionUnit e = expansion = ExpansionUnit.find(this);
        if (e != null) {
            extra = e.kinds(0, ExpansionUnit.SIZE);
            ram.addAll(e.kinds(ExpansionUnit.RAM, ExpansionUnit.GPU));
            gpus.addAll(e.kinds(ExpansionUnit.GPU, ExpansionUnit.SOUND));
            sounds.addAll(e.kinds(ExpansionUnit.SOUND, ExpansionUnit.STORAGE));
            cool.addAll(e.kinds(ExpansionUnit.COOLING, ExpansionUnit.SIZE));
            storage2Id = e.driveId();
            if (storage2Id >= 0) storage2 = e.kinds(ExpansionUnit.STORAGE, ExpansionUnit.COOLING).getFirst();
        }
        return new Hardware(kindIn(SLOT_CPU), ram, storage, storageId, cool, gpus, sounds, storage2, storage2Id, extra);
    }

    public @Nullable ExpansionUnit expansion() {
        return expansion;
    }

    private PartKind[] coreParts() {
        List<PartKind> k = new ArrayList<>();
        for (int i : new int[]{SLOT_CPU, SLOT_RAM1, SLOT_RAM2, SLOT_RAM3, SLOT_RAM4, SLOT_STORAGE, SLOT_GPU}) k.add(kindIn(i));
        return k.toArray(new PartKind[0]);
    }

    private void onPartsChanged() {
        owner.markDirty();
        statsDirty = true;
        Level level = owner.ownerLevel();
        if (level == null || level.isClientSide()) return;
        // CPU, RAM, Speicher und Grafikkarte dürfen nicht im laufenden Betrieb getauscht werden
        PartKind[] now = coreParts();
        if (lastCoreParts != null && !java.util.Arrays.equals(lastCoreParts, now) && computer != null && computer.isOn()) {
            computer.shutdown();
        }
        lastCoreParts = now;
    }

    // ------------------------------------------------------------------ Bedienung

    public void openTerminal(ServerPlayer player) {
        if (program() != null) {
            owner.openWindow(player);
            return;
        }
        boolean use = Security.allowed(player, owner.ownerPos());
        if (!use && !Security.maySee(player, owner.ownerPos())) {
            Security.deny(player);
            return;
        }
        Computer c = getComputer();
        if (use) c.language = player.clientInformation().language();
        if (use && !c.isOn()) c.powerOn();
        de.marcel1853.crazypc.tablet.TabletBattery.closed(player.getUUID());   // das Tablet meldet sich gleich selbst wieder an
        addViewer(player);
        PacketDistributor.sendToPlayer(player, UnitStats.payload(this, true, !use));
    }

    /** Der Computer, dessen Bildschirm man an diesem Block ansehen kann: Computer, Einschub im Rack oder Monitor. */
    public static @Nullable ComputerUnit shownAt(Level level, BlockPos pos, net.minecraft.world.phys.BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof ComputerBlockEntity c) return c.program() == null ? c.unit() : null;
        if (level.getBlockEntity(pos) instanceof ServerRackBlockEntity r) return r.unit(ServerRackBlock.bayAt(hit, pos));
        return MonitorBlock.computerFor(level, pos);
    }

    /** Tippmodus (Tastatur): Tasten gehen an den Computer, ohne Fenster – das Bild sieht man auf dem Monitor. */
    public void openTyping(ServerPlayer player) {
        if (program() != null) {
            owner.openWindow(player);
            return;
        }
        if (!Security.check(player, owner.ownerPos())) return;
        getComputer().language = player.clientInformation().language();
        if (!getComputer().isOn()) getComputer().powerOn();
        addViewer(player);
        PacketDistributor.sendToPlayer(player, new KeyboardPayload(owner.ownerPos(), slot), UnitStats.payload(this, false, false));
    }

    public void addViewer(Player player) {
        viewers.add(player.getUUID());
    }

    public void removeViewer(Player player) {
        viewers.remove(player.getUUID());
    }

    public boolean isViewer(Player player) {
        return viewers.contains(player.getUUID());
    }

    // ------------------------------------------------------------------ Tick (Server-Thread)

    public void tick(ServerLevel level) {
        Computer c = getComputer();
        de.marcel1853.crazypc.Lang.with(() -> c.language, () -> tick(level, c));
    }

    private void tick(ServerLevel level, Computer c) {
        if (computerId < 0) {
            computerId = Ids.next(level.getServer(), "computer");
            owner.markDirty();
        }
        if (firstTick) {
            firstTick = false;
            lastCoreParts = coreParts();
            if (wasOn) resumeIn = 10;
        } else if (resumeIn > 0 && --resumeIn == 0 && !c.isOn()) {
            c.turnOn();
        }
        tickCount++;
        long now = de.marcel1853.crazypc.conduit.WiredNetworks.version();
        if (now != netVersion && !viewers.isEmpty()) Security.kick(level, this);   // neues Kabel: darf noch jeder zusehen?
        netVersion = now;

        c.tick();
        if (tickCount % 10 == 0 && expansion != null && c.isOn() && !expansion.serves(c)) ExpansionUnit.stop(c, "Erweiterungsblock getrennt.");
        ComputerPower.tickEnergy(this, c);
        ComputerPower.tickHeat(this, level, c);

        boolean on = isOn();
        if (wasOn != on) {
            wasOn = on;
            owner.markDirty();
            if (on) award(level, ModTriggers.BOOT);
        }
        owner.onRunningChanged(this, on);

        // ---- Bildschirm an Zuschauer senden ----
        if (tickCount % 20 == 0) statsDirty = true;
        boolean termDirty = c.terminal.pollDirty();
        if (!viewers.isEmpty() && (termDirty || statsDirty)) {
            TerminalPayload payload = UnitStats.payload(this, false, false), look = UnitStats.payload(this, false, true);
            viewers.removeIf(id -> {
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
                if (p == null || p.level() != level || !RemoteConsoles.stillWatching(p, owner.ownerPos())) return true;
                PacketDistributor.sendToPlayer(p, Security.allowed(p, owner.ownerPos()) ? payload : look);
                return false;
            });
        }
        statsDirty = false;
    }

    private void award(ServerLevel level, String action) {
        for (UUID id : viewers) ModTriggers.action(level.getServer().getPlayerList().getPlayer(id), action);
    }

    @Override
    public void programSaved() {
        if (getLevel() instanceof ServerLevel level) award(level, ModTriggers.PROGRAM);
    }

    @Override
    public void hddCrashed() {
        if (!(getLevel() instanceof ServerLevel level)) return;
        for (ServerPlayer p : level.players())
            if (!p.isSpectator() && p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(owner.ownerPos())) <= 8 * 8) ModTriggers.action(p, ModTriggers.CRASH);
    }

    // ------------------------------------------------------------------ Lebenszyklus und Speichern

    /** Block entladen: nur den Lua-Thread beenden, der Zustand bleibt gespeichert. */
    public void unload() {
        if (computer != null) computer.killThread();
    }

    /** Block abgebaut oder Einschub entnommen: herunterfahren. */
    public void shutdownForRemoval() {
        if (computer != null && computer.isOn()) computer.shutdown();
        if (computer != null) computer.killThread();
    }

    public boolean isOn() {
        return computer != null ? computer.isOn() || resumeIn > 0 : wasOn;
    }

    public void save(ValueOutput out) {
        out.putInt("ComputerId", computerId);
        if (label != null) out.putString("Label", label);
        if (getComputer().language != null) out.putString("Language", getComputer().language);
        out.putBoolean("On", isOn());
        out.putInt("Interfaces", interfaces);
        out.putDouble("Temperature", temperature);
        ValueOutput.TypedOutputList<ItemStack> list = out.list("Parts", ItemStack.OPTIONAL_CODEC);
        for (int i = 0; i < parts.getContainerSize(); i++) list.add(parts.getItem(i));
    }

    public void load(ValueInput in) {
        computerId = in.getIntOr("ComputerId", -1);
        label = in.getString("Label").orElse(null);
        getComputer().language = in.getString("Language").orElse(null);
        wasOn = in.getBooleanOr("On", false);
        interfaces = in.getIntOr("Interfaces", in.getInt("ComputerId").isPresent() ? Interfaces.ALL : 0);   // Computer von früher behalten alle Oberflächen
        temperature = in.getDoubleOr("Temperature", ComputerHeat.AMBIENT);
        int i = 0;
        for (ItemStack s : in.listOrEmpty("Parts", ItemStack.OPTIONAL_CODEC)) {
            if (i < parts.getContainerSize()) parts.setItem(i++, s);
        }
    }

    /** Messwerte für das Teile-Menü. */
    public final ContainerData data = UnitStats.menuData(this);
}
