package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.core.init.ModTrains;
import de.marcel1853.crazypc.enet.EnetChunks;
import de.marcel1853.crazypc.rail.RailSensorBlock;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.train.Locomotive;
import de.marcel1853.crazypc.train.StationRail;
import de.marcel1853.crazypc.train.Wagon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Spieltest: Chunk-Loader-Modul der Lok auf einer langen Strecke, weit weg von allem, was sonst Chunks lädt. */
final class TrainChunkTests {
    private static final int LENGTH = 160;

    private TrainChunkTests() {
    }

    private static void check(GameTestHelper h, boolean ok, String text) {
        if (!ok) throw h.assertionException(Component.literal(text));
    }

    static void strecke(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos start = h.absolutePos(new BlockPos(0, 1, 0)).offset(6000, 0, 0), end = start.south(LENGTH - 4);
        for (int i = -4; i < LENGTH; i++) {
            level.setBlock(start.south(i).below(), Blocks.STONE.defaultBlockState(), 2);
            level.setBlock(start.south(i), ModTrains.FAST_RAIL.get().defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH), 18);
        }
        level.setBlock(end, ModTrains.STATION_RAIL.get().defaultBlockState().setValue(RailSensorBlock.SHAPE, RailShape.NORTH_SOUTH), 18);
        ((StationRail) level.getBlockEntity(end)).rename("Weit");
        // Nur für den Anfang: Danach muss sich der Zug selbst wach halten
        for (int i = -1; i < 2; i++) EnetChunks.TICKETS.forceChunk(level, start, start.getX() >> 4, (start.getZ() >> 4) + i, true, false);

        Locomotive l = Locomotive.create(level, new Vec3(start.getX() + 0.5, start.getY() + 0.0625, start.getZ() + 0.5), true);
        l.setYRot(Direction.SOUTH.toYRot());
        l.setEnergy(Locomotive.CAPACITY);
        l.setOwner(new PlayerRef(UUID.randomUUID(), "Test"));
        level.addFreshEntity(l);
        level.addFreshEntity(Wagon.create(level, l.position().add(0, 0, -1.8)));
        ItemStack stick = new ItemStack(ModItems.USB_STICK_1.get());
        stick.set(ModComponents.DRIVE_ID.get(), 9969);
        TestRig.writeFile(h, 9969, "train.lua", "sleep(1) train.goTo('Weit') while true do sleep(1) end");
        l.computer.medium.setItem(0, stick);
        int[] most = {0};
        h.onEachTick(() -> most[0] = Math.max(most[0], l.chunksHeld()));
        h.startSequence()
                .thenWaitUntil(() -> check(h, l.train.couple() == 1, "kuppeln: Lok " + l.tickCount + " Ticks alt, wach: " + level.isPositionEntityTicking(start) + ", " + l.driver.state()))
                .thenExecuteAfter(25, () -> {
                    check(h, l.chunksHeld() == 0, "hält ohne Modul und Programm " + l.chunksHeld());
                    l.computer.start("de_de");
                })
                .thenExecuteAfter(25, () -> {
                    check(h, l.chunksHeld() == 0, "hält ohne Modul " + l.chunksHeld());
                    l.chunkModule = true;
                })
                .thenWaitUntil(() -> check(h, l.chunksHeld() > 0, "hält mit Modul nichts"))
                .thenExecute(() -> {
                    for (int i = -1; i < 2; i++) EnetChunks.TICKETS.forceChunk(level, start, start.getX() >> 4, (start.getZ() >> 4) + i, false, false);
                })
                .thenWaitUntil(() -> check(h, l.driver.station().equals("Weit"), l.driver.state() + " nach " + (l.getZ() - start.getZ()) + " Blöcken, entladen: " + l.isRemoved()))
                .thenExecuteAfter(60, () -> {
                    check(h, l.driver.state().equals("stopped") && l.computer.isOn(), "steht nicht mit laufendem Programm: " + l.driver.state());
                    check(h, l.chunksHeld() > 0 && level.isPositionEntityTicking(l.blockPosition()), "im Bahnhof eingeschlafen");
                    check(h, l.train.wagons().size() == 1, "Waggon verloren");
                    check(h, most[0] <= 3, "zu viele Chunks: " + most[0]);
                })
                .thenWaitUntil(() -> check(h, !level.isPositionEntityTicking(start), "Anfang der Strecke bleibt geladen"))
                .thenExecute(l.computer::stop)
                .thenExecuteAfter(3, () -> check(h, l.chunksHeld() == 0, "hält nach dem Programmende noch " + l.chunksHeld()))
                .thenSucceed();
    }
}
