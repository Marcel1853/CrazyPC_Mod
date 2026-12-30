package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.network.FsNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.List;

/** Daten, die CrazyOS vom Server abfragt. */
final class OsTests {
    private OsTests() {
    }

    /** Die Geräteliste zeigt angeschlossene Geräte und merkt, wenn eines entfernt wird. */
    static void geraete(GameTestHelper h) {
        BlockPos pc = new BlockPos(3, 1, 3);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9796);
        TestRig.power(h, pc);
        h.setBlock(pc.east(), ModBlocks.SPEAKER.get());
        boolean[] seen = new boolean[1];
        h.onEachTick(() -> {
            if (!be.getComputer().isOn()) be.getComputer().turnOn();
        });
        h.succeedWhen(() -> {
            List<String> l = FsNetwork.devices(be.getComputer());
            boolean speaker = l.stream().anyMatch(s -> s.endsWith("|speaker"));
            if (!seen[0]) {
                h.assertTrue(speaker, "Lautsprecher fehlt: " + l);
                seen[0] = true;
                h.setBlock(pc.east(), net.minecraft.world.level.block.Blocks.AIR);
            }
            h.assertTrue(!speaker, "Lautsprecher noch da: " + l);
        });
    }

    /** Texte folgen der Sprache dessen, der den Computer öffnet: Meldung, Lua-Fehler (auch in Koroutinen) und Hilfe. */
    static void sprache(GameTestHelper h) {
        BlockPos pc = new BlockPos(3, 1, 3);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9797);
        be.getComputer().language = "en_us";
        TestRig.script(h, 9797, """
                assert(os.getLanguage() == "en", "Sprache: " .. os.getLanguage())
                assert(os.translate("Datei nicht gefunden: ") == "File not found: ", "translate")
                local ok, err = pcall(gpu.bind, "left")
                assert(not ok and not err:find("Kein"), "Fehler deutsch: " .. tostring(err))
                local co = coroutine.create(function() return os.getLanguage() end)
                local _, l = coroutine.resume(co)
                assert(l == "en", "Koroutine: " .. tostring(l))
                assert(select(2, pcall(require, "gibtesnicht")):find("not found"), "require")
                shell.run("help network")
                """);
        h.runAfterDelay(2, () -> {
            be.getComputer().turnOn();
            h.assertTrue(TestRig.screenContains(be.getComputer().terminal, "No power."), "Meldung nicht englisch: " + TestRig.screen(be.getComputer().terminal));
            be.getComputer().language = null;
            be.getComputer().turnOn();
            h.assertTrue(TestRig.screenContains(be.getComputer().terminal, "Kein Strom."), "Meldung nicht deutsch");
            be.getComputer().language = "en_us";
            TestRig.power(h, pc);
        });
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, 9797, be);
    }

    /** Wird der Computer bei offenem Fenster neu gesetzt, gilt das alte Fenster nicht mehr als verbunden. */
    static void neuGesetzt(GameTestHelper h) {
        BlockPos pc = new BlockPos(3, 1, 3), at = h.absolutePos(pc);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9798);
        var player = h.makeMockServerPlayerInLevel();
        player.setPos(net.minecraft.world.phys.Vec3.atCenterOf(at.above()));
        h.assertTrue(!FsNetwork.connected(player, be.unit(), at), "ohne Fenster verbunden");
        be.unit().addViewer(player);
        h.assertTrue(FsNetwork.connected(player, be.unit(), at), "offenes Fenster nicht verbunden");
        h.setBlock(pc, net.minecraft.world.level.block.Blocks.AIR);
        ComputerBlockEntity neu = TestRig.computer(h, pc, 9798);
        h.assertTrue(!FsNetwork.connected(player, neu.unit(), at), "altes Fenster gilt am neuen Computer weiter");
        h.assertTrue(!FsNetwork.connected(player, null, at), "ohne Computer verbunden");
        h.getLevel().getServer().getPlayerList().remove(player);
        h.succeed();
    }
}
