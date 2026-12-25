package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.print.Printer;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.station.StationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Spieltests: Gerätefenster aus dem Baukasten und farbige Druckertinte. */
final class PanelTests {
    private PanelTests() {
    }

    private static final BlockPos AT = new BlockPos(2, 1, 2);
    private static final PlayerRef OTHER = new PlayerRef(new UUID(8, 8), "Fremder");

    private static DevicePanel.Row row(ServerPlayer p, DevicePanel d, String label) {
        return ((DeviceMenu) p.containerMenu).build(d).stream().filter(r -> r.label().equals(label)).findFirst().orElseThrow(() -> new IllegalStateException("Zeile fehlt: " + label));
    }

    private static void act(ServerPlayer p, DevicePanel d, String label, String value) {
        DevicePanel.Action.apply(p, new DevicePanel.Action(row(p, d, label).id(), value));
    }

    private static DevicePanel open(GameTestHelper h, ServerPlayer p, int x, Block block) {
        BlockPos at = AT.east(x);
        p.closeContainer();
        h.setBlock(at, block.defaultBlockState().setValue(StationBlock.FACING, Direction.NORTH));
        ((StationBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(at))).setOwner(PlayerRef.of(p));
        h.useBlock(at, p);
        h.assertTrue(p.containerMenu instanceof DeviceMenu, "Kein Fenster: " + block);
        return (DevicePanel) h.getLevel().getBlockEntity(h.absolutePos(at));
    }

    /** Alle vier Geräte öffnen ein Fenster; einstellen darf nur der Besitzer, Unsinn wird verworfen. */
    static void fenster(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        Vec3 at = h.absoluteVec(new Vec3(4, 1, 1));
        p.setPos(at.x, at.y, at.z);
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.getLevel().getServer().getPlayerList().remove(p);   // siehe DoorTests.build
        DevicePanel chat = open(h, p, 0, ModBlocks.CHAT_STATION.get());
        act(p, chat, "Name im Chat", "Butler");
        act(p, chat, "Geheimzeichen", "!");
        act(p, chat, "Testnachricht senden", "");
        h.assertTrue(row(p, chat, "Name im Chat").value().equals("Butler") && row(p, chat, "Geheimzeichen").value().equals("!"), "Chat-Gerät nicht eingestellt");
        ((StationBlockEntity) chat).setOwner(OTHER);
        act(p, chat, "Name im Chat", "Troll");
        h.assertTrue(row(p, chat, "Name im Chat").value().equals("Butler") && row(p, chat, "Name im Chat").locked(), "Fremder stellt um");
        h.assertTrue(!row(p, chat, "Geheimzeichen").value().contains("!"), "Fremder sieht das Geheimzeichen");

        DevicePanel sensor = open(h, p, 1, ModBlocks.SENSOR_STATION.get());
        String before = row(p, sensor, "Umkreis für Spieler").value();
        act(p, sensor, "Umkreis für Spieler", "-1");
        String after = row(p, sensor, "Umkreis für Spieler").value();
        act(p, sensor, "Umkreis für Spieler", "abc");
        act(p, sensor, "Umkreis für Spieler", "-999");
        h.assertTrue(!before.equals(after) && row(p, sensor, "Umkreis für Spieler").value().equals("1 m"), before + " / " + after);

        DevicePanel meter = open(h, p, 2, ModBlocks.POWER_METER.get());
        act(p, meter, "Grenze in FE/t", "500");
        act(p, meter, "Grenze in FE/t", "viel");
        act(p, meter, "Strom durchlassen", "");
        h.assertTrue(row(p, meter, "Grenze in FE/t").value().equals("500") && !row(p, meter, "Strom durchlassen").on(), "Stromzähler nicht eingestellt");
        act(p, meter, "Grenze in FE/t", "");
        h.assertTrue(row(p, meter, "Grenze in FE/t").value().isEmpty(), "Grenze bleibt");

        DevicePanel acc = open(h, p, 3, ModBlocks.ACCELERATOR.get());
        ((StationBlockEntity) acc).setOwner(OTHER);   // Ausprobieren darf jeder
        act(p, acc, "Text", "Geheime Größe");
        act(p, acc, "Schlüssel", "abc");
        act(p, acc, "Verschlüsseln", "");
        String secret = row(p, acc, "Ergebnis").value();
        h.assertTrue(!secret.isEmpty() && !secret.contains("Geheime"), "Nicht verschlüsselt: " + secret);
        act(p, acc, "Text", secret);
        h.runAfterDelay(15, () -> {
            act(p, acc, "Entschlüsseln", "");
            h.assertTrue(row(p, acc, "Ergebnis").value().equals("Geheime Größe"), "Entschlüsselt: " + row(p, acc, "Ergebnis").value());
            h.succeed();
        });
    }

    /** Fehlt eine Farbe, wartet der Druck; Gelb und Blau ergeben Hellgrün. */
    static void farben(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, AT, 9930);
        TestRig.power(h, AT);
        h.setBlock(AT.east(), ModBlocks.PRINTER.get().defaultBlockState().setValue(StationBlock.FACING, Direction.NORTH));
        Printer d = de.marcel1853.crazypc.gametest.PortTests.be(h, AT.east(), Printer.class);
        d.box.setItem(Printer.PAPER, new ItemStack(Items.PAPER, 4));
        d.box.setItem(Printer.INK, new ItemStack(Items.INK_SAC));
        TestRig.script(h, 9930, """
                sleep(1)
                local d = peripheral.find("printer")
                check("nur Schwarz", function() assert(d.getInk(colors.black) == 8 and d.getInk().black == 8 and d.getInk(colors.yellow) == 0, tostring(d.getInk(colors.black))) end)
                check("fehlt", function()
                  d.printImage({"55", "55"}) sleep(1)
                  local s, farbe = d.getState() assert(s == "no_ink" and farbe, tostring(s) .. " " .. tostring(farbe)) assert(d.getPaper() == 4, "Papier verbraucht")
                end)
                local f = fs.open("stand.txt", "w") f.write("farbe") f.close()
                os.pullEvent("printed")
                check("gemischt", function()
                  assert(d.getPaper() == 3 and d.getInk(colors.black) == 8, "Papier oder Schwarz")
                  assert(d.getInk(colors.yellow) == 7 and d.getInk(colors.blue) == 7, "Gelb " .. d.getInk(colors.yellow) .. ", Blau " .. d.getInk(colors.blue))
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue("farbe".equals(TestRig.readFile(h, 9930, "stand.txt")), TestRig.screen(be.getComputer().terminal)))
                .thenExecute(() -> d.box.setItem(Printer.INK, new ItemStack(net.minecraft.world.item.DyeItem.byColor(DyeColor.YELLOW))))
                .thenIdle(10)
                .thenExecute(() -> d.box.setItem(Printer.INK, new ItemStack(net.minecraft.world.item.DyeItem.byColor(DyeColor.BLUE))));
        TestRig.succeedWhenScriptPassed(h, 9930, be);
    }
}
