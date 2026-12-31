package de.marcel1853.crazypc.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.marcel1853.crazypc.block.ComputerBlockEntity;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.fml.ModList;

/** Echte Maschinen der Mod Create auslesen und steuern. Läuft nur, wenn Create in run-gametest/mods liegt. */
final class CreateTests {
    private CreateTests() {
    }

    private static final BlockPos PC = new BlockPos(3, 1, 3);

    private static void put(GameTestHelper h, BlockPos pos, String state) {
        try {
            h.setBlock(pos, BlockStateParser.parseForBlock(h.getLevel().holderLookup(net.minecraft.core.registries.Registries.BLOCK), state, false).blockState());
        } catch (CommandSyntaxException e) {
            throw new IllegalArgumentException(state, e);
        }
    }

    private static boolean missing(GameTestHelper h) {
        if (ModList.get().isLoaded("create")) return false;
        h.succeed();
        return true;
    }

    /** Drehkraft: Gangschaltung, Drehzahlregler, Lager mit Bauwerk und Nixie-Röhre. */
    static void drehkraft(GameTestHelper h) {
        if (missing(h)) return;
        ComputerBlockEntity be = TestRig.computer(h, PC, 9931);
        TestRig.power(h, PC);
        put(h, PC.west(), "create:sequenced_gearshift[axis=x,vertical=false]");
        put(h, PC.west(2), "create:creative_motor[facing=east]");
        put(h, PC.east(), "create:rotation_speed_controller[axis=x]");
        put(h, PC.east(2), "create:creative_motor[facing=west]");
        put(h, PC.south(), "create:mechanical_bearing[facing=east]");
        put(h, PC.south().west(), "create:creative_motor[facing=east]");
        put(h, PC.south().east(), "minecraft:stone");
        put(h, PC.above(), "create:nixie_tube");
        TestRig.script(h, 9931, """
                sleep(1)
                check("Drehzahlregler", function()
                  local d = peripheral.find("create:rotation_speed_controller") assert(peripheral.find("create_motor"), "Typ")
                  assert(d.setSpeed(64) == 64, "stellt nicht") assert(d.getTargetSpeed() == 64, "Ziel") assert(d.setSpeed(9999) == 256, "Grenze " .. d.getTargetSpeed())
                  assert(math.abs(d.getSpeed()) == 16, "Drehzahl " .. d.getSpeed())
                  local s = d.getStatus() assert(s.targetSpeed == 256 and s.stressCapacity > 0 and s.overstressed == false, "Status")
                end)
                check("Gangschaltung", function()
                  local d = peripheral.find("create_gearshift") assert(not d.isBusy(), "läuft schon") assert(d.getSpeed() ~= 0, "keine Drehkraft") d.rotate(90) sleep(0.1) assert(d.isBusy(), "startet nicht")
                  local t = 0 while d.isBusy() and t < 5 do sleep(0.1) t = t + 0.1 end assert(t < 5, "hört nicht auf") d.move(-1, 2)
                end)
                check("Lager", function()
                  local d = peripheral.find("create_contraption") assert(d.isAssembled(), "baut nicht von selbst") sleep(0.5)
                  local s = d.getStatus() assert(s.assembled and s.angle ~= 0, "dreht nicht " .. tostring(s.angle)) assert(d.disassemble() and not d.isAssembled(), "setzt nicht ab") assert(d.assemble() and d.isAssembled(), "löst sich nicht") d.disassemble()
                  local all = d.getOptions() assert(#all == 3, "Auswahl " .. #all) assert(d.setValue(all[2]) == 1 and d.getStatus().option == all[2], "Einstellung")
                  assert(not pcall(d.setValue, "quatsch"), "nimmt alles")
                end)
                check("Nixie", function()
                  local d = peripheral.find("create_nixie") d.setText("Hi") sleep(0.1) assert(d.getStatus().text == "Hi", d.getStatus().text)
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9931, be);
    }

    /** Filter, Hebel, Anzeigetafel und Bestandsschalter. */
    static void geraete(GameTestHelper h) {
        if (missing(h)) return;
        ComputerBlockEntity be = TestRig.computer(h, PC, 9932);
        TestRig.power(h, PC);
        put(h, PC.west(), "create:creative_motor[facing=up]");
        put(h, PC.south(), "create:analog_lever[face=floor]");
        put(h, PC.above(), "create:brass_funnel[facing=up,extracting=true]");
        put(h, PC.east(), "create:display_board[facing=south]");
        TestRig.script(h, 9932, """
                sleep(1)
                check("Motor", function() local d = peripheral.find("create_motor") d.setSpeed(-32) sleep(0.2) assert(d.getSpeed() == -32, "Drehzahl " .. d.getSpeed()) end)
                check("Hebel", function() local d = peripheral.find("create_lever") assert(d.setSignal(11) == 11) assert(d.setSignal(3) == 3 and d.getStatus().signal == 3) end)
                check("Filter", function()
                  local d = peripheral.find("create_filter") assert(d.getFilter() == nil, "nicht leer") assert(d.setFilter("minecraft:iron_ingot", 16), "geht nicht")
                  assert(d.getFilter() == "minecraft:iron_ingot", "Filter") assert(d.getStatus().filterAmount == 16, "Anzahl " .. tostring(d.getStatus().filterAmount))
                  assert(not pcall(d.setFilter, "create:filter"), "Filterkarte aus dem Nichts") assert(not pcall(d.setFilter, "gibt:es_nicht"), "Unsinn")
                  assert(d.setFilter() and d.getFilter() == nil, "leeren")
                end)
                check("Tafel", function()
                  local d = peripheral.find("create_board") local w, z = d.getSize() assert(w > 0 and z == 2, "Größe " .. w .. " " .. z)
                  d.setText(1, "Hallo", "lime") d.setText(2, 42) assert(not pcall(d.setText, 3, "x"), "Zeile 3") d.clear()
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9932, be);
    }

    /** Ein Testbauwerk, das Create selbst mitbringt. */
    private static void build(GameTestHelper h, String name, boolean entities) {
        var level = h.getLevel();
        BlockPos at = h.absolutePos(BlockPos.ZERO);
        level.getStructureManager().get(ResourceLocation.parse("create:gametest/" + name)).orElseThrow()
                .placeInWorld(level, at, at, new StructurePlaceSettings().setIgnoreEntities(!entities), level.random, 2);
    }

    /** Befehl mit Ort: „setblock“ + Stelle + Rest. */
    private static void command(GameTestHelper h, String what, BlockPos pos, String rest) {
        BlockPos at = h.absolutePos(pos);
        var server = h.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), what + " " + at.getX() + " " + at.getY() + " " + at.getZ() + " " + rest);
    }

    private static void run(GameTestHelper h, BlockPos pc, int drive, String script) {
        ComputerBlockEntity be = TestRig.computer(h, pc, drive);
        TestRig.power(h, pc);
        TestRig.script(h, drive, script);
        CrazyGameTests.bootLater(h, be);
    }

    private static void succeedWhenAll(GameTestHelper h, int... drives) {
        h.succeedWhen(() -> {
            for (int d : drives) {
                String res = TestRig.readFile(h, d, "ergebnis.txt");
                h.assertTrue(res != null && res.contains("FERTIG") && !res.contains("FEHLER"), "Laufwerk " + d + ": " + res);
            }
        });
    }

    private static final String WAIT = """
            local function warte(was, sekunden, fn) for i = 1, sekunden * 5 do local ok, v = pcall(fn) if ok and v then return v end sleep(0.2) end error(was .. " dauert zu lange") end
            """;

    /** Zug zusammenbauen, losschicken, unterwegs erkennen, am Ziel empfangen und zerlegen. */
    static void zug(GameTestHelper h) {
        if (missing(h)) return;
        build(h, "contraptions/train_observer", false);
        put(h, new BlockPos(2, 2, 4), "create:small_bogey[axis=x]");
        put(h, new BlockPos(1, 2, 4), "create:railway_casing");
        put(h, new BlockPos(3, 2, 4), "create:railway_casing");
        put(h, new BlockPos(3, 3, 4), "create:controls[facing=west]");
        put(h, new BlockPos(2, 3, 4), "create:blaze_burner[blaze=smouldering]");
        command(h, "summon create:super_glue", new BlockPos(2, 2, 4), "{From:[-1.5d,0d,-0.5d],To:[1.5d,2d,0.5d]}");
        run(h, new BlockPos(1, 1, 0), 9933, WAIT + """
                check("Abfahrt", function()
                  local b = warte("Bahnhof", 5, function() return peripheral.find("create_station") end) b.setStationName("Eins") sleep(2)
                  assert(not pcall(b.sendTrain, "Zwei"), "fährt ohne Zug") assert(b.assembleTrain(), "baut nicht zusammen") assert(b.isTrainPresent(), "kein Zug")
                  local s = b.getStatus() assert(s.hasDriver and not s.hasSchedule and s.station == "Eins", "Status") b.sendTrain("Zwei") warte("Abfahrt", 5, function() return not b.isTrainPresent() end)
                end)
                """);
        run(h, new BlockPos(4, 1, 0), 9934, WAIT + """
                check("Unterwegs", function()
                  local d = warte("Sensor", 5, function() return peripheral.find("create_observer") end)
                  warte("Zug", 15, function() return d.isTrainPassing() end) assert(#d.getTrainName() > 0, "Name")
                end)
                """);
        run(h, new BlockPos(7, 1, 0), 9935, WAIT + """
                check("Ankunft", function()
                  local b = warte("Bahnhof", 5, function() return peripheral.find("create_station") end) b.setStationName("Zwei")
                  warte("Ankunft", 20, function() return b.isTrainPresent() end) sleep(1) assert(b.disassembleTrain() and not b.isTrainPresent(), "zerlegt nicht")
                end)
                """);
        succeedWhenAll(h, 9933, 9934, 9935);
    }

    /** Aufzug zusammensetzen und vom oberen Kontakt aus rufen. */
    static void aufzug(GameTestHelper h) {
        if (missing(h)) return;
        // Die Testkammer hat eine Decke aus Barrieren, durch die der Aufzug muss
        for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 6, 13, 4)) h.setBlock(p, net.minecraft.world.level.block.Blocks.AIR);
        build(h, "contraptions/elevator", true);
        run(h, new BlockPos(5, 11, 4), 9936, WAIT + """
                check("Aufzug", function()
                  sleep(1) local d = peripheral.find("create_contraption") d.assemble() sleep(1) local s = d.getStatus() assert(s.assembled, "Tempo " .. s.speed .. " Problem " .. tostring(s.problem)) sleep(0.5) local vorher = d.getStatus().offset
                  warte("Fahrt", 20, function() return math.abs(d.getStatus().offset - vorher) > 5 end)
                end)
                """);
        run(h, new BlockPos(2, 10, 1), 9937, WAIT + """
                check("Rufen", function()
                  local d = warte("Kontakt", 10, function() return peripheral.find("create_elevator") end) sleep(3) assert(d.callElevator(), "ruft nicht")
                  local s = d.getStatus() assert(s.floor and s.currentFloor, "Etagen")
                end)
                """);
        succeedWhenAll(h, 9936, 9937);
    }

    /** Dampfkessel ablesen. */
    static void kessel(GameTestHelper h) {
        if (missing(h)) return;
        build(h, "fluids/steam_engine", false);
        h.pullLever(new BlockPos(4, 2, 3));
        run(h, new BlockPos(1, 2, 0), 9938, WAIT + """
                check("Kessel", function()
                  local d = warte("Kessel", 10, function() return peripheral.find("create_boiler") end)
                  warte("Wasser", 10, function() return d.getStatus().water > 0 end) local s = d.getStatus() assert(s.engines == 2, "Maschinen " .. tostring(s.engines))
                  out[#out + 1] = "Stufe " .. s.boilerLevel .. " Wärme " .. s.heat .. " Größe " .. s.size .. " passiv " .. tostring(s.passive)
                end)
                """);
        succeedWhenAll(h, 9938);
    }

    /** Paketlager: Bestand lesen, bestellen und von Hand packen. */
    static void lager(GameTestHelper h) {
        if (missing(h)) return;
        String barrel = "barrel{Items:[{Slot:0b,id:\"minecraft:iron_ingot\",count:40},{Slot:1b,id:\"minecraft:stick\",count:3}]}", net = "{Freq:[I;1,2,3,4]}";
        command(h, "setblock", PC.east().below(), barrel);
        h.assertFalse(h.getBlockState(PC.east().below()).isAir(), "steht nicht: " + barrel);
        command(h, "setblock", PC.south().below(), barrel);
        h.assertFalse(h.getBlockState(PC.south().below()).isAir(), "steht nicht: " + barrel);
        command(h, "setblock", PC.east(), "create:packager[facing=up]");
        h.assertFalse(h.getBlockState(PC.east()).isAir(), "steht nicht: " + "create:packager[facing=up]");
        command(h, "setblock", PC.south(), "create:packager[facing=up]");
        h.assertFalse(h.getBlockState(PC.south()).isAir(), "steht nicht: " + "create:packager[facing=up]");
        command(h, "setblock", PC.east(2), "create:stock_link[face=wall,facing=east]" + net);
        h.assertFalse(h.getBlockState(PC.east(2)).isAir(), "steht nicht: " + "create:stock_link[face=wall,facing=east]" + net);
        command(h, "setblock", PC.west(), "create:stock_ticker" + net);
        h.assertFalse(h.getBlockState(PC.west()).isAir(), "steht nicht: " + "create:stock_ticker" + net);
        run(h, PC, 9939, WAIT + """
                check("Bestellen", function()
                  local d = warte("Bestand", 10, function() local d = peripheral.find("create_stock") return d.getStock("minecraft:iron_ingot") == 40 and d end) assert(#d.getStock() == 2, "Liste")
                  assert(d.request("minecraft:diamond", 5, "Haus") == 0, "Diamanten") assert(d.request("minecraft:iron_ingot", 12, "Haus") == 12, "Eisen")
                  warte("Paket", 5, function() for _, p in ipairs({peripheral.find("create_packager")}) do if p.getStatus().address == "Haus" then return true end end end)
                  warte("Rest", 5, function() return d.getStock("minecraft:iron_ingot") == 28 end)
                end)
                check("Packen", function()
                  local ok = false for _, p in ipairs({peripheral.find("create_packager")}) do if not p.getStatus().hasPackage and p.makePackage("Werk") then ok = p.getStatus().address == "Werk" end end assert(ok, "packt nicht")
                end)
                """);
        succeedWhenAll(h, 9939);
    }

    /** Über Netzwerkleitung und Adapter statt direkt am Computer; die Leitung allein liest keine Maschine. */
    static void adapter(GameTestHelper h) {
        if (missing(h)) return;
        BlockPos cable = PC.east(), one = cable.east(), two = cable.above();
        NetTests.conduit(h, cable, net.minecraft.world.item.DyeColor.RED.getId());
        put(h, one, "crazypc:adapter[facing=east]");
        put(h, one.east(), "create:rotation_speed_controller[axis=z]");
        put(h, one.east().north(), "create:creative_motor[facing=south]");
        put(h, two, "crazypc:adapter[facing=up]");
        put(h, two.above(), "create:brass_funnel[facing=up,extracting=true]");
        put(h, cable.south(), "create:track_station");
        put(h, cable.north(), "create:analog_lever[face=floor]");
        run(h, PC, 9940, WAIT + """
                check("Regler", function()
                  local d = warte("Regler", 5, function() return peripheral.find("create_motor") end) assert(d.setSpeed(96) == 96 and d.getStatus().targetSpeed == 96, "stellt nicht")
                  assert(math.abs(d.getSpeed()) == 16, "Drehzahl " .. d.getSpeed())
                end)
                check("Schleuse", function()
                  local d = warte("Schleuse", 5, function() return peripheral.find("create_filter") end) assert(d.setFilter("minecraft:gold_ingot", 8) and d.getFilter() == "minecraft:gold_ingot", "Filter")
                end)
                check("Leitung allein", function()
                  sleep(1) local n = 0 for _, name in ipairs(peripheral.getNames()) do if peripheral.hasType(name, "create") then n = n + 1 end end assert(n == 2, "Maschinen: " .. n)
                  assert(not peripheral.find("create:track_station") and not peripheral.find("create_lever"), "Leitung liest selbst")
                end)
                check("Weg", function() for _, n in ipairs(peripheral.getNames()) do if peripheral.hasType(n, "create") then assert(n:find("_%d+$"), "nicht über das Netz: " .. n) end end end)
                """);
        succeedWhenAll(h, 9940);
    }
}
