package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.PowerCellBlockEntity;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.print.Printer;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.station.LockerMenu;
import de.marcel1853.crazypc.station.PlayerLocker;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.ticket.TicketMachineBlock;
import de.marcel1853.crazypc.core.init.ModTrains;
import de.marcel1853.crazypc.train.TrainControl;
import de.marcel1853.crazypc.world.AdapterBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;

/** Die Blueprint-Bausteine für Geräte und Bahn, jeder an einem echten Gerät ausgeführt. Aufbau einer Zeile: {@link NodeRig#cases}. */
final class NodeDeviceTests {
    private NodeDeviceTests() {
    }

    private static final int NET = 5;

    private static final String DEVICES = """
            ev_chat ¦¦ gleich(o.spieler, "Alex") gleich(o.text, "Hallo") gleich(o.geheim, true) ¦ "chat", "Alex", "Hallo", true, "x"
            ev_player_enter ¦¦ gleich(o.spieler, "Alex") ¦ "player_enter", "Alex", "x"
            ev_player_leave ¦¦ gleich(o.spieler, "Alex") ¦ "player_leave", "Alex", "x"
            ac_chat_say ¦ text=Hallo ¦ gleich(o._then, 1)
            ac_chat_toast ¦ spieler=test-mock-player;titel=Achtung;text=42 ¦ gleich(o._then, 1)
            da_weather ¦¦ gleich(o.wetter, g("sensor_station").getWeather())
            da_players ¦ umkreis=8 ¦ assert(o.zahl >= 1, o.zahl)
            da_scan ¦ umkreis=6;block=minecraft:diamond_ore ¦ gleich(o.zahl, 1)
            da_flow ¦¦ gleich(o.fluss, g("power_meter").getFlow())
            ac_meter_limit ¦ grenze=77 ¦ gleich(g("power_meter").getLimit(), 77)
            ac_meter_on ¦ an=false ¦ gleich(g("power_meter").isEnabled(), false)
            ac_meter_on ¦ an=true ¦ gleich(g("power_meter").isEnabled(), true)
            ac_holo_clear ¦¦ gleich(g("hologram").getCount(), 0)
            ac_holo_text ¦ text=42 ¦ gleich(g("hologram").getCount(), 1)
            ac_holo_box ¦ voll=true ¦ gleich(g("hologram").getCount(), 2)
            ac_holo_box ¦ voll=false ¦ gleich(g("hologram").getCount(), 3)
            ac_holo_ball ¦ radius=3 ¦ gleich(g("hologram").getCount(), 4)
            ac_holo_block ¦ block=minecraft:stone ¦ gleich(g("hologram").getCount(), 5)
            ac_holo_spin ¦ grad=33 ¦ gleich(g("hologram").getSpin(), 33)
            ac_holo_clear ¦¦ gleich(g("hologram").getCount(), 0)
            ac_locker_give ¦ item=minecraft:torch;anzahl=3 ¦ gleich(o.bewegt, 3) gleich(o._then, 1)
            ac_locker_take ¦ item=minecraft:cobblestone;anzahl=8 ¦ gleich(o.bewegt, 8)
            ac_locker_take ¦ item=minecraft:diamond ¦ gleich(o.bewegt, 0)
            ev_keycard ¦¦ gleich(o.nummer, 7) gleich(o.spieler, "Alex") gleich(o.bekannt, true) gleich(o.gebunden, "Kim") ¦ "keycard", 7, "Karte", "Alex", true, "x", "Kim"
            ev_keypad ¦¦ gleich(o.code, "1234") gleich(o.spieler, "Alex") gleich(o.richtig, false) ¦ "keypad", "1234", "Alex", false, "x"
            ac_door_open ¦ sekunden=5 ¦ gleich(g("card_reader").isOpen(), true) g("card_reader").close()
            ac_door_open ¦ geraet=top;sekunden=5 ¦ gleich(g("keypad").isOpen(), true) g("keypad").close()
            ac_door_deny ¦¦ gleich(o._then, 1)
            ac_door_deny ¦ geraet=top ¦ gleich(o._then, 1)
            ac_print_text ¦ text=Hallo;titel=Brief ¦ os.pullEvent("printed")
            ac_print_image ¦ datei=bild.img ¦ os.pullEvent("printed")
            ac_fax ¦ nummer=4711;text=Hallo ¦ gleich(select(2, os.pullEvent("fax")), g("printer").getNumber())
            ev_fax ¦¦ gleich(o.nummer, 100) gleich(o.titel, "Post") ¦ "fax", 100, "Post", "x"
            ev_phone ¦¦ gleich(o.nummer, 100) gleich(o.name, "Alex") ¦ "phone_ring", 100, "Alex", "x"
            ev_phone_text ¦¦ gleich(o.text, "Hallo") gleich(o.name, "Alex") ¦ "phone_message", "Hallo", "Alex", "x"
            da_hash ¦ text=abc ¦ gleich(o.summe, "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
            da_encrypt ¦ text=abc;key=k ¦ gleich(g("accelerator").decrypt(o.daten, "k"), "abc")
            da_decrypt ¦ text=Unsinn;key=k ¦ gleich(o.klartext, "")
            ac_anchor_size ¦ radius=2 ¦ gleich(g("chunk_anchor").getChunkCount(), 25)
            ac_anchor_size ¦ radius=99 ¦ gleich(g("chunk_anchor").getChunkCount(), 49)
            ac_anchor_size ¦ radius=0 ¦ gleich(g("chunk_anchor").getChunkCount(), 1)
            ac_anchor_on ¦ an=false ¦ gleich(g("chunk_anchor").isEnabled(), false)
            ac_anchor_on ¦ an=true ¦ gleich(g("chunk_anchor").isEnabled(), true)
            da_anchor ¦¦ gleich(o.laeuft, g("chunk_anchor").isActive())
            """;

    /** Läuft, während das zweite Telefon das erste anruft. */
    private static final String PHONE = "ac_phone_answer ¦ text=Guten Tag ¦ gleich(select(2, os.pullEvent(\"phone_message\")), \"Guten Tag\")\n";

    private static final String SECURITY = """
            da_security ¦ spieler=Chefin ¦ gleich(o.darf, true)
            da_security ¦ spieler=Unbekannt ¦ gleich(o.darf, g("security_block").isAllowed("Unbekannt"))
            """;

    /** Kraftwerke gibt es nur mit der Mod Powah: Hier antwortet ein nachgemachtes. */
    private static final String FAKED = """
            da_plant ¦ wert=generation ¦ gleich(o.ergebnis, 120)
            ac_plant_on ¦ an=false ¦ gleich(werk, false)
            ac_plant_on ¦ an=true ¦ gleich(werk, true)
            """;

    private static final String BLOCKS = """
            da_inv_count ¦ kiste=left;item=diamond ¦ gleich(o.zahl, 10)
            da_inv_count ¦ kiste=left;item=minecraft:coal ¦ gleich(o.zahl, 20)
            da_inv_count ¦ kiste=left ¦ gleich(o.zahl, 30)
            da_inv_count ¦¦ assert(o.zahl > 0, o.zahl)
            ac_inv_move ¦ von=left;nach=right;item=diamond;anzahl=4 ¦ gleich(o.bewegt, 4)
            ac_inv_move ¦ von=right;nach=left;item=;anzahl=6 ¦ gleich(o.bewegt, 6)
            da_energy ¦¦ assert(o.prozent > 0 and o.prozent <= 100, o.prozent)
            da_fluid ¦¦ gleich(o.menge, 1000)
            da_block ¦ geraet=left;wert=open ¦ gleich(o.ergebnis, false)
            da_block ¦ geraet=left;wert=gibtsnicht ¦ gleich(o.ergebnis, nil)
            ac_sign ¦ a=Lager;b=42 ¦ local t = g("sign").getSignText() local s = type(t) == "table" and textutils.serialize(t) or tostring(t) assert(s:find("Lager"), s)
            da_adapter_get ¦¦ gleich(o.an, false)
            ac_adapter_set ¦ an=true ¦ sleep(0.2) gleich(g("adapter").getOutput(), true)
            ac_adapter_set ¦ an=false ¦ sleep(0.2) gleich(g("adapter").getOutput(), false)
            """;

    private static final String PIPES = """
            da_pipe_count ¦ item=minecraft:stone ¦ gleich(o.zahl, 40)
            da_pipe_count ¦¦ gleich(o.zahl, 60)
            ac_pipe_move ¦ von=VOLL;nach=LEER;item=minecraft:stone;anzahl=10 ¦ gleich(o.bewegt, 10)
            ac_pipe_move ¦ von=*;nach=LEER;item=minecraft:dirt;anzahl=5 ¦ gleich(o.bewegt, 5)
            ac_inv_move ¦ von=VOLL;nach=LEER;item=minecraft:stone;anzahl=3 ¦ gleich(o.bewegt, 3)
            ac_rsline_set ¦ name=crafter_1;an=true ¦ gleich(g("redstone_conduit").getOutput("crafter_1"), true)
            ac_rsline_set ¦ name=crafter_1;an=false ¦ gleich(g("redstone_conduit").getOutput("crafter_1"), false)
            ac_rsline_set ¦ name=*;an=true ¦ gleich(g("redstone_conduit").getOutput("crafter_1"), true)
            ac_rsline_set ¦ name=*;an=false ¦ gleich(g("redstone_conduit").getOutput("crafter_1"), false)
            ac_rsline_pulse ¦ name=crafter_1;sekunden=0.3 ¦ gleich(g("redstone_conduit").getOutput("crafter_1"), true) sleep(0.8) gleich(g("redstone_conduit").getOutput("crafter_1"), false)
            da_rsline_get ¦ name=lever_1 ¦ gleich(o.an, true)
            """;

    private static final String RAILS = """
            ev_rail_cart ¦¦ gleich(o.name, "Kohle") gleich(o.art, "chest") gleich(o.richtung, "north") gleich(o.tempo, 8) gleich(o.geraet, "x") ¦ "rail_cart", "1", "Kohle", "chest", "north", 8, "x"
            ev_rail_stopped ¦¦ gleich(o.name, "Kohle") gleich(o.geraet, "x") ¦ "rail_stopped", "1", "Kohle", "x"
            ac_rail_switch ¦ abzweig=true ¦ gleich(g("rail_switch").isBranch(), true)
            ac_rail_switch ¦ abzweig=false ¦ gleich(g("rail_switch").isBranch(), false)
            ac_rail_signal ¦ gruen=true ¦ gleich(g("rail_signal").isGreen(), true)
            ac_rail_signal ¦ gruen=false ¦ gleich(g("rail_signal").isGreen(), false)
            da_rail_free ¦¦ gleich(o.frei, not g("rail_signal").isOccupied())
            ac_rail_crossing ¦ zu=true ¦ gleich(g("rail_crossing").isClosed(), true)
            ac_rail_crossing ¦ zu=false ¦ gleich(g("rail_crossing").isClosed(), false)
            ac_rail_stop ¦ halt=false ¦ gleich(g("rail_stop").isStopping(), false)
            ac_rail_stop ¦ halt=true ¦ gleich(g("rail_stop").isStopping(), true) lore("lore.txt") os.pullEvent("rail_stopped") gleich(g("rail_stop").isWaiting(), true)
            ac_rail_send ¦ richtung=west ¦ sleep(0.2) gleich(g("rail_stop").isWaiting(), false)
            ac_rail_send ¦ richtung= ¦ gleich(o._then, 1)
            ev_ticket_sold ¦¦ gleich(o.spieler, "Alex") gleich(o.name, "Tag") gleich(o.bereiche, "Zone 1") ¦ "ticket_sold", "Alex", "Tag", "Zone 1", "x", 1, "x"
            ev_ticket_gate ¦¦ gleich(o.ok, false) gleich(o.spieler, "Alex") gleich(o.name, "Tag") gleich(o.bereiche, "Zone 1") gleich(o.grund, "area") ¦ "ticket_gate", false, "Alex", "Tag", "Zone 1", "area", "x"
            ac_ticket_set ¦ name=Zone 1;bereiche=Zone 1, Zone 2;anzahl=2;tag=true ¦ local t = g("ticket_machine").getTickets()[1] gleich(t.name, "Zone 1") gleich(t.count, 2) gleich(t.item, "minecraft:iron_ingot") gleich(t.day, true)
            ac_ticket_set ¦ name=Frei;item= ¦ local t = g("ticket_machine").getTickets()[2] gleich(t.name, "Frei") gleich(t.item, nil)
            ac_ticket_areas ¦ bereiche=A, B ¦ gleich(#g("ticket_gate").getAreas(), 2)
            ac_ticket_areas ¦ bereiche= ¦ gleich(#g("ticket_gate").getAreas(), 0)
            ac_ticket_lock ¦ zu=true ¦ gleich(g("ticket_gate").isLocked(), true)
            ac_ticket_lock ¦ zu=false ¦ gleich(g("ticket_gate").isLocked(), false)
            da_train ¦¦ assert(o.energy > 0, o.energy) gleich(o.speed, 0) gleich(o.state, "stopped") gleich(type(o.station), "string")
            da_train ¦ zug=Gibtsnicht ¦ gleich(o.energy, 0) gleich(o.state, "")
            ac_train_send ¦ bahnhof=Lager ¦ local _, zug, wo = os.pullEvent("train_arrived") gleich(zug, "Blitz") gleich(wo, "Lager")
            da_train ¦ zug=Blitz ¦ gleich(o.station, "Lager")
            ac_train_send ¦ zug=Blitz;bahnhof=Mine ¦ sleep(0.5) assert(g("train_control").getTrain().speed > 0, "steht")
            ac_train_stop ¦ zug=Blitz ¦ for _ = 1, 50 do if g("train_control").getTrain().speed == 0 then return end sleep(0.1) end error("hält nicht")
            ev_train_arrived ¦¦ gleich(o.zug, "Blitz") gleich(o.bahnhof, "Mine") ¦ "train_arrived", "Blitz", "Mine", "x"
            ev_train_departed ¦¦ gleich(o.zug, "Blitz") gleich(o.bahnhof, "Mine") ¦ "train_departed", "Blitz", "Mine", "x"
            ev_train_stuck ¦¦ gleich(o.zug, "Blitz") gleich(o.bahnhof, "Mine") ¦ "train_stuck", "Blitz", "Mine", "x"
            """;

    static final String ALL = DEVICES + PHONE + SECURITY + FAKED + BLOCKS + PIPES + RAILS;

    private static ComputerBlockEntity computer(GameTestHelper h, BlockPos pos, int drive) {
        ComputerBlockEntity be = TestRig.computer(h, pos, drive);
        be.getParts().setItem(ComputerBlockEntity.SLOT_CPU, TestRig.part(PartKind.CREATIVE_CPU));
        be.getParts().setItem(ComputerBlockEntity.SLOT_RAM1, TestRig.part(PartKind.CREATIVE_RAM));
        be.getParts().setItem(ComputerBlockEntity.SLOT_GPU, TestRig.part(PartKind.GPU_3));
        TestRig.power(h, pos);
        return be;
    }

    private static void put(GameTestHelper h, BlockPos pos, Block block) {
        h.setBlock(pos, block.defaultBlockState().setValue(StationBlock.FACING, Direction.NORTH));
    }

    private static Object at(GameTestHelper h, BlockPos pos) {
        return h.getLevel().getBlockEntity(h.absolutePos(pos));
    }

    static void fill(GameTestHelper h, BlockPos pos, int slot, Item item, int count) {
        ((Container) at(h, pos)).setItem(slot, new ItemStack(item, count));
    }

    /** Alle Geräte hängen an einem Netzwerkkabel; nur das Nummernpad sitzt oben auf dem Computer. */
    static void geraete(GameTestHelper h) {
        BlockPos pc = new BlockPos(0, 1, 3);
        ComputerBlockEntity be = computer(h, pc, 9987);
        for (int x = 1; x <= 7; x++) NetTests.conduit(h, pc.east(x), NET);
        Block[] north = {ModBlocks.CHAT_STATION.get(), ModBlocks.SENSOR_STATION.get(), ModBlocks.POWER_METER.get(), ModBlocks.PLAYER_LOCKER.get(), ModBlocks.CARD_READER.get(), ModBlocks.PHONE.get(), ModBlocks.PHONE.get()};
        for (int i = 0; i < north.length; i++) {
            put(h, pc.east(i + 1).north(), north[i]);
        }
        BlockPos south = pc.south();
        h.setBlock(south.east(1), ModBlocks.HOLO_TABLE.get());
        put(h, south.east(2), ModBlocks.PRINTER.get());
        put(h, south.east(3), ModBlocks.PRINTER.get());
        h.setBlock(south.east(4), ModBlocks.ACCELERATOR.get());
        h.setBlock(south.east(5), ModBlocks.CHUNK_ANCHOR.get());
        h.setBlock(south.east(5).below(), ModBlocks.CREATIVE_ENERGY.get());
        put(h, pc.above(), ModBlocks.KEYPAD.get());
        h.setBlock(new BlockPos(5, 1, 6), Blocks.DIAMOND_ORE);
        for (int i = 2; i <= 3; i++) {
            Printer p = (Printer) at(h, south.east(i));
            p.box.setItem(Printer.PAPER, new ItemStack(Items.PAPER, 16));
            p.box.setItem(Printer.INK, new ItemStack(Items.INK_SAC, 8));
        }
        PlayerLocker box = (PlayerLocker) at(h, pc.east(4).north());
        box.box.setItem(0, new ItemStack(Items.TORCH, 40));
        ServerPlayer p = OfficeTests.player(h, new Vec3(3.5, 1, 6.5));
        p.getInventory().clearContent();
        p.getInventory().setItem(20, new ItemStack(Items.COBBLESTONE, 30));
        h.runAfterDelay(20, () -> {
            box.setOwner(PlayerRef.of(p));
            h.useBlock(pc.east(4).north(), p);
            h.assertTrue(p.containerMenu instanceof LockerMenu m && m.clickMenuButton(p, LockerMenu.TOGGLE) && box.released(), "Spieler-Lager nicht freigegeben");
            p.closeContainer();
        });
        TestRig.script(h, 9987, NodeRig.START + """
                sleep(1.5)
                image.save("bild.img", {"ff", "f "})
                nummer = select(2, peripheral.find("printer")).getNumber()
                while not g("player_locker").isAvailable() do sleep(0.1) end
                """ + NodeRig.cases(DEVICES) + """
                check("Anruf", function()
                  local eins, zwei = peripheral.find("phone")
                  assert(zwei.dial(eins.getNumber())) os.pullEvent("phone_ring")
                end)
                """ + NodeRig.cases(PHONE) + """
                local find0, echt = peripheral.find, {getStatus = function() return {generation = 120} end, setActive = function(an) werk = an end}
                peripheral.find = function(t, ...) if t == "power_plant" then return echt end return find0(t, ...) end
                """ + NodeRig.cases(FAKED) + "peripheral.find = find0\n");
        CrazyGameTests.bootLater(h, be);
        finish(h, 9987, be.getComputer().terminal, () -> OfficeTests.leave(h, p));
    }

    /** Wie {@link TestRig#succeedWhenScriptPassed}, danach wird aufgeräumt. */
    static void finish(GameTestHelper h, int drive, Terminal screen, Runnable after) {
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, drive, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG"), "Kein Ergebnis: " + (screen == null ? "" : TestRig.screen(screen)));
            h.assertTrue(!res.contains("FEHLER"), res.lines().filter(l -> l.startsWith("FEHLER")).reduce((a, b) -> a + " | " + b).orElse(""));
            after.run();
        });
    }

    static void bloecke(GameTestHelper h) {
        BlockPos pc = new BlockPos(3, 1, 3);
        ComputerBlockEntity be = computer(h, pc, 9988);
        for (BlockPos p : new BlockPos[]{pc.east(), pc.west()}) {
            h.setBlock(p, Blocks.BARREL);
            fill(h, p, 0, Items.DIAMOND, 10);
            fill(h, p, 1, Items.COAL, 20);
        }
        h.setBlock(pc.above(), ModBlocks.POWER_CELL.get());
        ((PowerCellBlockEntity) at(h, pc.above())).energy.set(500_000);
        h.setBlock(pc.south(), Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        NetTests.conduit(h, pc.north(), NET);
        BlockPos adapter = pc.north(2);
        h.setBlock(adapter, ModBlocks.ADAPTER.get().defaultBlockState().setValue(AdapterBlock.FACING, Direction.NORTH));
        h.setBlock(adapter.north().below(), Blocks.STONE);
        h.setBlock(adapter.north(), Blocks.OAK_SIGN);
        TestRig.script(h, 9988, NodeRig.START + "sleep(0.5)\n" + NodeRig.cases(BLOCKS));
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9988, be);
    }

    /** Der Sicherheitsblock sperrt ein Netz für Fremde, deshalb steht er allein mit einem Computer seiner Besitzerin. */
    static void sicherheit(GameTestHelper h) {
        BlockPos pc = new BlockPos(3, 1, 3);
        ComputerBlockEntity be = computer(h, pc, 9989);
        PlayerRef owner = SecurityTests.someone("Chefin");
        be.setNetOwner(owner);
        SecurityTests.lock(h, pc.east(), owner);
        TestRig.script(h, 9989, NodeRig.START + "sleep(0.5)\n" + NodeRig.cases(SECURITY));
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9989, be);
    }

    /** Item-Pipe und Redstone-Leitung mit Mini-PCs; die Namen der Kisten vergibt die Pipe. */
    static void leitungen(GameTestHelper h) {
        BlockPos one = new BlockPos(3, 1, 3), two = one.south(), west = one.west(), east = one.east(), lever = two.east();
        ComputerBlockEntity be = computer(h, one.north(), 9990);
        h.setBlock(west, Blocks.CHEST);
        h.setBlock(east, Blocks.CHEST);
        fill(h, west, 0, Items.STONE, 40);
        fill(h, west, 1, Items.DIRT, 20);
        h.setBlock(two.west(), Blocks.CRAFTER);
        h.setBlock(lever.below(), Blocks.STONE);
        h.setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
        ConduitBlockEntity pipe = ConduitTests.line(h, one, ConduitTypes.ITEMS, NET), line = ConduitTests.line(h, two, ConduitTypes.REDSTONE, NET);
        StationTests.miniPc(pipe, Direction.WEST);
        StationTests.miniPc(pipe, Direction.EAST);
        RedstoneConduitTests.mini(line, Direction.WEST);
        RedstoneConduitTests.mini(line, Direction.EAST);
        h.pullLever(lever);
        TestRig.script(h, 9990, NodeRig.START + """
                sleep(0.5)
                local p = g("item_pipe") p.setAuto(false)
                for _, e in ipairs(p.getPlaces()) do
                  p.setName(e.name, next(p.list(e.name)) and "VOLL" or "LEER")
                end
                """ + NodeRig.cases(PIPES));
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9990, be);
    }

    /** Alles für die Bahn an einem Netzwerkkabel, dazu eine Lore und eine Lok. */
    static void bahn(GameTestHelper h) {
        BlockPos pc = new BlockPos(0, 1, 3);
        ComputerBlockEntity be = computer(h, pc, 9991);
        for (int x = 1; x <= 6; x++) NetTests.conduit(h, pc.east(x), NET);
        for (int x = 0; x < 8; x++) TrainTests.rail(h, x, 4, x == 3 ? ModBlocks.RAIL_STOP.get() : Blocks.RAIL, RailShape.EAST_WEST);
        RailTests.rail(h, 1, 2, ModBlocks.RAIL_SWITCH.get().defaultBlockState());
        put(h, new BlockPos(1, 2, 3), ModBlocks.RAIL_CROSSING.get());
        BlockPos machine = new BlockPos(3, 1, 2);
        h.setBlock(machine, ModBlocks.TICKET_MACHINE.get());
        h.setBlock(machine.above(), ModBlocks.TICKET_MACHINE.get().defaultBlockState().setValue(TicketMachineBlock.HALF, DoubleBlockHalf.UPPER));
        put(h, new BlockPos(5, 1, 2), ModBlocks.TICKET_GATE.get());
        put(h, new BlockPos(6, 1, 2), ModBlocks.RAIL_SIGNAL.get());
        put(h, new BlockPos(7, 1, 3), ModTrains.TRAIN_CONTROL.get());
        for (int x = 0; x < 8; x++) TrainTests.rail(h, x, 6, Blocks.RAIL, RailShape.EAST_WEST);
        TrainTests.station(h, 1, 6, RailShape.EAST_WEST, "Mine", 100_000);
        TrainTests.station(h, 6, 6, RailShape.EAST_WEST, "Lager", 100_000);
        ((TrainControl) at(h, new BlockPos(7, 1, 3))).setOwner(TrainTests.loco(h, 3.5, 6.5, Direction.EAST, 100_000).owner());
        try {
            java.nio.file.Files.deleteIfExists(TestRig.driveDir(h, 9991).resolve("lore.txt"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        TestRig.script(h, 9991, NodeRig.START + """
                function lore(datei) local f = fs.open(datei, "w") f.write("ja") f.close() end
                while not g("train_control") or not g("train_control").getTrains()[1] do sleep(0.1) end
                """ + NodeRig.cases(RAILS));
        CrazyGameTests.bootLater(h, be);
        boolean[] sent = {false};
        h.onEachTick(() -> {
            if (sent[0] || TestRig.readFile(h, 9991, "lore.txt") == null) return;
            sent[0] = true;
            RailTests.cart(h, 5.5, 4.5, -0.3, 0);
        });
        TestRig.succeedWhenScriptPassed(h, 9991, be);
    }
}
