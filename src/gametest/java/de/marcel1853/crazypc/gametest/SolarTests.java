package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.PowerCellBlockEntity;
import de.marcel1853.crazypc.block.PumpBlockEntity;
import de.marcel1853.crazypc.block.RadiatorBlock;
import de.marcel1853.crazypc.block.SolarPanelBlockEntity;
import de.marcel1853.crazypc.block.StorageBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.enet.RadioBlockEntity;
import de.marcel1853.crazypc.enet.RadioKind;
import de.marcel1853.crazypc.enet.RadioStatusMenu;
import de.marcel1853.crazypc.menu.CoolingMenu;
import de.marcel1853.crazypc.music.MusicRadioBlockEntity;
import de.marcel1853.crazypc.netdev.NetDevice;
import de.marcel1853.crazypc.netdev.NetDeviceBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import de.marcel1853.crazypc.port.Capabilities;

import java.util.List;

/** Solarpanel, Strom für Geräte am Computer, Fenster von Funk und Kühlung. */
final class SolarTests {
    private SolarTests() {
    }

    /** Anlage 3 × 3: ein gemeinsamer Speicher, der Strom kommt an jeder Stelle heraus, abgedeckte Panels zählen nicht. */
    static void solar(GameTestHelper h) {
        h.assertTrue(SolarPanelBlockEntity.sun(0, false, false) == 1 && SolarPanelBlockEntity.sun(180, false, false) == 0
                && SolarPanelBlockEntity.sun(90, false, false) < 0.01, "Mittag, Mitternacht, Sonnenuntergang");
        h.assertTrue(SolarPanelBlockEntity.sun(0, true, false) == 0.4 && SolarPanelBlockEntity.sun(0, true, true) == 0.2, "Regen und Gewitter");
        for (int x = 1; x <= 3; x++) for (int z = 1; z <= 3; z++) h.setBlock(new BlockPos(x, 1, z), ModBlocks.SOLAR_PANEL.get());
        BlockPos far = new BlockPos(6, 1, 3), hidden = new BlockPos(1, 1, 1);
        h.setBlock(hidden.above(), Blocks.STONE);
        for (int x = 4; x <= 5; x++) NetTests.conduit(h, new BlockPos(x, 1, 3), ConduitTypes.POWER);
        h.setBlock(far, ModBlocks.POWER_CELL.get());
        de.marcel1853.crazypc.gametest.PortTests.be(h, hidden, SolarPanelBlockEntity.class).energy.set(SolarPanelBlockEntity.CAPACITY);
        h.succeedWhen(() -> {
            StorageBlockEntity.Snapshot s = de.marcel1853.crazypc.gametest.PortTests.be(h, new BlockPos(3, 1, 3), SolarPanelBlockEntity.class).snapshot();
            h.assertTrue(s.solar() && s.blocks() == 9 && s.dy() == 1 && s.capacity() == 9L * SolarPanelBlockEntity.CAPACITY, "Anlage: " + s);
            h.assertTrue(s.lit() == 0 || s.lit() == 8, "Panels mit Sonne: " + s.lit());
            h.assertTrue(s.production() <= 8 * SolarPanelBlockEntity.PER_PANEL && (s.lit() == 0) == (s.production() == 0), "Erzeugung: " + s.production());
            var cap = Capabilities.find(h.getLevel(), Capabilities.Energy.BLOCK, h.absolutePos(new BlockPos(2, 1, 2)), null);
            h.assertTrue(cap != null && cap.getCapacityAsLong() == s.capacity(), "Speicher der Anlage");
            h.assertTrue(de.marcel1853.crazypc.gametest.PortTests.be(h, far, PowerCellBlockEntity.class).energy.getAmountAsInt() >= SolarPanelBlockEntity.CAPACITY, "Powercell nicht geladen");
        });
    }

    /** Monitor und Laufwerk zahlt der Computer daneben, das Radio und die Funkbrücke brauchen eigenen Strom. */
    static void geraeteStrom(GameTestHelper h) {
        BlockPos pcPos = new BlockPos(3, 2, 3), radio = new BlockPos(7, 1, 7), b1 = new BlockPos(6, 1, 1), b2 = new BlockPos(6, 1, 4);
        TestRig.power(h, pcPos);
        ComputerBlockEntity pc = TestRig.computer(h, pcPos, 9906);
        h.setBlock(pcPos.east(), ModBlocks.ADVANCED_MONITOR.get());
        h.setBlock(pcPos.west(), ModBlocks.DISK_DRIVE.get());
        h.setBlock(radio, ModBlocks.RADIO.get());
        TestRig.bridge(h, b1);
        TestRig.bridge(h, b2);
        NetTests.conduit(h, b1.east(), 14);
        NetTests.conduit(h, b2.east(), 14);
        h.runAfterDelay(5, () -> {
            pc.getComputer().turnOn();
            MusicRadioBlockEntity r = de.marcel1853.crazypc.gametest.PortTests.be(h, radio, MusicRadioBlockEntity.class);
            h.assertFalse(r.hasPower(), "Radio spielt ohne Strom");
            r.energy.set(MusicRadioBlockEntity.CAPACITY);
            h.assertTrue(r.hasPower(), "Radio trotz Strom aus");
            NetDevice one = de.marcel1853.crazypc.gametest.PortTests.be(h, b1, NetDeviceBlockEntity.class).device(), two = de.marcel1853.crazypc.gametest.PortTests.be(h, b2, NetDeviceBlockEntity.class).device();
            one.setConfig(one.config().withCode(7461));
            two.setConfig(two.config().withCode(7461));
            h.assertTrue(one.working() && one.distance() == 3, "Brücken nicht gekoppelt: " + one.distance());
            de.marcel1853.crazypc.gametest.PortTests.be(h, b2, NetDeviceBlockEntity.class).energy.set(0);
            two.tick();
            h.assertTrue(!one.working() && one.distance() == -4, "Gegenstück ohne Strom: " + one.distance());
        });
        h.runAfterDelay(10, () -> h.succeedWhen(() -> h.assertTrue(pc.getComputer().isOn() && pc.getComputer().host.getDeviceUsage() == 2,
                "Geräte am Computer: " + pc.getComputer().host.getDeviceUsage())));
    }

    /** Radiator: bis zu drei Blöcke in einer Reihe, nie breiter; Wasser fließt hindurch, Abbau trennt wieder. */
    static void radiatorLang(GameTestHelper h) {
        BlockPos a = new BlockPos(2, 1, 2), pump = new BlockPos(1, 1, 4);
        for (int i = 0; i < 4; i++) attach(h, a.east(i), Direction.WEST);
        h.assertTrue(length(h, a) == 3 && length(h, a.east(2)) == 3 && length(h, a.east(3)) == 1, "Länge: " + length(h, a) + " / " + length(h, a.east(3)));
        attach(h, a.east().south(), Direction.NORTH);   // quer an die Mitte: bleibt einzeln
        h.assertTrue(length(h, a.east().south()) == 1 && length(h, a) == 3, "geht in die Breite");
        h.setBlock(a.east().south(), Blocks.AIR);
        h.setBlock(pump, ModBlocks.PUMP.get());         // Pumpe am einen, Leitung am anderen Ende
        NetTests.conduit(h, new BlockPos(1, 1, 3), ConduitTypes.WATER);
        NetTests.conduit(h, new BlockPos(1, 1, 2), ConduitTypes.WATER);
        h.runAfterDelay(3, () -> {
            CoolingMenu m = CoolingMenu.server(1, h.getLevel(), h.absolutePos(a.east(2)));
            h.assertTrue(m.length() == 3 && m.radiators() == 3 && m.pumps() == 1, "Fenster: " + m.length() + " / " + m.radiators() + " / " + m.pumps());
            h.assertTrue(Math.abs(m.radiatorPower() - 9) < 6 && CoolingMenu.server(2, h.getLevel(), h.absolutePos(pump)).radiators() == 3, "Pumpe sieht nicht alle");
            h.setBlock(a.east(), Blocks.AIR);
            h.assertTrue(length(h, a) == 1 && length(h, a.east(2)) == 1, "nicht getrennt");
            attach(h, a.east(), Direction.WEST);        // Lücke schließen: wieder drei
            h.assertTrue(length(h, a) == 3 && length(h, a.east(3)) == 1, "Lücke: " + length(h, a));
            h.succeed();
        });
    }

    private static void attach(GameTestHelper h, BlockPos pos, Direction to) {
        h.setBlock(pos, RadiatorBlock.join(ModBlocks.RADIATOR.get().defaultBlockState(), h.getLevel(), h.absolutePos(pos), List.of(to)));
    }

    private static int length(GameTestHelper h, BlockPos pos) {
        return RadiatorBlock.members(h.getLevel(), h.absolutePos(pos)).size();
    }

    /** Fenster von Funkantenne, Pumpe und Radiator; der Adapter bekommt einen Stutzen nur am Kabel. */
    static void anzeigen(GameTestHelper h) {
        BlockPos ant = new BlockPos(1, 1, 1), pump = new BlockPos(4, 1, 1), rad = new BlockPos(4, 1, 3), adapter = new BlockPos(1, 1, 5);
        h.setBlock(ant, ModBlocks.RADIO_ANTENNA.get());
        h.setBlock(pump, ModBlocks.PUMP.get());
        h.setBlock(pump.east(), Blocks.WATER);
        NetTests.conduit(h, new BlockPos(4, 1, 2), ConduitTypes.WATER);
        h.setBlock(rad, ModBlocks.RADIATOR.get());
        h.setBlock(adapter, ModBlocks.ADAPTER.get());
        NetTests.conduit(h, adapter.east(), 14);
        NetTests.conduit(h, adapter.south(), ConduitTypes.POWER);
        h.runAfterDelay(25, () -> {
            var player = h.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
            RadioBlockEntity r = de.marcel1853.crazypc.gametest.PortTests.be(h, ant, RadioBlockEntity.class);
            r.energy.set(r.energy.getCapacityAsInt());
            RadioStatusMenu m = new RadioStatusMenu(1, r);
            h.assertTrue(m.kind() == RadioKind.ANTENNA && m.range() == 256 && m.relay() && m.energy() > 0 && m.complete(), "Funkfenster");
            h.assertTrue(m.clickMenuButton(player, RadioStatusMenu.RELAY) && !m.relay(), "Weiterleiten nicht umgeschaltet");
            CoolingMenu p = CoolingMenu.server(2, h.getLevel(), h.absolutePos(pump)), c = CoolingMenu.server(3, h.getLevel(), h.absolutePos(rad));
            h.assertTrue(p.pump() && p.pumps() == 1 && p.radiators() == 1 && p.waterBlocks() == 0 && !p.running(),
                    "Pumpenfenster: " + p.pumps() + " / " + p.radiators() + " / " + p.waterBlocks());
            h.assertTrue(!c.pump() && c.pumps() == 1 && c.radiators() == 1 && c.radiatorPower() > 0,
                    "Radiatorfenster: " + c.pumps() + " / " + c.radiators() + " / " + c.radiatorPower());
            h.assertTrue(de.marcel1853.crazypc.gametest.PortTests.be(h, pump, PumpBlockEntity.class).hasWater() == p.water(), "Wasser");
            var s = h.getBlockState(adapter);
            h.assertTrue(s.getValue(BlockStateProperties.EAST) && !s.getValue(BlockStateProperties.SOUTH) && !s.getValue(BlockStateProperties.WEST), "Stutzen am Adapter: " + s);
            h.succeed();
        });
    }
}
