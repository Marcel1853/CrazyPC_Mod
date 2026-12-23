package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.ComputerUnit;
import de.marcel1853.crazypc.block.ServerRackBlockEntity;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Leistungstest für Serverwände (25 Racks, 100 Einschübe) und Musik (100 Computer).
 * Nur auf Wunsch: CRAZYPC_TESTS=crazypc:leistung_wand ./gradlew --offline runGameTestServer
 */
final class WallLoadTest {
    private static final int DRIVE = 20200;
    private static final String CHAT = """
            sleep(1) local n = 0
            while true do local p = network.getComputers()
              if #p > 0 then n = n + 1 network.send(p[n % #p + 1].id, {n = n}, "last") end sleep(0.1) end""";
    private static final String PLAY = "while true do music.play('l.mp3') os.pullEvent('music_end') end";

    private WallLoadTest() {
    }

    static void run(GameTestHelper h) {
        if (!LoadMeter.wanted()) {
            h.succeed();
            return;
        }
        LoadMeter.run(h, "100 Einschübe / 100 Musik-PCs", List.of(
                new Racks(h, "25 einzelne Racks, wartet", "", 3, false), new Racks(h, "Wand 5x5, wartet", "", 1, false),
                new Racks(h, "Wand 5x5, funkt im Netz", CHAT, 1, false), new Racks(h, "Wand 5x5, 5 Kabel, funkt", CHAT, 1, true),
                new Music(h, "Musik aus", ""), new Music(h, "100 PCs spielen Musik", PLAY)));
    }

    /** Baut auf und merkt sich alle Blöcke fürs Abräumen. */
    private abstract static class Base implements LoadMeter.Case {
        final GameTestHelper h;
        final Level level;
        final String name, program;
        final List<BlockPos> blocks = new ArrayList<>();

        Base(GameTestHelper h, String name, String program) {
            this.h = h;
            this.level = h.getLevel();
            this.name = name;
            this.program = program;
        }

        abstract List<Computer> computers();

        void put(BlockPos p, Block b) {
            level.setBlock(p, b.defaultBlockState(), 3);
            blocks.add(p);
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public void boot() {
            computers().forEach(Computer::turnOn);
        }

        @Override
        public String info() {
            List<Computer> all = computers();
            String s = "laufen " + all.stream().filter(c -> c.getState() == Computer.State.RUNNING).count();
            return s + "  Schirm: " + TestRig.screen(all.getFirst().terminal);
        }

        void removeBlocks() {
            for (BlockPos p : blocks.reversed()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            blocks.clear();
        }
    }

    private static final class Racks extends Base {
        private final int gap;
        private final boolean cable;
        private final List<ServerRackBlockEntity> racks = new ArrayList<>();

        Racks(GameTestHelper h, String name, String program, int gap, boolean cable) {
            super(h, name, program);
            this.gap = gap;
            this.cable = cable;
        }

        @Override
        public void build(BlockPos base) {
            for (int i = 0; i < 25; i++) {
                BlockPos at = base.offset(i % 5 * gap, i / 5 * gap, 0);
                if (gap > 1 || i < 5) put(at.below(), ModBlocks.CREATIVE_ENERGY.get());
                put(at, ModBlocks.SERVER_RACK.get());
                ServerRackBlockEntity r = (ServerRackBlockEntity) level.getBlockEntity(at);
                for (int bay = 0; bay < ServerRackBlockEntity.BAYS; bay++) {
                    TestRig.writeFile(h, DRIVE + i * 4 + bay, "startup.lua", program);
                    r.insert(bay, NetTests.blade(DRIVE + i * 4 + bay));
                }
                racks.add(r);
            }
            if (cable) for (int x = 0; x < 5; x++) {
                BlockPos at = base.offset(x, 5, 0);
                put(at, ModBlocks.CONDUIT.get());
                ((ConduitBlockEntity) level.getBlockEntity(at)).add(14);
            }
        }

        @Override
        List<Computer> computers() {
            List<Computer> out = new ArrayList<>();
            for (ServerRackBlockEntity r : racks) for (int b = 0; b < ServerRackBlockEntity.BAYS; b++) {
                ComputerUnit u = r.unit(b);
                if (u != null) out.add(u.getComputer());
            }
            return out;
        }

        @Override
        public String info() {
            return "sieht " + computers().getFirst().network().computers().size() + " andere, " + super.info();
        }

        @Override
        public void clear() {
            for (ServerRackBlockEntity r : racks) for (int b = 0; b < ServerRackBlockEntity.BAYS; b++) r.extract(b);
            racks.clear();
            removeBlocks();
        }
    }

    private static final class Music extends Base {
        private final List<ComputerBlockEntity> pcs = new ArrayList<>();

        Music(GameTestHelper h, String name, String program) {
            super(h, name, program);
        }

        @Override
        public void build(BlockPos base) {
            for (int i = 0; i < 100; i++) {
                BlockPos at = base.offset(i % 10 * 6, 0, i / 10 * 5);
                put(at.below(), ModBlocks.CREATIVE_ENERGY.get());
                put(at, ModBlocks.COMPUTER.get());
                put(at.above(), ModBlocks.SPEAKER.get());
                ComputerBlockEntity be = (ComputerBlockEntity) level.getBlockEntity(at);
                int drive = DRIVE + 100 + i;
                var ssd = TestRig.part(PartKind.SSD);
                ssd.set(ModComponents.DRIVE_ID.get(), drive);
                be.getParts().setItem(ComputerBlockEntity.SLOT_CPU, TestRig.part(PartKind.CPU_1));
                be.getParts().setItem(ComputerBlockEntity.SLOT_RAM1, TestRig.part(PartKind.RAM_1));
                be.getParts().setItem(ComputerBlockEntity.SLOT_STORAGE, ssd);
                be.getParts().setItem(7, TestRig.part(PartKind.SOUND_CARD_1));
                TestRig.writeFile(h, drive, "startup.lua", program);
                try {
                    Files.write(TestRig.driveDir(h, drive).resolve("l.mp3"), MusicTests.silentMp3());
                } catch (java.io.IOException e) {
                    throw new IllegalStateException(e);
                }
                pcs.add(be);
            }
        }

        @Override
        List<Computer> computers() {
            return pcs.stream().map(ComputerBlockEntity::getComputer).toList();
        }

        @Override
        public String info() {
            return "spielen " + computers().stream().filter(c -> c.music.state().playing()).count() + ", " + super.info();
        }

        @Override
        public void clear() {
            for (ComputerBlockEntity p : pcs) {
                p.getComputer().shutdown();
                p.getParts().clearContent();
            }
            pcs.clear();
            removeBlocks();
        }
    }
}
