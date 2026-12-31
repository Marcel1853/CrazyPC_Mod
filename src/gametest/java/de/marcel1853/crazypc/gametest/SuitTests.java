package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.PowerCellBlockEntity;
import de.marcel1853.crazypc.client.os.LuaLibrary;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.computer.ProgramMedia;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.core.init.ModResources;
import de.marcel1853.crazypc.suit.Suit;
import de.marcel1853.crazypc.suit.SuitCharger;
import de.marcel1853.crazypc.suit.SuitDrive;
import de.marcel1853.crazypc.suit.SuitPayloads;
import de.marcel1853.crazypc.suit.SuitPower;
import de.marcel1853.crazypc.suit.SuitSession;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Spieltests: Technik-Rüstung, ihr Akku, die Ladestation und der Umbau zum Bildschirmhelm. */
final class SuitTests {
    private SuitTests() {
    }

    private static final BlockPos P = new BlockPos(2, 1, 2);

    static void wear(ServerPlayer p, int charge) {
        ItemStack chest = new ItemStack(ModItems.SUIT_CHESTPLATE.get());
        Suit.set(chest, charge);
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.VISOR_HELMET.get()));
        p.setItemSlot(EquipmentSlot.CHEST, chest);
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SUIT_LEGGINGS.get()));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SUIT_BOOTS.get()));
    }

    /** Anteil des Sturzschadens, der übrig bleibt. Der Testspieler selbst ist unverwundbar, deshalb direkt über das Ereignis. */
    private static float fall(ServerPlayer p, double blocks) {
        return NeoForge.EVENT_BUS.post(new LivingFallEvent(p, (float) blocks, 1)).getDamageMultiplier();
    }

    /** Schutz mit und ohne Strom, weiche Landung, Visier. */
    static void ruestung(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 2.5));
        p.setPos(at.x, at.y, at.z);
        try {
            h.assertTrue(Suit.worn(p) == 0 && !Suit.powered(p), "ohne Rüstung zählt etwas");
            wear(p, 100_000);
            SuitPower.update(p);
            // Die Werte der Teile selbst rechnet Minecraft erst im nächsten Tick dazu, hier zählt der Bonus
            double armor = p.getAttribute(Attributes.ARMOR).getModifiers().stream().filter(m -> m.id().getPath().equals("suit")).mapToDouble(m -> m.amount()).sum();
            h.assertTrue(Suit.worn(p) == 4 && armor == 8 && p.getAttributeValue(Attributes.ARMOR_TOUGHNESS) == 16, "Bonus mit Strom: " + armor);

            float hurt = fall(p, 23);
            int left = Suit.get(p.getItemBySlot(EquipmentSlot.CHEST));
            h.assertTrue(hurt == 0 && left == 100_000 - 20 * Suit.FALL_USE, "weiche Landung: Schaden " + hurt + ", Akku " + left);

            SuitPower.toggleVisor(p);
            h.assertTrue(Suit.open(p.getItemBySlot(EquipmentSlot.HEAD)), "Visier bleibt zu");
            SuitPower.toggleVisor(p);
            h.assertTrue(!Suit.open(p.getItemBySlot(EquipmentSlot.HEAD)), "Visier bleibt offen");

            Suit.set(p.getItemBySlot(EquipmentSlot.CHEST), 0);
            SuitPower.update(p);
            h.assertTrue(p.getAttributeValue(Attributes.ARMOR_TOUGHNESS) == 0, "Bonus trotz leerem Akku");
            h.assertTrue(fall(p, 10) == 1, "weiche Landung ohne Strom");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    /** Die Ladestation lädt über ein Stromnetz, was darauf steht. */
    static void ladestation(GameTestHelper h) {
        h.setBlock(P, ModBlocks.SUIT_CHARGER.get());
        ConduitTests.line(h, P.east(), ConduitTypes.POWER);
        h.setBlock(P.east(2), ModBlocks.POWER_CELL.get());
        PowerCellBlockEntity cell = de.marcel1853.crazypc.gametest.PortTests.be(h, P.east(2), PowerCellBlockEntity.class);
        cell.energy.set(500_000);
        SuitCharger pad = de.marcel1853.crazypc.gametest.PortTests.be(h, P, SuitCharger.class);
        ArmorStand stand = h.spawn(EntityType.ARMOR_STAND, P);
        stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SUIT_CHESTPLATE.get()));
        h.succeedWhen(() -> {
            int charge = Suit.get(stand.getItemBySlot(EquipmentSlot.CHEST));
            h.assertTrue(charge >= 100_000, "geladen: " + charge + ", Station: " + pad.energy.getAmountAsInt());
        });
    }

    /** Visierhelm und Bildschirm ergeben den Bildschirmhelm; der Name bleibt. Das Gleiche gilt für Netherit-Teile. */
    static void umbau(GameTestHelper h) {
        ItemStack helmet = new ItemStack(ModItems.VISOR_HELMET.get());
        helmet.set(DataComponents.CUSTOM_NAME, Component.literal("Test"));
        CraftingInput in = CraftingInput.of(2, 1, List.of(helmet, new ItemStack(ModResources.MATERIALS.get("helmet_screen").get())));
        var found = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, h.getLevel());
        h.assertTrue(found.isPresent(), "Rezept fehlt");
        ItemStack out = found.get().value().assemble(in, h.getLevel().registryAccess());
        h.assertTrue(out.is(ModItems.SCREEN_HELMET.get()) && out.getHoverName().getString().equals("Test"), "Umbau verliert etwas: " + out);
        // Netherit-Teil aufwerten: Die Abnutzung verschwindet, denn die Rüstung geht nicht kaputt
        ItemStack old = new ItemStack(Items.NETHERITE_BOOTS), plate = new ItemStack(ModResources.MATERIALS.get("armor_plate").get());
        old.set(DataComponents.CUSTOM_NAME, Component.literal("Alt"));
        old.setDamageValue(50);
        ItemStack parts = new ItemStack(ModResources.MATERIALS.get("small_parts").get());
        CraftingInput boots = CraftingInput.of(3, 3, List.of(old, plate, plate, plate, plate, new ItemStack(ModResources.MATERIALS.get("circuit_board_1").get()), new ItemStack(Items.PISTON), parts, parts));
        var second = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, boots, h.getLevel());
        h.assertTrue(second.isPresent(), "Rezept der Stiefel fehlt");
        ItemStack made = second.get().value().assemble(boots, h.getLevel().registryAccess());
        h.assertTrue(made.is(ModItems.SUIT_BOOTS.get()) && !made.isDamageableItem() && made.getDamageValue() == 0 && made.getHoverName().getString().equals("Alt"), "Aufwertung: " + made);
        // Titan steht über Diamant: erst die Diamantspitzhacke baut es ab
        var ore = ModResources.TITANIUM_ORE.get().defaultBlockState();
        h.assertTrue(new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(ore) && !new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(ore), "falsches Werkzeug für Titan");
        h.assertTrue(ore.getDestroySpeed(h.getLevel(), h.absolutePos(P)) == Blocks.DIAMOND_ORE.defaultBlockState().getDestroySpeed(h.getLevel(), h.absolutePos(P)), "Titan anders hart als Diamanterz");
        h.succeed();
    }

    private static ServerPlayer pilot(GameTestHelper h, int drive) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 2.5));
        p.setPos(at.x, at.y, at.z);
        wear(p, 500_000);
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SCREEN_HELMET.get()));
        ItemStack nvme = new ItemStack(ModItems.PARTS.get(PartKind.NVME).get());
        nvme.set(ModComponents.DRIVE_ID.get(), drive);
        SuitDrive.set(p.getItemBySlot(EquipmentSlot.CHEST), nvme);
        SuitSession.check(p);
        return p;
    }

    /** Der Testspieler tickt nicht von selbst. */
    private static void drive(GameTestHelper h, ServerPlayer p) {
        h.onEachTick(() -> {
            if (SuitSession.of(p) != null) SuitSession.tick(p);
        });
    }

    private static String hud(ServerPlayer p) {
        return SuitSession.of(p).shownLines("main").stream().map(SuitPayloads.Line::text).collect(Collectors.joining(" | "));
    }

    /** Programm von der NVMe: Befehle, Einblendung, Tasten, Gesichter; Diskette und USB-Stick passen nicht. */
    static void programm(GameTestHelper h) {
        h.assertTrue(!SuitDrive.fits(new ItemStack(ModItems.FLOPPY_DISK.get())) && !SuitDrive.fits(new ItemStack(ModItems.PARTS.get(PartKind.SSD).get()))
                && SuitDrive.fits(new ItemStack(ModItems.PARTS.get(PartKind.NVME).get())), "falsches Laufwerk passt");
        String want = LuaLibrary.table("suit").stream().map(e -> "[\"" + e.name() + "\"] = true").collect(Collectors.joining(", "));
        TestRig.writeFile(h, 9950, "suit.lua", "local want = {" + want + "}\n" + """
                for n in pairs(want) do assert(type(suit[n]) == "function", "gibt es nicht: " .. n) end
                for n in pairs(suit) do assert(want[n], "fehlt: " .. n) end
                assert(suit.getEnergy() > 1000 and suit.getHealth() == 20 and suit.getFood() == 20)
                assert(suit.getPosition() == nil, "GPS ohne Sender")
                assert(not pcall(suit.setLine, 11, "x") and not pcall(suit.setFace, "gibtsnicht") and not pcall(suit.playFace, {}))
                assert(not pcall(suit.setFace, {("1"):rep(37)}), "zu breit")
                suit.setVisor(true) assert(suit.isVisorOpen()) suit.setVisor(false) assert(not suit.isVisorOpen())
                for _, n in ipairs(suit.getFaces()) do suit.setFace(n) end
                assert(not pcall(suit.hide, "gibtsnicht") and not pcall(suit.panel, "x", "irgendwo"))
                local feld = suit.panel("unten", "bottom", 0, -40, {width = 100, background = false})
                feld.setLine(1, "Feld")
                suit.panel("weg", "top").remove()
                suit.hide("health", "food") suit.show("food")
                suit.setBar(2, "Balken", 0.5, colors.red)
                suit.setLine(1, "bereit")
                local _, taste = os.pullEvent("suit_key")
                suit.playFace({{"1 1"}, {" 1 "}}, 0.5)
                suit.setLine(1, "Taste " .. taste)
                os.pullEvent("suit_key_up")
                error("Absicht")
                """);
        ServerPlayer p = pilot(h, 9950);
        drive(h, p);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(hud(p).equals("bereit | Balken") && SuitSession.of(p).shownLines("main").get(1).bar() == 50
                        && SuitSession.of(p).hidden() == SuitPayloads.Hud.HEALTH && SuitSession.of(p).shownLines("unten").getFirst().text().equals("Feld"), "Einblendung: " + hud(p)))
                .thenExecute(() -> SuitSession.of(p).key(3, true))
                .thenWaitUntil(() -> h.assertTrue(hud(p).startsWith("Taste 3") && SuitSession.of(p).shown().frames().size() == 2 && SuitSession.of(p).shown().ticks() == 10, "Taste: " + hud(p)))
                .thenExecute(() -> SuitSession.of(p).key(3, false))
                .thenWaitUntil(() -> h.assertTrue(hud(p).contains("Absicht") && SuitSession.of(p).shown().name().equals("error") && SuitSession.of(p).hidden() == 0 && SuitSession.of(p).shownLines("unten").isEmpty(), "Fehleranzeige: " + hud(p)))
                .thenExecute(() -> {
                    p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                    SuitSession.check(p);
                    h.assertTrue(SuitSession.of(p) == null, "Rechner läuft ohne Rüstung weiter");
                    h.getLevel().getServer().getPlayerList().remove(p);
                }).thenSucceed();
    }

    /** Die Beispiele starten von selbst, reagieren auf Taste 1 und laufen ohne Fehler. */
    static void beispiele(GameTestHelper h) {
        List<ServerPlayer> all = new ArrayList<>();
        for (String name : ProgramMedia.SUIT) {
            ServerPlayer p = h.makeMockServerPlayerInLevel();
            Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 2.5));
            p.setPos(at.x, at.y, at.z);
            wear(p, 500_000);
            SuitDrive.set(p.getItemBySlot(EquipmentSlot.CHEST), ProgramMedia.with(new ItemStack(ModItems.PARTS.get(PartKind.NVME).get()), name));
            SuitSession.check(p);
            drive(h, p);
            all.add(p);
        }
        for (int at : new int[]{60, 80, 100, 120, 140, 160, 180}) h.runAfterDelay(at, () -> all.forEach(p -> SuitSession.of(p).key(1, true)));
        h.runAfterDelay(200, () -> {
            for (ServerPlayer p : all) {
                SuitSession s = SuitSession.of(p);
                h.assertTrue(s.computer().isOn() && !hud(p).isEmpty() && !hud(p).contains(".lua:"), ProgramMedia.SUIT.get(all.indexOf(p)) + ": " + hud(p));
                SuitSession.close(p);
                h.getLevel().getServer().getPlayerList().remove(p);
            }
            h.succeed();
        });
    }
}
