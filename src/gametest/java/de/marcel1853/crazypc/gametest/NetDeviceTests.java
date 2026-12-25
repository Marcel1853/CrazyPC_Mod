package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.ServerRackBlockEntity;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.netdev.NetConfig;
import de.marcel1853.crazypc.netdev.NetDevice;
import de.marcel1853.crazypc.netdev.NetDeviceBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/** Spieltests für Switch, Router, Funkbrücke und Netzwerkspeicher – als Block und im Server-Rack. */
final class NetDeviceTests {
    private NetDeviceTests() {
    }

    private static final int RED = DyeColor.RED.getId(), LIME = DyeColor.LIME.getId(), BLUE = DyeColor.BLUE.getId();
    private static final BlockPos A = new BlockPos(1, 1, 1), MID = new BlockPos(3, 1, 1), B = new BlockPos(5, 1, 1);

    /** Computer – rotes Kabel – Gerät – Limettenkabel (mit Lautsprecher) – Computer. */
    private static void line(GameTestHelper h, Block device, int id) {
        TestRig.computer(h, A, id);
        TestRig.computer(h, B, id + 1);
        NetTests.conduit(h, new BlockPos(2, 1, 1), RED);
        h.setBlock(MID, device);
        if (h.getLevel().getBlockEntity(h.absolutePos(MID)) instanceof NetDeviceBlockEntity be) be.energy.set(1000);
        if (h.getLevel().getBlockEntity(h.absolutePos(MID)) instanceof ServerRackBlockEntity r) r.energy.set(1000);
        NetTests.conduit(h, new BlockPos(4, 1, 1), LIME);
        h.setBlock(new BlockPos(4, 1, 2), ModBlocks.SPEAKER.get());
    }

    private static NetDevice device(GameTestHelper h, BlockPos pos) {
        return de.marcel1853.crazypc.gametest.PortTests.be(h, pos, NetDeviceBlockEntity.class).device();
    }

    private static void sees(GameTestHelper h, BlockPos from, int computers, boolean speaker, String when) {
        WiredNetworks.View v = WiredNetworks.view(h.getLevel(), h.absolutePos(from), null);
        long own = v.computers().stream().filter(c -> c.host.getBlockPos().equals(h.absolutePos(from))).count();   // ohne sich selbst
        h.assertTrue(v.computers().size() - own == computers, when + ": " + (v.computers().size() - own) + " Computer statt " + computers);
        boolean has = v.peripherals().keySet().stream().anyMatch(n -> n.startsWith("speaker_"));
        h.assertTrue(has == speaker, when + ": Lautsprecher " + (has ? "sichtbar" : "fehlt"));
    }

    static void schalter(GameTestHelper h) {
        line(h, ModBlocks.NETWORK_SWITCH.get(), 9801);
        h.runAfterDelay(2, () -> {
            NetDevice d = device(h, MID);
            sees(h, A, 1, true, "Switch an");
            sees(h, B, 1, true, "Switch an, Gegenrichtung");
            h.assertTrue(d.working(), "Switch arbeitet nicht");
            d.setConfig(d.config().withOn(RED, false));
            sees(h, A, 0, false, "Rot aus");
            h.assertTrue(!d.working(), "Switch arbeitet mit nur einer Farbe");
            d.setConfig(d.config().withOn(RED, true));
            sees(h, A, 1, true, "Rot wieder an");
            NetDeviceBlockEntity be = de.marcel1853.crazypc.gametest.PortTests.be(h, MID, NetDeviceBlockEntity.class);
            h.assertTrue(be.energy.getAmountAsInt() < 1000, "Switch verbraucht nichts");
            be.energy.set(0);
            h.runAfterDelay(2, () -> {
                sees(h, A, 0, false, "Switch ohne Strom");
                NetTests.conduit(h, new BlockPos(3, 2, 1), de.marcel1853.crazypc.conduit.ConduitTypes.POWER);   // Strom kommt über das Kabel
                h.setBlock(new BlockPos(3, 3, 1), ModBlocks.CREATIVE_ENERGY.get());
            });
            h.runAfterDelay(8, () -> {
                sees(h, A, 1, true, "Strom wieder da");
                h.setBlock(MID, Blocks.AIR);
                sees(h, A, 0, false, "Switch abgebaut");
                h.succeed();
            });
        });
    }

    static void router(GameTestHelper h) {
        line(h, ModBlocks.NETWORK_ROUTER.get(), 9803);
        h.runAfterDelay(2, () -> {
            NetDevice d = device(h, MID);
            sees(h, A, 0, false, "Neuer Router");
            d.setConfig(d.config().withSide(RED, 1).withSide(LIME, 2));
            sees(h, A, 1, false, "Nur Nachrichten");
            d.setConfig(d.config().withRule(WiredNetworks.DEVICES, true).withRule(WiredNetworks.MESSAGES, false));
            sees(h, A, 0, true, "Nur Geräte");
            sees(h, B, 0, true, "Eigene Seite");
            d.setConfig(d.config().withRule(WiredNetworks.DEVICES, false).withSide(LIME, 1));
            sees(h, A, 1, true, "Beide auf Seite A");
            h.succeed();
        });
    }

    static void bruecke(GameTestHelper h) {
        BlockPos b1 = new BlockPos(3, 1, 1), b2 = new BlockPos(3, 1, 5), pc2 = new BlockPos(5, 1, 5), extra = new BlockPos(7, 1, 7);
        TestRig.computer(h, A, 9805);
        TestRig.computer(h, pc2, 9806);
        NetTests.conduit(h, new BlockPos(2, 1, 1), RED);
        NetTests.conduit(h, new BlockPos(4, 1, 5), LIME);
        for (BlockPos p : List.of(b1, b2, extra)) TestRig.bridge(h, p);
        h.runAfterDelay(2, () -> {
            NetDevice one = device(h, b1), two = device(h, b2), three = device(h, extra);
            sees(h, A, 0, false, "Ohne Code");
            one.setConfig(one.config().withCode(7431));
            two.setConfig(two.config().withCode(7431));
            sees(h, A, 1, false, "Gekoppelt, je ein Kabel");
            sees(h, pc2, 1, false, "Gekoppelt, Gegenrichtung");
            h.assertTrue(one.distance() == 4, "Entfernung " + one.distance());
            three.setConfig(three.config().withCode(7431));
            sees(h, A, 0, false, "Code dreimal");
            h.assertTrue(one.distance() == -2, "Doppelter Code nicht gemeldet");
            h.setBlock(extra, Blocks.AIR);
            sees(h, A, 1, false, "Dritte Brücke weg");
            // Zweites Kabel an einer Seite: jetzt zählt die Farbe
            NetTests.conduit(h, new BlockPos(3, 1, 2), BLUE);
            sees(h, A, 0, false, "Rot und Limette passen nicht");
            h.succeed();
        });
    }

    /** Zwei Computer schreiben und lesen im selben Ordner; ohne Festplatte ist der Ordner weg oder leer. */
    static void speicher(GameTestHelper h) {
        ComputerBlockEntity a = TestRig.computer(h, A, 9807), b = TestRig.computer(h, B, 9808);
        TestRig.power(h, A);
        TestRig.power(h, B);
        for (int x = 2; x <= 4; x++) NetTests.conduit(h, new BlockPos(x, 1, 1), RED);
        BlockPos nas = new BlockPos(3, 1, 2);
        h.setBlock(nas, ModBlocks.NETWORK_STORAGE.get());
        NetDevice d = device(h, nas);
        de.marcel1853.crazypc.gametest.PortTests.be(h, nas, NetDeviceBlockEntity.class).energy.set(NetDeviceBlockEntity.CAPACITY);
        d.disks.setItem(0, TestRig.part(PartKind.SSD));
        d.disks.setItem(2, TestRig.part(PartKind.HDD));
        String find = """
                local nas
                for i = 1, 60 do
                  nas = peripheral.find("network_storage")
                  if nas then break end
                  sleep(0.1)
                end
                local dir = "/" .. nas.getMountPath()
                """;
        TestRig.script(h, 9807, find + """
                check("Kapazität", function() assert(nas.getCapacity() == 3 * 1024 * 1024, tostring(nas.getCapacity())) end)
                check("schreiben", function()
                  fs.makeDir(dir .. "/ordner")
                  local f = fs.open(dir .. "/ordner/gruss.txt", "w") f.write("hallo") f.close()
                  assert(fs.exists(dir .. "/ordner/gruss.txt"), "nicht da")
                  assert(nas.getFreeSpace() < nas.getCapacity(), "Platz unverändert")
                end)
                check("antwort", function()
                  for i = 1, 80 do if fs.exists(dir .. "/antwort.txt") then break end sleep(0.1) end
                  assert(fs.exists(dir .. "/antwort.txt"), "keine Antwort")
                  fs.delete(dir .. "/ordner")
                  assert(not fs.exists(dir .. "/ordner"), "nicht gelöscht")
                end)
                """);
        TestRig.script(h, 9808, find + """
                check("lesen", function()
                  local p = dir .. "/ordner/gruss.txt"
                  for i = 1, 80 do if fs.exists(p) and fs.getSize(p) > 0 then break end sleep(0.1) end
                  local f = fs.open(p, "r") local t = f.readAll() f.close()
                  assert(t == "hallo", tostring(t))
                  f = fs.open(dir .. "/antwort.txt", "w") f.write("da") f.close()
                end)
                """);
        h.runAfterDelay(3, () -> {
            a.getComputer().turnOn();
            b.getComputer().turnOn();
        });
        h.runAfterDelay(4, () -> h.succeedWhen(() -> {
            NetTests.passed(h, 9807, a.getComputer().terminal);
            NetTests.passed(h, 9808, b.getComputer().terminal);
            d.disks.clearContent();
            h.assertTrue(d.pool().list("").isEmpty() && d.pool().capacity() == 0, "Ordner ohne Platten nicht leer");
        }));
    }

    /** Im Rack: Switch verbindet die Kabel am Rack, Speicher ist für Einschübe ohne Kabel da, Funkbrücke auch. */
    static void rack(GameTestHelper h) {
        line(h, ModBlocks.SERVER_RACK.get(), 9809);
        ServerRackBlockEntity rack = de.marcel1853.crazypc.gametest.PortTests.be(h, MID, ServerRackBlockEntity.class);
        BlockPos far = new BlockPos(3, 1, 6), pc3 = new BlockPos(5, 1, 6);
        TestRig.bridge(h, far);
        NetTests.conduit(h, new BlockPos(4, 1, 6), BLUE);
        TestRig.computer(h, pc3, 9811);
        h.runAfterDelay(2, () -> {
            sees(h, A, 0, false, "Rack ohne Switch");
            h.assertTrue(rack.insert(0, new ItemStack(ModItems.NETWORK_SWITCH.get())), "Switch passt nicht");
            h.assertTrue(!rack.insert(0, new ItemStack(ModItems.NETWORK_ROUTER.get())), "Schacht doppelt belegt");
            sees(h, A, 1, true, "Switch im Rack");
            rack.energy.set(0);
            rack.device(0).tick();
            sees(h, A, 0, false, "Rack ohne Strom");
            rack.energy.set(1000);
            rack.device(0).tick();
            ItemStack nas = new ItemStack(ModItems.NETWORK_STORAGE.get());
            rack.insert(1, nas);
            rack.insert(2, NetTests.blade(9812));
            rack.device(1).disks.setItem(0, TestRig.part(PartKind.NVME));
            var blade = WiredNetworks.view(h.getLevel(), h.absolutePos(MID), rack.unit(2).getComputer());
            h.assertTrue(blade.peripherals().keySet().stream().anyMatch(n -> n.startsWith("nas_")), "Einschub sieht Speicher nicht");
            // Funkbrücke im Rack: der Einschub erreicht den fernen Computer und umgekehrt
            rack.insert(3, new ItemStack(ModItems.NETWORK_BRIDGE.get()));
            rack.device(3).setConfig(rack.device(3).config().withCode(7432));
            device(h, far).setConfig(device(h, far).config().withCode(7432));
            sees(h, MID, 3, true, "Einschub über Funk");   // A, B und der ferne Computer
            var remote = WiredNetworks.view(h.getLevel(), h.absolutePos(pc3), null);
            h.assertTrue(remote.computers().contains(rack.unit(2).getComputer()), "Ferner Computer sieht Einschub nicht");
            // Speichern und Laden behält alles
            ServerLevel level = h.getLevel();
            var tag = rack.saveWithoutMetadata(level.registryAccess());
            h.assertTrue(tag.toString().contains("7432"), "Code nicht gespeichert");
            ItemStack out = rack.extract(3);
            NetConfig c = out.get(ModComponents.NET_CONFIG.get());
            h.assertTrue(out.is(ModItems.NETWORK_BRIDGE.get()) && c != null && c.code() == 7432, "Einstellung am Item verloren");
            ItemStack disks = rack.extract(1);
            h.assertTrue(disks.has(DataComponents.CONTAINER), "Festplatte am Item verloren");
            h.assertTrue(rack.isFree(1) && rack.isFree(3), "Schacht nicht frei");
            h.succeed();
        });
    }

    /** Netzwerkspeicher braucht Strom, und der Computer kennt den Verbrauch aller Geräte im Netz. */
    static void strom(GameTestHelper h) {
        ComputerBlockEntity a = TestRig.computer(h, A, 9890);
        TestRig.power(h, A);
        for (int x = 2; x <= 5; x++) NetTests.conduit(h, new BlockPos(x, 1, 1), RED);
        BlockPos nas = new BlockPos(3, 1, 2), sw = new BlockPos(5, 1, 2);
        h.setBlock(nas, ModBlocks.NETWORK_STORAGE.get());
        h.setBlock(sw, ModBlocks.NETWORK_SWITCH.get());
        NetDeviceBlockEntity store = de.marcel1853.crazypc.gametest.PortTests.be(h, nas, NetDeviceBlockEntity.class);
        store.device().disks.setItem(0, TestRig.part(PartKind.SSD));
        store.device().disks.setItem(1, TestRig.part(PartKind.HDD));
        de.marcel1853.crazypc.gametest.PortTests.be(h, sw, NetDeviceBlockEntity.class).energy.set(NetDeviceBlockEntity.CAPACITY);
        h.assertTrue(store.device().usage() == 9, "Verbrauch: " + store.device().usage());
        h.assertTrue(!store.device().isPowered() && store.device().pool().capacity() == 0, "Speicher läuft ohne Strom");
        try {
            store.device().pool().write("a.txt", "x", false);
            h.fail("Schreiben ohne Strom");
        } catch (de.marcel1853.crazypc.lua.LuaError expected) {
            // so soll es sein
        }
        store.energy.set(NetDeviceBlockEntity.CAPACITY);
        TestRig.script(h, 9890, """
                check("verbrauch", function()
                  local by, sum
                  for i = 1, 60 do
                    by, sum = {}, 0
                    for _, d in ipairs(network.getEnergyDevices()) do by[d.type] = d sum = sum + d.usage end
                    if by.network_storage and by.network_storage.on and by.network_switch and by.network_switch.on and by.computer.usage > 0 then break end
                    sleep(0.1)
                  end
                  assert(by.network_storage.usage == 9, "Speicher " .. by.network_storage.usage)
                  assert(by.network_storage.name:match("^nas_%d+$"), by.network_storage.name)
                  assert(by.network_switch.usage == 5, "Switch " .. by.network_switch.usage)
                  assert(by.computer.on and by.computer.usage > 0, "Computer fehlt")
                  assert(network.getEnergyUsage() > 14, "Summe " .. network.getEnergyUsage())
                end)
                check("programm", function() shell.run("strom") end)
                """);
        h.runAfterDelay(3, () -> {
            int have = store.energy.getAmountAsInt();
            h.assertTrue(have < NetDeviceBlockEntity.CAPACITY && store.device().isPowered(), "Speicher verbraucht nichts");
            h.assertTrue(store.device().pool().capacity() == 3 * 1024 * 1024, "Platten fehlen mit Strom");
            a.getComputer().turnOn();
        });
        TestRig.succeedWhenScriptPassed(h, 9890, a);
    }

    /** Abbauen und wieder hinstellen: Einstellungen und Festplatten bleiben. */
    static void item(GameTestHelper h) {
        h.setBlock(MID, ModBlocks.NETWORK_STORAGE.get());
        device(h, MID).disks.setItem(1, TestRig.part(PartKind.HDD));
        String name = device(h, MID).networkName();
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(MID);
        List<ItemStack> drops = Block.getDrops(level.getBlockState(abs), level, abs, level.getBlockEntity(abs));
        h.assertTrue(drops.size() == 1, "Beute: " + drops);
        h.setBlock(MID, Blocks.AIR);
        h.setBlock(B, ModBlocks.NETWORK_STORAGE.get());
        NetDeviceBlockEntity again = de.marcel1853.crazypc.gametest.PortTests.be(h, B, NetDeviceBlockEntity.class);
        again.applyComponentsFromItemStack(drops.get(0));
        h.assertTrue(again.device().disks.getItem(1).is(ModItems.PARTS.get(PartKind.HDD).get()), "Festplatte weg");
        h.assertTrue(again.device().networkName().equals(name), "Name geändert: " + again.device().networkName());
        again.energy.set(NetDeviceBlockEntity.CAPACITY);
        again.device().tick();
        h.assertTrue(again.device().pool().capacity() > 0, "Speicher nicht bereit");
        h.succeed();
    }
}
