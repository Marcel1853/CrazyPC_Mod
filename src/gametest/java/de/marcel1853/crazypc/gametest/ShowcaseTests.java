package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ChunkAnchorBlockEntity;
import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.MonitorBlockEntity;
import de.marcel1853.crazypc.block.MonitorTouch;
import de.marcel1853.crazypc.block.ServerRackBlockEntity;
import de.marcel1853.crazypc.conduit.CoolingLoops;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.enet.RadioBlockEntity;
import de.marcel1853.crazypc.rail.RailStopBlock;
import de.marcel1853.crazypc.rail.RailSwitch;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.showcase.Showcase;
import de.marcel1853.crazypc.smelter.SmelterStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Die Ausstellung, weit weg von den anderen Tests: jede Zeile des Bauplans klappt, jedes Programm läuft, die Lore dreht Runden. */
final class ShowcaseTests {
    private ShowcaseTests() {
    }

    static void bauen(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos at = new BlockPos(6000, l.getMaxBuildHeight() - 1 - 40, 6000);
        List<String> said = new ArrayList<>();
        Showcase s = new Showcase(l, at, new PlayerRef(UUID.randomUUID(), "Tester"), false, true, (k, a) -> said.add(k));
        // Im Weg: Ein Haus aus Stein wird einfach ersetzt, vor einer vollen Kiste fragt der Befehl erst
        BlockPos wall = at.offset(6, 0, -20), chest = at.offset(-6, 0, -20);
        BlockPos.betweenClosed(wall, wall.offset(2, 3, 2)).forEach(p -> l.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState()));
        l.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        ((net.minecraft.world.Container) l.getBlockEntity(chest)).setItem(0, new net.minecraft.world.item.ItemStack(Items.DIAMOND));
        Showcase first = new Showcase(l, at, PlayerRef.NONE, false, false, (k, a) -> said.add(k)), twice = new Showcase(l, at.offset(50, 0, 0), PlayerRef.NONE, false, true, (k, a) -> said.add(k));
        Showcase.start(first);
        List<ChunkPos> held = new ArrayList<>();
        BlockPos sensor = at.offset(33, 0, -41);
        Player player = h.makeMockPlayer(GameType.CREATIVE);
        boolean[] branch = new boolean[1];
        Showcase[] again = new Showcase[1];
        BlockEntity[] remote = new BlockEntity[1];
        var builder = new de.marcel1853.crazypc.robot.RobotCore[1];
        h.startSequence().thenWaitUntil(() -> check(h, first.done, "prüft noch"))
                .thenExecute(() -> {
                    check(h, said.equals(List.of("ask")) && l.getBlockState(chest).is(Blocks.CHEST), "Volle Kiste nicht erkannt: " + said);
                    said.clear();
                    Showcase.start(s);
                })
                .thenWaitUntil(() -> check(h, s.done, "noch nicht fertig"))
                .thenExecute(() -> {
                    check(h, said.equals(List.of("done")) && s.failed.isEmpty(), said + " " + s.failed.size() + ": " + (s.failed.isEmpty() ? "" : s.failed.getFirst()));
                    check(h, !l.getBlockState(chest).is(Blocks.CHEST) && !l.getBlockState(wall.above(3)).is(Blocks.STONE), "Hindernis nicht ersetzt");
                    Showcase.start(twice);
                })
                .thenWaitUntil(() -> check(h, twice.done && said.contains("overlap"), "Überschneidung nicht erkannt: " + said))
                // Nach dem Bauen entlädt das Gebiet, wenn niemand da ist. Danach müssen die Computer von selbst weiterlaufen.
                .thenWaitUntil(() -> check(h, !l.isLoaded(sensor), "noch geladen"))
                .thenExecute(() -> {
                    ChunkPos.rangeClosed(new ChunkPos(at.offset(-40, 0, -157)), new ChunkPos(at.offset(40, 0, 7))).forEach(c -> {
                        if (l.setChunkForced(c.x, c.z, true)) held.add(c);
                    });
                })
                .thenExecuteAfter(500, () -> {
                    int on = 0;
                    StringBuilder bad = new StringBuilder();
                    for (BlockPos p : BlockPos.betweenClosed(at.offset(-40, 0, -157), at.offset(40, 2, 7)))
                        if (l.getBlockEntity(p) instanceof ComputerBlockEntity be && be.getComputer().isOn()) {
                            on++;
                            String text = TestRig.screen(be.getComputer().terminal);
                            if (text.contains(".lua:") || text.contains("nicht gefunden") || text.contains("not found")) bad.append(p.subtract(at)).append(text).append(" || ");
                        }
                    var count = l.getBlockEntity(sensor).saveWithoutMetadata(l.registryAccess()).getInt("Count");
                    check(h, bad.isEmpty(), bad.toString());
                    check(h, on == 32, "Computer an: " + on);
                    check(h, l.getBlockState(at.offset(26, 0, -37)).getBlock() instanceof RailStopBlock && count >= 1, "Runden: " + count);
                    portals(h, l, at);
                    newcomers(h, l, at);
                    builder[0] = ((de.marcel1853.crazypc.robot.RobotBlockEntity) l.getBlockEntity(at.offset(23, 0, 4))).core();
                    builder[0].start(null);
                    dataCenter(h, l, at);
                    trains(h, l, at);
                    comparison(h, l, at);
                    holograms(h, l, at);
                    smelters(h, l, at);
                    stations(h, l, true);
                    remote[0] = remote(h, l, at);
                    // Der Bildschirm der Bahn hängt doppelt am Computer (oben drauf und über die Leitung): Antippen muss trotzdem gehen
                    tap(l, player, at.offset(25, 1, -42), 1, 4, 7);        // Automatik aus
                    MonitorTouch.input(l, player, at, Vec3.ZERO, MonitorTouch.UP, 0);
                    tap(l, player, at.offset(-18, 1, -42), 1.5, 24, 6);    // Fässer: 8 nach rechts
                    MonitorTouch.input(l, player, at, Vec3.ZERO, MonitorTouch.UP, 0);
                })
                .thenExecuteAfter(100, () -> {      // so lange fährt der Computer im Nether hoch
                    branch[0] = branch(l, at);
                    tap(l, player, at.offset(-16, 1, -70), 1, 20, 8);       // Endersender: Gruß
                    MonitorTouch.input(l, player, at, Vec3.ZERO, MonitorTouch.UP, 0);
                    tap(l, player, at.offset(25, 1, -42), 1, 6, 10);       // Weiche
                    MonitorTouch.input(l, player, at, Vec3.ZERO, MonitorTouch.UP, 0);
                })
                .thenExecuteAfter(40, () -> {
                    String here = fuel(l, at.offset(-15, 0, -70)), there = fuel(remote[0].getLevel(), remote[0].getBlockPos());
                    ServerLevel other = (ServerLevel) remote[0].getLevel();
                    for (Direction d : new Direction[]{Direction.WEST, Direction.DOWN}) other.removeBlock(remote[0].getBlockPos().relative(d), false);
                    other.removeBlock(remote[0].getBlockPos(), false);
                    other.setChunkForced(remote[0].getBlockPos().getX() >> 4, remote[0].getBlockPos().getZ() >> 4, false);
                    boolean now = branch(l, at);
                    int right = l.getBlockEntity(at.offset(-12, 0, -41)) instanceof BarrelBlockEntity b ? b.countItem(Items.DIAMOND) : -1;
                    held.forEach(c -> l.setChunkForced(c.x, c.z, false));
                    String well = TestRig.screen(builder[0].screen());
                    check(h, well.contains("Baue: ") && !well.contains("beendet"), "Der Roboter baut keinen Brunnen: " + well);
                    check(h, now != branch[0], "Antippen der Leitstelle stellt die Weiche nicht");
                    check(h, here.contains("minecraft:blaze_rod=15=15"), "Gruß in den Nether nicht gesendet: " + here);
                    check(h, there.contains("minecraft:grass_block=15="), "keine Antwort aus dem Nether: " + there);
                    check(h, right == 8, "Diamanten im rechten Fass: " + right);
                })
                // Abräumen nimmt auch die Gegenstationen wieder mit
                .thenExecute(() -> Showcase.start(again[0] = new Showcase(l, at, PlayerRef.NONE, true, false, (k, a) -> said.add(k))))
                .thenWaitUntil(() -> check(h, again[0].done, "noch nicht abgeräumt"))
                .thenExecute(() -> check(h, l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                        new net.minecraft.world.phys.AABB(at).expandTowards(40, 12, -143).expandTowards(-40, 0, 7)).isEmpty(), "Beim Abräumen blieben Gegenstände liegen"))
                .thenExecute(() -> stations(h, l, false)).thenSucceed();
    }

    /** Neben dem Eingang: Roboter dreht Runden, GPS-Station sendet, Erweiterungsblock arbeitet am Computer mit dem Mikrofon. */
    private static void newcomers(GameTestHelper h, ServerLevel l, BlockPos at) {
        String log = "kein Roboter";
        for (BlockPos p : BlockPos.betweenClosed(at.offset(8, 0, 1), at.offset(14, 0, 4)))
            if (l.getBlockEntity(p) instanceof de.marcel1853.crazypc.robot.RobotBlockEntity r) log = r.getComputer().isOn() ? "" : "Roboter steht still";
        check(h, log.isEmpty() && l.getBlockState(at.offset(8, 0, 4)).isAir(), "Rundgang: " + log);
        var desk = (de.marcel1853.crazypc.gps.GpsConsoleBlockEntity) l.getBlockEntity(at.offset(32, 0, 6));
        check(h, desk.isRunning() && de.marcel1853.crazypc.gps.GpsNetwork.nets(desk).contains(""), "GPS: " + desk.status() + " " + de.marcel1853.crazypc.gps.GpsNetwork.nets(desk));
        String text = TestRig.screen(((MonitorBlockEntity) l.getBlockEntity(at.offset(-36, 1, 0))).getOrigin().terminal);
        check(h, text.contains("Durchsage"), "Mikrofon: " + text);
    }

    /** Elektrische Züge: Der Kohlezug hat seine Lore und fährt nach Fahrplan, die Automatik-Lok pendelt, die Leitstelle zeigt beide. */
    private static void trains(GameTestHelper h, ServerLevel l, BlockPos at) {
        var all = l.getEntitiesOfClass(de.marcel1853.crazypc.train.Locomotive.class, new net.minecraft.world.phys.AABB(at.offset(5, -2, -142)).expandTowards(35, 6, 12));
        for (var e : java.util.Map.of("Depot", new BlockPos(21, 0, -139), "Mine", new BlockPos(23, 0, -139), "Alpha", new BlockPos(14, 0, -137), "Beta", new BlockPos(32, 0, -137)).entrySet())
            check(h, l.getBlockEntity(at.offset(e.getValue())) instanceof de.marcel1853.crazypc.train.StationRail r && r.stationName().equals(e.getKey()), "Bahnhof fehlt: " + e.getKey());
        int wagons = 0, auto = 0;
        for (var t : all) {
            wagons += t.train.wagons().size();
            if (t.automatic()) auto++;
            check(h, List.of("driving", "waiting").contains(t.driver.state()), t.label() + ": " + t.driver.state());
        }
        check(h, all.size() == 2 && auto == 1 && wagons == 2, "Züge: " + all.size() + ", Automatik " + auto + ", Loren " + wagons);
        String text = TestRig.screen(((MonitorBlockEntity) l.getBlockEntity(at.offset(25, 1, -140))).getOrigin().terminal);
        check(h, text.contains("Zugleitstelle") && (text.contains("Mine") || text.contains("Depot")), "Leitstelle: " + text + " || " + TestRig.screen(((ComputerBlockEntity) l.getBlockEntity(at.offset(25, 0, -140))).getComputer().terminal));
        int coal = 0;   // Belader, Entlader und Lore zusammen: nichts geht verloren, die Pipe räumt den Entlader leer
        for (int x : new int[]{19, 21}) coal += ((de.marcel1853.crazypc.train.CartLoader) l.getBlockEntity(at.offset(x, 0, -138))).box.countItem(Items.COAL);
        for (var t : all) for (var c : t.train.wagons()) if (c instanceof net.minecraft.world.Container box) coal += box.countItem(Items.COAL);
        check(h, coal <= 192 && coal >= 128, "Kohle: " + coal);
    }

    /** Rechenzentrum: alle 16 Server laufen und bleiben kühl (die Testwelt ist eine Wüste mit 38 °C), Pumpen mit Kühlflüssigkeit, Strom kommt an. */
    private static void dataCenter(GameTestHelper h, ServerLevel l, BlockPos at) {
        int on = 0;
        double hot = 0;
        BlockPos rack = at.offset(-31, 0, -126);
        for (BlockPos p : BlockPos.betweenClosed(rack, rack.offset(3, 1, 0)))
            for (int bay = 0; bay < ServerRackBlockEntity.BAYS; bay++) {
                var u = ((ServerRackBlockEntity) l.getBlockEntity(p)).unit(bay);
                if (u == null) continue;
                if (u.getComputer().isOn()) on++;
                hot = Math.max(hot, u.getTemperature());
            }
        check(h, on == 16 && hot < 80, "Server an: " + on + ", wärmster " + hot);
        var s = CoolingLoops.status(l, rack, 0);
        check(h, s.runningPumps() == 3 && s.radiators() == 9 && s.coolant(), "Kühlung: " + s);
    }

    /** Zwei gleiche Kreisläufe: Der mit Kühlflüssigkeit kühlt genau 1,5-mal so stark, und die Bildschirme zeigen es an. */
    private static void comparison(GameTestHelper h, ServerLevel l, BlockPos at) {
        BlockPos water = at.offset(-37, 0, -140), cool = water.east(13);
        var a = CoolingLoops.status(l, water, 1);
        var b = CoolingLoops.status(l, cool, 1);
        check(h, a.runningPumps() == 1 && !a.coolant() && b.runningPumps() == 1 && b.coolant() && Math.abs(b.capacity() - 1.5 * a.capacity()) < 0.01, "Vergleich: " + a + " / " + b);
        String left = TestRig.screen(((MonitorBlockEntity) l.getBlockEntity(water.above())).getOrigin().terminal);
        String right = TestRig.screen(((MonitorBlockEntity) l.getBlockEntity(cool.above())).getOrigin().terminal);
        check(h, left.contains("Mit Wasser") && right.contains("Mit Kühlflüssigkeit"), "Bildschirme: " + left + " || " + right);
    }

    /** Die vier Hologramme der Ausstellung leuchten: Sonnensystem, Messwerte an der Decke, Uhr und Haus. */
    private static void holograms(GameTestHelper h, ServerLevel l, BlockPos at) {
        for (BlockPos p : new BlockPos[]{at.offset(-33, 0, -151), at.offset(-23, 5, -154), at.offset(-17, 0, -154), at.offset(-12, 0, -154)}) {
            var view = ((de.marcel1853.crazypc.holo.HologramBlockEntity) l.getBlockEntity(p)).sent();
            check(h, view.on() && view.shapes().size() > 5, "Hologramm " + p.subtract(at) + ": " + view.on() + " " + view.shapes().size());
        }
    }

    /** Alle drei Schmelzöfen haben sich zusammengebaut und arbeiten, der Bildschirm zeigt die dritte Stufe. */
    private static void smelters(GameTestHelper h, ServerLevel l, BlockPos at) {
        for (int x : new int[]{9, 16, 23}) {
            var s = ((de.marcel1853.crazypc.smelter.SmelterBlockEntity) l.getBlockEntity(at.offset(x, 0, -153))).status();
            check(h, s == SmelterStatus.WORKING || s == SmelterStatus.HEATING, "Schmelzofen bei " + x + ": " + s);
        }
        String text = TestRig.screen(((MonitorBlockEntity) l.getBlockEntity(at.offset(25, 1, -153))).getOrigin().terminal);
        check(h, text.contains("Heizt auf") || text.contains("Schmilzt"), "Bildschirm am Schmelzofen: " + text);
    }

    /** Gegenstationen in Nether (am Zielportal) und End: Sender, Computer und Chunk-Anker laufen, ohne dass jemand dort ist. */
    private static void stations(GameTestHelper h, ServerLevel l, boolean there) {
        ServerLevel nether = l.getServer().getLevel(Level.NETHER), end = l.getServer().getLevel(Level.END);
        BlockPos low = new BlockPos(Math.floorDiv(6000 - 11, 8), 0, Math.floorDiv(6000 - 70, 8)), found = null;
        for (int y : new int[]{64, 80, 48, 96}) if (nether.getBlockState(low.atY(y)).is(Blocks.NETHER_PORTAL)) found = low.atY(y);
        if (!there) {
            check(h, found == null && end.getBlockEntity(new BlockPos(107, 49, 0)) == null, "Gegenstation nicht abgeräumt");
            return;
        }
        check(h, found != null, "keine Station im Nether");
        check(h, nether.getBlockEntity(found.offset(1, 0, 7)) instanceof ComputerBlockEntity c && c.getComputer().isOn(), "Computer im Nether ist aus");
        check(h, nether.getBlockEntity(found.offset(2, 0, 7)) instanceof ChunkAnchorBlockEntity a && a.isActive(), "Anker im Nether hält nichts");
        for (BlockEntity m : new BlockEntity[]{nether.getBlockEntity(found.offset(1, 1, 7)), end.getBlockEntity(new BlockPos(107, 50, 0))}) {
            String text = TestRig.screen(((MonitorBlockEntity) m).getOrigin().terminal);
            check(h, text.contains("Endersender: ") && text.contains("Sender läuft"), "Bildschirm der Gegenstation: " + text);
        }
        check(h, end.getBlockEntity(new BlockPos(107, 49, 0)) instanceof ComputerBlockEntity c && c.getComputer().isOn(), "Computer im End ist aus");
        check(h, end.getBlockEntity(new BlockPos(107, 49, -1)) instanceof ChunkAnchorBlockEntity a && a.isActive(), "Anker im End hält nichts");
    }

    /** Beide Portale stehen noch, und der Rückweg aus dem Nether findet das Portal. */
    private static void portals(GameTestHelper h, ServerLevel l, BlockPos at) {
        BlockPos nether = at.offset(-11, 0, -70);
        check(h, l.getBlockState(nether).is(Blocks.NETHER_PORTAL) && l.getBlockState(nether.offset(1, 2, 0)).is(Blocks.NETHER_PORTAL), "Netherportal fehlt");
        check(h, l.getPoiManager().existsAtPosition(PoiTypes.NETHER_PORTAL, nether), "Netherportal ist nicht angemeldet");
        check(h, l.getBlockState(at.offset(-7, 0, -68)).is(Blocks.END_PORTAL), "Endportal fehlt");
    }

    /** Stellt den Computer aus der Kiste mit Endersender in den Nether; liefert den Sender. */
    private static BlockEntity remote(GameTestHelper h, ServerLevel l, BlockPos at) {
        ServerLevel nether = l.getServer().getLevel(Level.NETHER);
        check(h, nether != null, "kein Nether");
        BlockPos p = new BlockPos(2005, 125, 2005);
        nether.setChunkForced(p.getX() >> 4, p.getZ() >> 4, true);      // im Spiel lädt der Spieler das Gebiet
        nether.getChunk(p);
        nether.setBlockAndUpdate(p.below(), ModBlocks.CREATIVE_ENERGY.get().defaultBlockState());
        nether.setBlockAndUpdate(p, ModBlocks.ENDER_TRANSMITTER.get().defaultBlockState());
        ((RadioBlockEntity) nether.getBlockEntity(p)).addFuel(new ItemStack(Items.GRASS_BLOCK, 16), new java.util.ArrayList<>());
        ItemStack pc = ((BarrelBlockEntity) l.getBlockEntity(at.offset(-13, 0, -70))).getItem(0).copy();
        nether.setBlockAndUpdate(p.west(), Blocks.AIR.defaultBlockState());
        ((BlockItem) pc.getItem()).place(new DirectionalPlaceContext(nether, p.west(), Direction.DOWN, pc, Direction.UP));
        check(h, nether.getBlockEntity(p.west()) instanceof ComputerBlockEntity be && be.getParts().getItem(0).getCount() == 1, "Computer aus der Kiste ist leer");
        return nether.getBlockEntity(p);
    }

    private static String fuel(Level l, BlockPos p) {
        return l.getBlockEntity(p).saveWithoutMetadata(l.registryAccess()).getString("Fuel");
    }

    private static boolean branch(ServerLevel l, BlockPos at) {
        return l.getBlockEntity(at.offset(29, 0, -41)) instanceof RailSwitch w && w.branch();
    }

    /** Tippt ein Zeichenfeld (ab 1) auf einem 3 × 2 großen Monitor an, der nach Süden zeigt; low = Block unten links. */
    private static void tap(ServerLevel l, Player p, BlockPos low, double scale, int x, int y) {
        Vec3 hit = new Vec3(low.getX() + MonitorBlockEntity.BORDER + (x - 0.5) * MonitorBlockEntity.CELL_W * scale,
                low.getY() + 2 - MonitorBlockEntity.BORDER - (y - 0.5) * MonitorBlockEntity.CELL_H * scale, low.getZ() + 1);
        if (l.getBlockEntity(BlockPos.containing(hit.x, hit.y, low.getZ())) instanceof MonitorBlockEntity m) MonitorTouch.touch(m, hit, p);
    }

    private static void check(GameTestHelper h, boolean ok, String text) {
        if (!ok) throw new net.minecraft.gametest.framework.GameTestAssertException(text);
    }
}
