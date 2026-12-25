package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.ServerConsoleBlockEntity;
import de.marcel1853.crazypc.block.ServerList;
import de.marcel1853.crazypc.block.ServerRackBlockEntity;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.conduit.ConduitGeometry;
import de.marcel1853.crazypc.conduit.ConduitItem;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.core.init.ModBlocks;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Spieltests: Server-Konsolen reichen das Netz weiter und brauchen Strom; mittlere Maustaste auf Kabel. */
final class ConsoleTests {
    private ConsoleTests() {
    }

    private static final int RED = 14, BLUE = 11;

    private static List<Computer> seen(GameTestHelper h, BlockPos console) {
        return ServerList.computers(h.getLevel(), h.absolutePos(console));
    }

    /** Holo-Steuertisch neben der Konsole, Rack direkt an der Konsole, Kabelfarben gehen getrennt hindurch. */
    static void weiterleiten(GameTestHelper h) {
        BlockPos holo = new BlockPos(2, 1, 3), konsole = new BlockPos(3, 1, 3), rack = new BlockPos(4, 1, 3);
        BlockPos rot1 = new BlockPos(1, 1, 1), rot2 = new BlockPos(5, 1, 5), blau = new BlockPos(1, 1, 5);
        h.setBlock(rack, ModBlocks.SERVER_RACK.get());
        ServerRackBlockEntity r = de.marcel1853.crazypc.gametest.PortTests.be(h, rack, ServerRackBlockEntity.class);
        r.insert(0, NetTests.blade(9791));
        h.setBlock(konsole, ModBlocks.SERVER_CONSOLE.get());
        h.setBlock(holo, ModBlocks.HOLO_CONSOLE.get());
        TestRig.power(h, konsole);
        TestRig.power(h, holo);
        // Rot an der Nordseite des Steuertischs und an der Südseite der Konsole, Blau an der Südseite des Steuertischs
        Computer a = TestRig.computer(h, rot1, 9792).unit().getComputer();
        NetTests.conduit(h, new BlockPos(2, 1, 1), RED);
        NetTests.conduit(h, new BlockPos(2, 1, 2), RED);
        Computer b = TestRig.computer(h, rot2, 9793).unit().getComputer();
        NetTests.conduit(h, new BlockPos(3, 1, 4), RED);
        NetTests.conduit(h, new BlockPos(3, 1, 5), RED);
        NetTests.conduit(h, new BlockPos(4, 1, 5), RED);
        Computer c = TestRig.computer(h, blau, 9794).unit().getComputer();
        NetTests.conduit(h, new BlockPos(2, 1, 4), BLUE);
        NetTests.conduit(h, new BlockPos(2, 1, 5), BLUE);
        h.succeedWhen(() -> {
            Computer blade = r.unit(0).getComputer();
            h.assertTrue(seen(h, holo).containsAll(List.of(blade, a, b, c)), "Steuertisch sieht nicht alle: " + seen(h, holo).size());
            h.assertTrue(seen(h, konsole).containsAll(List.of(blade, a, b, c)), "Konsole sieht nicht alle: " + seen(h, konsole).size());
            var fromA = WiredNetworks.view(h.getLevel(), h.absolutePos(rot1), a);
            h.assertTrue(fromA.computers().contains(b) && fromA.computers().contains(blade), "Rot geht nicht durch die Konsolen");
            h.assertTrue(!fromA.computers().contains(c), "Rot und Blau sind vermischt");
            h.assertTrue(fromA.peripherals().keySet().stream().filter(n -> n.startsWith("server_console")).count() == 2, "Konsolen fehlen im Netz");
            var fromBlade = WiredNetworks.view(h.getLevel(), h.absolutePos(rack), blade);
            h.assertTrue(fromBlade.computers().containsAll(List.of(a, b, c)), "Rack neben der Konsole sieht das Netz nicht");
        });
    }

    /** Ohne Strom keine Liste, das Netz läuft trotzdem durch; mit Strom 10 bzw. 30 FE/t + 1 je Server. */
    static void strom(GameTestHelper h) {
        BlockPos konsole = new BlockPos(3, 1, 3), holo = new BlockPos(3, 1, 4), west = new BlockPos(2, 1, 3), ost = new BlockPos(4, 1, 3);
        Computer a = TestRig.computer(h, west, 9796).unit().getComputer();
        Computer b = TestRig.computer(h, ost, 9797).unit().getComputer();
        h.setBlock(konsole, ModBlocks.SERVER_CONSOLE.get());
        h.setBlock(holo, ModBlocks.HOLO_CONSOLE.get());
        ServerConsoleBlockEntity k = de.marcel1853.crazypc.gametest.PortTests.be(h, konsole, ServerConsoleBlockEntity.class);
        ServerConsoleBlockEntity t = de.marcel1853.crazypc.gametest.PortTests.be(h, holo, ServerConsoleBlockEntity.class);
        h.runAfterDelay(45, () -> {
            h.assertTrue(!k.isPowered() && seen(h, konsole).isEmpty(), "Konsole arbeitet ohne Strom");
            h.assertTrue(WiredNetworks.view(h.getLevel(), h.absolutePos(west), a).computers().contains(b), "Netz ohne Strom unterbrochen");
            h.assertTrue(k.usage() == 12 && t.usage() == 32, "Verbrauch: " + k.usage() + " und " + t.usage());
            k.energy.set(12 * 25);
        });
        h.runAfterDelay(50, () -> h.assertTrue(k.isPowered() && seen(h, konsole).size() == 2, "Konsole läuft mit Strom nicht"));
        h.runAfterDelay(80, () -> {
            h.assertTrue(!k.isPowered() && k.energy.getAmountAsInt() == 0, "Vorrat nicht verbraucht: " + k.energy.getAmountAsInt());
            h.succeed();
        });
    }

    /** Mittlere Maustaste liefert genau die Leitung, auf die man zielt. */
    static void kabelAufnehmen(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 1, 3);
        int[] types = {ConduitTypes.WATER, ConduitTypes.POWER, 5, RED};
        NetTests.conduit(h, pos, types);
        BlockPos abs = h.absolutePos(pos);
        var state = h.getLevel().getBlockState(abs);
        Player p = h.makeMockPlayer(GameType.CREATIVE);
        for (int t : types) {
            float[] at = ConduitGeometry.point(ConduitGeometry.fixedSlot(t));
            // 16.0: Die Testwelt liegt weit draußen, dort ist float zu ungenau
            Vec3 target = new Vec3(abs.getX() + at[0] / 16.0, abs.getY() + at[1] / 16.0, abs.getZ() + at[2] / 16.0);
            // Von der Seite schauen, auf der die Leitung liegt, damit keine andere davor ist
            Vec3 mid = Vec3.atCenterOf(abs);
            Vec3 eye = target.add(target.subtract(mid).normalize().scale(2));
            p.setPos(eye.x, eye.y - p.getEyeHeight(), eye.z);
            p.lookAt(EntityAnchorArgument.Anchor.EYES, target);
            ItemStack got = state.getCloneItemStack(new net.minecraft.world.phys.BlockHitResult(target, net.minecraft.core.Direction.UP, abs, false), h.getLevel(), abs, p);
            h.assertTrue(got.getItem() instanceof ConduitItem i && i.type == t, "Leitung " + t + " angezielt, bekommen: " + got);
        }
        h.succeed();
    }
}
