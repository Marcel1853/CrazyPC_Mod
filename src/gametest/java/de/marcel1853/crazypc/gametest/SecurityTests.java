package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.netdev.BridgeAccess;
import de.marcel1853.crazypc.netdev.NetDevice;
import de.marcel1853.crazypc.netdev.NetDeviceBlockEntity;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.security.Security;
import de.marcel1853.crazypc.security.SecurityBlockEntity;
import de.marcel1853.crazypc.security.SecurityLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.UUID;

/** Private Funkbrücke und Sicherheitsblock. */
final class SecurityTests {
    private SecurityTests() {
    }

    private static final int RED = DyeColor.RED.getId();
    private static final BlockPos PC = new BlockPos(1, 1, 1), LOCK = new BlockPos(3, 1, 1);

    private static PlayerRef someone(String name) {
        return new PlayerRef(UUID.randomUUID(), name);
    }

    private static SecurityBlockEntity lock(GameTestHelper h, BlockPos pos, PlayerRef owner) {
        h.setBlock(pos, ModBlocks.SECURITY_BLOCK.get());
        SecurityBlockEntity be = de.marcel1853.crazypc.gametest.PortTests.be(h, pos, SecurityBlockEntity.class);
        be.energy.set(SecurityBlockEntity.CAPACITY);
        be.setOwner(owner);
        return be;
    }

    private static NetDevice bridge(GameTestHelper h, BlockPos pos, PlayerRef owner, int code) {
        TestRig.bridge(h, pos);
        NetDevice d = de.marcel1853.crazypc.gametest.PortTests.be(h, pos, NetDeviceBlockEntity.class).device();
        d.setConfig(d.config().withCode(code).withOwner(owner));
        return d;
    }

    /** Der Testspieler hat keinen Mod-Client; das Paket mit dem Bildschirm lässt sich ihm nicht schicken. */
    private static void open(ComputerBlockEntity pc, ServerPlayer p) {
        try {
            pc.openTerminal(p);
        } catch (UnsupportedOperationException ignored) {
        }
    }

    private static boolean may(GameTestHelper h, BlockPos pos, PlayerRef p) {
        return Security.allowed(h.getLevel(), h.absolutePos(pos), p.id());
    }

    /** Privat koppelt nur mit Brücken desselben Besitzers; ein Fremder mit demselben Code stört das Paar nicht. */
    static void privat(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.getAbilities().instabuild = false;   // im Überleben kostet es einen Diamanten
        PlayerRef me = PlayerRef.of(p), other = someone("Fremder");
        NetDevice a = bridge(h, new BlockPos(1, 1, 1), me, 7441), b = bridge(h, new BlockPos(1, 1, 4), other, 7441);
        h.runAfterDelay(2, () -> {
            h.assertTrue(a.partner() == b, "Öffentlich: koppelt nicht");
            ItemStack diamonds = new ItemStack(Items.DIAMOND, 3);
            p.setItemInHand(InteractionHand.MAIN_HAND, diamonds);
            BridgeAccess.lock(b, p, diamonds);
            h.assertTrue(!b.config().locked() && diamonds.getCount() == 3, "Fremde Brücke ließ sich sperren");
            h.useBlock(new BlockPos(1, 1, 1), p);
            h.assertTrue(a.config().locked() && diamonds.getCount() == 2, "Diamant sperrt nicht: " + diamonds);
            BridgeAccess.lock(a, p, diamonds);
            h.assertTrue(diamonds.getCount() == 2, "Zweiter Diamant verbraucht");
            h.assertTrue(a.partner() == null && b.partner() == null, "Privat: Fremder koppelt noch");
            h.assertTrue(a.distance() == -3 && b.distance() == -3, "Sperre nicht gemeldet: " + a.distance());
            NetDevice mine = bridge(h, new BlockPos(4, 1, 1), me, 7441);
            h.runAfterDelay(2, () -> {   // erst mit dem nächsten Tick ist die neue Brücke geladen
                h.assertTrue(a.partner() == mine && mine.partner() == a, "Eigenes Paar koppelt nicht, solange ein Fremder den Code benutzt");
                h.assertTrue(a.itemConfig() != null && a.itemConfig().locked() && a.itemConfig().owner().isNone(), "Item: privat ja, Besitzer nein");
                h.getLevel().getServer().getPlayerList().remove(p);
                h.succeed();
            });
        });
    }

    /** Liste, Regel, Stromausfall, Speichern – und Geräte ohne Sicherheitsblock bleiben frei. */
    static void liste(GameTestHelper h) {
        PlayerRef me = someone("Ich"), friend = someone("Freund"), other = someone("Fremder");
        ComputerBlockEntity pc = TestRig.computer(h, PC, 9861);
        BlockPos monitor = new BlockPos(1, 2, 1), free = new BlockPos(1, 1, 5);
        h.setBlock(monitor, ModBlocks.MONITOR.get());
        TestRig.computer(h, free, 9862);
        NetTests.conduit(h, new BlockPos(2, 1, 1), RED);
        SecurityBlockEntity be = lock(h, LOCK, me);
        h.runAfterDelay(3, () -> {
            h.assertTrue(be.isPowered(), "Kein Strom");
            h.assertTrue(may(h, PC, me) && !may(h, PC, friend) && !may(h, PC, other), "Neu: nur der Besitzer");
            h.assertTrue(!may(h, monitor, other), "Monitor am Computer ist offen");
            h.assertTrue(!may(h, LOCK, other), "Sicherheitsblock schützt sich nicht selbst");
            h.assertTrue(may(h, free, other), "Computer ohne Leitung gesperrt");
            be.put(friend, true);
            h.assertTrue(may(h, PC, friend) && !may(h, PC, other), "Erlauben wirkt nicht");
            be.setOpen(true);
            h.assertTrue(may(h, PC, other), "Offen: Fremder darf nicht");
            be.put(other, false);
            h.assertTrue(!may(h, PC, other) && may(h, PC, someone("Dritter")), "Sperren wirkt nicht");
            be.put(me, false);
            h.assertTrue(may(h, PC, me), "Besitzer hat sich ausgesperrt");
            var tag = be.saveWithoutMetadata(h.getLevel().registryAccess()).toString();
            h.assertTrue(tag.contains("Freund") && tag.contains("Fremder") && tag.contains("Ich"), "Liste nicht gespeichert: " + tag);
            be.remove(other.id());
            h.assertTrue(may(h, PC, other), "Entfernen wirkt nicht");
            // Ein echter Spieler: gesperrt öffnet er nichts, danach fliegt er sofort hinaus
            ServerPlayer p = h.makeMockServerPlayerInLevel();
            open(pc, p);
            h.assertTrue(pc.unit().isViewer(p), "Erlaubter Spieler kommt nicht hinein");
            be.put(PlayerRef.of(p), false);
            h.assertTrue(!pc.unit().isViewer(p), "Gesperrter Spieler bleibt drin");
            open(pc, p);
            h.assertTrue(!pc.unit().isViewer(p), "Gesperrter Spieler kommt wieder hinein");
            h.getLevel().getServer().getPlayerList().remove(p);
            be.energy.set(0);
        });
        h.runAfterDelay(6, () -> {
            h.assertTrue(!be.isPowered() && may(h, PC, me) && !may(h, PC, friend), "Ohne Strom: nur der Besitzer");
            h.setBlock(LOCK, net.minecraft.world.level.block.Blocks.AIR);
            h.assertTrue(may(h, PC, other), "Block weg, aber noch gesperrt");
            h.succeed();
        });
    }

    /** Ein Fremder schließt seinen eigenen Block an ein geschütztes Netz an: Der ältere gilt weiter. */
    static void fremd(GameTestHelper h) {
        PlayerRef me = someone("Ich"), friend = someone("Freund"), other = someone("Fremder");
        TestRig.computer(h, PC, 9863);
        for (int x = 2; x <= 4; x++) NetTests.conduit(h, new BlockPos(x, 1, 1), RED);
        BlockPos second = new BlockPos(5, 1, 1);
        SecurityBlockEntity mine = lock(h, new BlockPos(3, 1, 2), me);
        h.runAfterDelay(3, () -> {
            SecurityBlockEntity theirs = lock(h, second, other);
            h.runAfterDelay(3, () -> {
                h.assertTrue(may(h, PC, me) && !may(h, PC, other), "Fremder Block hat das Netz übernommen");
                mine.put(other, true);
                h.assertTrue(!may(h, second, me) && may(h, second, other), "Erlaubter zweiter Block zählt nicht mit");
                h.assertTrue(may(h, PC, me), "Eigener Computer gesperrt");
                theirs.put(me, true);
                h.assertTrue(may(h, PC, me) && !may(h, PC, friend), "Beide erlauben: müsste gehen");
                h.succeed();
            });
        });
    }

    private static ComputerBlockEntity owned(GameTestHelper h, BlockPos pos, int id, PlayerRef owner) {
        ComputerBlockEntity be = TestRig.computer(h, pos, id);
        be.setNetOwner(owner);
        return be;
    }

    private static boolean sees(ComputerBlockEntity pc, String type) {
        pc.getComputer().scanPeripherals(false);
        return pc.getComputer().getPeripherals().values().stream().anyMatch(p -> p.getPeripheralType().equals(type));
    }

    private static boolean linked(ComputerBlockEntity a, ComputerBlockEntity b) {
        a.getComputer().scanPeripherals(false);
        return a.getComputer().network().computers().contains(b.getComputer());
    }

    /** Fremder Computer am Kabel: sieht nichts, wird nicht gesehen, bleibt aber für seinen Besitzer offen. */
    static void fremderPc(GameTestHelper h) {
        PlayerRef me = someone("Ich"), other = someone("Fremder"), third = someone("Dritter");
        BlockPos hisPos = new BlockPos(5, 1, 1), beside = new BlockPos(5, 1, 2), cable = new BlockPos(4, 1, 1);
        ComputerBlockEntity mine = owned(h, PC, 9880, me), his = owned(h, hisPos, 9881, other);
        for (int x = 2; x <= 4; x++) NetTests.conduit(h, new BlockPos(x, 1, 1), RED);
        NetTests.conduit(h, new BlockPos(4, 1, 2), RED);
        h.setBlock(beside, ModBlocks.POWER_METER.get());   // hängt am Kabel und steht direkt neben dem fremden Computer
        SecurityBlockEntity lock = lock(h, new BlockPos(3, 1, 2), me);
        h.runAfterDelay(25, () -> {
            h.assertTrue(sees(mine, "power_meter") && !sees(his, "power_meter") && !sees(his, "security_block"), "Fremder sieht Geräte: " + his.getComputer().getPeripherals().keySet());
            h.assertTrue(!linked(mine, his) && !linked(his, mine), "Computer sehen sich");
            h.assertTrue(may(h, hisPos, other) && !may(h, hisPos, third) && !may(h, PC, other), "Rechte am fremden Computer");
            h.assertTrue(arm(h, cable, net.minecraft.core.Direction.WEST) && !arm(h, cable, net.minecraft.core.Direction.EAST), "Kabel zeigt noch zum fremden Computer");
            lock.put(other, true);
            h.assertTrue(sees(his, "power_meter") && linked(mine, his) && linked(his, mine), "Erlaubt, aber noch draußen");
            lock.put(other, false);
            h.assertTrue(!sees(his, "power_meter") && !linked(mine, his), "Gesperrt, aber noch drin");
            lock.put(other, true);
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(arm(h, cable, net.minecraft.core.Direction.EAST), "Erlaubt, aber das Kabel verbindet nicht");
            // Danach gesetzt und ohne Besitzer: bleibt draußen, bis ihn ein Erlaubter öffnet
            BlockPos late = new BlockPos(2, 1, 2);
            ComputerBlockEntity nobody = TestRig.computer(h, late, 9882);
            nobody.setNetOwner(PlayerRef.NONE);
            h.assertTrue(!sees(nobody, "power_meter") && !may(h, late, third) && may(h, late, me), "Computer ohne Besitzer");
            nobody.setNetOwner(me);
            h.assertTrue(sees(nobody, "power_meter"), "Freigegeben, aber draußen");
            h.succeed();
        });
    }

    /** Die vier Stufen für Spieler und ihre Computer; ein laufendes Programm verliert das Gerät beim Sperren sofort. */
    static void stufen(GameTestHelper h) {
        PlayerRef me = someone("Ich"), other = someone("Fremder");
        BlockPos hisPos = new BlockPos(5, 1, 1), nas = new BlockPos(3, 1, 0);
        ComputerBlockEntity mine = owned(h, PC, 9887, me), his = owned(h, hisPos, 9888, other);
        TestRig.power(h, hisPos);
        TestRig.script(h, 9888, """
                local m
                for i = 1, 200 do m = peripheral.find("power_meter") if m then break end sleep(0.05) end
                check("bedienen", function() assert(m.setLimit, "setLimit fehlt") m.setLimit(77) end)
                local ok = true
                for i = 1, 200 do ok = pcall(m.setLimit, 78) if not ok then break end sleep(0.05) end
                check("herabgestuft", function() assert(not ok, "gemerkte Methode geht noch") end)
                m = peripheral.find("power_meter")
                check("nur lesen", function() assert(m.getLimit() >= 77 and not m.setLimit and not m.resetTotal, "Methoden") end)
                check("speicher", function()
                  assert(fs.exists("/" .. peripheral.find("network_storage").getMountPath()), "nicht eingehängt")
                  assert(not pcall(function() local f = fs.open("/" .. peripheral.find("network_storage").getMountPath() .. "/x.txt", "w") f.write("x") f.close() end), "beschreibbar")
                end)
                """);
        for (int x = 2; x <= 4; x++) NetTests.conduit(h, new BlockPos(x, 1, 1), RED);
        h.setBlock(new BlockPos(4, 1, 2), ModBlocks.POWER_METER.get());
        h.setBlock(nas, ModBlocks.NETWORK_STORAGE.get());
        SecurityBlockEntity lock = lock(h, new BlockPos(3, 1, 2), me);
        lock.put(other, SecurityLevel.USE);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        PlayerRef guest = PlayerRef.of(p);
        h.runAfterDelay(5, () -> {
            PortTests.be(h, nas, NetDeviceBlockEntity.class).energy.set(NetDeviceBlockEntity.CAPACITY);
            his.getComputer().turnOn();
            lock.setOthers(SecurityLevel.LISTEN);
            open(mine, p);
            h.assertTrue(!mine.unit().isViewer(p), "Hören: kommt an den Computer");
            h.assertTrue(Security.hears(h.getLevel(), List.of(lock), h.absolutePos(new BlockPos(7, 1, 7)), guest), "Hören: empfängt nicht");
            lock.setOthers(SecurityLevel.BLOCKED);
            h.assertTrue(!Security.hears(h.getLevel(), List.of(lock), h.absolutePos(new BlockPos(7, 1, 7)), guest), "Gesperrt: empfängt noch");
            h.assertTrue(Security.hears(h.getLevel(), List.of(lock), h.absolutePos(new BlockPos(4, 1, 2)), PlayerRef.NONE), "Gerät im eigenen Netz empfängt nicht");
            lock.put(guest, SecurityLevel.VIEW);
            open(mine, p);
            h.assertTrue(mine.unit().isViewer(p) && Security.maySee(p, h.absolutePos(PC)) && !Security.allowed(p, h.absolutePos(PC)), "Ansehen");
            h.assertTrue(!mine.getComputer().isOn(), "Zuschauer hat den Computer eingeschaltet");
            lock.put(guest, SecurityLevel.LISTEN);
            h.assertTrue(!mine.unit().isViewer(p), "Herabgestuft, sieht aber noch zu");
            h.getLevel().getServer().getPlayerList().remove(p);
        });
        boolean[] down = {false};
        h.succeedWhen(() -> {
            var meter = (de.marcel1853.crazypc.station.PowerMeter) h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(4, 1, 2)));
            if (!down[0] && meter.saveWithoutMetadata(h.getLevel().registryAccess()).toString().contains("77")) {
                down[0] = true;
                lock.put(other, SecurityLevel.VIEW);
            }
            NetTests.passed(h, 9888, his.getComputer().terminal);
        });
    }

    /** Sicherheitsblöcke aus 0.0.3: erlaubt = Bedienen, gesperrt = Gesperrt, alle anderen durften Sendungen hören. */
    static void alterBlock(GameTestHelper h) {
        PlayerRef friend = someone("Freund"), other = someone("Fremder"), third = someone("Dritter");
        SecurityBlockEntity be = lock(h, LOCK, someone("Ich"));
        be.put(friend, SecurityLevel.VIEW);
        be.put(other, SecurityLevel.VIEW);
        BlockPos p = h.absolutePos(LOCK);
        String at = p.getX() + " " + p.getY() + " " + p.getZ();
        h.runAfterDelay(3, () -> {
            h.assertTrue(be.level(friend.id()) == SecurityLevel.VIEW && be.level(third.id()) == SecurityLevel.BLOCKED, "neu");
            NetTests.run(h, "data remove block " + at + " Players[0].level");
            NetTests.run(h, "data remove block " + at + " Others");
            h.assertTrue(be.level(friend.id()) == SecurityLevel.BLOCKED && be.level(other.id()) == SecurityLevel.VIEW && be.level(third.id()) == SecurityLevel.LISTEN, "alt, gesperrt");
            be.put(friend, SecurityLevel.USE);
            NetTests.run(h, "data remove block " + at + " Players[0].level");
            h.assertTrue(be.level(friend.id()) == SecurityLevel.USE, "alt, erlaubt");
            h.succeed();
        });
    }

    private static boolean arm(GameTestHelper h, BlockPos cable, net.minecraft.core.Direction d) {
        BlockPos p = h.absolutePos(cable);
        var arms = de.marcel1853.crazypc.conduit.ConduitBlock.arms(h.getLevel(), p);
        return arms != null && (arms.masks()[0] & 1 << d.ordinal()) != 0;
    }

    /** Wer in einem offenen Computer sitzt, fliegt hinaus, sobald ein Kabel zum geschützten Netz führt. */
    static void rauswurf(GameTestHelper h) {
        PlayerRef me = someone("Ich");
        ComputerBlockEntity pc = owned(h, PC, 9883, me);
        lock(h, LOCK, me);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(PC.south())));   // nah genug, sonst schließt sich das Fenster von selbst
        h.runAfterDelay(3, () -> {
            open(pc, p);
            h.assertTrue(pc.unit().isViewer(p), "Ohne Kabel darf jeder");
            NetTests.conduit(h, new BlockPos(2, 1, 1), RED);
            h.assertTrue(!Security.allowed(p, h.absolutePos(PC)), "Eingaben gelten noch");
            h.runAfterDelay(2, () -> {
                h.assertTrue(!pc.unit().isViewer(p), "Sitzt noch am Computer");
                h.getLevel().getServer().getPlayerList().remove(p);
                h.succeed();
            });
        });
    }

    /** Ein fertiges fremdes Netz mit älterem Sicherheitsblock wird angeschlossen: Es übernimmt nichts. */
    static void uebernahme(GameTestHelper h) {
        PlayerRef me = someone("Ich"), other = someone("Fremder");
        BlockPos hisPos = new BlockPos(6, 1, 1), storage = new BlockPos(2, 1, 2);
        ComputerBlockEntity his = owned(h, hisPos, 9884, other), mine = owned(h, PC, 9885, me);
        NetTests.conduit(h, new BlockPos(5, 1, 1), RED);
        lock(h, new BlockPos(5, 1, 2), other);
        h.runAfterDelay(5, () -> {
            for (int x = 2; x <= 3; x++) NetTests.conduit(h, new BlockPos(x, 1, 1), RED);
            h.setBlock(storage, ModBlocks.POWER_METER.get());
            lock(h, new BlockPos(3, 1, 2), me);
        });
        h.runAfterDelay(10, () -> {
            h.assertTrue(sees(mine, "power_meter") && !sees(his, "power_meter"), "vor dem Verbinden");
            NetTests.conduit(h, new BlockPos(4, 1, 1), RED);
            h.assertTrue(!sees(his, "power_meter") && !linked(his, mine) && !linked(mine, his), "Fremdes Netz sieht hinein");
            h.assertTrue(!may(h, PC, other) && !may(h, storage, other) && may(h, PC, me), "Fremder hat übernommen");
            h.setBlock(new BlockPos(4, 1, 1), net.minecraft.world.level.block.Blocks.AIR);
            h.assertTrue(sees(mine, "power_meter") && may(h, storage, me), "nach dem Trennen");
            h.succeed();
        });
    }

    /** Fremdes Rack an der eigenen Serverwand; Besitzer bleibt gespeichert; ein Freund bringt niemanden über seine Brücke mit. */
    static void schleichwege(GameTestHelper h) {
        PlayerRef me = someone("Ich"), friend = someone("Freund"), other = someone("Fremder");
        BlockPos a = new BlockPos(1, 1, 1), b = new BlockPos(1, 2, 1);
        TestRig.power(h, a);
        for (BlockPos p : new BlockPos[]{a, b}) {
            h.setBlock(p, ModBlocks.SERVER_RACK.get());
            PortTests.be(h, p, de.marcel1853.crazypc.block.ServerRackBlockEntity.class).insert(0, new ItemStack(de.marcel1853.crazypc.core.init.ModItems.SERVER_BLADE.get()));
        }
        PortTests.be(h, a, de.marcel1853.crazypc.block.ServerRackBlockEntity.class).setNetOwner(me);
        PortTests.be(h, b, de.marcel1853.crazypc.block.ServerRackBlockEntity.class).setNetOwner(other);
        NetTests.conduit(h, new BlockPos(2, 1, 1), RED);
        SecurityBlockEntity lock = lock(h, LOCK, me);
        // Brücke im geschützten Netz, Gegenstück beim Freund, daran der Computer eines Fremden
        NetTests.conduit(h, new BlockPos(3, 1, 2), RED);
        bridge(h, new BlockPos(3, 1, 3), me, 7551);
        bridge(h, new BlockPos(6, 1, 6), friend, 7551);
        NetTests.conduit(h, new BlockPos(5, 1, 6), RED);
        ComputerBlockEntity far = owned(h, new BlockPos(4, 1, 6), 9886, other);
        lock.put(friend, true);
        h.runAfterDelay(10, () -> {
            var ca = PortTests.be(h, a, de.marcel1853.crazypc.block.ServerRackBlockEntity.class).unit(0).getComputer();
            var cb = PortTests.be(h, b, de.marcel1853.crazypc.block.ServerRackBlockEntity.class).unit(0).getComputer();
            ca.scanPeripherals(false);
            cb.scanPeripherals(false);
            h.assertTrue(cb.getPeripherals().isEmpty() && !cb.network().computers().contains(ca) && !ca.network().computers().contains(cb), "Fremdes Rack: " + cb.getPeripherals().keySet());
            h.assertTrue(ca.getPeripherals().values().stream().anyMatch(p -> p.getPeripheralType().equals("security_block")), "Eigenes Rack sieht nichts");
            h.assertTrue(!sees(far, "security_block"), "Fremder kommt über die Brücke des Freundes");
            far.setNetOwner(friend);
            h.assertTrue(sees(far, "security_block"), "Freund kommt nicht über seine Brücke");
            h.assertTrue(far.saveWithoutMetadata(h.getLevel().registryAccess()).toString().contains("Freund"), "Besitzer nicht gespeichert");
            h.succeed();
        });
    }

    /** Der Block regelt, wer sich über Funk verbindet, sperrt aber nichts auf der anderen Seite. */
    static void funk(GameTestHelper h) {
        PlayerRef me = someone("Ich"), other = someone("Fremder");
        BlockPos far = new BlockPos(5, 1, 5);
        TestRig.computer(h, PC, 9864);
        TestRig.computer(h, far, 9865);
        NetTests.conduit(h, new BlockPos(2, 1, 1), RED);
        NetTests.conduit(h, new BlockPos(2, 1, 2), RED);
        SecurityBlockEntity be = lock(h, LOCK, me);
        bridge(h, new BlockPos(2, 1, 3), me, 7442);
        NetTests.conduit(h, new BlockPos(5, 1, 4), RED);
        bridge(h, new BlockPos(5, 1, 3), other, 7442);
        h.runAfterDelay(3, () -> {
            h.assertTrue(WiredNetworks.view(h.getLevel(), h.absolutePos(PC), null).computers().size() <= 1, "Fremder über Funk im Netz");
            be.put(other, true);
            var seen = WiredNetworks.view(h.getLevel(), h.absolutePos(PC), null).computers();
            h.assertTrue(seen.stream().anyMatch(c -> c.host.getBlockPos().equals(h.absolutePos(far))), "Erlaubter Spieler koppelt nicht");
            h.assertTrue(may(h, far, someone("Dritter")), "Sicherheitsblock sperrt über Funk ein fremdes Netz");
            h.assertTrue(!may(h, PC, someone("Dritter")), "Eigenes Netz offen");
            h.succeed();
        });
    }
}
