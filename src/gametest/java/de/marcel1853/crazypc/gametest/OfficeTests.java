package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.client.os.LuaLibrary;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.phone.Phone;
import de.marcel1853.crazypc.phone.PhoneActionPayload;
import de.marcel1853.crazypc.print.Poster;
import de.marcel1853.crazypc.print.PrintText;
import de.marcel1853.crazypc.print.Printer;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.security.SecurityBlockEntity;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.tablet.TabletItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** Spieltests: Drucker, Fax, Telefon, Tablet, Rechen-Beschleuniger und breite Schriftzeichen. */
final class OfficeTests {
    private OfficeTests() {
    }

    private static final BlockPos PC = new BlockPos(2, 1, 2), PC2 = new BlockPos(2, 1, 6);

    private static <T> T device(GameTestHelper h, BlockPos pos, Block block, Class<T> type) {
        h.setBlock(pos, block.defaultBlockState().setValue(StationBlock.FACING, Direction.NORTH));
        return type.cast(h.getLevel().getBlockEntity(h.absolutePos(pos)));
    }

    private static Printer printer(GameTestHelper h, BlockPos pos) {
        Printer p = device(h, pos, ModBlocks.PRINTER.get(), Printer.class);
        p.box.setItem(Printer.PAPER, new ItemStack(Items.PAPER, 16));
        p.box.setItem(Printer.INK, new ItemStack(Items.INK_SAC, 2));
        h.runAfterDelay(5, () -> p.box.setItem(Printer.INK, new ItemStack(net.minecraft.world.item.DyeItem.byColor(net.minecraft.world.item.DyeColor.RED), 2)));
        return p;
    }

    private static ServerPlayer player(GameTestHelper h, Vec3 rel) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        Vec3 at = h.absoluteVec(rel);
        p.setPos(at.x, at.y, at.z);
        return p;
    }

    private static void leave(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
    }

    /** Computer mit Funkmodul auf der Südseite. */
    private static ComputerBlockEntity withRadio(GameTestHelper h, BlockPos pos, int drive) {
        ComputerBlockEntity be = TestRig.computer(h, pos, drive);
        TestRig.power(h, pos);
        h.setBlock(pos.south().below(), ModBlocks.CREATIVE_ENERGY.get());
        h.setBlock(pos.south(), ModBlocks.RADIO_MODEM.get());
        return be;
    }

    /** Alle Befehle stehen im Nachschlagewerk; Beschleuniger rechnet richtig; Unicode und Bilder. */
    static void befehle(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9920);
        TestRig.power(h, PC);
        device(h, PC.west(), ModBlocks.PRINTER.get(), Printer.class);
        device(h, PC.east(), ModBlocks.PHONE.get(), Phone.class);
        h.setBlock(PC.south(), ModBlocks.ACCELERATOR.get());
        String want = List.of("printer", "phone", "accelerator").stream().map(t -> t + " = {" + LuaLibrary.tables().get("@" + t).stream()
                .map(e -> "[\"" + e.name() + "\"] = true").collect(Collectors.joining(", ")) + "}").collect(Collectors.joining(",\n"));
        TestRig.script(h, 9920, "local want = {" + want + "}\n" + """
                for t, list in pairs(want) do
                  check(t, function()
                    local d = assert(peripheral.find(t), "nicht gefunden")
                    for n in pairs(list) do assert(d[n], "gibt es nicht: " .. n) end
                    for n in pairs(d) do assert(list[n], "fehlt im Nachschlagewerk: " .. n) end
                  end)
                end
                local r = peripheral.find("accelerator")
                check("Prüfsummen", function()
                  assert(r.hash("abc") == "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", "sha256")
                  assert(r.hash("abc", "md5") == "900150983cd24fb0d6963f7d28e17f72", "md5") assert(r.hash("123456789", "crc32") == "cbf43926", "crc32")
                  assert(r.hmac("what do ya want for nothing?", "Jefe") == "5bdcc146bf60754e6a042426089575c75a003f089d2739839dec58b964ec3843", "hmac")
                  assert(not pcall(r.hash, "abc", "quatsch"), "Verfahren")
                  local f = fs.open("abc.txt", "w") f.write("abc") f.close() assert(r.hashFile("abc.txt") == r.hash("abc"), "Datei")
                end)
                check("Verschlüsseln", function()
                  local a, b = r.encrypt("Grüße 😀", "k"), r.encrypt("Grüße 😀", "k") assert(a ~= b and not a:find("Gr"), "gleich")
                  assert(r.decrypt(a, "k") == "Grüße 😀", "zurück") local t, err = r.decrypt(a, "x") assert(t == nil and type(err) == "string", "falscher Schlüssel")
                  assert(r.decrypt("Unsinn", "k") == nil and r.decompress("Unsinn") == nil, "Unsinn")
                end)
                check("Packen", function()
                  local s = ("Hallo Welt "):rep(200) local z = r.compress(s) assert(#z < 200 and r.decompress(z) == s, "gepackt " .. #z)
                  assert(r.decode(r.encode("äöü")) == "äöü" and r.encode("abc") == "YWJj", "Base64")
                  for i = 1, 20 do local n = r.random(3, 5) assert(n >= 3 and n <= 5, n) end assert(#r.token(8) == 16, "Schlüssel")
                end)
                check("Unicode", function()
                  assert(unicode.width("a中😀") == 5 and unicode.len("a中😀") == 3, "Breite") assert(unicode.sub("a中😀b", 2, 3) == "中😀", "Ausschnitt")
                  assert(unicode.fit("中中中", 5) == "中中" and unicode.char(0x1F600) == "😀" and unicode.code("中") == 0x4E2D, "Zeichen")
                  term.clear() term.setCursorPos(1, 1) term.write("中😀x") assert(term.getCursorPos() == 6, "Cursor " .. term.getCursorPos())
                  assert(term.getLine(1):sub(1, #"中😀x") == "中😀x", "Zeile: " .. term.getLine(1))
                  term.setCursorPos(2, 1) term.write("a") assert(not term.getLine(1):find("中"), "halbes Zeichen bleibt stehen")
                end)
                check("Bilder", function()
                  assert(image.save("t.img", {"00f", "e  "})) local b = image.load("t.img") local w, he = image.size(b)
                  assert(w == 3 and he == 2 and b[1] == "00f" and b[2]:sub(1, 1) == "e", "Bild") assert(image.load("fehlt.img") == nil, "fehlt")
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9920, be);
    }

    /** Text, Bild und Kopien drucken, übers selbe Netz faxen, Ausdruck an die Wand kleben und wieder abnehmen. */
    static void drucker(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9921);
        TestRig.power(h, PC);
        Printer a = printer(h, PC.west()), b = printer(h, PC.east());
        TestRig.script(h, 9921, """
                sleep(1.5)
                local a, b = peripheral.wrap("left"), peripheral.wrap("right")
                check("zwei Nummern", function() assert(a.getNumber() ~= b.getNumber() and a.getNumber() >= 100, a.getNumber()) end)
                check("drucken", function()
                  assert(a.printText("Hallo Papier", "Brief", 2) == 1, "Text") assert(a.print{image = {"00f", "eee"}, title = "Bild"} == 1, "Bild")
                  assert(a.getQueue() == 3, "Schlange " .. a.getQueue())
                  assert(not pcall(a.print, {}), "leer") assert(not pcall(a.printImage, {("0"):rep(129)}), "zu groß") assert(not pcall(a.copy), "Scanner leer")
                end)
                check("fertig", function() repeat local _, wer = os.pullEvent("printed") until wer assert(a.getQueue() == 0 and a.getPaper() == 13, "Papier " .. a.getPaper()) end)
                check("Fax", function()
                  local ok, err = a.fax(b.getNumber(), "Per Fax", "Post") assert(ok, err)
                  local _, von, titel = os.pullEvent("fax") assert(von == a.getNumber() and titel == "Post", tostring(titel))
                  ok, err = a.fax(a.getNumber(), "x") assert(not ok and err == "self", tostring(err)) ok, err = a.fax(99999, "x") assert(not ok and err == "unreachable", tostring(err))
                  os.pullEvent("printed")
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        boolean[] done = {false};
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, 9921, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG"), "Kein Ergebnis: " + TestRig.screen(be.getComputer().terminal));
            h.assertTrue(!res.contains("FEHLER"), res);
            if (done[0]) return;
            done[0] = true;
            ItemStack letter = a.box.getItem(Printer.OUT), fax = b.box.getItem(Printer.OUT);
            PrintText text = letter.get(ModComponents.PRINT_TEXT.get());
            h.assertTrue(letter.getCount() == 2 && text != null && text.lines().contains("Hallo Papier"), "Brief: " + letter);
            h.assertTrue(a.box.getItem(Printer.OUT + 1).has(DataComponents.MAP_ID), "Bild fehlt");
            h.assertTrue(fax.getHoverName().getString().equals("Post"), "Fax: " + fax);
            poster(h, letter);
        });
    }

    private static void poster(GameTestHelper h, ItemStack letter) {
        BlockPos wall = new BlockPos(5, 2, 5);
        h.setBlock(wall, Blocks.STONE);
        ServerPlayer p = player(h, new Vec3(5.5, 1, 3));
        try {
            p.setItemInHand(InteractionHand.MAIN_HAND, letter.copyWithCount(1));
            BlockPos at = h.absolutePos(wall);
            letter.getItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).add(0, 0, -0.5), Direction.NORTH, at, false)));
            List<Poster> found = h.getLevel().getEntitiesOfClass(Poster.class, new AABB(at).inflate(1.5));
            h.assertTrue(found.size() == 1 && ItemStack.isSameItemSameComponents(found.getFirst().getItem(), letter), "Kein Poster an der Wand: " + found.size());
            found.getFirst().discard();
        } finally {
            leave(h, p);
        }
    }

    /** Fax und Telefon zwischen zwei Computern, die nur über Funk verbunden sind. */
    static void funk(GameTestHelper h) {
        ComputerBlockEntity a = withRadio(h, PC, 9922), b = withRadio(h, PC2, 9923);
        printer(h, PC.west());
        Printer to = printer(h, PC2.west());
        Phone tel = device(h, PC.east(), ModBlocks.PHONE.get(), Phone.class), other = device(h, PC2.east(), ModBlocks.PHONE.get(), Phone.class);
        TestRig.script(h, 9923, """
                for i = 1, 60 do if enet.open() then break end sleep(0.1) end
                local d, t = peripheral.find("printer"), peripheral.find("phone")
                sleep(1.5)
                local f = fs.open("nummer.txt", "w") f.write(d.getNumber() .. " " .. t.getNumber()) f.close()
                check("Fax da", function() local _, von, titel = os.pullEvent("fax") assert(titel == "Funkpost", tostring(titel)) end)
                check("Telefon", function()
                  os.pullEvent("phone_ring") assert(t.getState() == "ringing", t.getState()) assert(t.answer(), "abnehmen")
                  local _, text, name = os.pullEvent("phone_message") assert(text == "Hallo?" and name == "Computer", tostring(text))
                  assert(t.say("Ja bitte", "Zentrale")) os.pullEvent("phone_end") assert(t.getState() == "idle" and not t.say("x"), "aufgelegt")
                end)
                """);
        CrazyGameTests.bootLater(h, a);
        CrazyGameTests.bootLater(h, b);
        boolean[] sent = {false};
        // Die Nummern kennt der Test erst, wenn beide Geräte angemeldet sind; der erste Computer wartet auf die Datei
        TestRig.script(h, 9922, """
                for i = 1, 60 do if enet.open() then break end sleep(0.1) end
                local d, t = peripheral.find("printer"), peripheral.find("phone")
                while not fs.exists("ziel.txt") do sleep(0.2) end
                local f = fs.open("ziel.txt", "r") local fax, tel = f.readAll():match("(%d+) (%d+)") f.close()
                check("Fax über Funk", function()
                  local ok, err for i = 1, 40 do ok, err = d.fax(tonumber(fax), "Hallo", "Funkpost") if ok then return end sleep(0.2) end error(err)
                end)
                sleep(0.5)
                check("Anruf über Funk", function()
                  local ok, err = t.dial(tonumber(tel)) assert(ok, err)
                  for i = 1, 50 do if t.getState() == "talking" then break end sleep(0.1) end assert(t.getState() == "talking", t.getState())
                  assert(t.say("Hallo?")) local _, text, name = os.pullEvent("phone_message") assert(text == "Ja bitte" and name == "Zentrale", tostring(text))
                  t.hangUp() assert(t.getState() == "idle", t.getState())
                end)
                """);
        h.onEachTick(() -> {
            String nr = TestRig.readFile(h, 9923, "nummer.txt");
            if (sent[0] || nr == null || nr.isEmpty()) return;
            sent[0] = true;
            TestRig.writeFile(h, 9922, "ziel.txt", nr);
        });
        h.succeedWhen(() -> {
            NetTests.passed(h, 9922, a.getComputer().terminal);
            NetTests.passed(h, 9923, b.getComputer().terminal);
            h.assertTrue(tel.number() != other.number() && to.number() >= 100, "Nummern");
        });
    }

    /** Zwei Spieler telefonieren: ohne laufenden Computer geht nichts, Text kommt an, wer weggeht, legt auf. */
    static void telefon(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9924);
        TestRig.power(h, PC);
        Phone a = device(h, PC.west(), ModBlocks.PHONE.get(), Phone.class), b = device(h, PC.east(), ModBlocks.PHONE.get(), Phone.class);
        ServerPlayer[] p = new ServerPlayer[2];
        h.runAfterDelay(5, () -> {
            p[0] = player(h, new Vec3(1.5, 1, 1.5));
            p[1] = player(h, new Vec3(3.5, 1, 1.5));
            h.useBlock(PC.west(), p[0]);
            h.useBlock(PC.east(), p[1]);
            press(p[0], PhoneActionPayload.DIAL, b.number(), "");
            h.assertTrue(a.state() == Phone.IDLE, "Anruf ohne laufenden Computer");
            be.getComputer().turnOn();
        });
        h.runAfterDelay(60, () -> {
            try {
                press(p[0], PhoneActionPayload.DIAL, b.number(), "");
                h.assertTrue(a.state() == Phone.DIALING && b.state() == Phone.RINGING, "es klingelt nicht: " + a.state() + "/" + b.state());
                press(p[1], PhoneActionPayload.SAY, 0, "zu früh");
                press(p[1], PhoneActionPayload.ACCEPT, 0, "");
                h.assertTrue(a.state() == Phone.TALKING && b.state() == Phone.TALKING, "nicht verbunden");
                press(p[0], PhoneActionPayload.SAY, 0, "Hallo du");
                h.assertTrue(a.transcript().equals(List.of("Hallo du")) && b.transcript().equals(a.transcript()), "Text: " + a.transcript());
                p[1].setPos(p[1].getX() + 30, p[1].getY(), p[1].getZ());
            } catch (RuntimeException e) {
                for (ServerPlayer x : p) leave(h, x);
                throw e;
            }
        });
        h.runAfterDelay(85, () -> {
            for (ServerPlayer x : p) leave(h, x);
            h.assertTrue(a.state() == Phone.IDLE && b.state() == Phone.IDLE, "nicht aufgelegt");
            h.succeed();
        });
    }

    private static void press(ServerPlayer p, int action, int number, String text) {
        PhoneActionPayload.apply(p, new PhoneActionPayload(action, number, text));
    }

    /** Tablet: nur gekoppelt, bei laufendem Computer, in Funkreichweite und mit Erlaubnis des Sicherheitsblocks. */
    static void tablet(GameTestHelper h) {
        ComputerBlockEntity be = withRadio(h, PC, 9925);
        BlockPos at = h.absolutePos(PC);
        h.runAfterDelay(5, () -> {
            ServerPlayer p = player(h, new Vec3(4.5, 1, 4.5));
            try {
                ItemStack t = new ItemStack(ModItems.TABLET.get());
                p.setItemInHand(InteractionHand.MAIN_HAND, t);
                h.assertTrue(!TabletItem.open(p, t), "ohne Kopplung geöffnet");
                p.setShiftKeyDown(true);   // wie im Spiel: Schleichen + Rechtsklick darf nicht das Gehäuse öffnen
                p.gameMode.useItemOn(p, h.getLevel(), t, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
                h.assertTrue(t.has(ModComponents.TABLET.get()) && p.containerMenu == p.inventoryMenu, "nicht gekoppelt");
                h.assertTrue(!TabletItem.open(p, t), "Computer ist aus");
            } finally {
                leave(h, p);
            }
            be.getComputer().turnOn();
        });
        h.runAfterDelay(60, () -> {
            ServerPlayer near = player(h, new Vec3(4.5, 1, 4.5)), far = player(h, new Vec3(4.5, 1, 4.5)), none = player(h, new Vec3(4.5, 1, 4.5));
            try {
                for (ServerPlayer p : List.of(near, far)) {
                    ItemStack t = new ItemStack(ModItems.TABLET.get());
                    p.setItemInHand(InteractionHand.MAIN_HAND, t);
                    TabletItem.pair(p, t, at, -1);
                }
                far.setPos(far.getX(), far.getY(), far.getZ() + 5000);
                h.assertTrue(TabletItem.connected(near, at), "in Reichweite, aber keine Verbindung");
                h.assertTrue(!TabletItem.connected(far, at), "Verbindung trotz 5000 Blöcken");
                h.assertTrue(!TabletItem.connected(none, at), "Verbindung ohne Tablet");
                NetTests.conduit(h, PC.east(), 14);
                h.setBlock(PC.east(2), ModBlocks.SECURITY_BLOCK.get());
                SecurityBlockEntity lock = de.marcel1853.crazypc.gametest.PortTests.be(h, PC.east(2), SecurityBlockEntity.class);
                lock.energy.set(SecurityBlockEntity.CAPACITY);
                lock.setOwner(new PlayerRef(UUID.randomUUID(), "Fremder"));
            } finally {
                for (ServerPlayer p : List.of(near, far, none)) leave(h, p);
            }
        });
        h.runAfterDelay(70, () -> {
            ServerPlayer p = player(h, new Vec3(4.5, 1, 4.5));
            try {
                ItemStack t = new ItemStack(ModItems.TABLET.get());
                h.assertTrue(!TabletItem.pair(p, t, at, -1), "Sicherheitsblock umgangen");
            } finally {
                leave(h, p);
            }
            h.succeed();
        });
    }

    /** Eine Sekunde Stereo-Ton wird zu 8 kHz, 8 Bit, Mono. */
    static void ton(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9926);
        TestRig.power(h, PC);
        h.setBlock(PC.west(), ModBlocks.ACCELERATOR.get());
        int n = 44_100;
        ByteBuffer w = ByteBuffer.allocate(44 + n * 4).order(ByteOrder.LITTLE_ENDIAN);
        w.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + n * 4).put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short) 1).putShort((short) 2)
                .putInt(n).putInt(n * 4).putShort((short) 4).putShort((short) 16).put("data".getBytes(StandardCharsets.US_ASCII)).putInt(n * 4);
        for (int i = 0; i < n; i++) {
            short s = (short) (Math.sin(i * 2 * Math.PI * 440 / n) * 16_000);
            w.putShort(s).putShort(s);
        }
        TestRig.script(h, 9926, """
                local r = peripheral.find("accelerator")
                check("umwandeln", function()
                  local n, err = r.convertAudio("lied.wav", "klein.wav", 8000) assert(n, err) assert(n > 7900 and n < 8100, "Größe " .. n) assert(fs.getSize("klein.wav") == n, "Datei")
                  n, err = r.convertAudio("lied.wav", "klein.wav") assert(n == nil and err, "überschrieben") assert(not pcall(r.convertAudio, "fehlt.wav", "x.wav"), "fehlt")
                  assert(music.isMusic("klein.wav"))
                end)
                """);
        try {
            Files.write(TestRig.driveDir(h, 9926).resolve("lied.wav"), w.array());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        CrazyGameTests.bootLater(h, be);
        h.succeedWhen(() -> {
            NetTests.passed(h, 9926, be.getComputer().terminal);
            Path out = TestRig.driveDir(h, 9926).resolve("klein.wav");
            try {
                byte[] b = Files.readAllBytes(out);
                int top = 0;
                for (int i = 44; i < b.length; i++) top = Math.max(top, (b[i] & 0xFF) - 128);
                h.assertTrue(top > 55 && top < 70, "Lautstärke: " + top);
                h.assertTrue(Math.abs(de.marcel1853.crazypc.music.MusicFiles.duration(out) - 1000) < 20, "Länge");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }
}
