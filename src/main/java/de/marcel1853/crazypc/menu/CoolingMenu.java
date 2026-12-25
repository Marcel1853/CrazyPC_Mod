package de.marcel1853.crazypc.menu;

import de.marcel1853.crazypc.block.PumpBlockEntity;
import de.marcel1853.crazypc.conduit.CoolingLoops;
import de.marcel1853.crazypc.computer.ComputerHeat;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Fenster von Pumpe und Radiator: zeigt den ganzen Kühlkreislauf, nur Werte. */
public class CoolingMenu extends de.marcel1853.crazypc.port.PortMenu {
    private static final int PUMP = 1, RUNNING = 2, WATER = 4, COOLANT = 8, CONSUMERS = 16, POWER = 32, PUMPING = 64, DATA = 12;

    private final ContainerData data;
    private final @Nullable BlockPos pos;   // nur auf dem Server
    private final @Nullable BlockState block;

    public CoolingMenu(int id, Inventory inv) {
        this(id, new SimpleContainerData(DATA), null, null);
    }

    private CoolingMenu(int id, ContainerData data, @Nullable BlockPos pos, @Nullable BlockState block) {
        super(ModMenus.COOLING.get(), id);
        this.data = data;
        this.pos = pos;
        this.block = block;
        addDataSlots(data);
    }

    public static CoolingMenu server(int id, Level level, BlockPos pos) {
        return new CoolingMenu(id, new Values(level, pos), pos, level.getBlockState(pos));
    }

    public static void open(ServerPlayer player, BlockPos pos) {
        Level level = player.level();
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> server(id, level, pos), level.getBlockState(pos).getBlock().getName()));
    }

    /** Werte des Kreislaufs, alle halbe Sekunde neu berechnet. */
    private static final class Values implements ContainerData {
        private final Level level;
        private final BlockPos pos;
        private final int[] v = new int[DATA];
        private long next = Long.MIN_VALUE;

        private Values(Level level, BlockPos pos) {
            this.level = level;
            this.pos = pos;
        }

        private void update() {
            CoolingLoops.Status s = CoolingLoops.status(level, pos, 0);
            int flags = (s.runningPumps() > 0 ? RUNNING : 0) | (s.coolant() ? COOLANT : 0) | (s.waterBlocks() > 0 ? CONSUMERS : 0);
            if (level.getBlockEntity(pos) instanceof PumpBlockEntity p) {
                flags = PUMP | (p.cools() ? RUNNING : 0) | (p.isPumping() ? PUMPING : 0) | (p.hasWater() ? WATER : 0) | (p.hasCoolant() ? COOLANT : 0) | (p.hasConsumers() ? CONSUMERS : 0)
                        | (!CrazyConfig.energyEnabled() || p.energy.getAmountAsInt() >= PumpBlockEntity.FE_PER_TICK ? POWER : 0);
                v[11] = net.minecraft.core.registries.BuiltInRegistries.FLUID.getId(p.fluid());
                v[1] = p.energy.getAmountAsInt();
            } else {
                var all = de.marcel1853.crazypc.block.RadiatorBlock.members(level, pos);
                v[8] = (int) Math.round(all.stream().mapToDouble(p2 -> CoolingLoops.radiatorPower(level, p2)).sum() * 10);
                v[10] = all.size();
            }
            v[0] = flags;
            v[2] = s.pumps();
            v[3] = s.runningPumps();
            v[4] = s.radiators();
            v[5] = s.waterBlocks();
            v[6] = (int) Math.round(s.capacity() * 10);
            v[7] = (int) Math.round(s.waterBlocks() * CoolingLoops.MAX_PER_BLOCK * (s.coolant() ? CoolingLoops.COOLANT : 1) * 10);
            v[9] = (int) Math.round(ComputerHeat.ambient(level, pos));
        }

        @Override
        public int get(int i) {
            if (level.getGameTime() >= next) {
                next = level.getGameTime() + 10;
                update();
            }
            return v[i];
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    }

    private boolean flag(int f) {
        return (data.get(0) & f) != 0;
    }

    public boolean pump() {
        return flag(PUMP);
    }

    public boolean running() {
        return flag(RUNNING);
    }

    /** Pumpe: holt gerade Flüssigkeit aus der Welt. */
    public boolean pumping() {
        return flag(PUMPING);
    }

    /** Pumpe: was sie pumpt bzw. was direkt daneben steht. */
    public net.minecraft.world.level.material.Fluid fluid() {
        return net.minecraft.core.registries.BuiltInRegistries.FLUID.byId(data.get(11));
    }

    public boolean water() {
        return flag(WATER);
    }

    public boolean coolant() {
        return flag(COOLANT);
    }

    public boolean consumers() {
        return flag(CONSUMERS);
    }

    public boolean power() {
        return flag(POWER);
    }

    public int energy() {
        return data.get(1);
    }

    public int pumps() {
        return data.get(2);
    }

    public int runningPumps() {
        return data.get(3);
    }

    public int radiators() {
        return data.get(4);
    }

    public int waterBlocks() {
        return data.get(5);
    }

    /** Kühlleistung des Kreislaufs und was die Wasserkühler höchstens nutzen könnten. */
    public double capacity() {
        return data.get(6) / 10.0;
    }

    public double demand() {
        return data.get(7) / 10.0;
    }

    /** Leistung dieses Radiators. */
    public double radiatorPower() {
        return data.get(8) / 10.0;
    }

    /** Länge dieses Radiators in Blöcken. */
    public int length() {
        return Math.max(1, data.get(10));
    }

    public int ambient() {
        return data.get(9);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return pos == null || player.level().getBlockState(pos).is(block.getBlock()) && player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64;
    }
}
