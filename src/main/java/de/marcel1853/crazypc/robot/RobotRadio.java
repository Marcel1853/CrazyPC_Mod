package de.marcel1853.crazypc.robot;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.enet.NetId;
import de.marcel1853.crazypc.enet.Radio;
import de.marcel1853.crazypc.enet.RadioKind;
import de.marcel1853.crazypc.security.PlayerRef;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.Set;

/** Funkmodul: hängt den Roboter ins Ender-Netz, wohin er auch fährt. Läuft, solange sein Programm läuft. */
public final class RobotRadio implements Radio {
    /** Reichweite und Strom je Tick für jedes Modul. */
    public static final int RANGE = 128, USE = 5;

    private final RobotCore core;
    /** Im Programm eingestellte Netz-ID; null = die des Besitzers. */
    @Nullable String net;

    RobotRadio(RobotCore core) {
        this.core = core;
    }

    /** Strom für diesen Tick. */
    void tick() {
        if (isActive()) core.pay(USE * core.modules(RobotModule.RADIO));
    }

    @Override
    public boolean isActive() {
        RobotBlockEntity be = core.be;
        int n = core.modules(RobotModule.RADIO);
        return n > 0 && !be.isRemoved() && be.getComputer().isOn() && (!CrazyConfig.energyEnabled() || be.energy.getAmountAsInt() >= USE * n);
    }

    @Override
    public RadioKind kind() {
        return RadioKind.MODEM;
    }

    @Override
    public int range() {
        return RANGE * core.modules(RobotModule.RADIO);
    }

    @Override
    public String net() {
        if (net != null) return net;
        PlayerRef owner = core.be.netOwner();
        return owner.isNone() || !(getLevel() instanceof ServerLevel level) ? "" : NetId.own(level.getServer(), owner.id());
    }

    @Override
    public ResourceKey<Level> dimension() {
        return getLevel() == null ? Level.OVERWORLD : getLevel().dimension();
    }

    @Override
    public @Nullable Level getLevel() {
        return core.be.getLevel();
    }

    @Override
    public BlockPos getBlockPos() {
        return core.be.getBlockPos();
    }

    @Override
    public Set<Computer> computers() {
        return Set.of(core.be.getComputer());
    }
}
