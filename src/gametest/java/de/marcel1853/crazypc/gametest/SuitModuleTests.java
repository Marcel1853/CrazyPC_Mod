package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.station.PlayerLocker;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.suit.OreScan;
import de.marcel1853.crazypc.suit.Suit;
import de.marcel1853.crazypc.suit.SuitLocker;
import de.marcel1853.crazypc.suit.SuitModule;
import de.marcel1853.crazypc.suit.SuitModules;
import de.marcel1853.crazypc.suit.SuitPower;
import de.marcel1853.crazypc.suit.SuitSession;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

/** Spieltests: Module der Technik-Rüstung und die eingebaute Elytra. */
final class SuitModuleTests {
    private SuitModuleTests() {
    }

    private static ItemStack item(SuitModule m) {
        return new ItemStack(m == SuitModule.GLIDER ? Items.ELYTRA : ModItems.SUIT_MODULES.get(m).get());
    }

    private static float hit(ServerPlayer p, float damage, boolean fire) {
        var source = fire ? p.damageSources().lava() : p.damageSources().starve();
        return NeoForge.EVENT_BUS.post(new LivingDamageEvent.Pre(p, new DamageContainer(source, damage))).getNewDamage();
    }

    static void module(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 2.5));
        p.setPos(at.x, at.y, at.z);
        SuitTests.wear(p, 500_000);
        ItemStack helmet = p.getItemBySlot(EquipmentSlot.HEAD), boots = p.getItemBySlot(EquipmentSlot.FEET);
        ItemStack two = item(SuitModule.NIGHT);
        h.assertFalse(SuitModules.insert(boots, two), "Nachtsicht passt in die Stiefel");
        for (SuitModule m : SuitModule.ALL) h.assertTrue(SuitModules.insert(p.getItemBySlot(m.slot), item(m)), m + " passt nicht");
        h.assertFalse(SuitModules.insert(helmet, two), "Nachtsicht passt doppelt");
        h.assertTrue(two.getCount() == 1, "Modul verschwunden");

        SuitPower.update(p);
        h.assertTrue(p.getAttribute(Attributes.JUMP_STRENGTH).getValue() > 0.5 && p.getAttribute(Attributes.MOVEMENT_SPEED).getValue() > 0.12, "Sprung oder Tempo fehlen");
        h.assertTrue(p.getAttributeValue(NeoForgeMod.GLIDING_FLIGHT) > 0, "Elytra gleitet nicht");
        h.assertTrue(p.hasEffect(MobEffects.NIGHT_VISION), "keine Nachtsicht");
        SuitPower.toggleVisor(p);
        h.assertFalse(p.hasEffect(MobEffects.NIGHT_VISION), "Nachtsicht trotz offenem Visier");
        SuitPower.toggleVisor(p);
        SuitModules.set(p, SuitModule.JUMP, false);
        h.assertTrue(p.getAttribute(Attributes.JUMP_STRENGTH).getValue() < 0.5, "Sprungkraft bleibt an");

        // Schild: lädt je Sekunde einen Punkt, fängt Lava ab, Hunger nicht
        for (int i = 0; i < 4; i++) SuitSession.check(p);
        h.assertTrue(SuitSession.of(p).shield.points() == 4, "Schild: " + SuitSession.of(p).shield.points());
        h.assertTrue(hit(p, 3, false) == 3 && hit(p, 3, true) == 0 && hit(p, 3, true) == 2, "Schild fängt falsch ab");
        SuitSession.check(p);
        h.assertTrue(SuitSession.of(p).shield.points() == 0, "Schild lädt ohne Pause");

        h.setBlock(new BlockPos(4, 1, 4), Blocks.DIAMOND_ORE);
        BlockPos ore = h.absolutePos(new BlockPos(4, 1, 4));
        h.assertTrue(OreScan.find(p).stream().anyMatch(o -> o.pos().equals(ore) && o.color() == 0xFF4FE8E0), "Diamanterz nicht gefunden");

        // Leerer Akku: alles aus, nur die Elytra trägt weiter
        ItemEntity lying = h.spawnItem(Items.DIRT, new Vec3(5.5, 1.2, 2.5));
        lying.setNoPickUpDelay();
        lying.setDeltaMovement(Vec3.ZERO);
        for (int i = 0; i < 4; i++) {
            p.tickCount++;
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
        }
        h.assertTrue(lying.getDeltaMovement().x < -0.1, "Magnet zieht nicht: " + lying.getDeltaMovement());
        lying.discard();
        Suit.set(p.getItemBySlot(EquipmentSlot.CHEST), 0);
        SuitPower.update(p);
        h.assertTrue(p.getAttribute(Attributes.MOVEMENT_SPEED).getValue() < 0.12 && !p.hasEffect(MobEffects.NIGHT_VISION), "Module laufen ohne Strom");
        h.assertTrue(p.getAttributeValue(NeoForgeMod.GLIDING_FLIGHT) > 0, "Elytra fällt ohne Strom aus");

        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        h.assertTrue(SuitModules.removeLast(chest).is(Items.ELYTRA) && SuitModules.list(chest).size() == 2, "Elytra kommt nicht heraus");
        SuitPower.update(p);
        h.assertTrue(p.getAttributeValue(NeoForgeMod.GLIDING_FLIGHT) == 0, "gleitet ohne Elytra");
        SuitSession.close(p);
        p.discard();
        h.succeed();
    }

    /** Einmal Erze suchen, mit frischer Rüstung; der Schlüssel des Grundes, wenn es nicht geht. */
    static @Nullable String scan(ServerPlayer p) {
        SuitTests.wear(p, 500_000);
        SuitModules.insert(p.getItemBySlot(EquipmentSlot.HEAD), item(SuitModule.SCANNER));
        SuitSession.close(p);
        SuitSession.check(p);
        String problem = OreScan.start(p);
        SuitSession.close(p);
        return problem;
    }

    /** Lager-Verbindung: nur am eigenen Lager, dann auch aus der Ferne. */
    static void lager(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        h.setBlock(new BlockPos(1, 1, 1), ModBlocks.PLAYER_LOCKER.get());
        PlayerLocker l = h.getBlockEntity(new BlockPos(1, 1, 1), PlayerLocker.class);
        l.setOwner(new PlayerRef(new java.util.UUID(5, 5), "Fremder"));
        SuitTests.wear(p, 500_000);
        ItemStack link = item(SuitModule.LOCKER);
        h.assertFalse(SuitLocker.link(p, link, l), "fremdes Lager verbunden");
        l.setOwner(PlayerRef.of(p));
        h.assertTrue(SuitLocker.link(p, link, l), "eigenes Lager nicht verbunden");
        Vec3 far = h.absoluteVec(new Vec3(2.5, 40, 2.5));
        p.setPos(far.x, far.y, far.z);
        h.assertFalse(l.box.stillValid(p), "ohne Modul erreichbar");
        SuitModules.insert(p.getItemBySlot(EquipmentSlot.LEGS), link);
        h.assertTrue(l.box.stillValid(p) && SuitLocker.open(p) == null, "Lager öffnet nicht");
        p.closeContainer();
        Suit.set(p.getItemBySlot(EquipmentSlot.CHEST), 0);
        h.assertFalse(l.box.stillValid(p), "ohne Strom erreichbar");
        p.discard();
        h.succeed();
    }
}
