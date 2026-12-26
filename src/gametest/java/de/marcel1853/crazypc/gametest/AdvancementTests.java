package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.core.init.ModTriggers;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;

/** Spieltest: alle Erfolge laden, hängen an CrazyPC und werden durch Items und am Computer ausgelöst. */
final class AdvancementTests {
    private AdvancementTests() {
    }

    static void erfolge(GameTestHelper h) {
        List<AdvancementHolder> all = h.getLevel().getServer().getAdvancements().getAllAdvancements().stream()
                .filter(a -> a.id().getNamespace().equals(CrazyPC.MODID)).toList();
        h.assertTrue(all.size() == 33, "geladen: " + all.size());   // Anzahl aus tools/assets/gen_advancements.py
        for (AdvancementHolder a : all) {
            h.assertTrue(a.value().display().isPresent(), a.id() + " ohne Anzeige");
            h.assertTrue(a.id().getPath().equals("root") == a.value().parent().isEmpty(), a.id() + ": falscher Vorgänger");
        }

        BlockPos pc = new BlockPos(2, 1, 2);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9874);
        TestRig.power(h, pc);
        // Der Scheinspieler darf nur einen Tick da sein: An ihn lassen sich keine Pakete der Mod schicken
        withPlayer(h, p -> inventory(h, p));
        // Speichert ständig, wie der Editor im Terminal
        TestRig.writeFile(h, 9874, "startup.lua", "while true do local f = fs.open('spiel.lua', 'w') f.write('print(1)') f.close() sleep(0.05) end");
        h.runAfterDelay(5, () -> withPlayer(h, p -> {
            be.unit().addViewer(p);
            be.getComputer().turnOn();
            be.unit().tick(h.getLevel());
            h.assertTrue(done(h, p, "boot"), "Computer eingeschaltet, kein Erfolg");
        }));
        h.runAfterDelay(60, () -> {
            withPlayer(h, p -> {
                for (int i = 0; i < 200 && !done(h, p, "program"); i++) {
                    be.unit().addViewer(p);
                    be.unit().tick(h.getLevel());
                    java.util.concurrent.locks.LockSupport.parkNanos(2_000_000);
                }
                h.assertTrue(done(h, p, "program"), "Programm gespeichert, kein Erfolg");
            });
            withPlayer(h, p -> {
                be.getComputer().hddCrash();
                h.assertFalse(done(h, p, "crash"), "Absturz zählt auch von weit weg");
                p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(pc)).add(3, 0, 0));
                be.getComputer().hddCrash();
                h.assertTrue(done(h, p, "crash"), "Absturz daneben, kein Erfolg");
            });
            h.succeed();
        });
    }

    private static void inventory(GameTestHelper h, ServerPlayer p) {
        give(p, item("raw_tin"));
        h.assertTrue(done(h, p, "tin") && done(h, p, "root") && !done(h, p, "silver"), "Zinn");
        give(p, item("cpu_3"));
        h.assertFalse(done(h, p, "high_end"), "eine CPU reicht nicht");
        for (Item i : List.of(item("ram_3"), item("gpu_3"), item("nvme"))) give(p, i);
        h.assertTrue(done(h, p, "high_end"), "alle vier Teile");
        ModTriggers.saved(p, "leer.lua", " ");
        h.assertFalse(done(h, p, "program"), "leere Datei zählt");
        ModTriggers.saved(p, "tor.bp", "{}");
        h.assertTrue(done(h, p, "blueprint") && !done(h, p, "boot") && !done(h, p, "call"), "Blueprint");
    }

    /** Weit weg vom Computer, damit der ihm keinen Bildschirm schickt. */
    private static void withPlayer(GameTestHelper h, Consumer<ServerPlayer> test) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        try {
            Vec3 at = h.absoluteVec(new Vec3(3.5, 100, 3.5));
            p.setPos(at.x, at.y, at.z);
            test.accept(p);
        } finally {
            h.getLevel().getServer().getPlayerList().remove(p);
        }
    }

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, name));
    }

    private static void give(ServerPlayer p, Item item) {
        ItemStack s = new ItemStack(item);
        p.getInventory().add(s.copy());
        CriteriaTriggers.INVENTORY_CHANGED.trigger(p, p.getInventory(), s);
    }

    private static boolean done(GameTestHelper h, ServerPlayer p, String name) {
        AdvancementHolder a = h.getLevel().getServer().getAdvancements().get(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, name));
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }
}
