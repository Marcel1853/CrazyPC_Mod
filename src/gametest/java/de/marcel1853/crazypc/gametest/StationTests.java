package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.DiskDriveBlock;
import de.marcel1853.crazypc.block.DiskDriveBlockEntity;
import de.marcel1853.crazypc.block.PowerCellBlockEntity;
import de.marcel1853.crazypc.client.os.LuaLibrary;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.conduit.ConnectorSettings;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.item.Media;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.station.ChatStation;
import de.marcel1853.crazypc.station.LockerMenu;
import de.marcel1853.crazypc.station.PlayerLocker;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.station.StationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import de.marcel1853.crazypc.port.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ServerChatEvent;
import de.marcel1853.crazypc.port.ResourceHandlerUtil;
import de.marcel1853.crazypc.port.ItemResource;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.stream.Collectors;

/** Spieltests: Chat-Gerät, Sensor-Station, Stromzähler, Spieler-Lager, Mini-PC in der Item-Pipe und Umzug auf eine neue Festplatte. */
final class StationTests {
    private StationTests() {
    }

    private static final BlockPos PC = new BlockPos(2, 1, 2);
    private static final int NET = 5;   // Limette: Rot teilt sich den festen Platz mit der Item-Pipe

    private static void station(GameTestHelper h, BlockPos pos, Block block, Direction front) {
        h.setBlock(pos, block.defaultBlockState().setValue(StationBlock.FACING, front));
    }

    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        Vec3 at = h.absoluteVec(new Vec3(4.5, 1, 4.5));
        p.setPos(at.x, at.y, at.z);
        return p;
    }

    private static void leave(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
    }

    /** Alle Befehle der neuen Geräte stehen im Nachschlagewerk des Editors – und keiner zu viel. */
    static void befehle(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9910);
        TestRig.power(h, PC);
        station(h, PC.west(), ModBlocks.CHAT_STATION.get(), Direction.NORTH);
        station(h, PC.east(), ModBlocks.SENSOR_STATION.get(), Direction.NORTH);
        station(h, PC.south(), ModBlocks.POWER_METER.get(), Direction.EAST);
        station(h, PC.above(), ModBlocks.PLAYER_LOCKER.get(), Direction.NORTH);
        BlockPos ore = PC.offset(2, 0, 2);
        h.setBlock(ore, Blocks.DIAMOND_ORE);
        h.setBlock(ore.above(), Blocks.DIAMOND_ORE);
        List<String> types = List.of("chat_station", "sensor_station", "power_meter", "player_locker");
        String want = types.stream().map(t -> "[\"" + t + "\"] = {" + LuaLibrary.tables().get("@" + t).stream().map(e -> "[\"" + e.name() + "\"] = true")
                .collect(Collectors.joining(", ")) + "}").collect(Collectors.joining(",\n"));
        TestRig.script(h, 9910, "local want = {" + want + "}\n" + """
                for t, list in pairs(want) do
                  check(t, function()
                    local d = assert(peripheral.find(t), "nicht gefunden")
                    for n in pairs(list) do assert(d[n], "gibt es nicht: " .. n) end
                    for n in pairs(d) do assert(list[n], "fehlt im Nachschlagewerk: " .. n) end
                  end)
                end
                local s = peripheral.find("sensor_station")
                check("Umgebung", function()
                  assert(({clear = 1, rain = 1, thunder = 1})[s.getWeather()], "Wetter") assert(s.getTime() >= 0 and s.getTime() < 24000, "Zeit")
                  assert(type(s.isDay()) == "boolean", "Tag") assert(s.getBiome():find(":"), "Biom") assert(s.getDimension() == "minecraft:overworld", "Welt")
                  local name, nr = s.getMoon() assert(type(name) == "string" and type(nr) == "number", "Mond") assert(type(s.getLight()) == "number", "Licht")
                end)
                check("Suche", function()
                  local t, n = s.scan(3, "minecraft:diamond_ore") assert(n == 2 and #t == 2, "gefunden: " .. tostring(n))
                  assert(t[1].name == "minecraft:diamond_ore" and t[1].distance <= t[2].distance, "Reihenfolge") assert(s.isScanning(), "läuft nicht")
                  local ok, err = s.scan(3) assert(ok == nil and type(err) == "string", "keine Pause")
                  assert(not pcall(s.scan, 11), "zu weit") while s.isScanning() do sleep(0.2) end
                  assert(select(2, s.scan(3, "#c:ores")) == 2, "Gruppe")
                end)
                check("Lager gesperrt", function()
                  local l = peripheral.find("player_locker")
                  assert(not l.isAvailable() and not pcall(l.give, "minecraft:stone") and not pcall(l.listPlayer), "ohne Freigabe") assert(l.size() == 27, "Plätze")
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9910, be);
    }

    private static ServerChatEvent chat(ServerPlayer p, String text) {
        return NeoForge.EVENT_BUS.post(new ServerChatEvent(p, text, Component.literal(text)));
    }

    /** Computer hört mit, geheime Nachrichten bleiben aus dem Chat, zu viele Antworten werden gebremst; Spieler kommt und geht. */
    static void chat(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9911);
        TestRig.power(h, PC);
        station(h, PC.west(), ModBlocks.CHAT_STATION.get(), Direction.NORTH);
        station(h, PC.east(), ModBlocks.SENSOR_STATION.get(), Direction.NORTH);
        ChatStation station = de.marcel1853.crazypc.gametest.PortTests.be(h, PC.west(), ChatStation.class);
        TestRig.script(h, 9911, """
                local c, s = peripheral.find("chat_station"), peripheral.find("sensor_station")
                c.setSecretPrefix("!") c.setName("Test") s.setWatchRange(8)
                local f = fs.open("bereit.txt", "w") f.write("ja") f.close()
                local seen, wer = {}, nil
                while not seen.leave do
                  local e, p, text, secret = os.pullEvent()
                  if e == "chat" then seen[#seen + 1] = text .. "|" .. tostring(secret) wer = p end
                  if e == "player_enter" and p == wer then seen.enter = true end
                  if e == "player_leave" and p == wer then seen.leave = true end
                  if e == "chat" and secret then
                    check("Antwort", function()
                      assert(c.getName() == "Test") assert(c.tell(p, "Hallo")) assert(c.toast(p, "Titel", "Text"))
                      local ok, n = c.say("an alle", 8) assert(ok and n >= 1, "say: " .. tostring(n))
                      assert(not c.tell("gibt-es-nicht", "x"), "unbekannter Spieler")
                      local stop = false for i = 1, 8 do if not c.say("viel", 1) then stop = true end end assert(stop, "keine Bremse")
                    end)
                    f = fs.open("bereit.txt", "w") f.write("weg") f.close()
                  end
                end
                check("Mitgehört", function() assert(seen[1] == "Hallo Computer|false" and seen[2] == "tor auf|true", table.concat(seen, ", ")) end)
                """);
        CrazyGameTests.bootLater(h, be);
        ServerPlayer[] p = {null};
        h.onEachTick(() -> {
            String state = TestRig.readFile(h, 9911, "bereit.txt");
            if (p[0] == null && "ja".equals(state)) {
                p[0] = player(h);
                station.setOwner(PlayerRef.of(p[0]));
                h.assertTrue(!chat(p[0], "Hallo Computer").isCanceled(), "Normale Nachricht verschluckt");
                h.runAfterDelay(30, () -> h.assertTrue(chat(p[0], "! tor auf").isCanceled(), "Geheime Nachricht steht im Chat"));
            } else if ("weg".equals(state) && !p[0].isRemoved()) leave(h, p[0]);
        });
        TestRig.succeedWhenScriptPassed(h, 9911, be);
    }

    /** Stromquelle → Leitung → Zähler → Leitung → Powercell: Grenze, Abschalten und gezählter Strom stimmen. */
    static void stromzaehler(GameTestHelper h) {
        BlockPos meter = new BlockPos(3, 1, 4), cell = meter.east(2);
        ComputerBlockEntity be = TestRig.computer(h, meter.north(), 9912);
        TestRig.power(h, meter.north());
        station(h, meter, ModBlocks.POWER_METER.get(), Direction.EAST);
        h.setBlock(meter.west(2), ModBlocks.CREATIVE_ENERGY.get());
        h.setBlock(cell, ModBlocks.POWER_CELL.get());
        ConduitTests.line(h, meter.west(), ConduitTypes.POWER);
        ConduitTests.line(h, meter.east(), ConduitTypes.POWER);
        TestRig.script(h, 9912, """
                local m = peripheral.find("power_meter")
                check("Grenze", function()
                  m.setLimit(100) sleep(2.2) assert(m.getLimit() == 100) assert(math.abs(m.getFlow() - 100) < 1, "Fluss " .. m.getFlow())
                end)
                check("Aus", function()
                  m.setEnabled(false) sleep(2.2) assert(m.getFlow() == 0 and not m.isEnabled(), "Fluss " .. m.getFlow())
                  m.resetTotal() assert(m.getTotal() == 0)
                end)
                check("Ohne Grenze", function()
                  m.setLimit(nil) m.setEnabled(true) sleep(2.2) assert(m.getLimit() == nil and m.getFlow() > 100, "Fluss " .. m.getFlow())
                  assert(m.getTotal() > 1000, "Zähler " .. m.getTotal()) assert(not pcall(m.setLimit, -1), "negativ")
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        h.runAfterDelay(1, () -> h.assertTrue(de.marcel1853.crazypc.gametest.PortTests.be(h, cell, PowerCellBlockEntity.class).energy.getAmountAsInt() < 20_000, "Strom läuft am Zähler vorbei"));
        TestRig.succeedWhenScriptPassed(h, 9912, be);
    }

    /** Items geben und nehmen: erst nach der Freigabe durch den Besitzer, die Schnellleiste bleibt verschont, nichts geht verloren. */
    static void spielerLager(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9913);
        TestRig.power(h, PC);
        station(h, PC.east(), ModBlocks.PLAYER_LOCKER.get(), Direction.NORTH);
        PlayerLocker box = de.marcel1853.crazypc.gametest.PortTests.be(h, PC.east(), PlayerLocker.class);
        box.box.setItem(0, new ItemStack(Items.TORCH, 40));
        ServerPlayer p = player(h);
        p.getInventory().clearContent();
        p.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 10));
        p.getInventory().setItem(20, new ItemStack(Items.COBBLESTONE, 30));
        TestRig.script(h, 9913, """
                local l = peripheral.find("player_locker")
                while not l.isAvailable() do sleep(0.1) end
                check("Besitzer", function() assert(type(l.getOwner()) == "string") end)
                check("Geben", function() assert(l.give("minecraft:torch", 16) == 16, "16 Fackeln") assert(l.list()[1].count == 24, "Rest") end)
                check("Nehmen", function() local n = l.take("minecraft:cobblestone") assert(n == 30, "genommen " .. n) end)
                check("Nichts da", function() assert(l.take("minecraft:diamond") == 0) end)
                """);
        CrazyGameTests.bootLater(h, be);
        h.runAfterDelay(20, () -> {
            // Ein Fremder kann das Inventar nicht freigeben
            box.setOwner(new PlayerRef(new java.util.UUID(5, 5), "Fremder"));
            h.useBlock(PC.east(), p);
            h.assertTrue(p.containerMenu instanceof LockerMenu m && !m.clickMenuButton(p, LockerMenu.TOGGLE) && !box.released(), "Fremder gibt frei");
            p.closeContainer();
            box.setOwner(PlayerRef.of(p));
            h.useBlock(PC.east(), p);
            h.assertTrue(p.containerMenu instanceof LockerMenu m && m.clickMenuButton(p, LockerMenu.TOGGLE) && box.released(), "Besitzer kann nicht freigeben");
            p.closeContainer();
        });
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, 9913, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG") && !res.contains("FEHLER"), "Ergebnis: " + res + " / " + TestRig.screen(be.getComputer().terminal));
            h.assertTrue(p.getInventory().countItem(Items.TORCH) == 16 && box.box.countItem(Items.TORCH) == 24, "Fackeln verloren");
            h.assertTrue(p.getInventory().getItem(0).getCount() == 10 && p.getInventory().countItem(Items.COBBLESTONE) == 10 && box.box.countItem(Items.COBBLESTONE) == 30, "Schnellleiste angefasst");
            leave(h, p);
        });
    }

    /** Mini-PC: findet nur Kisten mit eigenem Mini-PC und Netzwerkkabel, verschickt gezielt und einsortierend, hält die Pipe an und fällt ohne Netzwerkkabel aus. */
    static void itemPipe(GameTestHelper h) {
        BlockPos line = new BlockPos(3, 1, 3), west = line.west(), east = line.east(), south = line.south();
        ComputerBlockEntity be = TestRig.computer(h, line.north(), 9914);
        TestRig.power(h, line.north());
        for (BlockPos p : new BlockPos[]{west, east, south}) h.setBlock(p, Blocks.CHEST);
        ChestBlockEntity a = de.marcel1853.crazypc.gametest.PortTests.be(h, west, ChestBlockEntity.class), b = de.marcel1853.crazypc.gametest.PortTests.be(h, east, ChestBlockEntity.class), c = de.marcel1853.crazypc.gametest.PortTests.be(h, south, ChestBlockEntity.class);
        ConduitBlockEntity pipe = ConduitTests.line(h, line, ConduitTypes.ITEMS, NET);
        for (Direction d : new Direction[]{Direction.WEST, Direction.EAST, Direction.SOUTH}) pipe.setBlocked(ConduitTypes.ITEMS, d, 0);
        for (Direction d : new Direction[]{Direction.WEST, Direction.EAST, Direction.SOUTH}) miniPc(pipe, d);
        // Darüber: Fass mit Mini-PC (zählt mit), Fass ohne Mini-PC und Fass mit Mini-PC ohne Netzwerkkabel (beide unsichtbar)
        for (BlockPos p : new BlockPos[]{line.above().west(), line.above().east(), line.above(2).west()}) h.setBlock(p, Blocks.BARREL);
        ConduitBlockEntity upper = ConduitTests.line(h, line.above(), ConduitTypes.ITEMS, NET);
        upper.setBlocked(ConduitTypes.ITEMS, Direction.EAST, 0);   // sonst füllt die Pipe das Fass, bis setAuto(false) kommt
        miniPc(upper, Direction.WEST);
        miniPc(ConduitTests.line(h, line.above(2), ConduitTypes.ITEMS), Direction.WEST);
        // Das Netzwerkkabel führt sichtbar zum Fass mit Mini-PC, zu dem ohne nicht
        h.assertTrue(cableTo(h, line.above(), Direction.WEST) && !cableTo(h, line.above(), Direction.EAST), "Arm des Netzwerkkabels");
        upper.editSettings(ConduitTypes.ITEMS, Direction.WEST).items.set(ConnectorSettings.COMPUTER, ItemStack.EMPTY);
        upper.settingsChanged();
        h.assertTrue(!cableTo(h, line.above(), Direction.WEST), "Arm bleibt ohne Mini-PC");
        miniPc(upper, Direction.WEST);
        a.setItem(0, new ItemStack(Items.STONE, 40));
        a.setItem(1, new ItemStack(Items.DIRT, 20));
        b.setItem(5, new ItemStack(Items.STONE, 1));
        String want = LuaLibrary.tables().get("@item_pipe").stream().map(e -> "[\"" + e.name() + "\"] = true").collect(Collectors.joining(", "));
        TestRig.script(h, 9914, "local list = {" + want + "}\n" + """
                local p = peripheral.find("item_pipe")
                check("Befehle", function()
                  for n in pairs(list) do assert(p[n], "gibt es nicht: " .. n) end for n in pairs(p) do assert(list[n], "fehlt: " .. n) end
                  p.setAuto(false) assert(not p.isAuto())
                end)
                local quelle, ziel, leer
                check("Behälter", function()
                  assert(#p.getPlaces() == 4, "Behälter: " .. #p.getPlaces())
                  assert(#{peripheral.find("item_pipe")} == 1, "mehrere Geräte")
                  for name in pairs(p.find("minecraft:dirt")) do quelle = name end
                  for name in pairs(p.find("minecraft:stone")) do if name ~= quelle then ziel = name end end
                  for _, e in ipairs(p.getPlaces()) do assert(e.insert and e.extract and e.size == 27) if e.block == "minecraft:chest" and e.name ~= quelle and e.name ~= ziel then leer = e.name end end
                  p.setName(leer, "Erde") assert(not pcall(p.setName, ziel, "Erde"), "doppelter Name")
                end)
                check("Zählen", function() assert(p.count("minecraft:stone") == 41 and p.getItems()["minecraft:dirt"] == 20 and p.count("*", quelle) == 60) end)
                check("Gezielt", function() assert(p.move(quelle, "Erde", "minecraft:dirt", 15) == 15) assert(p.count("minecraft:dirt", "Erde") == 15) end)
                sleep(1)
                check("Einsortieren", function() assert(p.move(quelle, "*") == 45, "alles weg") assert(p.count("minecraft:stone", ziel) == 41 and p.count("minecraft:dirt", "Erde") == 20, "falsch einsortiert") end)
                sleep(1)
                check("Holen", function() assert(p.move("*", quelle, "minecraft:stone", 7) == 7) end)
                check("Fehler", function() assert(not pcall(p.move, "*", "*") and not pcall(p.move, "gibt es nicht", "*")) end)
                """);
        CrazyGameTests.bootLater(h, be);
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, 9914, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG") && !res.contains("FEHLER"), "Ergebnis: " + res + " / " + TestRig.screen(be.getComputer().terminal));
            h.assertTrue(a.countItem(Items.STONE) == 7 && b.countItem(Items.STONE) == 34 && c.countItem(Items.DIRT) == 20 && a.countItem(Items.DIRT) == 0, "Inhalt der Kisten");
        });
    }

    /** Hat das Netzwerkkabel im Bündel an dieser Seite einen Arm? */
    private static boolean cableTo(GameTestHelper h, BlockPos pos, Direction d) {
        var arms = de.marcel1853.crazypc.conduit.ConduitBlock.arms(h.getLevel(), h.absolutePos(pos));
        for (int i = 0; i < arms.types().length; i++) if (arms.types()[i] == NET) return (arms.masks()[i] & 1 << d.ordinal()) != 0;
        return false;
    }

    private static void miniPc(ConduitBlockEntity pipe, Direction d) {
        pipe.setBlocked(ConduitTypes.ITEMS, d, 0);
        pipe.editSettings(ConduitTypes.ITEMS, d).items.set(ConnectorSettings.COMPUTER, new ItemStack(ModItems.PIPE_COMPUTER.get()));
        pipe.settingsChanged();
    }

    private static Block powah(String name) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("powah", name));
    }

    /** Echte Kraftwerke der Mod Powah auslesen und schalten. Läuft nur, wenn Powah in run-gametest/mods liegt. */
    static void powah(GameTestHelper h) {
        if (powah("furnator_starter") == Blocks.AIR) {
            h.succeed();
            return;
        }
        ComputerBlockEntity be = TestRig.computer(h, PC, 9918);
        TestRig.power(h, PC);
        h.setBlock(PC.west(), powah("furnator_starter"));
        h.setBlock(PC.east(), powah("magmator_starter"));
        h.setBlock(PC.south(), powah("thermo_generator_starter"));
        h.setBlock(PC.above(), powah("solar_panel_starter"));
        var fuel = Capabilities.find(h.getLevel(), Capabilities.Item.BLOCK, h.absolutePos(PC.west()), Direction.UP);
        int put = fuel == null ? 0 : ResourceHandlerUtil.insertStacking(fuel, ItemResource.of(Items.COAL), 8, null);
        TestRig.script(h, 9918, "local kohle = " + put + "\n" + """
                check("Gefunden", function()
                  for _, t in ipairs({"powah_furnator", "powah_magmator", "powah_thermo_generator", "powah_solar_generator", "power_plant"}) do assert(peripheral.find(t), t) end
                end)
                local all = {}
                for _, n in ipairs(peripheral.getNames()) do
                  local d = peripheral.wrap(n)
                  if d.getStatus and peripheral.hasType(n, "power_plant") then
                    local t = {} for k, v in pairs(d.getStatus()) do t[#t + 1] = k .. "=" .. tostring(v) end table.sort(t) all[#all + 1] = table.concat({peripheral.getType(n)}, "+") .. ": " .. table.concat(t, " ")
                  end
                end
                out[#out + 1] = table.concat(all, "\\n")
                check("Ofen läuft", function()
                  local f = peripheral.find("powah_furnator") assert(kohle == 8, "Kohle " .. kohle) sleep(1)
                  local s = f.getStatus() assert(s.energy > 0 and s.capacity > 0, "Strom " .. tostring(s.energy)) assert(f.isRunning(), "läuft nicht") assert(f.getGeneration() == s.maxGeneration and f.getFuel() > 0, "Leistung")
                  local m = peripheral.find("powah_magmator") assert(m.getGeneration() == 0 and m.getFuel() == 0 and not m.isRunning(), "Magmator")
                  assert(type(peripheral.find("powah_solar_generator").getGeneration()) == "number", "Solar")
                end)
                check("Ausschalten", function()
                  local f = peripheral.find("powah_furnator") f.setActive(false) sleep(0.5) local a = f.getStatus().energy sleep(1) assert(f.getStatus().energy == a, "läuft weiter")
                  f.setActive(true) sleep(1) assert(f.getStatus().energy > a, "bleibt aus")
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9918, be);
    }

    private static final byte[] MUSIC = {(byte) 0xFF, (byte) 0xFB, (byte) 0x90, 0, (byte) 0xC3, (byte) 0x28, 13, 10, (byte) 0x80};

    /** Neue Festplatte im Laufwerk: clone kopiert alles unverändert (auch Musik), lässt Vorhandenes stehen; auf eine Diskette passt es nicht. */
    static void umzug(GameTestHelper h) {
        int alt = 9915, neu = 9916, klein = 9917;
        ComputerBlockEntity be = TestRig.computer(h, PC, alt);
        TestRig.power(h, PC);
        int[] ids = {neu, klein};
        ItemStack[] media = {TestRig.part(PartKind.NVME), new ItemStack(ModItems.FLOPPY_DISK.get())};
        BlockPos[] at = {PC.east(), PC.west()};
        TestRig.writeFile(h, neu, "da.txt", "neu");
        TestRig.writeFile(h, alt, "da.txt", "alt");
        TestRig.writeFile(h, alt, "gross.txt", "x".repeat(200_000));
        try {
            Files.createDirectories(TestRig.driveDir(h, alt).resolve("musik/tief"));
            Files.write(TestRig.driveDir(h, alt).resolve("musik/tief/lied.mp3"), MUSIC);
        } catch (IOException e) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("" + e);
        }
        for (int i = 0; i < 2; i++) {
            media[i].set(ModComponents.DRIVE_ID.get(), ids[i]);
            h.setBlock(at[i], ModBlocks.DISK_DRIVE.get());
            de.marcel1853.crazypc.gametest.PortTests.be(h, at[i], DiskDriveBlockEntity.class).insert(media[i]);
        }
        h.assertTrue(h.getBlockState(at[0]).getValue(DiskDriveBlock.MEDIA) == Media.NVME, "Laufwerk zeigt die Festplatte nicht");
        TestRig.script(h, alt, """
                local nvme, floppy
                for _, n in ipairs(peripheral.getNames()) do
                  if peripheral.getType(n) == "drive" then local d = peripheral.wrap(n) if d.getMediaType() == "nvme" then nvme = d else floppy = d end end
                end
                check("Festplatte erkannt", function() assert(nvme.getCapacity() == 4 * 1024 * 1024) end)
                check("Zu klein", function()
                  local ok, err = pcall(fs.transfer, "/", floppy.getMountPath()) assert(not ok and tostring(err):find("KB"), tostring(err))
                  assert(#fs.list(floppy.getMountPath()) == 0, "halb kopiert")
                end)
                check("Umzug", function() shell.run("clone", "/", nvme.getMountPath()) end)
                check("Nochmal", function() local n, skip = fs.transfer("/", nvme.getMountPath()) assert(n == 0 and skip == 4, n .. "/" .. skip) end)
                check("Selbst", function() assert(not pcall(fs.transfer, "/", "/musik")) end)
                check("cp", function() fs.copy("musik/tief/lied.mp3", "kopie.mp3") end)
                """);
        CrazyGameTests.bootLater(h, be);
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, alt, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG") && !res.contains("FEHLER"), "Ergebnis: " + res + " / " + TestRig.screen(be.getComputer().terminal));
            h.assertTrue("neu".equals(TestRig.readFile(h, neu, "da.txt")) && TestRig.readFile(h, neu, "gross.txt").length() == 200_000, "Dateien falsch kopiert");
            try {
                h.assertTrue(java.util.Arrays.equals(MUSIC, Files.readAllBytes(TestRig.driveDir(h, neu).resolve("musik/tief/lied.mp3")))
                        && java.util.Arrays.equals(MUSIC, Files.readAllBytes(TestRig.driveDir(h, alt).resolve("kopie.mp3"))), "Musik verändert");
            } catch (IOException e) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Musik fehlt: " + e);
            }
        });
    }
}
