package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.ComputerUnit;
import de.marcel1853.crazypc.block.ServerRackBlockEntity;
import de.marcel1853.crazypc.computer.Interfaces;
import de.marcel1853.crazypc.config.OsSettings.Style;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.item.InterfaceItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Oberflächen-Sticks: installieren, zusammenlegen, im Einschub behalten, alte Computer. */
final class InterfaceTests {
    private InterfaceTests() {
    }

    private static ItemStack stick(int n) {
        return new ItemStack(ModItems.INTERFACE_STICKS.get(n).get());
    }

    private static void use(GameTestHelper h, ServerPlayer p, ItemStack stack, BlockPos pos) {
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos abs = h.absolutePos(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.35, 0), Direction.NORTH, abs, false);   // oberster Einschub
        stack.getItem().onItemUseFirst(stack, new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
    }

    static void sticks(GameTestHelper h) {
        BlockPos pc = new BlockPos(1, 1, 1), rackPos = new BlockPos(3, 1, 1);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9116);
        be.unit().interfaces = 0;
        h.assertTrue(Interfaces.best(0, Style.SCHREIBTISCH) == Style.KLASSISCH, "Neu: nur klassisch");
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        ItemStack home = stick(0), command = stick(2);
        use(h, p, home, pc);
        h.assertTrue(be.unit().interfaces == Interfaces.HOME && home.getCount() == 1, "Startseite: " + be.unit().interfaces);
        h.assertTrue(Interfaces.best(be.unit().interfaces, Style.SCHREIBTISCH) == Style.STARTSEITE, "Höchste installierte fehlt");
        h.assertTrue(InterfaceItem.merge(home, command) && command.isEmpty() && InterfaceItem.mask(home) == (Interfaces.HOME | Interfaces.COMMAND), "Zusammenlegen");
        h.assertTrue(!InterfaceItem.merge(home, stick(0)), "Zusammenlegen ohne Gewinn verbraucht einen Stick");
        use(h, p, home, pc);
        h.assertTrue(be.unit().interfaces == (Interfaces.HOME | Interfaces.COMMAND), "Beide installiert: " + be.unit().interfaces);
        // App „Baupläne“: eigener Stick, neue und alte Computer haben sie nicht
        ItemStack plans = new ItemStack(ModItems.PLAN_STICK.get());
        h.assertTrue((be.unit().installed() & Interfaces.PLANS) == 0 && (Interfaces.ALL & Interfaces.PLANS) == 0, "Baupläne ohne Stick");
        use(h, p, plans, pc);
        h.assertTrue(be.unit().installed() == (Interfaces.HOME | Interfaces.COMMAND | Interfaces.PLANS) && plans.getCount() == 1, "Baupläne: " + be.unit().installed());
        h.assertTrue(Interfaces.best(Interfaces.PLANS, Style.SCHREIBTISCH) == Style.KLASSISCH, "Die App ist keine Oberfläche");
        h.assertTrue(InterfaceItem.merge(plans, stick(1)) && InterfaceItem.mask(plans) == (Interfaces.PLANS | Interfaces.DESK), "App und Oberfläche zusammenlegen");
        // Speichern und Laden; ein Computer von früher (ohne den Eintrag) behält alle
        var reg = h.getLevel().registryAccess();
        var tag = be.saveWithoutMetadata(reg);
        h.assertTrue(tag.getIntOr("Interfaces", -1) == be.unit().interfaces, "Nicht gespeichert");
        tag.remove("Interfaces");
        be.unit().load(TagValueInput.create(ProblemReporter.DISCARDING, reg, tag));
        h.assertTrue(be.unit().interfaces == Interfaces.ALL, "Alter Computer hat Oberflächen verloren");
        // Einschub behält sie beim Herausnehmen
        h.setBlock(rackPos, ModBlocks.SERVER_RACK.get());
        ServerRackBlockEntity rack = h.getBlockEntity(rackPos, ServerRackBlockEntity.class);
        rack.insert(0, new ItemStack(ModItems.SERVER_BLADE.get()));
        ComputerUnit u = rack.unit(0);
        h.assertTrue(u.interfaces == 0, "Neuer Einschub: " + u.interfaces);
        u.setComputerId(9117);
        use(h, p, stick(1), rackPos);
        h.assertTrue(u.interfaces == Interfaces.DESK, "Einschub: " + u.interfaces);
        rack.insert(1, rack.extract(0));
        h.assertTrue(rack.unit(1).interfaces == Interfaces.DESK, "Einschub hat sie verloren");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
}
