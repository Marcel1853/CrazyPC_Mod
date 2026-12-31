package de.marcel1853.crazypc.suit;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;

/** Was die eingesteckten Module tun; Schild und Erz-Sensor haben eigene Klassen. */
final class SuitEffects {
    static final int GLIDE_USE = 10, MAGNET_TICKS = 4;
    private static final double MAGNET_RANGE = 7;
    /** Länger als 10 Sekunden, sonst flackert die Nachtsicht. */
    private static final int NIGHT_TICKS = 300, NIGHT_LEFT = 240;

    private SuitEffects() {
    }

    /** Jede Sekunde und nach dem Umschalten. */
    static void update(ServerPlayer p) {
        SuitPower.bonus(p, Attributes.MOVEMENT_SPEED, SuitModule.SPEED.active(p) ? 0.03 : 0);
        SuitPower.bonus(p, Attributes.STEP_HEIGHT, SuitModule.SPEED.active(p) ? 0.4 : 0);
        SuitPower.bonus(p, Attributes.JUMP_STRENGTH, SuitModule.JUMP.active(p) ? 0.14 : 0);
        SuitPower.bonus(p, NeoForgeMod.GLIDING_FLIGHT, SuitModule.GLIDER.active(p) ? 1 : 0);
        night(p);
    }

    /** Nur bei geschlossenem Visier. Ein getrunkener Trank bleibt unberührt, unser Effekt ist an fehlendem Bild und Funkeln zu erkennen. */
    private static void night(ServerPlayer p) {
        MobEffectInstance now = p.getEffect(MobEffects.NIGHT_VISION);
        boolean ours = now != null && now.isAmbient() && !now.isVisible() && !now.showIcon();
        if (SuitModule.NIGHT.active(p) && !Suit.open(p.getItemBySlot(EquipmentSlot.HEAD))) {
            if (now == null || ours && now.endsWithin(NIGHT_LEFT)) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, NIGHT_TICKS, 0, true, false, false));
        } else if (ours) p.removeEffect(MobEffects.NIGHT_VISION);
    }

    /** Zieht liegende Items heran; Schleichen pausiert. Was nicht mehr ins Inventar passt, bleibt liegen. */
    static void magnet(ServerPlayer p) {
        if (p.isShiftKeyDown() || p.isSpectator() || !SuitModule.MAGNET.active(p)) return;
        Vec3 to = p.position().add(0, 0.6, 0);
        for (ItemEntity i : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(MAGNET_RANGE), e -> e.isAlive() && !e.hasPickUpDelay())) {
            if (i.getTarget() != null && !i.getTarget().equals(p.getUUID())) continue;
            if (p.getInventory().getFreeSlot() < 0 && p.getInventory().getSlotWithRemainingSpace(i.getItem()) < 0) continue;
            Vec3 way = to.subtract(i.position());
            i.setDeltaMovement(way.normalize().scale(Math.min(0.6, 0.15 + way.length() * 0.1)));
            i.needsSync = true;
        }
    }
}
