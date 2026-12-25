package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.PowerCellBlockEntity;
import de.marcel1853.crazypc.block.PumpBlockEntity;
import de.marcel1853.crazypc.block.TankBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.core.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import de.marcel1853.crazypc.port.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.EnergyStorage;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Spieltests: Stromleitung an Blöcken anderer Mods, Pumpe für Wasser und Lava. */
@EventBusSubscriber(modid = CrazyPC.MODID, bus = EventBusSubscriber.Bus.MOD)
final class ForeignTests {
    private ForeignTests() {
    }

    /** Vanilla-Blöcke spielen Geräte einer anderen Mod: Reaktor (gibt nur ab, nur mit Seitenangabe) und Batterie. */
    private static final Block REACTOR = Blocks.LODESTONE, BATTERY = Blocks.NETHERITE_BLOCK;
    private static final Map<BlockPos, EnergyStorage> ENERGY = new ConcurrentHashMap<>();

    @SubscribeEvent
    static void capabilities(RegisterCapabilitiesEvent e) {
        // Bewusst der Stromspeicher von NeoForge: so sieht ein Gerät einer anderen Mod aus
        var energy = net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK;
        e.registerBlock(energy, (level, pos, state, be, side) -> side == null ? null
                : ENERGY.computeIfAbsent(pos.immutable(), p -> new EnergyStorage(50_000, 0, 1_000, 50_000)), REACTOR);
        e.registerBlock(energy, (level, pos, state, be, side) -> side == null ? null
                : ENERGY.computeIfAbsent(pos.immutable(), p -> new EnergyStorage(10_000, 1_000, 1_000)), BATTERY);
    }

    private static int energy(GameTestHelper h, BlockPos pos) {
        EnergyStorage e = ENERGY.get(h.absolutePos(pos));
        return e == null ? -1 : e.getEnergyStored();
    }

    /** Reaktor → Stromleitung → Powercell; danach füllt sich auch die Batterie der anderen Mod und bleibt gefüllt. */
    static void strom(GameTestHelper h) {
        BlockPos line = new BlockPos(2, 1, 2), cell = line.east(), battery = line.north();
        h.setBlock(line.west(), REACTOR);
        h.setBlock(cell, ModBlocks.POWER_CELL.get());
        ConduitBlockEntity be = ConduitTests.line(h, line, ConduitTypes.POWER);
        h.runAfterDelay(25, () -> {
            h.assertTrue(be.accepted(ConduitTypes.POWER, Direction.WEST), "Leitung schließt nicht am Reaktor an");
            int stored = de.marcel1853.crazypc.gametest.PortTests.be(h, cell, PowerCellBlockEntity.class).energy.getAmountAsInt();
            h.assertTrue(stored > 0 && stored + energy(h, line.west()) == 50_000, "Powercell " + stored + ", Reaktor " + energy(h, line.west()));
            h.setBlock(cell, Blocks.AIR);
            ENERGY.remove(h.absolutePos(line.west()));   // Reaktor wieder voll
            h.setBlock(battery, BATTERY);
        });
        h.runAfterDelay(70, () -> {
            h.assertTrue(energy(h, battery) == 10_000 && energy(h, line.west()) == 40_000, "Batterie " + energy(h, battery) + ", Reaktor " + energy(h, line.west()));
            h.succeed();
        });
    }

    /** Leitungs-Upgrade am Stromanschluss: Powercell lädt mit Stufe II doppelt so schnell, das Item kommt beim Abbau zurück. */
    static void upgrade(GameTestHelper h) {
        BlockPos a = new BlockPos(2, 1, 1), b = new BlockPos(2, 1, 4);
        for (BlockPos p : new BlockPos[]{a, b}) {
            h.setBlock(p.west(), ModBlocks.CREATIVE_ENERGY.get());
            h.setBlock(p.east(), ModBlocks.POWER_CELL.get());
            ConduitTests.line(h, p, ConduitTypes.POWER);
        }
        ConduitBlockEntity fast = de.marcel1853.crazypc.gametest.PortTests.be(h, b, ConduitBlockEntity.class);
        fast.editSettings(ConduitTypes.POWER, Direction.WEST).items.set(de.marcel1853.crazypc.conduit.ConnectorSettings.UPGRADE,
                new net.minecraft.world.item.ItemStack(de.marcel1853.crazypc.core.init.ModItems.CONDUIT_UPGRADES.get(1).get()));
        fast.settingsChanged();
        PowerCellBlockEntity slow = de.marcel1853.crazypc.gametest.PortTests.be(h, a.east(), PowerCellBlockEntity.class), quick = de.marcel1853.crazypc.gametest.PortTests.be(h, b.east(), PowerCellBlockEntity.class);
        h.runAfterDelay(2, () -> {
            int s = slow.energy.getAmountAsInt(), q = quick.energy.getAmountAsInt();
            h.runAfterDelay(10, () -> {
                int ds = slow.energy.getAmountAsInt() - s, dq = quick.energy.getAmountAsInt() - q;
                h.assertTrue(ds == 10 * PowerCellBlockEntity.RATE && dq == 2 * ds, "ohne " + ds + ", mit Upgrade " + dq);
                h.destroyBlock(b);
                h.assertItemEntityPresent(de.marcel1853.crazypc.core.init.ModItems.CONDUIT_UPGRADES.get(1).get(), b, 2);
                h.succeed();
            });
        });
    }

    /** Ohne Radiator und Kühler: Lava und ein einzelner Wasserblock werden abgepumpt, eine endlose Wasserquelle bleibt stehen; nichts mischt sich. */
    static void pumpe(GameTestHelper h) {
        BlockPos lava = new BlockPos(1, 1, 1), pump = lava.east(2), far = pump.east(2), water = new BlockPos(1, 1, 5), pump2 = water.east();
        for (BlockPos p : new BlockPos[]{lava, lava.east(), water, water.north(), water.north(2)}) {
            for (Direction d : Direction.values()) if (h.getBlockState(p.relative(d)).isAir()) h.setBlock(p.relative(d), Blocks.STONE);
        }
        for (BlockPos p : new BlockPos[]{pump, pump2}) {
            h.setBlock(p, ModBlocks.PUMP.get());
            h.setBlock(p.below(), ModBlocks.CREATIVE_ENERGY.get());
        }
        h.setBlock(lava, Blocks.LAVA);
        h.setBlock(lava.east(), Blocks.LAVA);
        h.setBlock(water, Blocks.WATER);
        for (int i = 1; i < 3; i++) h.setBlock(water.north(i), Blocks.STONE);
        h.runAfterDelay(45, () -> {     // danach drei in einer Reihe: Die mittlere füllt sich von selbst nach
            TankBlockEntity b = de.marcel1853.crazypc.gametest.PortTests.be(h, pump2.east(), TankBlockEntity.class);
            h.assertTrue(b.total() == 1000 && h.getBlockState(water).isAir(), "ein Wasserblock ergibt " + b.total() + ", übrig " + h.getBlockState(water));
            for (int i = 0; i < 3; i++) h.setBlock(water.north(i), Blocks.WATER);
        });
        ConduitTests.line(h, pump.east(), ConduitTypes.WATER);
        h.setBlock(far, ModBlocks.TANK.get());
        h.setBlock(pump2.east(), ModBlocks.TANK.get());
        h.runAfterDelay(145, () -> {
            TankBlockEntity a = de.marcel1853.crazypc.gametest.PortTests.be(h, far, TankBlockEntity.class), b = de.marcel1853.crazypc.gametest.PortTests.be(h, pump2.east(), TankBlockEntity.class);
            h.assertTrue(a.fluid() == Fluids.LAVA && a.total() == 2000, "Lava im Tank: " + a.total() + " " + a.fluid());
            h.assertTrue(h.getBlockState(lava).isAir() && h.getBlockState(lava.east()).isAir(), "Lavaquellen stehen noch");
            h.assertTrue(b.fluid() == Fluids.WATER && b.total() >= 5000, "Wasser im Tank: " + b.total());
            for (int i = 0; i < 3; i++) h.assertTrue(h.getBlockState(water.north(i)).is(Blocks.WATER) && h.getLevel().getFluidState(h.absolutePos(water.north(i))).isSource(), "endlose Quelle ist weg");
            PumpBlockEntity p = de.marcel1853.crazypc.gametest.PortTests.be(h, pump2, PumpBlockEntity.class);
            h.assertTrue(p.isPumping() && !p.cools(), "Pumpe pumpt nicht oder kühlt ohne Kreislauf");
            h.assertTrue(a.fill(1000) == 0 && a.fill(1000, true) == 0, "Lava mischt sich");
            h.assertTrue(a.look() >> 8 != 0 && b.look() >> 8 == 0, "Aussehen: " + a.look() + " / " + b.look());
            TankBlockEntity again = (TankBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(a.getBlockPos(), a.getBlockState(),
                    a.saveWithFullMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
            again.setLevel(h.getLevel());
            h.assertTrue(again.water() == 2000 && again.saveWithoutMetadata(h.getLevel().registryAccess()).getString("Fluid").equals("minecraft:lava"), "Lava nicht gespeichert");
            h.succeed();
        });
    }
}
