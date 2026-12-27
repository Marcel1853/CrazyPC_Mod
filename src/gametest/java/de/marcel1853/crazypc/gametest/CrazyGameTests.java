package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.DiskDriveBlockEntity;
import de.marcel1853.crazypc.block.MonitorBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import java.util.function.Consumer;

/** Automatische Spieltests für Computer, Peripherie, Strom und Hitze. */
@EventBusSubscriber(modid = CrazyPC.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class CrazyGameTests {
    private CrazyGameTests() {
    }

    private static final BlockPos PC = new BlockPos(2, 1, 2);

    @SubscribeEvent
    static void register(RegisterGameTestsEvent event) {
        PortTests.register(event, r -> {
            add(r, "computer_lua", CrazyGameTests::computerLua);
            add(r, "monitor", CrazyGameTests::monitor);
            add(r, "monitor_verbund", CrazyGameTests::monitorVerbund);
            add(r, "laufwerk", CrazyGameTests::laufwerk);
            add(r, "usb_stick", DriveTests::usbStick);
            add(r, "diskette_voll", DriveTests::disketteVoll);
            add(r, "gpu_ohne", GpuTests::ohneGpu);
            add(r, "gpu_zeichnen", GpuTests::zeichnen);
            add(r, "gpu_monitore", GpuTests::monitore);
            add(r, "gpu_textgroesse", GpuTests::textgroesse);
            add(r, "gpu_auslastung", GpuTests::auslastung);
            add(r, "gpu_demo", GpuTests::demo);
            add(r, "lautsprecher", CrazyGameTests::lautsprecher);
            add(r, "welt_auslesen", WorldTests::auslesen);
            add(r, "welt_adapter", WorldTests::adapter);
            add(r, "mod_api", WorldTests::modApi);
            add(r, "start_mit_monitor", WorldTests::startMitMonitor);
            add(r, "redstone", CrazyGameTests::redstone);
            add(r, "strom_fehlt", EnergyHeatTests::stromFehlt);
            add(r, "strom_kreativ", EnergyHeatTests::stromKreativ);
            add(r, "strom_leer", EnergyHeatTests::stromLeer);
            add(r, "hitze_sperre", EnergyHeatTests::hitzeSperre);
            add(r, "hitze_kuehlung", EnergyHeatTests::hitzeKuehlung);
            add(r, "hitze_durchbrennen", EnergyHeatTests::hitzeDurchbrennen);
            add(r, "netz_nachricht", NetTests::nachricht);
            add(r, "netz_farben", NetTests::farben);
            add(r, "wasserkuehlung", NetTests::wasserkuehlung);
            add(r, "kuehlfluessigkeit", StorageTests::kuehlfluessigkeit);
            add(r, "server_rack", NetTests::serverRack);
            add(r, "serverwand", WallTests::serverwand);
            add(r, "server_konsole", WallTests::serverKonsole);
            add(r, "holo_konsole", WallTests::holoKonsole);
            add(r, "stromkabel", StorageTests::stromkabel);
            add(r, "radiator_lang", SolarTests::radiatorLang);
            add(r, "strom_fremd", ForeignTests::strom);
            add(r, "strom_upgrade", ForeignTests::upgrade);
            add(r, "pumpe_pumpt", ForeignTests::pumpe);
            add(r, "shell_vorschlaege", ShellTests::vorschlaege);
            add(r, "editor_vorschlaege", EditorTests::vorschlaege);
            add(r, "roboter_fahren", RobotTests::fahren);
            add(r, "roboter_gesicht", RobotTests::gesicht);
            add(r, "roboter_medium", RobotTests::medium);
            add(r, "roboter_arbeiten", RobotWorkTests::arbeiten);
            add(r, "roboter_schutz", RobotWorkTests::schutz);
            add(r, "roboter_kaempfen", RobotWorkTests::kaempfen);
            add(r, "roboter_funk", RobotModuleTests::funk);
            add(r, "roboter_sensor", RobotModuleTests::sensor);
            add(r, "roboter_chunks", RobotModuleTests::chunks);
            add(r, "roboter_programme", RobotModuleTests::programme);
            add(r, "roboter_blueprint", RobotModuleTests::blueprint);
            add(r, "stationen_befehle", StationTests::befehle);
            add(r, "chat_geraet", StationTests::chat);
            add(r, "stromzaehler", StationTests::stromzaehler);
            add(r, "spieler_lager", StationTests::spielerLager);
            add(r, "item_pipe_computer", StationTests::itemPipe);
            add(r, "festplatte_umzug", StationTests::umzug);
            add(r, "powah_kraftwerke", StationTests::powah);
            add(r, "buero_befehle", OfficeTests::befehle);
            add(r, "drucker_fax", OfficeTests::drucker);
            add(r, "fax_telefon_funk", OfficeTests::funk);
            add(r, "telefon_spieler", OfficeTests::telefon);
            add(r, "tablet", TabletTests::tablet);
            add(r, "tablet_akku", TabletTests::akku);
            add(r, "tastatur_kabel", KeyboardTests::kabel);
            add(r, "tastatur_funk", KeyboardTests::funk);
            add(r, "tastatur_maus", KeyboardTests::maus);
            add(r, "ton_umwandeln", OfficeTests::ton);
            add(r, "eisenbahn_weiche", RailTests::weiche);
            add(r, "eisenbahn_melder", RailTests::melder);
            add(r, "eisenbahn_signal", RailTests::signal);
            add(r, "ausstellung", ShowcaseTests::bauen);
            add(r, "drucker_farben", PanelTests::farben);
            add(r, "geraete_fenster", PanelTests::fenster);
            add(r, "tuer_karte", DoorTests::karte);
            add(r, "fassade", FacadeTests::fassade);
            add(r, "tuer_code", DoorTests::code);
            add(r, "tuer_programm", DoorTests::programm);
            add(r, "solar", SolarTests::solar);
            add(r, "geraete_strom", SolarTests::geraeteStrom);
            add(r, "anzeigen", SolarTests::anzeigen);
            add(r, "powercell", StorageTests::powercell);
            add(r, "speicher_verbund", StorageTests::verbundAnzeige);
            add(r, "wassertank", StorageTests::wassertank);
            add(r, "enet_funk", EnetTests::funk);
            add(r, "enet_reichweite", EnetTests::reichweite);
            add(r, "enet_mast", EnetTests::mast);
            add(r, "enet_treibstoff", EnetTests::treibstoff);
            add(r, "enet_verschluesselt", EnetTests::verschluesselt);
            add(r, "api_sprachen", ApiTests::sprachen);
            add(r, "api_skripte", ApiTests::skripte);
            add(r, "api_kubejs", ApiTests::kubejs);
            add(r, "api_fremde_bloecke", ApiTests::fremdeBloecke);
            add(r, "enet_splitter", EnetTests::splitter);
            add(r, "enet_fenster", EnetTests::enderFenster);
            add(r, "chunk_anker", BunkerTests::chunkAnker);
            add(r, "chunk_anker_ohne_strom", BunkerTests::chunkAnkerOhneStrom);
            add(r, "chunk_anker_kabel", BunkerTests::chunkAnkerKabel);
            add(r, "umrisse", BunkerTests::umrisse);
            add(r, "konsole_weiterleiten", ConsoleTests::weiterleiten);
            add(r, "konsole_strom", ConsoleTests::strom);
            add(r, "kabel_aufnehmen", ConsoleTests::kabelAufnehmen);
            add(r, "leitung_richtung", ConduitTests::richtung);
            add(r, "leitung_fenster", ConduitTests::fenster);
            add(r, "leitung_altstand", ConduitTests::altstand);
            add(r, "leitung_umriss", ConduitTests::umriss);
            add(r, "leitung_abbauen", ConduitTests::abbauen);
            add(r, "item_pipe", ConduitTests::items);
            add(r, "anschluss_tanks", ConnectorTests::tanks);
            add(r, "anschluss_redstone", ConnectorTests::redstone);
            add(r, "sprache", OsTests::sprache);
            add(r, "hochfahren", BootTests::dauer);
            add(r, "hochfahren_diskette", BootTests::diskette);
            add(r, "hdd_absturz", BootTests::absturz);
            add(r, "kreativ_computer", BootTests::kreativ);
            add(r, "farbadapter", ConnectorTests::adapter);
            add(r, "internet", WebTests::internet);
            add(r, "uhr", ClockTests::uhr);
            add(r, "lua_bibliotheken", LibraryTests::bibliotheken);
            add(r, "voice_erlaubnis", VoiceTests::erlaubnis);
            add(r, "musik_vom_pc", PlayerMusicTests::vomPc);
            add(r, "erfolge", AdvancementTests::erfolge);
            add(r, "oberflaechen", InterfaceTests::sticks);
            add(r, "bruecke_privat", SecurityTests::privat);
            add(r, "sicherheitsblock", SecurityTests::liste);
            add(r, "sicherheit_fremd", SecurityTests::fremd);
            add(r, "sicherheit_fremder_pc", SecurityTests::fremderPc);
            add(r, "sicherheit_rauswurf", SecurityTests::rauswurf);
            add(r, "sicherheit_uebernahme", SecurityTests::uebernahme);
            add(r, "sicherheit_schleichwege", SecurityTests::schleichwege);
            add(r, "sicherheit_stufen", SecurityTests::stufen);
            add(r, "sicherheit_alter_block", SecurityCardTests::alterBlock);
            add(r, "sicherheit_karte", SecurityCardTests::karte);
            add(r, "sicherheit_funk", SecurityTests::funk);
            add(r, "redstone_leitung", RedstoneConduitTests::leitung);
            add(r, "redstone_staub", RedstoneConduitTests::staub);
            add(r, "maschine_mahlwerk", MachineTests::mahlwerk);
            add(r, "maschine_presse", MachineTests::presse);
            add(r, "maschine_harzpresse", MachineTests::harzpresse);
            add(r, "maschine_montage", MachineTests::montage);
            add(r, "maschine_trichter", MachineTests::trichter);
            add(r, "gummibaum", MachineTests::gummibaum);
            add(r, "gummibaumholz", WoodTests::holz);
            add(r, "weltgenerierung", MachineTests::welt);
            add(r, "gelaende", MachineTests::gelaende);
            add(r, "redstone_stein", RedstoneConduitTests::stein);
            add(r, "redstone_computer", RedstoneConduitTests::computer);
            add(r, "anschluss_filter", ConnectorTests::filter);
            add(r, "datenbunker", BunkerTests::datenbunker);
            add(r, "generator_kohle", GeneratorTests::kohle);
            add(r, "generator_abgabe", GeneratorTests::abgabe);
            add(r, "generator_voll", GeneratorTests::voll);
            add(r, "generator_waerme", GeneratorTests::waerme);
            add(r, "generator_leere", GeneratorTests::leere);
            add(r, "monitor_einzeln", CrazyGameTests::monitorEinzeln);
            add(r, "musik_radio", MusicTests::musik);
            add(r, "musik_voice", MusicTests::voice);
            add(r, "leitung_plaetze", NetTests::plaetze);
            add(r, "soundkarte_lua", SoundCardTests::lua);
            add(r, "soundkarte_voice", SoundCardTests::voice);
            add(r, "box_verbund", BoxTests::verbund);
            add(r, "box_einbau", BoxTests::einbau);
            add(r, "box_einzeln", BoxTests::einzeln);
            add(r, "box_klang", BoxTests::klang);
            add(r, "box_takt", BoxTests::takt);
            add(r, "ton_lagen", SoundTests::lagen);
            add(r, "mikrofon_durchsage", MicrophoneTests::durchsage);
            add(r, "mikrofon_stimme", MicrophoneTests::stimme);
            add(r, "mikrofon_staender", MicrophoneTests::staender);
            add(r, "ton_lautheit", SoundTests::lautheit);
            add(r, "ton_server", SoundTests::server);
            add(r, "einstellungen", SoundTests::einstellungen);
            add(r, "erweiterung_karten", ExpansionTests::cards);
            add(r, "erweiterung_kabel", ExpansionTests::cable);
            add(r, "gps_station", GpsTests::station);
            add(r, "gps_bauplan", GpsTests::plan);
            add(r, "gps_ortung", GpsTests::fix);
            add(r, "gps_saeule", GpsTests::column);
            add(r, "netz_namen", NetTests::names);
            add(r, "funk_netz_id", GpsTests::netId);
            add(r, "box_subwoofer", BoxTests::subwoofer);
            add(r, "kreativ_tabs", BoxTests::tabs);
            add(r, "musik_funk", BroadcastTests::funk);
            add(r, "musik_relais", BroadcastTests::relais);
            add(r, "daten_funk", BroadcastTests::daten);
            add(r, "daten_rauschen", BroadcastTests::rauschen);
            add(r, "ui_touch", UiTests::touch);
            add(r, "ui_teile", UiTests::teile);
            add(r, "ui_klang", UiTests::klang);
        add(r, "ui_blueprint", UiBlueprintTests::blueprint);
        add(r, "programm_beute", ProgramMediaTests::beute);
        add(r, "programm_medium", ProgramMediaTests::benutzen);
        add(r, "programm_demos", ProgramMediaTests::demos);
        add(r, "programm_scherze", ProgramMediaTests::scherze);
        add(r, "internet_echt", WebTests::real);
        add(r, "leistung", LoadTest::run);
        add(r, "leistung_wand", WallLoadTest::run);
        add(r, "monitor_sync", MonitorSyncTests::sync);
        add(r, "netz_switch", NetDeviceTests::schalter);
        add(r, "netz_router", NetDeviceTests::router);
        add(r, "netz_bruecke", NetDeviceTests::bruecke);
        add(r, "netz_speicher", NetDeviceTests::speicher);
        add(r, "netz_strom", NetDeviceTests::strom);
        add(r, "netz_rack", NetDeviceTests::rack);
        add(r, "netz_item", NetDeviceTests::item);
        add(r, "os_geraete", OsTests::geraete);
        });
    }

    private static void add(java.util.Map<String, Consumer<GameTestHelper>> r, String name, Consumer<GameTestHelper> test) {
        r.put(name, test);
    }

    /** Startet den Computer nach ein paar Ticks (Monitore müssen sich erst zusammensetzen). */
    static void bootLater(GameTestHelper h, ComputerBlockEntity be) {
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
    }

    // ==================================================================
    // Lua-Interpreter und Betriebssystem
    // ==================================================================

    static void computerLua(GameTestHelper h) {
        int drive = 9001;
        ComputerBlockEntity be = TestRig.computer(h, PC, drive);
        TestRig.power(h, PC);
        TestRig.writeFile(h, drive, "helfer.lua", "local M = {}\nfunction M.doppelt(x) return x * 2 end\nreturn M\n");
        TestRig.script(h, drive, """
                check("Rechnen", function() assert(2 + 3 * 4 == 14) assert(7 // 2 == 3) assert(7 % 3 == 1) assert(2 ^ 10 == 1024) end)
                check("Texte", function()
                  assert(("abc"):upper() == "ABC") assert(#"Hallo" == 5) assert(string.rep("x", 3) == "xxx")
                  assert(string.format("%d-%s", 4, "a") == "4-a") assert(("a,b"):find(",") == 2)
                  assert(("Größe"):len() > 0)
                end)
                check("Tabellen", function()
                  local t = {3, 1, 2} table.sort(t) assert(t[1] == 1 and t[3] == 3)
                  table.insert(t, 9) assert(#t == 4) assert(table.concat(t, ",") == "1,2,3,9")
                  local n = 0 for k, v in pairs({a = 1, b = 2}) do n = n + v end assert(n == 3)
                end)
                check("Funktionen", function()
                  local function fak(n) if n <= 1 then return 1 end return n * fak(n - 1) end
                  assert(fak(10) == 3628800)
                  local function multi() return 1, 2, 3 end local a, b, c = multi() assert(c == 3)
                  assert(select("#", multi()) == 3)
                end)
                check("Koroutinen", function()
                  local co = coroutine.create(function(a) local b = coroutine.yield(a + 1) return b * 2 end)
                  local _, x = coroutine.resume(co, 1) assert(x == 2)
                  local _, y = coroutine.resume(co, 5) assert(y == 10)
                end)
                check("Fehler", function()
                  local ok, err = pcall(error, "kaputt") assert(not ok and tostring(err):find("kaputt"))
                end)
                check("Dateien", function()
                  local f = fs.open("probe.txt", "w") f.write("Zeile eins") f.close()
                  assert(fs.exists("probe.txt"))
                  local r = fs.open("probe.txt", "r") local inhalt = r.readAll() r.close()
                  assert(inhalt == "Zeile eins", inhalt)
                  fs.makeDir("ordner") assert(fs.isDir("ordner"))
                  fs.delete("probe.txt") assert(not fs.exists("probe.txt"))
                end)
                check("require", function() local m = require("helfer") assert(m.doppelt(21) == 42) end)
                check("Timer", function()
                  local id = os.startTimer(0.1)
                  repeat local ev, got = os.pullEvent("timer") until got == id
                end)
                check("Hardware", function() assert(os.getComputerID() ~= nil) assert(os.getDriveID() == """ + drive + """
) shell.run("id") end)
                """);
        bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, drive, be);
    }

    // ==================================================================
    // Monitore
    // ==================================================================

    static void monitor(GameTestHelper h) {
        int drive = 9002;
        ComputerBlockEntity be = TestRig.computer(h, PC, drive);
        TestRig.power(h, PC);
        h.setBlock(PC.east(), ModBlocks.MONITOR.get());
        TestRig.script(h, drive, """
                check("Monitor finden", function() assert(peripheral.find("monitor"), "kein Monitor") end)
                check("Textgröße", function()
                  local m = peripheral.find("monitor")
                  local w1 = m.getSize() m.setTextScale(2)
                  assert(m.getTextScale() == 2) assert(m.getSize() < w1, "Breite unverändert")
                end)
                check("Monitor schreiben", function()
                  local m = peripheral.find("monitor")
                  m.clear() m.setCursorPos(1, 1) m.write("Hallo")
                end)
                """);
        bootLater(h, be);
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, drive, "ergebnis.txt");
            if (res == null || !res.contains("FERTIG")) throw new net.minecraft.gametest.framework.GameTestAssertException("Kein Ergebnis: " + TestRig.screen(be.getComputer().terminal));
            if (res.contains("FEHLER")) throw new net.minecraft.gametest.framework.GameTestAssertException(res);
            MonitorBlockEntity mon = de.marcel1853.crazypc.gametest.PortTests.be(h, PC.east(), MonitorBlockEntity.class);
            if (mon.terminal == null || !TestRig.screenContains(mon.terminal, "Hallo")) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Text fehlt auf dem Monitor");
            }
        });
    }

    static void monitorVerbund(GameTestHelper h) {
        BlockPos start = new BlockPos(1, 1, 4);
        for (int i = 0; i < 3; i++) {
            h.setBlock(start.east(i), ModBlocks.ADVANCED_EXPANDABLE_MONITOR.get());
            h.setBlock(start.east(i).above(), ModBlocks.ADVANCED_EXPANDABLE_MONITOR.get());
        }
        h.succeedWhen(() -> {
            MonitorBlockEntity any = de.marcel1853.crazypc.gametest.PortTests.be(h, start, MonitorBlockEntity.class);
            MonitorBlockEntity origin = any.getOrigin();
            if (origin == null) throw new net.minecraft.gametest.framework.GameTestAssertException("Kein Ursprung gefunden");
            if (origin.width != 3 || origin.height != 2) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Verbund ist " + origin.width + "×" + origin.height + " statt 3×2");
            }
            // Farbe gibt es erst mit einem Computer mit Grafikkarte (siehe gpu_monitore)
            if (origin.terminal == null || !origin.isAdvanced()) throw new net.minecraft.gametest.framework.GameTestAssertException("Erweiterter Monitor ohne Bildschirm");
        });
    }

    /** Einfache Monitore wachsen nicht zusammen. */
    static void monitorEinzeln(GameTestHelper h) {
        BlockPos start = new BlockPos(1, 1, 4);
        h.setBlock(start, ModBlocks.MONITOR.get());
        h.setBlock(start.east(), ModBlocks.MONITOR.get());
        h.runAfterDelay(5, () -> {
            for (BlockPos p : new BlockPos[]{start, start.east()}) {
                MonitorBlockEntity m = de.marcel1853.crazypc.gametest.PortTests.be(h, p, MonitorBlockEntity.class);
                h.assertTrue(m.width == 1 && m.height == 1 && m.isOrigin(), "Monitor nicht einzeln: " + m.width + "×" + m.height);
            }
            h.succeed();
        });
    }

    // ==================================================================
    // Laufwerk, Lautsprecher, Redstone
    // ==================================================================

    static void laufwerk(GameTestHelper h) {
        int drive = 9003, floppy = 9103;
        ComputerBlockEntity be = TestRig.computer(h, PC, drive);
        TestRig.power(h, PC);
        h.setBlock(PC.east(), ModBlocks.DISK_DRIVE.get());
        ItemStack disk = new ItemStack(ModItems.FLOPPY_DISK.get());
        disk.set(ModComponents.DRIVE_ID.get(), floppy);
        de.marcel1853.crazypc.gametest.PortTests.be(h, PC.east(), DiskDriveBlockEntity.class).insert(disk);
        TestRig.script(h, drive, """
                check("Diskette erkannt", function()
                  local d = peripheral.find("drive") assert(d, "kein Laufwerk")
                  assert(d.isDiskPresent()) assert(d.getDiskID() == 9103)
                end)
                check("Auf Diskette schreiben", function()
                  local p = peripheral.find("drive").getMountPath() assert(p, "nicht eingehängt")
                  local f = fs.open(p .. "/hallo.txt", "w") f.write("von der Diskette") f.close()
                end)
                check("Name setzen", function()
                  local d = peripheral.find("drive") d.setDiskLabel("Backup") assert(d.getDiskLabel() == "Backup")
                end)
                """);
        bootLater(h, be);
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, drive, "ergebnis.txt");
            if (res == null || !res.contains("FERTIG")) throw new net.minecraft.gametest.framework.GameTestAssertException("Kein Ergebnis: " + TestRig.screen(be.getComputer().terminal));
            if (res.contains("FEHLER")) throw new net.minecraft.gametest.framework.GameTestAssertException(res);
            if (!"von der Diskette".equals(TestRig.readFile(h, floppy, "hallo.txt"))) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Datei fehlt auf der Diskette");
            }
        });
    }

    static void lautsprecher(GameTestHelper h) {
        int drive = 9004;
        ComputerBlockEntity be = TestRig.computer(h, PC, drive);
        TestRig.power(h, PC);
        h.setBlock(PC.east(), ModBlocks.SPEAKER.get());
        TestRig.script(h, drive, """
                check("Lautsprecher finden", function() assert(peripheral.find("speaker"), "kein Lautsprecher") end)
                check("Note spielen", function() assert(peripheral.find("speaker").playNote("harp", 1, 12) == true) end)
                check("Sound spielen", function() assert(peripheral.find("speaker").playSound("minecraft:block.note_block.bell") == true) end)
                check("Falsches Instrument", function()
                  local ok = pcall(peripheral.find("speaker").playNote, "quatsch") assert(not ok)
                end)
                check("Begrenzung pro Tick", function()
                  local s, blocked = peripheral.find("speaker"), false
                  for i = 1, 30 do if not s.playNote("bass") then blocked = true end end
                  assert(blocked, "keine Begrenzung")
                end)
                """);
        bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, drive, be);
    }

    static void redstone(GameTestHelper h) {
        int drive = 9005;
        ComputerBlockEntity be = TestRig.computer(h, PC, drive);
        TestRig.power(h, PC);
        h.setBlock(PC.above(), Blocks.REDSTONE_LAMP);
        TestRig.script(h, drive, """
                check("Ausgang setzen", function() redstone.setOutput("top", true) end)
                """);
        bootLater(h, be);
        h.succeedWhen(() -> {
            if (!h.getBlockState(PC.above()).getValue(RedstoneLampBlock.LIT)) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Lampe leuchtet nicht. Bildschirm: " + TestRig.screen(be.getComputer().terminal));
            }
        });
    }
}
