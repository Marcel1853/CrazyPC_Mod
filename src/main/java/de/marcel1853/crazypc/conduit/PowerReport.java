package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.netdev.NetDevice;
import de.marcel1853.crazypc.netdev.NetDeviceKind;
import de.marcel1853.crazypc.world.AdapterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Wie viel Strom die Geräte in einem Netzwerk gerade verbrauchen (Lua: network.getEnergyUsage und getEnergyDevices).
 * Zählt alles, was ein Computer über Netzwerkleitungen erreicht, samt ihm selbst und dem Block vor einem Adapter.
 */
public final class PowerReport {
    private PowerReport() {
    }

    /** Ein Verbraucher; usage ist 0, wenn er aus ist oder keinen Strom hat. */
    public record Entry(String name, String type, double usage, boolean on) {
    }

    /** Nur auf dem Server-Thread. */
    public static List<Entry> of(Level level, BlockPos pos) {
        List<Entry> out = new ArrayList<>();
        Set<BlockPos> done = new HashSet<>();
        List<BlockPos> from = level.getBlockEntity(pos) instanceof WiredNetworks.ComputerContainer cc ? cc.connectors(pos) : List.of(pos);
        block(level, pos, true, done, out);
        Map<BlockPos, Integer> reach = WiredNetworks.explore(level, pos, from, true);
        // Erst alles mit vollem Zugriff, dann Speicher, die ein Router einzeln freigibt
        reach.forEach((p, perms) -> {
            if ((perms & WiredNetworks.DEVICES) != 0) block(level, p, true, done, out);
        });
        reach.forEach((p, perms) -> {
            if ((perms & WiredNetworks.STORAGE) != 0) block(level, p, false, done, out);
        });
        return out;
    }

    /** devices = false: nur Netzwerkspeicher zählen. */
    private static void block(Level level, BlockPos pos, boolean devices, Set<BlockPos> done, List<Entry> out) {
        BlockEntity be = level.isLoaded(pos) ? level.getBlockEntity(pos) : null;
        if (be == null || !done.add(pos)) return;
        if (be instanceof WiredNetworks.ComputerContainer cc) {
            done.addAll(cc.connectors(pos));   // eine Serverwand meldet alle ihre Racks auf einmal
            if (devices) for (Computer c : cc.networkComputers()) {
                String label = c.host.getLabel();
                out.add(new Entry(label == null || label.isBlank() ? "computer_" + c.getId() : label, "computer", c.isOn() ? c.host.getEnergyUsage() : 0, c.isOn()));
            }
        }
        if (be instanceof WiredNetworks.NetDeviceHolder h) {
            for (NetDevice d : h.netDevices()) if (devices || d.kind == NetDeviceKind.STORAGE) out.add(entry(d.networkName(), d.kind.type, d));
        } else if (devices && be instanceof AdapterBlockEntity a) {
            BlockPos front = a.frontPos();
            if (level.isLoaded(front) && level.getBlockEntity(front) instanceof PowerUser u && done.add(front)) {
                String name = a.frontName();
                String type = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(front).getBlock()).getPath();
                out.add(entry(name == null ? type : name, type, u));
            }
        } else if (devices && be instanceof PowerUser u && be instanceof PeripheralProvider pp) {
            Peripheral p = pp.getPeripheral(Direction.UP);
            String name = p == null ? null : p.networkName();
            if (name != null) out.add(entry(name, p.getPeripheralType(), u));
        }
    }

    private static Entry entry(String name, String type, PowerUser u) {
        return new Entry(name, type, u.powerOn() ? u.powerUse() : 0, u.powerOn());
    }
}
