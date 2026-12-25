package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.client.os.LuaLibrary;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.door.CardReader;
import de.marcel1853.crazypc.door.DoorActionPayload;
import de.marcel1853.crazypc.door.DoorLock;
import de.marcel1853.crazypc.door.DoorMenu;
import de.marcel1853.crazypc.door.Keypad;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.station.StationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;
import java.util.stream.Collectors;

/** Spieltests: Keycard, Kartenleser und Nummernpad – auch mit fremden Spielern und fremden Computern. */
final class DoorTests {
    private DoorTests() {
    }

    /** Wand, daran nach Norden das Schloss, daneben die Eisentür. */
    private static final BlockPos WALL = new BlockPos(3, 1, 4), LOCK = WALL.north(), DOOR = WALL.east();
    private static final PlayerRef OTHER = new PlayerRef(new UUID(7, 7), "Fremder");

    private static ServerPlayer build(GameTestHelper h, Block lock) {
        h.setBlock(WALL, Blocks.STONE);
        h.setBlock(DOOR.below(), Blocks.STONE);
        h.setBlock(DOOR, Blocks.IRON_DOOR.defaultBlockState());
        h.setBlock(DOOR.above(), Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        h.setBlock(LOCK, lock.defaultBlockState().setValue(StationBlock.FACING, Direction.NORTH));
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.getInventory().clearContent();
        Vec3 at = h.absoluteVec(new Vec3(3.5, 1, 2.5));
        p.setPos(at.x, at.y, at.z);
        // Gleich abmelden: sonst schicken Monitore anderer Tests ihm Bilder, die er nicht empfangen kann
        h.getLevel().getServer().getPlayerList().remove(p);
        return p;
    }

    private static void door(GameTestHelper h, boolean open, String when) {
        h.assertTrue(h.getBlockState(DOOR).getValue(DoorBlock.OPEN) == open, when + ": Tür ist " + (open ? "zu" : "offen"));
    }

    private static void act(ServerPlayer p, int action, int value, String text) {
        DoorActionPayload.apply(p, new DoorActionPayload(action, value, text));
    }

    /** Computer mit dem mitgelieferten Programm „tuer“ neben dem Schloss. */
    private static ComputerBlockEntity withProgram(GameTestHelper h, int drive) {
        ComputerBlockEntity be = TestRig.computer(h, LOCK.west(), drive);
        TestRig.power(h, LOCK.west());
        TestRig.writeFile(h, drive, "startup.lua", "sleep(0.5) shell.run('tuer')");
        CrazyGameTests.bootLater(h, be);
        return be;
    }

    private static void ready(GameTestHelper h, ComputerBlockEntity be) {
        h.assertTrue(TestRig.screen(be.getComputer().terminal).matches("(?s).*(Türsteuerung läuft|Door control is running).*"), TestRig.screen(be.getComputer().terminal));
    }

    private static void hold(GameTestHelper h, ServerPlayer p, ItemStack s) {
        p.closeContainer();
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        h.useBlock(LOCK, p);
    }

    /** Ohne Computer bleibt zu; mit Programm öffnen bekannte Karten, fremde und gesperrte nicht. */
    static void karte(GameTestHelper h) {
        ServerPlayer p = build(h, ModBlocks.CARD_READER.get());
        CardReader r = de.marcel1853.crazypc.gametest.PortTests.be(h, LOCK, CardReader.class);
        r.setOwner(PlayerRef.of(p));
        hold(h, p, new ItemStack(ModItems.KEYCARD.get(), 5));
        ItemStack card = p.getInventory().items.stream().filter(s -> s.has(ModComponents.CARD_ID.get())).findFirst().orElse(ItemStack.EMPTY);
        h.assertTrue(card.getCount() == 1 && r.cards().containsKey(card.get(ModComponents.CARD_ID.get())), "Karte nicht angelernt");
        ItemStack mine = card.copy();
        r.setOwner(OTHER);
        hold(h, p, mine);
        h.assertTrue(r.isDenied(), "Ohne Computer nicht abgelehnt");
        door(h, false, "Ohne Computer");
        hold(h, p, ItemStack.EMPTY);
        h.assertTrue(!(p.containerMenu instanceof DoorMenu), "Fremder öffnet die Einstellungen");
        ComputerBlockEntity be = withProgram(h, 9928);
        h.startSequence()
                .thenWaitUntil(() -> ready(h, be))
                .thenExecute(() -> hold(h, p, new ItemStack(ModItems.KEYCARD.get())))
                .thenWaitUntil(() -> h.assertTrue(r.isDenied() && r.cards().size() == 1, "Fremde Karte nicht abgelehnt"))
                .thenExecute(() -> {
                    door(h, false, "Fremde Karte");
                    hold(h, p, mine);
                })
                .thenWaitUntil(() -> door(h, true, "Richtige Karte"))
                .thenIdle(50)
                .thenExecute(() -> door(h, true, "Nach 2,5 Sekunden"))
                .thenIdle(20)
                .thenExecute(() -> {
                    door(h, false, "Nach 3,5 Sekunden");
                    p.closeContainer();
                    p.setShiftKeyDown(true);
                    ItemStack two = new ItemStack(ModItems.KEYCARD.get());
                    p.setItemInHand(InteractionHand.MAIN_HAND, two);
                    two.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
                    h.assertTrue(PlayerRef.of(p).equals(two.get(ModComponents.CARD_OWNER.get())), "Nicht gebunden");
                    two.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
                    h.assertTrue(!two.has(ModComponents.CARD_OWNER.get()), "Bindung nicht gelöst");
                    mine.set(ModComponents.CARD_OWNER.get(), OTHER);
                    mine.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
                    p.setShiftKeyDown(false);
                    hold(h, p, mine);
                })
                .thenWaitUntil(() -> h.assertTrue(r.isDenied(), "Fremd gebundene Karte nicht abgelehnt"))
                .thenExecute(() -> {
                    door(h, false, "Fremd gebundene Karte");
                    h.assertTrue(r.cards().get(mine.get(ModComponents.CARD_ID.get())).owner().equals("Fremder"), "Kartenleser kennt den Besitzer nicht");
                })
                .thenWaitUntil(() -> h.assertTrue(!r.isDenied(), "bleibt rot"))
                .thenExecute(() -> {
                    r.setOwner(PlayerRef.of(p));
                    hold(h, p, ItemStack.EMPTY);
                    act(p, DoorActionPayload.REMOVE, mine.get(ModComponents.CARD_ID.get()), "");
                    act(p, DoorActionPayload.TIME, 0, "");
                    h.assertTrue(r.cards().isEmpty() && r.seconds() == 0, "Sperren oder Zeit wirkt nicht");
                    r.setOwner(OTHER);
                    hold(h, p, mine);
                })
                .thenWaitUntil(() -> h.assertTrue(r.isDenied(), "Gesperrte Karte nicht abgelehnt"))
                .thenExecute(() -> {
                    door(h, false, "Gesperrte Karte");
                })
                .thenSucceed();
    }

    /** Code festlegen darf nur der Besitzer; drei falsche Versuche sperren, danach hilft auch der richtige Code nicht. */
    static void code(GameTestHelper h) {
        ServerPlayer p = build(h, ModBlocks.KEYPAD.get());
        Keypad k = de.marcel1853.crazypc.gametest.PortTests.be(h, LOCK, Keypad.class);
        k.setOwner(OTHER);
        h.useBlock(LOCK, p);
        act(p, DoorActionPayload.NEW_CODE, 0, "1111");
        act(p, DoorActionPayload.OPEN, 0, "");
        act(p, DoorActionPayload.COUPLE, 0, "");
        h.assertTrue(p.containerMenu instanceof DoorMenu && !k.hasCode() && !k.isOpen(), "Fremder stellt das Schloss ein");
        k.setOwner(PlayerRef.of(p));
        act(p, DoorActionPayload.NEW_CODE, 0, "12a4");
        act(p, DoorActionPayload.NEW_CODE, 0, "12");
        h.assertTrue(!k.hasCode(), "Ungültiger Code angenommen");
        act(p, DoorActionPayload.NEW_CODE, 0, "0471");
        act(p, DoorActionPayload.TIME, 1, "");
        k.setOwner(OTHER);
        act(p, DoorActionPayload.CODE, 0, "0471");
        door(h, false, "Ohne Computer");
        ComputerBlockEntity be = withProgram(h, 9929);
        var seq = h.startSequence()
                .thenWaitUntil(() -> ready(h, be))
                .thenExecute(() -> act(p, DoorActionPayload.CODE, 0, "471"))
                .thenWaitUntil(() -> h.assertTrue(k.isDenied(), "Falscher Code nicht abgelehnt"))
                .thenIdle(12)
                .thenExecute(() -> {
                    door(h, false, "Falscher Code");
                    act(p, DoorActionPayload.CODE, 0, "0471");
                })
                .thenWaitUntil(() -> door(h, true, "Richtiger Code"))
                .thenIdle(2)
                .thenExecute(() -> {
                    p.containerMenu.broadcastChanges();   // der abgemeldete Testspieler tickt nicht von selbst
                    h.assertTrue(!(p.containerMenu instanceof DoorMenu), "Fenster bleibt offen");
                })
                .thenIdle(28)
                .thenExecute(() -> {
                    door(h, false, "Nach 1,5 Sekunden");
                    h.useBlock(LOCK, p);
                });
        for (int i = 0; i < 3; i++) seq = seq.thenExecute(() -> act(p, DoorActionPayload.CODE, 0, "9999")).thenIdle(20);
        seq.thenExecute(() -> {
                    h.assertTrue(k.waiting() > 8, "Keine Sperre: " + k.waiting());
                    act(p, DoorActionPayload.CODE, 0, "0471");
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    door(h, false, "Während der Sperre");
                    h.setBlock(LOCK, Blocks.AIR);
                })
                .thenSucceed();
    }

    /** Fremde Computer werden abgewiesen, der verbundene steuert die Tür und bekommt Ereignisse; alle Befehle stehen im Editor. */
    static void programm(GameTestHelper h) {
        BlockPos pc = LOCK.west(), pad = pc.north();
        ServerPlayer p = build(h, ModBlocks.CARD_READER.get());
        h.setBlock(pad, ModBlocks.KEYPAD.get().defaultBlockState().setValue(StationBlock.FACING, Direction.NORTH));
        ComputerBlockEntity be = TestRig.computer(h, pc, 9919);
        TestRig.power(h, pc);
        CardReader r = de.marcel1853.crazypc.gametest.PortTests.be(h, LOCK, CardReader.class);
        Keypad k = de.marcel1853.crazypc.gametest.PortTests.be(h, pad, Keypad.class);
        r.setOwner(PlayerRef.of(p));
        k.setOwner(PlayerRef.of(p));
        r.couple(java.util.List.of(999999));
        k.couple(java.util.List.of(999999));
        String want = java.util.List.of("card_reader", "keypad").stream().map(t -> "[\"" + t + "\"] = {" + LuaLibrary.tables().get("@" + t).stream()
                .map(e -> "[\"" + e.name() + "\"] = true").collect(Collectors.joining(", ")) + "}").collect(Collectors.joining(",\n"));
        TestRig.script(h, 9919, "local want = {" + want + "}\n" + """
                for t, list in pairs(want) do
                  check(t, function()
                    local d = assert(peripheral.find(t), "nicht gefunden")
                    for n in pairs(list) do assert(d[n], "gibt es nicht: " .. n) end
                    for n in pairs(d) do assert(list[n], "fehlt im Nachschlagewerk: " .. n) end
                  end)
                end
                local r, k = peripheral.find("card_reader"), peripheral.find("keypad")
                local function mark(s) local f = fs.open("stand.txt", "w") f.write(s) f.close() end
                check("Fremd", function() assert(not pcall(r.open) and not pcall(k.setCode, "1234") and not pcall(r.addCard, 5) and not pcall(r.getCards), "fremder Computer darf steuern") end)
                mark("koppeln")
                while not (pcall(r.isOpen) and pcall(k.isOpen)) do sleep(0.1) end
                check("Karten", function()
                  assert(r.addCard(4711, "Test") and #r.getCards() == 1 and r.getCards()[1].name == "Test") assert(r.removeCard(4711) and not r.removeCard(4711))
                end)
                check("Tür", function() r.setTime(2) assert(r.getTime() == 2) r.open(1) assert(r.isOpen()) sleep(1.5) assert(not r.isOpen(), "bleibt offen") r.open() r.close() assert(not r.isOpen()) r.open(0) sleep(2.5) assert(r.isOpen(), "schließt trotz 0") r.close() r.deny() end)
                check("Code", function() assert(not k.hasCode() and not pcall(k.setCode, "12") and not pcall(k.setCode, "abc")) k.setCode("2468") assert(k.hasCode()) end)
                mark("karte")
                local _, nummer, name, spieler, bekannt, geraet, gebunden = os.pullEvent("keycard")
                check("Ereignis Karte", function() assert(type(nummer) == "number" and type(spieler) == "string" and bekannt == false and gebunden == "" and peripheral.wrap(geraet)) assert(not r.isOpen(), "öffnet von selbst") end)
                mark("code")
                local _, code, wer, richtig = os.pullEvent("keypad")
                check("Ereignis Code", function() assert(code == "1357" and richtig == false and not k.isOpen(), tostring(code)) end)
                sleep(0.8)
                mark("code2")
                _, code, wer, richtig = os.pullEvent("keypad")
                check("Richtiger Code", function() assert(code == "2468" and richtig == true and not k.isOpen(), tostring(code)) end)
                """);
        CrazyGameTests.bootLater(h, be);
        String[] last = {""};
        h.onEachTick(() -> {
            String state = TestRig.readFile(h, 9919, "stand.txt");
            if (state == null || state.isEmpty() || state.equals(last[0])) return;
            last[0] = state;
            p.closeContainer();
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            switch (state) {
                case "koppeln" -> {
                    for (BlockPos at : new BlockPos[]{LOCK, pad}) {
                        h.useBlock(at, p);
                        act(p, DoorActionPayload.COUPLE, 0, "");
                        p.closeContainer();
                    }
                }
                case "karte" -> {
                    DoorLock lock = r;
                    lock.setOwner(OTHER);
                    p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.KEYCARD.get()));
                    h.useBlock(LOCK, p);
                }
                case "code", "code2" -> {
                    h.useBlock(pad, p);
                    act(p, DoorActionPayload.CODE, 0, state.equals("code") ? "1357" : "2468");
                }
                default -> {
                }
            }
        });
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, 9919, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG") && !res.contains("FEHLER"), "Ergebnis: " + res + " / " + TestRig.screen(be.getComputer().terminal));
        });
    }
}
