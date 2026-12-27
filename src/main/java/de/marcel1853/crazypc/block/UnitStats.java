package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.Hardware;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.menu.ComputerMenu;
import de.marcel1853.crazypc.network.TerminalPayload;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.inventory.ContainerData;

import java.util.List;

/** Was eine {@link ComputerUnit} an Anzeigen schickt: Bildschirm + Messwerte für CrazyOS und Werte für das Teile-Menü. */
final class UnitStats {
    private UnitStats() {
    }

    static TerminalPayload payload(ComputerUnit u, boolean open, boolean viewOnly) {
        Computer c = u.getComputer();
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        c.terminal.write(buf);
        byte[] bytes = new byte[buf.readableBytes()];
        buf.readBytes(bytes);
        Hardware hw = c.hardware();
        long ramTotal = hw == null ? 0 : hw.ramBytes();
        int ramPct = ramTotal == 0 ? 0 : (int) Math.min(1000, c.getRamUsed() * 1000 / ramTotal);
        List<Integer> stats = List.of(
                c.getState().ordinal(),
                (int) Math.round(u.temperature * 10),
                (int) Math.round(c.getCpuUsage() * 1000),
                ramPct,
                u.getEnergyStored(),
                u.getEnergyCapacity(),
                (int) Math.round(u.energyUsage * 10),
                CrazyConfig.heatEnabled() ? 1 : 0,
                CrazyConfig.energyEnabled() ? 1 : 0,
                CrazyConfig.interfacesLocked() ? u.interfaces : de.marcel1853.crazypc.computer.Interfaces.ALL,
                c.bootProgress() + 1,
                viewOnly ? 1 : 0);
        return new TerminalPayload(u.owner.ownerPos(), u.slot, open, bytes, stats, u.getLabel() == null ? "" : u.getLabel());
    }

    static ContainerData menuData(ComputerUnit u) {
        return new ContainerData() {
        @Override
        public int get(int index) {
            Computer c = u.getComputer();
            return switch (index) {
                case 0 -> (int) Math.round(u.temperature * 10);
                case 1 -> u.getEnergyStored() / 10;
                case 2 -> (int) Math.round(u.energyUsage * 10);
                case 3 -> (int) Math.round(c.getCpuUsage() * 1000);
                case 4 -> c.isOn() ? 1 : 0;
                case 5 -> (CrazyConfig.heatEnabled() ? 1 : 0) | (CrazyConfig.energyEnabled() ? 2 : 0)
                        | (u.waterBlocks() > 0 ? 4 : 0) | (u.waterCooling > 0 ? 8 : 0);   // Wasserkühler da / Wasser fließt
                case 6 -> u.getEnergyCapacity() / 10;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return ComputerMenu.DATA_COUNT;
        }
    };
    }
}
