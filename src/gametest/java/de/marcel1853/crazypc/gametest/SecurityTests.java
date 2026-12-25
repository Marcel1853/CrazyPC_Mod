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
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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
                h.assertTrue(!may(h, PC, me) && may(h, PC, other), "Erlaubter zweiter Block zählt nicht mit");
                theirs.put(me, true);
                h.assertTrue(may(h, PC, me) && !may(h, PC, friend), "Beide erlauben: müsste gehen");
                h.succeed();
            });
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
