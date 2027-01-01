package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.LuaCompiler;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.blueprint.NodeLibrary;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.enet.EnetNetwork;
import de.marcel1853.crazypc.enet.NetId;
import de.marcel1853.crazypc.enet.RadioBlockEntity;
import de.marcel1853.crazypc.gps.GpsConsoleBlockEntity;
import de.marcel1853.crazypc.gps.GpsConsoleBlockEntity.Status;
import de.marcel1853.crazypc.gps.GpsNetwork;
import de.marcel1853.crazypc.gps.GpsPartBlock;
import de.marcel1853.crazypc.gps.GpsPlan;
import de.marcel1853.crazypc.gps.GpsSegmentBlock;
import de.marcel1853.crazypc.gps.GpsTablet;
import de.marcel1853.crazypc.security.Security;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** Spieltests für die GPS-Bodenstation und die Netz-IDs der Funkgeräte. */
final class GpsTests {
    private GpsTests() {
    }

    private static final BlockPos MID = new BlockPos(3, 1, 3), DESK = MID.offset(3, 1, 0), CORNER = MID.offset(-3, 0, -3);

    private static void build(GameTestHelper h, BlockPos port) {
        for (GpsPlan.Spot s : GpsPlan.SPOTS) h.setBlock(MID.offset(s.at()), s.state());
        h.setBlock(port, ModBlocks.GPS_PORT.get());
        h.setBlock(DESK, ModBlocks.GPS_CONSOLE.get());
    }

    /** Unter 1.21.1 liegt das Testfeld unter der Erde: verglaster Schacht nach oben, damit der Himmel frei ist und kein Wasser einläuft. */
    private static void shaft(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos top = h.absolutePos(MID.above(GpsPlan.DISH_Y + 1));
        int end = 0;
        for (BlockPos p : BlockPos.betweenClosed(top.offset(-1, 0, -1), top.offset(1, 0, 1))) end = Math.max(end, level.getHeight(Heightmap.Types.WORLD_SURFACE, p.getX(), p.getZ()));
        for (int y = top.getY(); y <= end; y++) {
            for (BlockPos p : BlockPos.betweenClosed(top.offset(-1, 0, -1).atY(y), top.offset(1, 0, 1).atY(y))) {
                boolean mid = p.getX() == top.getX() && p.getZ() == top.getZ();
                level.setBlock(p, (mid ? Blocks.AIR : Blocks.GLASS).defaultBlockState(), 2);
            }
        }
    }

    /** Ganze Station: Anschluss an der Ecke, Computer obendrauf, aufwärmen, orten, private Netz-ID, Tablet und Abbau eines Segments. */
    static void station(GameTestHelper h) {
        build(h, CORNER);
        shaft(h);
        BlockPos pc = CORNER.above();   // oben am Anschlussblock, Strom kommt von unten
        h.setBlock(CORNER.below(), ModBlocks.CREATIVE_ENERGY.get());
        h.setBlock(pc.above(), ModBlocks.CREATIVE_ENERGY.get());
        ComputerBlockEntity be = TestRig.computer(h, pc, 9821);
        GpsConsoleBlockEntity desk = de.marcel1853.crazypc.gametest.PortTests.be(h, DESK, GpsConsoleBlockEntity.class);
        // Funkgerät am Computer mit eigener Netz-ID
        BlockPos modem = pc.east();
        h.setBlock(modem.above(), ModBlocks.CREATIVE_ENERGY.get());
        h.setBlock(modem, ModBlocks.RADIO_MODEM.get());
        RadioBlockEntity radio = PortTests.be(h, modem, RadioBlockEntity.class);
        radio.setNet("geheim");
        NodeLibrary lib = new NodeLibrary();
        Graph g = new Graph();
        Node start = g.add(lib.get("ev_start"), 0, 0), show = g.add(lib.get("ac_print"), 0, 0), where = g.add(lib.get("da_gps"), 0, 0);
        g.connect(start, "then", show, "in");
        g.connect(where, "y", show, "text");
        String plan = LuaCompiler.compile(g, "plan").lua();
        h.assertTrue(plan.contains("gps.locate()"), "Baustein: " + plan);
        BlockPos real = h.absolutePos(pc);
        TestRig.script(h, 9821, """
                local s
                for _ = 1, 100 do s = peripheral.find("gps_station") if s and s.getStatus() == "warming" then break end sleep(0.1) end
                check("wärmt auf", function() assert(s and s.getStatus() == "warming" and s.getEnergyUsage() == 300, s and s.getStatus() or "kein Gerät") end)
                check("noch nichts", function() assert(gps.locate() == nil and not s.isRunning()) end)
                for _ = 1, 100 do if s.isRunning() then break end sleep(0.1) end
                check("sendet", function() assert(s.isRunning() and s.getWarmth() == 100 and s.getEnergyUsage() == 200, s.getStatus()) end)
                check("nichts fehlt", function() assert(next(s.getMissing()) == nil) end)
                check("Position", function()
                  local x, y, z, genau = gps.locate()
                  assert(genau == 50 and gps.getStations() == 1 and math.abs(x - (%d)) <= 50 and math.abs(z - (%d)) <= 50, tostring(x) .. " " .. tostring(z))
                  assert(x == gps.locate(), "springt")
                end)
                check("senden", function()
                  assert(not gps.isBroadcasting())
                  local ok, grund = gps.broadcast(true)
                  assert(ok and gps.isBroadcasting(), grund)
                end)
                """.formatted(real.getX(), real.getZ()));
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        h.runAfterDelay(160, () -> desk.setWarm(GpsConsoleBlockEntity.WARM_TICKS));
        h.runAfterDelay(320, () -> {
            String res = TestRig.readFile(h, 9821, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG") && !res.contains("FEHLER"), "Lua: " + res);
            BlockPos seg = MID.offset(2, GpsPlan.DISH_Y, 1);
            h.assertTrue(h.getBlockState(seg).getValue(GpsSegmentBlock.FORMED), "Segmente noch zu sehen");
            ServerPlayer p = h.makeMockServerPlayerInLevel();
            p.setPos(h.absoluteVec(Vec3.atCenterOf(MID.above(2))));
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TABLET.get()));
            h.assertTrue(GpsTablet.text(p) == null, "fremde Station auf dem Tablet");
            h.assertTrue(GpsNetwork.nets(desk).equals(java.util.Set.of("GEHEIM")), "Netze: " + GpsNetwork.nets(desk));
            radio.setNet(NetId.own(h.getLevel().getServer(), p.getUUID()));
            h.assertTrue(GpsTablet.text(p) != null, "eigenes Netz fehlt auf dem Tablet");
            radio.setNet("");
            h.assertTrue(GpsTablet.text(p) != null, "offenes Netz fehlt auf dem Tablet");
            h.assertTrue(SuitModuleTests.scan(p) == null, "Erz-Sensor sucht trotz Empfang nicht: " + SuitModuleTests.scan(p));
            be.getComputer().shutdown();
            h.assertTrue(GpsNetwork.nets(desk).isEmpty() && GpsTablet.text(p) == null, "Empfang ohne sendenden Computer");
            h.assertTrue("message.crazypc.suit_no_gps".equals(SuitModuleTests.scan(p)), "Erz-Sensor ohne GPS");
            p.discard();
            // ganze Welt, egal wie weit; der Nether zählt einzeln
            Vec3 far = new Vec3(2_000_000, 64, -2_000_000);
            var nether = h.getLevel().getServer().getLevel(Level.NETHER);
            h.assertTrue(GpsNetwork.locate(h.getLevel(), far, s -> s == desk) != null, "weit weg kein Empfang");
            h.assertTrue(nether == null || GpsNetwork.locate(nether, far, s -> s == desk) == null, "Empfang im Nether");
            h.assertTrue(nether == null || GpsConsoleBlockEntity.openSky(nether, new BlockPos(0, 40, 0)), "Station läuft im Nether nicht");
            h.setBlock(MID.offset(GpsPlan.SECOND_AMPLIFIER), ModBlocks.GPS_RAIL.get());
        });
        h.runAfterDelay(345, () -> {
            h.assertTrue(desk.isRunning() && GpsNetwork.locate(h.getLevel(), Vec3.ZERO, s -> s == desk) != null, "Schiene statt zweitem Verstärker: " + desk.status());
            h.setBlock(MID.offset(2, GpsPlan.DISH_Y, 1), Blocks.AIR);
        });
        h.runAfterDelay(375, () -> {
            h.assertTrue(desk.status() == Status.MISSING && !desk.isRunning(), "läuft mit Loch: " + desk.status());
            h.assertFalse(h.getBlockState(MID.above(GpsPlan.DISH_Y)).getValue(GpsSegmentBlock.FORMED), "Schüssel noch ganz");
            h.setBlock(CORNER.below(), Blocks.STONE);
            h.succeed();
        });
    }

    /** Mitte finden, Anschluss an jeder Stelle, fehlende Teile zählen und die Fundamente verbinden. */
    static void plan(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos mid = h.absolutePos(MID), desk = h.absolutePos(DESK);
        h.assertTrue(GpsPlan.SPOTS.size() == 49 + 1 + 2 + 7 + 52 + 1 + 37, "Teile: " + GpsPlan.SPOTS.size());
        h.assertTrue(GpsPlan.center(level, desk, Direction.EAST).equals(mid), "ohne Fundament hinter dem Pult");
        for (GpsPlan.Spot s : GpsPlan.SPOTS) if (s.part() == GpsPlan.Part.FOUNDATION) h.setBlock(MID.offset(s.at()), s.state());
        for (Direction d : Direction.Plane.HORIZONTAL) h.assertTrue(GpsPlan.center(level, desk, d).equals(mid), "Mitte bei Blick nach " + d);
        h.assertTrue(GpsPlan.center(level, desk.offset(-1, 0, 2), Direction.NORTH).equals(mid), "Pult weiter innen");
        GpsPlan.Check c = GpsPlan.check(level, mid);
        h.assertTrue(c.missing().get(GpsPlan.Part.PORT) == 1 && c.missing().get(GpsPlan.Part.MAST) == 52 && c.missing().get(GpsPlan.Part.AMPLIFIER) == 1
                && !c.missing().containsKey(GpsPlan.Part.FOUNDATION), "fehlt: " + c.missing());
        for (BlockPos at : List.of(CORNER, MID, MID.offset(3, 0, 1), MID.offset(-1, 0, 2))) {
            h.setBlock(at, ModBlocks.GPS_PORT.get());
            h.assertTrue(!GpsPlan.check(level, mid).missing().containsKey(GpsPlan.Part.PORT), "Anschluss an " + at);
            h.setBlock(at, ModBlocks.GPS_FOUNDATION.get());
        }
        var edge = h.getBlockState(CORNER.east());
        h.assertTrue(!edge.getValue(BlockStateProperties.NORTH) && edge.getValue(BlockStateProperties.EAST) && edge.getValue(BlockStateProperties.WEST)
                && edge.getValue(BlockStateProperties.SOUTH), "Rand: " + edge);
        build(h, CORNER);
        h.assertTrue(GpsPlan.check(level, mid).complete() && GpsPlan.check(level, mid).amplifiers() == 2, "nicht vollständig");
        h.setBlock(MID.offset(GpsPlan.SECOND_AMPLIFIER), Blocks.AIR);
        h.assertTrue(GpsPlan.check(level, mid).complete() && GpsPlan.check(level, mid).amplifiers() == 1, "zweiter Verstärker ist Pflicht");
        h.succeed();
    }

    /** Klick auf den Mast oder unten auf die Säule setzt Verstärker und Schienen oben drauf, alle gleich gedreht. */
    static void column(GameTestHelper h) {
        h.setBlock(MID.above(), ModBlocks.GPS_CLOCK.get().defaultBlockState().setValue(GpsPartBlock.FACING, Direction.WEST));
        for (GpsPlan.Spot s : GpsPlan.SPOTS) if (s.part() == GpsPlan.Part.MAST) h.setBlock(MID.offset(s.at()), s.state());
        for (int y = 2; y <= 11; y++) h.setBlock(MID.above(y), net.minecraft.world.level.block.Blocks.AIR);   // Decke der Testfläche
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setPos(h.absoluteVec(Vec3.atCenterOf(MID.offset(3, 1, 3))));
        for (int y = 2; y <= 10; y++) {
            BlockPos click = y % 2 == 0 ? MID.above() : MID.offset(1, Math.max(1, y - 4), 1);   // abwechselnd Säule und Mast, von der Seite
            h.setBlock(click.south(), net.minecraft.world.level.block.Blocks.STONE);   // neben dem angeklickten Block ist kein Platz
            ItemStack stack = new ItemStack(y <= 3 ? ModItems.GPS_AMPLIFIER.get() : ModItems.GPS_RAIL.get());
            p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            BlockHitResult hit = new BlockHitResult(h.absoluteVec(Vec3.atCenterOf(click)), Direction.SOUTH, h.absolutePos(click), false);
            stack.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
            var state = h.getBlockState(MID.above(y));
            h.assertTrue(state.is(y <= 3 ? ModBlocks.GPS_AMPLIFIER.get() : ModBlocks.GPS_RAIL.get()) && state.getValue(GpsPartBlock.FACING) == Direction.WEST, "Höhe " + y + ": " + state);
        }
        p.discard();
        h.succeed();
    }

    /** Eine Station liegt höchstens 50 Blöcke daneben, zwei 10, drei treffen genau. */
    static void fix(GameTestHelper h) {
        Vec3 at = new Vec3(1000.5, 70, -2000.5);
        double most = 0;
        for (long seed = 0; seed < 500; seed++) {
            GpsNetwork.Fix one = GpsNetwork.fix(at, 1, seed), two = GpsNetwork.fix(at, 2, seed), three = GpsNetwork.fix(at, 3 + (int) seed % 4, seed);
            most = Math.max(most, Math.hypot(one.x() - 1000, one.z() + 2001));
            h.assertTrue(Math.hypot(one.x() - 1000, one.z() + 2001) <= 50 && Math.hypot(two.x() - 1000, two.z() + 2001) <= 10, "zu weit daneben: " + one + two);
            h.assertTrue(three.x() == 1000 && three.y() == 70 && three.z() == -2001 && three.error() == 0, "drei Stationen: " + three);
        }
        h.assertTrue(most > 30, "Fehler zu klein: " + most);
        h.succeed();
    }

    /** Nur gleiche Netz-IDs verbinden sich; jeder Spieler hat eine eigene, und Fremde sehen sie im Fenster nicht. */
    static void netId(GameTestHelper h) {
        var server = h.getLevel().getServer();
        UUID a = new UUID(1, 2), b = new UUID(1, 3);
        String mine = NetId.own(server, a);
        h.assertTrue(mine.matches("[A-Z2-9]{4}-[A-Z2-9]{4}") && mine.equals(NetId.own(server, a)) && !mine.equals(NetId.own(server, b)), "eigene ID: " + mine);
        h.assertTrue(NetId.clean("  mein netz ").equals("MEIN NETZ"), "aufräumen");
        BlockPos p1 = new BlockPos(1, 2, 1), p2 = new BlockPos(5, 2, 5);
        for (BlockPos p : List.of(p1, p2)) {
            TestRig.power(h, p);
            h.setBlock(p, ModBlocks.RADIO_ANTENNA.get());
            // eigenes offenes Netz stört andere Tests nicht: beide starten mit einer ID
            de.marcel1853.crazypc.gametest.PortTests.be(h, p, RadioBlockEntity.class).setNet("netz-test-1");
        }
        RadioBlockEntity r1 = de.marcel1853.crazypc.gametest.PortTests.be(h, p1, RadioBlockEntity.class), r2 = de.marcel1853.crazypc.gametest.PortTests.be(h, p2, RadioBlockEntity.class);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        h.runAfterDelay(30, () -> {
            var m = EnetNetwork.message(1, -1, null, "test", null);
            h.assertTrue(r1.isActive() && r2.isActive(), "kein Strom");
            h.assertTrue(EnetNetwork.reach(List.of(r1), m).equals(List.of(r1, r2)), "gleiche ID verbindet nicht");
            r2.setNet("netz-test-2");
            h.assertTrue(EnetNetwork.reach(List.of(r1), m).equals(List.of(r1)), "verschiedene IDs verbinden sich");
            r2.setNet("");
            h.assertTrue(!EnetNetwork.reach(List.of(r1), m).contains(r2), "offenes Gerät im privaten Netz");
            // Fenster: Der Besitzer sieht die ID, andere nur „privat“
            p.setPos(h.absoluteVec(Vec3.atCenterOf(p1.above())));
            r1.setOwner(p.getUUID());
            DeviceMenu.open(p, r1);
            DeviceMenu menu = (DeviceMenu) p.containerMenu;
            h.assertTrue(menu.build(r1).stream().anyMatch(x -> x.value().equals("NETZ-TEST-1")), "Besitzer sieht die ID nicht");
            DevicePanel.Action.apply(p, new DevicePanel.Action(2, ""));
            h.assertTrue(r1.net().equals(NetId.own(server, p.getUUID())), "eigene ID per Knopf: " + r1.net());
            r1.setOwner(a);
            boolean seen = menu.build(r1).stream().anyMatch(x -> x.value().contains(r1.net()));
            DevicePanel.Action.apply(p, new DevicePanel.Action(1, "fremd"));
            boolean boss = Security.bypass(p);   // Spielleiter dürfen alles
            h.assertTrue(seen == boss && r1.net().equals("FREMD") == boss, "Fremder sieht oder ändert die Netz-ID");
            p.discard();
            h.succeed();
        });
    }
}
