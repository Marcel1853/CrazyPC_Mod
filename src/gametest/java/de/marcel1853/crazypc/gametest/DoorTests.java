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
        Vec3 at = h.absoluteVec(new Vec3(3.5, 1, 2.5));
        p.setPos(at.x, at.y, at.z);
        return p;
    }

    private static void door(GameTestHelper h, boolean open, String when) {
        h.assertTrue(h.getBlockState(DOOR).getValue(DoorBlock.OPEN) == open, when + ": Tür ist " + (open ? "zu" : "offen"));
    }

    private static void act(ServerPlayer p, int action, int value, String text) {
        DoorActionPayload.apply(p, new DoorActionPayload(action, value, text));
    }

    private static void leave(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
    }

    /** Anlernen, öffnen, von selbst schließen; fremde Karten und Spieler bleiben draußen, gesperrte Karten auch. */
    static void karte(GameTestHelper h) {
        ServerPlayer p = build(h, ModBlocks.CARD_READER.get());
        CardReader r = h.getBlockEntity(LOCK, CardReader.class);
        r.setOwner(PlayerRef.of(p));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.KEYCARD.get(), 5));
        h.useBlock(LOCK, p);
        ItemStack card = p.getInventory().getNonEquipmentItems().stream().filter(s -> s.has(ModComponents.CARD_ID.get())).findFirst().orElse(ItemStack.EMPTY);
        h.assertTrue(card.getCount() == 1 && r.cards().containsKey(card.get(ModComponents.CARD_ID.get())), "Karte nicht angelernt");
        door(h, false, "Nach dem Anlernen");
        ItemStack mine = card.copy();
        r.setOwner(OTHER);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.KEYCARD.get()));
        h.useBlock(LOCK, p);
        h.assertTrue(r.isDenied() && r.cards().size() == 1, "Fremde Karte angelernt");
        door(h, false, "Fremde Karte");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.useBlock(LOCK, p);
        h.assertTrue(!(p.containerMenu instanceof DoorMenu), "Fremder öffnet die Einstellungen");
        p.setItemInHand(InteractionHand.MAIN_HAND, mine);
        h.useBlock(LOCK, p);
        door(h, true, "Richtige Karte");
        h.runAfterDelay(50, () -> door(h, true, "Nach 2,5 Sekunden"));
        h.runAfterDelay(70, () -> {
            door(h, false, "Nach 3,5 Sekunden");
            r.setOwner(PlayerRef.of(p));
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            h.useBlock(LOCK, p);
            act(p, DoorActionPayload.REMOVE, mine.get(ModComponents.CARD_ID.get()), "");
            act(p, DoorActionPayload.TIME, 0, "");
            h.assertTrue(r.cards().isEmpty() && r.seconds() == 0, "Sperren oder Zeit wirkt nicht");
            r.setOwner(OTHER);
            p.closeContainer();
            p.setItemInHand(InteractionHand.MAIN_HAND, mine);
            h.useBlock(LOCK, p);
            door(h, false, "Gesperrte Karte");
            leave(h, p);
            h.succeed();
        });
    }

    /** Code festlegen darf nur der Besitzer; drei falsche Versuche sperren, danach hilft auch der richtige Code nicht. */
    static void code(GameTestHelper h) {
        ServerPlayer p = build(h, ModBlocks.KEYPAD.get());
        Keypad k = h.getBlockEntity(LOCK, Keypad.class);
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
        act(p, DoorActionPayload.CODE, 0, "471");
        door(h, false, "Falscher Code");
        act(p, DoorActionPayload.CODE, 0, "0471");
        door(h, true, "Richtiger Code");
        h.assertTrue(!(p.containerMenu instanceof DoorMenu), "Fenster bleibt offen");
        h.runAfterDelay(30, () -> {
            door(h, false, "Nach 1,5 Sekunden");
            h.useBlock(LOCK, p);
            for (int i = 0; i < 3; i++) act(p, DoorActionPayload.CODE, 0, "9999");
            h.assertTrue(k.waiting() > 10, "Keine Sperre: " + k.waiting());
            act(p, DoorActionPayload.CODE, 0, "0471");
            door(h, false, "Während der Sperre");
            h.setBlock(LOCK, Blocks.AIR);
            leave(h, p);
            h.succeed();
        });
    }

    /** Ungekoppelte Computer werden abgewiesen, gekoppelte steuern die Tür und bekommen Ereignisse; alle Befehle stehen im Editor. */
    static void programm(GameTestHelper h) {
        BlockPos pc = LOCK.west(), pad = pc.north();
        ServerPlayer p = build(h, ModBlocks.CARD_READER.get());
        h.setBlock(pad, ModBlocks.KEYPAD.get().defaultBlockState().setValue(StationBlock.FACING, Direction.NORTH));
        ComputerBlockEntity be = TestRig.computer(h, pc, 9919);
        TestRig.power(h, pc);
        CardReader r = h.getBlockEntity(LOCK, CardReader.class);
        Keypad k = h.getBlockEntity(pad, Keypad.class);
        r.setOwner(PlayerRef.of(p));
        k.setOwner(PlayerRef.of(p));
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
                check("Fremd", function() assert(not pcall(r.open) and not pcall(k.setCode, "1234") and not pcall(r.addCard, 5) and not pcall(r.getCards), "ohne Kopplung erlaubt") end)
                mark("koppeln")
                while not (pcall(r.isOpen) and pcall(k.isOpen)) do sleep(0.1) end
                check("Karten", function()
                  assert(r.addCard(4711, "Test") and #r.getCards() == 1 and r.getCards()[1].name == "Test") assert(r.removeCard(4711) and not r.removeCard(4711))
                end)
                check("Tür", function() r.setTime(2) assert(r.getTime() == 2) r.open(1) assert(r.isOpen()) sleep(1.5) assert(not r.isOpen(), "bleibt offen") r.open() r.close() assert(not r.isOpen()) r.deny() end)
                check("Code", function() assert(not k.hasCode() and not pcall(k.setCode, "12") and not pcall(k.setCode, "abc")) k.setCode("2468") assert(k.hasCode()) end)
                r.setManual(true) k.setManual(true)
                mark("karte")
                local _, nummer, name, spieler, bekannt = os.pullEvent("keycard")
                check("Ereignis Karte", function() assert(type(nummer) == "number" and type(spieler) == "string" and bekannt == false) assert(not r.isOpen(), "öffnet trotz setManual") end)
                mark("code")
                local _, code, wer, richtig = os.pullEvent("keypad")
                check("Ereignis Code", function() assert(code == "1357" and richtig == false and not k.isOpen(), tostring(code)) end)
                k.setManual(false)
                mark("code2")
                _, code, wer, richtig = os.pullEvent("keypad")
                check("Code bleibt geheim", function() assert(code == "" and richtig == true, tostring(code)) end)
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
            leave(h, p);
        });
    }
}
