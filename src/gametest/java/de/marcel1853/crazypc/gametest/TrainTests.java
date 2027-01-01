package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModTrains;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.train.CartLoader;
import de.marcel1853.crazypc.train.Locomotive;
import de.marcel1853.crazypc.train.StationRail;
import de.marcel1853.crazypc.train.Train;
import de.marcel1853.crazypc.train.TrainControl;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Spieltests: elektrische Züge auf echten Gleisen. */
final class TrainTests {
    private TrainTests() {
    }

    private static void check(GameTestHelper h, boolean ok, String text) {
        if (!ok) throw h.assertionException(Component.literal(text));
    }

    private static void rail(GameTestHelper h, int x, int z, Block block, RailShape shape) {
        h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        BlockState s = block.defaultBlockState();
        h.setBlock(new BlockPos(x, 1, z), s.hasProperty(RailBlock.SHAPE) ? s.setValue(RailBlock.SHAPE, shape) : s.setValue(de.marcel1853.crazypc.rail.RailSensorBlock.SHAPE, shape));
    }

    /** Oval am Rand des Testfelds. */
    private static void loop(GameTestHelper h, Block block) {
        for (int i = 1; i < 7; i++) {
            rail(h, i, 0, block, RailShape.EAST_WEST);
            rail(h, i, 7, block, RailShape.EAST_WEST);
            rail(h, 0, i, block, RailShape.NORTH_SOUTH);
            rail(h, 7, i, block, RailShape.NORTH_SOUTH);
        }
        rail(h, 0, 0, block, RailShape.SOUTH_EAST);
        rail(h, 7, 0, block, RailShape.SOUTH_WEST);
        rail(h, 7, 7, block, RailShape.NORTH_WEST);
        rail(h, 0, 7, block, RailShape.NORTH_EAST);
    }

    private static Locomotive loco(GameTestHelper h, double x, double z, Direction look, int energy) {
        return loco(h, x, z, look, energy, false);
    }

    private static Locomotive loco(GameTestHelper h, double x, double z, Direction look, int energy, boolean automatic) {
        Locomotive l = Locomotive.create(h.getLevel(), h.absoluteVec(new Vec3(x, 1.0625, z)), automatic);
        l.setYRot(look.toYRot());
        l.setEnergy(energy);
        l.setOwner(new PlayerRef(UUID.randomUUID(), "Test"));   // andere Tests laufen in derselben Welt
        l.setCustomName(Component.literal("Blitz"));
        h.getLevel().addFreshEntity(l);
        return l;
    }

    private static AbstractMinecart cart(GameTestHelper h, EntityType<? extends AbstractMinecart> type, double x, double z) {
        return h.spawn(type, new Vec3(x, 1.0625, z));
    }

    private static StationRail station(GameTestHelper h, int x, int z, RailShape shape, String name, int energy) {
        rail(h, x, z, ModTrains.STATION_RAIL.get(), shape);
        StationRail r = (StationRail) h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(x, 1, z)));
        r.energy.set(energy);
        r.rename(name);
        return r;
    }

    private static String info(GameTestHelper h, Locomotive l) {
        return l.driver.state() + " bei " + h.relativeVec(l.position()) + ", Tempo " + l.train.speed() + ", in \"" + l.driver.station() + "\"";
    }

    /** Speichert die Lok, entfernt sie und lädt sie neu, wie beim Verlassen und Betreten der Welt. */
    static Locomotive reload(GameTestHelper h, Locomotive l) {
        var reg = h.getLevel().registryAccess();
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, reg);
        l.saveWithoutId(out);
        l.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        Locomotive neu = Locomotive.create(h.getLevel(), l.position(), l.automatic());
        neu.load(TagValueInput.create(ProblemReporter.DISCARDING, reg, out.buildResult()));
        h.getLevel().addFreshEntity(neu);
        return neu;
    }

    /** Runden im Oval mit drei Wagen: Abstände bleiben, Halt genau im Bahnhof, geladen wird aus der Stromschiene, die Lok rettet sich über das Speichern. */
    static void fahren(GameTestHelper h) {
        loop(h, ModTrains.ELECTRIC_RAIL.get());
        StationRail bahnhof = station(h, 7, 3, RailShape.NORTH_SOUTH, h.absolutePos(BlockPos.ZERO) + "A", 50_000);
        Locomotive l = loco(h, 5.5, 0.5, Direction.EAST, 5_000);
        AbstractMinecart[] w = {cart(h, EntityTypes.CHEST_MINECART, 3.9, 0.5), cart(h, EntityTypes.MINECART, 2.4, 0.5), cart(h, EntityTypes.CHEST_MINECART, 1.0, 0.5)};
        int[] ticks = {0};
        double[] way = {0};
        Vec3[] last = {null};
        h.onEachTick(() -> {
            ticks[0]++;
            if (l.train.wagons().size() < 3) return;
            AbstractMinecart before = l;
            for (AbstractMinecart c : w) {
                double d = c.position().distanceTo(before.position());
                check(h, d > 1.0 && d < 1.65, "Abstand " + d);
                before = c;
            }
            if (last[0] != null) way[0] += last[0].distanceTo(l.position());
            last[0] = l.position();
        });
        h.startSequence()
                .thenExecuteAfter(3, () -> {
                    check(h, l.train.couple() == 3, "gekuppelt: " + l.train.wagons().size());
                    l.driver.drive(true, 1);
                })
                .thenWaitUntil(() -> check(h, way[0] > 60, "Weg " + way[0]))
                .thenExecute(() -> {
                    check(h, l.train.speed() > 0.25 && l.train.speed() <= Train.SPEED + 1e-6, "Tempo " + l.train.speed());
                    check(h, bahnhof.energy.getAmountAsInt() < 50_000 && l.energy() > 5_000, "lädt nicht: " + l.energy());
                    l.driver.goTo(bahnhof.stationName(), 1);
                })
                .thenWaitUntil(() -> check(h, l.train.speed() == 0 && l.driver.station().equals(bahnhof.stationName()), "kommt nicht an: " + info(h, l)))
                .thenExecute(() -> {
                    check(h, h.relativeVec(l.position()).distanceTo(new Vec3(7.5, 1.0625, 3.5)) < 0.02, "hält daneben: " + h.relativeVec(l.position()));
                    // Speichern und wieder laden wie beim Verlassen der Welt
                    Locomotive neu = reload(h, l);
                    last[0] = null;
                    check(h, neu.energy() == l.energy() && neu.label().equals("Blitz"), "Akku oder Name verloren");
                    w[0].setCustomName(Component.literal("neu"));
                })
                .thenExecuteAfter(5, () -> {
                    Locomotive neu = (Locomotive) h.getLevel().getEntitiesOfClass(Locomotive.class, l.getBoundingBox().inflate(1)).getFirst();
                    check(h, neu != l && neu.train.wagons().size() == 3, "Wagen nach dem Laden: " + neu.train.wagons().size());
                    check(h, neu.train.uncouple(1) == 2 && Train.of(w[0]) != null && Train.of(w[1]) == null, "abkuppeln");
                    h.setBlock(new BlockPos(7, 1, 3), Blocks.AIR);
                })
                .thenExecuteAfter(8, () -> check(h, Train.of(w[0]) == null, "Schiene weg, aber noch gekuppelt"))
                .thenSucceed();
    }

    /** Halteschiene, Umkehren am Gleisende, Hindernis auf dem Gleis, leerer Akku, Steigung und Abbauen mit Ladung. */
    static void strecke(GameTestHelper h) {
        for (int z = 0; z < 6; z++) rail(h, 2, z, Blocks.RAIL, z == 5 ? RailShape.ASCENDING_SOUTH : RailShape.NORTH_SOUTH);
        for (int z = 6; z < 8; z++) {
            h.setBlock(new BlockPos(2, 1, z), Blocks.STONE);
            h.setBlock(new BlockPos(2, 2, z), Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH));
        }
        rail(h, 2, 3, ModBlocks.RAIL_STOP.get(), RailShape.NORTH_SOUTH);
        var halt = (de.marcel1853.crazypc.rail.RailStop) h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(2, 1, 3)));
        h.getLevel().setBlockAndUpdate(halt.getBlockPos(), halt.getBlockState().setValue(StationBlock.ON, true));
        StationRail nord = station(h, 2, 0, RailShape.NORTH_SOUTH, h.absolutePos(BlockPos.ZERO) + "N", 0);
        Locomotive l = loco(h, 2.5, 1.5, Direction.SOUTH, 20_000);
        AbstractMinecart[] stein = {null};
        h.startSequence()
                .thenExecuteAfter(2, () -> l.driver.drive(true, 1))
                .thenWaitUntil(() -> check(h, halt.isWaiting(), "Halteschiene hält die Lok nicht"))
                .thenExecuteAfter(10, () -> {
                    check(h, Math.abs(h.relativeVec(l.position()).z - 3.5) < 0.02, "Mitte: " + h.relativeVec(l.position()));
                    check(h, halt.send(Direction.SOUTH), "losschicken");
                })
                .thenWaitUntil(() -> check(h, h.relativeVec(l.position()).y > 2 && l.train.speed() == 0, "oben am Gleisende: " + h.relativeVec(l.position())))
                .thenExecute(() -> {
                    check(h, h.relativeVec(l.position()).z < 7.52, "über das Ende hinaus: " + h.relativeVec(l.position()));
                    h.getLevel().setBlockAndUpdate(halt.getBlockPos(), halt.getBlockState().setValue(StationBlock.ON, false));
                    stein[0] = cart(h, EntityTypes.MINECART, 2.5, 3.5);
                    l.driver.goTo(nord.stationName(), 1);
                })
                .thenExecuteAfter(60, () -> {
                    double z = h.relativeVec(l.position()).z;
                    check(h, l.train.speed() == 0 && z > 4.7 && z < 5.2, "steht nicht vor der Lore: " + z);
                    check(h, l.driver.state().equals("blocked"), l.driver.state());
                    stein[0].discard();
                    l.setEnergy(0);
                })
                .thenExecuteAfter(10, () -> {
                    check(h, l.train.speed() == 0 && l.driver.state().equals("no_power"), "fährt ohne Strom");
                    l.setEnergy(20_000);
                })
                .thenWaitUntil(() -> check(h, l.driver.station().equals(nord.stationName()), "kommt nicht im Norden an: " + info(h, l)))
                .thenExecute(() -> l.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 100))
                .thenExecuteAfter(2, () -> {
                    var drop = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, l.getBoundingBox().inflate(3));
                    check(h, l.isRemoved() && drop.size() == 1 && drop.getFirst().getItem().is(ModTrains.LOCOMOTIVE.get())
                            && drop.getFirst().getItem().getHoverName().getString().equals("Blitz"), "Lok als Item: " + drop);
                    int fe = drop.getFirst().getItem().getOrDefault(de.marcel1853.crazypc.core.init.ModComponents.TABLET_CHARGE.get(), 0);
                    check(h, fe > 10_000, "Akku im Item: " + fe);
                    drop.getFirst().discard();
                })
                .thenSucceed();
    }

    /** Zwei Schienen, zwei Tempos: Schnellfahrschiene im Norden und Osten, Stromschiene im Süden und Westen. */
    static void tempo(GameTestHelper h) {
        loop(h, ModTrains.ELECTRIC_RAIL.get());
        for (int i = 1; i < 7; i++) {
            rail(h, i, 0, ModTrains.FAST_RAIL.get(), RailShape.EAST_WEST);
            rail(h, 7, i, ModTrains.FAST_RAIL.get(), RailShape.NORTH_SOUTH);
        }
        rail(h, 7, 0, ModTrains.FAST_RAIL.get(), RailShape.SOUTH_WEST);
        Locomotive l = loco(h, 2.5, 0.5, Direction.EAST, 100_000);
        double[] top = {0, 0};
        h.onEachTick(() -> {
            Vec3 at = h.relativeVec(l.position());
            if (at.x > 7 && at.z > 1) top[0] = Math.max(top[0], l.train.speed());
            if (at.x < 1 && at.z > 1 && at.z < 3) top[1] = Math.max(top[1], l.train.speed());
        });
        h.startSequence()
                .thenExecuteAfter(2, () -> l.driver.drive(true, 1))
                .thenWaitUntil(() -> check(h, top[1] > 0, "noch keine Runde"))
                .thenExecuteAfter(15, () -> {
                    check(h, top[0] > 0.5 && top[0] <= Train.FAST + 1e-6, "Schnellfahrschiene: " + top[0]);
                    check(h, top[1] > 0.25 && top[1] <= Train.SPEED + 1e-6, "Stromschiene: " + top[1]);
                })
                .thenSucceed();
    }

    /** Zugleitstelle, Fahrplan, Belader und Entlader aus einem Programm. */
    static void programm(GameTestHelper h) {
        loop(h, ModTrains.FAST_RAIL.get());
        station(h, 3, 0, RailShape.EAST_WEST, "Mine", 100_000);
        station(h, 4, 7, RailShape.EAST_WEST, "Lager", 100_000);
        // Fährt nach Osten: der Wagen steht 1,6 Blöcke hinter der Lok, im Süden dann östlich davon
        Locomotive l = loco(h, 5.5, 0.5, Direction.EAST, 100_000);
        cart(h, EntityTypes.CHEST_MINECART, 3.9, 0.5);
        BlockPos belader = new BlockPos(2, 1, 1), entlader = new BlockPos(5, 1, 6), pc = new BlockPos(4, 1, 4);
        h.setBlock(belader, ModTrains.CART_LOADER.get().defaultBlockState().setValue(StationBlock.FACING, Direction.NORTH));
        h.setBlock(entlader, ModTrains.CART_UNLOADER.get().defaultBlockState().setValue(StationBlock.FACING, Direction.SOUTH));
        CartLoader voll = (CartLoader) h.getLevel().getBlockEntity(h.absolutePos(belader)), leer = (CartLoader) h.getLevel().getBlockEntity(h.absolutePos(entlader));
        voll.box.setItem(0, new ItemStack(Items.COAL, 64));
        ComputerBlockEntity be = TestRig.computer(h, pc, 9971);
        TestRig.power(h, pc);
        h.setBlock(pc.south(), ModTrains.TRAIN_CONTROL.get().defaultBlockState().setValue(StationBlock.FACING, Direction.SOUTH));
        ((TrainControl) h.getLevel().getBlockEntity(h.absolutePos(pc.south()))).setOwner(l.owner());
        TestRig.script(h, 9971, """
                local z = peripheral.find("train_control")
                check("Zug", function()
                  local t while not t do sleep(0.1) t = z.getTrains()[1] end
                  assert(z.couple("Blitz") == 1, "kuppeln") t = z.getTrain("Blitz")
                  assert(t.name == "Blitz" and t.energy > 0 and #t.wagons == 1 and t.state == "stopped", textutils.serialise(t))
                  assert(z.setName(nil, "Kohlezug") == "Kohlezug" and z.getTrain("kohlezug").id == t.id, "Name")
                  assert(#z.getStations() >= 2, "Bahnhöfe") assert(not pcall(z.sendTo, "Gibtsnicht", "Mine"), "fremd")
                  assert(not pcall(z.setTimetable, nil, {{wait = 3}}) and not pcall(z.drive, nil, "links"), "Eingaben")
                end)
                check("Fahrplan", function()
                  z.setTimetable(nil, {{station = "Mine", wait = 4}, {station = "Lager", wait = "empty"}})
                  for _, ort in ipairs{"Mine", "Lager", "Mine"} do
                    local _, zug, wo, dev = os.pullEvent("train_arrived") assert(zug == "Kohlezug" and wo == ort and dev, tostring(wo))
                    n = (n or 0) + 1 if n < 3 then os.pullEvent("train_departed") end
                  end
                  z.stop() assert(not z.getTrain().timetable, "Fahrplan bleibt")
                end)
                check("Ziel ohne Bahnhof", function()
                  z.sendTo(nil, "Nirgendwo", 50) sleep(1) assert(z.getTrain().speed > 0) z.stop() while z.getTrain().speed > 0 do sleep(0.1) end
                  assert(z.uncouple() == 1 and #z.getTrain().wagons == 0, "abkuppeln")
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, 9971, "ergebnis.txt");
            check(h, res != null && res.contains("FERTIG") && !res.contains("FEHLER"), res + " " + info(h, l) + TestRig.screen(be.getComputer().terminal));
            check(h, leer.box.countItem(Items.COAL) == 64, "Entlader: " + leer.box.countItem(Items.COAL) + ", Belader " + voll.box.countItem(Items.COAL));
        });
    }

    /** Automatik-Lok: pendelt ohne Computer, niemand steigt ein, dann übernimmt train.lua vom Medium. */
    static void auto(GameTestHelper h) {
        for (int z = 0; z < 8; z++) rail(h, 2, z, Blocks.RAIL, RailShape.NORTH_SOUTH);
        String eins = "Eins", zwei = "Zwei";
        station(h, 2, 5, RailShape.NORTH_SOUTH, eins, 100_000);
        station(h, 2, 2, RailShape.NORTH_SOUTH, zwei, 100_000);
        Locomotive[] l = {loco(h, 2.5, 3.5, Direction.SOUTH, 100_000, true)};
        AbstractMinecart kiste = cart(h, EntityTypes.CHEST_MINECART, 2.5, 1.9);
        ((net.minecraft.world.Container) kiste).setItem(0, new ItemStack(Items.COAL, 32));
        ItemStack stick = new ItemStack(de.marcel1853.crazypc.core.init.ModItems.USB_STICK_1.get());
        stick.set(de.marcel1853.crazypc.core.init.ModComponents.DRIVE_ID.get(), 9972);
        TestRig.writeFile(h, 9972, "ergebnis.txt", "");
        TestRig.script(h, 9972, """
                check("Ladung", function()
                  assert(train.getState() == "stopped" or train.getState() == "driving", train.getState())
                  local ladung, voll = train.getCargo() assert(ladung["minecraft:coal"] == 32 and voll == 3, textutils.serialise(ladung) .. voll)
                end)
                check("Fahrt", function()
                  local a, b = "%s", "%s"
                  assert(train.goTo(b)) assert(train.getStation() == b, "steht nicht dort")
                  assert(train.goTo(a, 60)) assert(train.getInfo().station == a)
                  local ok, why = train.goTo("Nirgendwo") assert(ok == false and type(why) == "string", tostring(ok))
                  assert(train.uncouple() == 1 and train.setName("Robbi") == "Robbi" and train.getEnergy() > 0)
                end)
                check("Rechner", function() assert(robot == nil and os.getComputerLabel() == "Robbi" and #peripheral.getNames() == 0) end)
                """.formatted(eins, zwei));
        TestRig.writeFile(h, 9972, "train.lua", "dofile('startup.lua') while true do sleep(1) end");
        h.startSequence()
                .thenExecuteAfter(3, () -> {
                    check(h, l[0].train.couple() == 1, "kuppeln");
                    check(h, !kiste.startRiding(l[0]), "auf der Automatik-Lok sitzt jemand");
                    l[0].driver.shuttle(1);
                })
                .thenWaitUntil(() -> check(h, l[0].driver.station().equals(eins), "erster Halt: " + info(h, l[0])))
                .thenExecuteAfter(5, () -> check(h, l[0].driver.state().equals("waiting"), "wartet nicht: " + info(h, l[0])))
                .thenWaitUntil(() -> check(h, l[0].driver.station().equals(zwei), "zweiter Halt: " + info(h, l[0])))
                .thenExecute(() -> {
                    l[0].computer.start(null);
                    check(h, !l[0].computer.isOn(), "läuft ohne Medium");
                    l[0].computer.medium.setItem(0, stick);
                    l[0].computer.start("de_de");
                })
                .thenWaitUntil(() -> {
                    String res = TestRig.readFile(h, 9972, "ergebnis.txt");
                    check(h, res != null && res.contains("FERTIG") && !res.contains("FEHLER"), res + " " + info(h, l[0]) + TestRig.screen(l[0].computer.log.main()));
                })
                .thenExecute(() -> l[0] = reload(h, l[0]))
                .thenExecuteAfter(5, () -> check(h, l[0].computer.isOn() && l[0].automatic(), "Programm läuft nach dem Laden nicht weiter"))
                .thenExecute(() -> l[0].computer.medium.setItem(0, ItemStack.EMPTY))
                .thenExecuteAfter(2, () -> check(h, !l[0].computer.isOn(), "läuft ohne Medium weiter"))
                .thenSucceed();
    }
}
