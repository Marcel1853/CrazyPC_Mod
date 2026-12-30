package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.client.os.LuaLibrary;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.ticket.Ticket;
import de.marcel1853.crazypc.ticket.TicketGate;
import de.marcel1853.crazypc.ticket.TicketMachine;
import de.marcel1853.crazypc.ticket.TicketMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** Spieltests: Ticketautomat, Ticketschranke und Fahrscheine. */
final class TicketTests {
    private static final BlockPos PC = new BlockPos(4, 1, 4), MACHINE = PC.west(), GATE = PC.east();

    private TicketTests() {
    }

    private static void check(GameTestHelper h, boolean ok, String text) {
        if (!ok) throw h.assertionException(Component.literal(text));
    }

    private static void build(GameTestHelper h) {
        build(h, MACHINE, GATE);
    }

    private static void build(GameTestHelper h, BlockPos machine, BlockPos gate) {
        var m = ModBlocks.TICKET_MACHINE.get().defaultBlockState();
        h.setBlock(machine, m);
        h.setBlock(machine.above(), m.setValue(TicketMachineBlock.HALF, DoubleBlockHalf.UPPER));
        h.setBlock(gate, ModBlocks.TICKET_GATE.get().defaultBlockState().setValue(StationBlock.FACING, Direction.NORTH));
    }

    /** Alle Befehle, Grenzen und das Nachschlagewerk; beide Geräte hängen hier nur am Netzwerkkabel. */
    static void programm(GameTestHelper h) {
        BlockPos mid = PC.north();
        build(h, mid.west(2), mid.east(2));
        for (BlockPos p : List.of(mid.west(), mid, mid.east())) NetTests.conduit(h, p, net.minecraft.world.item.DyeColor.RED.getId());
        ComputerBlockEntity be = TestRig.computer(h, PC, 9810);
        TestRig.power(h, PC);
        String want = List.of("ticket_machine", "ticket_gate").stream().map(t -> t + " = {" + LuaLibrary.tables().get("@" + t).stream()
                .map(e -> "[\"" + e.name() + "\"] = true").collect(Collectors.joining(", ")) + "}").collect(Collectors.joining(",\n"));
        TestRig.script(h, 9810, "local want = {" + want + "}\n" + """
                local a, s = peripheral.find("ticket_machine"), peripheral.find("ticket_gate")
                for t, list in pairs(want) do
                  check(t, function()
                    local d = assert(peripheral.find(t), "nicht gefunden")
                    for n in pairs(list) do assert(d[n], "gibt es nicht: " .. n) end
                    for n in pairs(d) do assert(list[n], "fehlt im Nachschlagewerk: " .. n) end
                  end)
                end
                check("Sorten", function()
                  a.setTicket("Zone 1", " Zone 1 ,, Zone 2", "minecraft:emerald", 2) a.setTicket("Frei") a.setTicket("Frei", "", nil, 1, true)
                  local t = a.getTickets()
                  assert(#t == 2 and t[1].area == "Zone 1, Zone 2" and t[1].count == 2 and t[1].item == "minecraft:emerald" and not t[1].day, "Zone 1")
                  assert(t[2].name == "Frei" and t[2].day and not t[2].item, "Frei")
                  assert(a.removeTicket("Frei") and not a.removeTicket("Frei") and #a.getTickets() == 1, "löschen")
                  for i = 2, 8 do a.setTicket("S" .. i) end
                  assert(not pcall(a.setTicket, "S9") and not pcall(a.setTicket, " "), "zu viele oder ohne Namen")
                  assert(not pcall(a.setTicket, "S8", "", "minecraft:gibtsnicht") and not pcall(a.setTicket, "S8", "", "minecraft:dirt", 0), "Preis")
                  assert(a.getSold() == 0 and next(a.getEarnings()) == nil, "Kasse")
                end)
                check("Bereiche", function()
                  s.setAreas("A", "B, A") local b = s.getAreas() assert(#b == 2 and b[1] == "A" and b[2] == "B", "Texte")
                  s.setAreas({"C"}) assert(#s.getAreas() == 1 and s.getAreas()[1] == "C", "Tabelle") s.setAreas() assert(#s.getAreas() == 0, "leer")
                end)
                check("Schranke", function()
                  s.setPrice("minecraft:gold_ingot", 3) local i, n = s.getPrice() assert(i == "minecraft:gold_ingot" and n == 3, "Preis") s.setPrice() assert(s.getPrice() == nil, "Preis weg")
                  assert(not s.isOpen(), "Anfang") s.open(1) assert(s.isOpen(), "open") sleep(1.5) assert(not s.isOpen(), "bleibt offen")
                  s.setOpen(true) sleep(0.2) assert(s.isOpen(), "setOpen") s.setLocked(true) sleep(0.2) assert(s.isLocked() and not s.isOpen(), "gesperrt gewinnt")
                  s.setLocked(false) s.setOpen(false) sleep(0.3) assert(not s.isOpen(), "zu")
                  local rein, raus = s.getCount() assert(rein == 0 and raus == 0, "Zähler") s.resetCount()
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9810, be);
    }

    private static void at(GameTestHelper h, ServerPlayer p, double z) {
        p.setPos(h.absoluteVec(new Vec3(GATE.getX() + 0.5, 1, GATE.getZ() + z)));
    }

    /** Der Spieler berührt den Block der Schranke, wie es Minecraft beim Gehen meldet. */
    private static void touch(GameTestHelper h, TicketGate g, ServerPlayer p, double z) {
        at(h, p, z);
        h.getLevel().getBlockState(g.getBlockPos()).entityInside(h.getLevel(), g.getBlockPos(), p, InsideBlockEffectApplier.NOOP, true);
    }

    private static ItemStack find(ServerPlayer p, Item i) {
        for (int n = 0; n < 36; n++) if (p.getInventory().getItem(n).is(i)) return p.getInventory().getItem(n);
        return ItemStack.EMPTY;
    }

    /** Kaufen, einlösen, falscher Bereich, fremder Automat, hinausgehen, Einnahmen nur für den Besitzer. */
    static void kaufen(GameTestHelper h) {
        build(h);
        ComputerBlockEntity be = TestRig.computer(h, PC, 9811);
        TestRig.power(h, PC);
        TestRig.script(h, 9811, """
                local a, s = peripheral.find("ticket_machine"), peripheral.find("ticket_gate")
                a.setTicket("Zone 1", "Zone 1", "minecraft:emerald", 2)
                a.setTicket("Tag", "zone 1", nil, 1, true)
                a.setTicket("VIP", "VIP")
                s.setAreas("Zone 1")
                s.setPrice("minecraft:gold_ingot", 3)
                check("Ereignisse", function()
                  local _, wer, name, area, item, n = os.pullEvent("ticket_sold") assert(name == "Zone 1" and area == "Zone 1" and item == "minecraft:emerald" and n == 2, "verkauft")
                  local gruende = {}
                  while #gruende < 7 do
                    local _, ok, _, _, _, grund, dev = os.pullEvent("ticket_gate") assert(dev, "Gerät")
                    gruende[#gruende + 1] = (ok and "+" or "-") .. grund
                  end
                  local t = table.concat(gruende, " ")
                  assert(t == "-area -foreign -expired +single +exit +day +paid", t)
                  local rein, raus = s.getCount() assert(rein == 3 and raus == 1 and a.getSold() >= 3, rein .. " " .. raus)
                  assert(s.getEarnings()["minecraft:gold_ingot"] == 3, "Kasse der Schranke")
                end)
                """);
        TicketMachine m = h.getBlockEntity(MACHINE, TicketMachine.class);
        TicketGate g = h.getBlockEntity(GATE, TicketGate.class);
        ServerPlayer[] who = {null};
        CrazyGameTests.bootLater(h, be);
        h.startSequence()
                .thenWaitUntil(() -> check(h, h.getBlockState(MACHINE).getValue(StationBlock.ON) && h.getBlockState(MACHINE.above()).getValue(StationBlock.ON), "Automat bleibt dunkel"))
                .thenWaitUntil(() -> check(h, m.offers() == 3, "Programm hat die Fahrscheine nicht eingestellt"))
                .thenExecuteAfter(40, () -> {
                    ServerPlayer p = who[0] = h.makeMockServerPlayerInLevel();
                    p.getInventory().clearContent();
                    at(h, p, -1);
                    PlayerRef boss = new PlayerRef(new UUID(7, 7), "Chef");
                    m.setOwner(boss);
                    g.setOwner(boss);
                    check(h, !m.buy(p, 0) && p.getInventory().isEmpty(), "ohne Geld gekauft");
                    p.getInventory().add(new ItemStack(Items.EMERALD, 5));
                    check(h, m.buy(p, 0) && m.buy(p, 1) && m.buy(p, 2), "Kauf klappt nicht");
                    check(h, p.getInventory().countItem(Items.EMERALD) == 3 && p.getInventory().countItem(ModItems.TICKET_SINGLE.get()) == 2, "falsch bezahlt oder zu wenig Fahrscheine");
                    check(h, !m.mayEdit(p) && g.getBlockPos().equals(h.absolutePos(GATE)), "Fremder gilt als Besitzer");
                    ItemStack vip = new ItemStack(ModItems.TICKET_SINGLE.get()), foreign = vip.copy(), old = new ItemStack(ModItems.TICKET_DAY.get());
                    vip.set(ModComponents.TICKET.get(), new Ticket(boss, "VIP", "VIP", 0));
                    foreign.set(ModComponents.TICKET.get(), new Ticket(PlayerRef.of(p), "Zone 1", "Zone 1", 0));
                    old.set(ModComponents.TICKET.get(), new Ticket(boss, "Tag", "Zone 1", 1));
                    g.ticket(p, vip);
                    g.ticket(p, foreign);
                    g.ticket(p, old);
                    check(h, !open(h) && vip.getCount() == 1 && foreign.getCount() == 1, "falscher Fahrschein öffnet oder verschwindet");
                    ItemStack good = null;
                    for (int n = 0; n < 36; n++) {
                        ItemStack s = p.getInventory().getItem(n);
                        if (s.has(ModComponents.TICKET.get()) && s.get(ModComponents.TICKET.get()).name().equals("Zone 1")) good = s;
                    }
                    g.ticket(p, good);
                    check(h, open(h) && good.isEmpty(), "gültiger Fahrschein öffnet nicht oder bleibt übrig");
                    touch(h, g, p, 0.2);
                })
                .thenExecuteAfter(3, () -> touch(h, g, who[0], 0.9))
                .thenExecuteAfter(3, () -> {
                    check(h, open(h), "schließt, während jemand darin steht");
                    at(h, who[0], 3);
                })
                .thenExecuteAfter(8, () -> {
                    check(h, !open(h), "bleibt hinter dem Gast offen");
                    touch(h, g, who[0], 0.9);
                    check(h, open(h), "hinaus geht es nicht");
                })
                .thenExecuteAfter(3, () -> touch(h, g, who[0], 0.1))
                .thenExecuteAfter(1, () -> at(h, who[0], -2))
                .thenExecuteAfter(8, () -> {
                    check(h, !open(h), "bleibt nach dem Hinausgehen offen");
                    touch(h, g, who[0], 0.1);
                    check(h, !open(h), "öffnet vorn ohne Fahrschein");
                    ItemStack day = find(who[0], ModItems.TICKET_DAY.get());
                    g.ticket(who[0], day);
                    check(h, open(h) && day.getCount() == 1, "Tageskarte verschwindet oder gilt nicht");
                    at(h, who[0], -2);
                })
                .thenExecuteAfter(110, () -> {
                    ServerPlayer p = who[0];
                    check(h, !open(h), "schließt nicht, wenn niemand kommt");
                    p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 3));
                    g.pay(p);
                    check(h, open(h) && p.getInventory().countItem(Items.GOLD_INGOT) == 0, "bezahlen an der Schranke");
                    // Fremde bekommen weder Geld noch den Block
                    var s = h.getBlockState(MACHINE);
                    check(h, s.getDestroyProgress(p, h.getLevel(), h.absolutePos(MACHINE)) == 0 && h.getBlockState(MACHINE.above()).getDestroyProgress(p, h.getLevel(), h.absolutePos(MACHINE.above())) == 0, "Fremder baut die Kasse ab");
                    m.action(p, null, 1, "");
                    check(h, p.getInventory().countItem(Items.EMERALD) == 3, "Fremder leert die Kasse");
                    m.setOwner(PlayerRef.of(p));
                    g.setOwner(PlayerRef.of(p));
                    m.action(p, null, 1, "");
                    check(h, p.getInventory().countItem(Items.EMERALD) == 5, "Besitzer bekommt nichts");
                    // Computer eines anderen Spielers: außer Betrieb
                    be.setNetOwner(new PlayerRef(new UUID(8, 8), "Fremder"));
                    check(h, !m.buy(p, 2), "fremder Computer steuert den Automaten");
                    be.setNetOwner(PlayerRef.of(p));
                    check(h, m.buy(p, 2), "eigener Computer zählt nicht");
                    h.getLevel().getServer().getPlayerList().remove(p);
                });
        TestRig.succeedWhenScriptPassed(h, 9811, be);
    }

    private static boolean open(GameTestHelper h) {
        return h.getBlockState(GATE).getValue(StationBlock.ON);
    }

    /** Beide Hälften verschwinden zusammen und lassen genau ein Item fallen. */
    static void haelften(GameTestHelper h) {
        build(h);
        h.runAfterDelay(3, () -> {
            check(h, h.getBlockState(MACHINE.above()).is(ModBlocks.TICKET_MACHINE.get()) && h.getLevel().getBlockEntity(h.absolutePos(MACHINE.above())) == null, "obere Hälfte");
            h.getLevel().destroyBlock(h.absolutePos(MACHINE.above()), true);
            h.runAfterDelay(2, () -> {
                check(h, h.getBlockState(MACHINE).is(Blocks.AIR), "untere Hälfte bleibt");
                h.assertItemEntityCountIs(ModItems.TICKET_MACHINE.get(), MACHINE, 2, 1);
                build(h);
                h.getLevel().destroyBlock(h.absolutePos(MACHINE), true);
                h.getLevel().destroyBlock(h.absolutePos(GATE), true);
                h.runAfterDelay(2, () -> {
                    check(h, h.getBlockState(MACHINE.above()).is(Blocks.AIR), "obere Hälfte bleibt");
                    h.assertItemEntityCountIs(ModItems.TICKET_MACHINE.get(), MACHINE, 2, 2);
                    h.assertItemEntityCountIs(ModItems.TICKET_GATE.get(), GATE, 2, 1);
                    h.succeed();
                });
            });
        });
    }
}
