package de.marcel1853.crazypc.client.suit;

import de.marcel1853.crazypc.suit.SuitModule;
import de.marcel1853.crazypc.suit.SuitPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Sinne der Rüstung, die nur der Träger bemerkt: Monster-Warner und die Funde des Erz-Sensors. */
final class SuitSense {
    private static final int WARN_RANGE = 16, WARN_TICKS = 10, ORE_TICKS = 200;

    private static List<SuitPayloads.Ore> ores = List.of();
    private static int oresLeft, monsters, distance;
    private static float side;

    private SuitSense() {
    }

    static void found(SuitPayloads.Ores p) {
        ores = p.ores();
        oresLeft = ORE_TICKS;
        if (Minecraft.getInstance().player != null) Minecraft.getInstance().player.sendOverlayMessage(Component.translatable("message.crazypc.suit_found", ores.size()));
    }

    static void reset() {
        ores = List.of();
        monsters = 0;
    }

    static void tick(LocalPlayer p) {
        if (!ores.isEmpty()) {
            if (--oresLeft <= 0 || !SuitHud.active()) ores = List.of();
            // Abgebautes verschwindet sofort
            for (SuitPayloads.Ore o : ores) if (!p.level().getBlockState(o.pos()).isAir()) Gizmos.cuboid(o.pos(), -0.05f, GizmoStyle.stroke(o.color(), 2)).setAlwaysOnTop();
        }
        if (p.tickCount % WARN_TICKS == 0) warn(p);
    }

    private static void warn(LocalPlayer p) {
        int before = monsters;
        monsters = 0;
        if (!SuitHud.active() || !SuitModule.WARNER.active(p)) return;
        double best = Double.MAX_VALUE;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(WARN_RANGE), e -> e instanceof Enemy && e.isAlive() && !e.isInvisible())) {
            double d = e.distanceToSqr(p);
            if (d > WARN_RANGE * WARN_RANGE) continue;
            monsters++;
            if (d >= best) continue;
            best = d;
            distance = (int) Math.round(Math.sqrt(d));
            side = (float) Math.toDegrees(Mth.atan2(p.getX() - e.getX(), e.getZ() - p.getZ()));
        }
        if (before == 0 && monsters > 0) p.playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 0.35f, 0.7f);
    }

    /** Zeile fürs Visier, z. B. „Monster: 3, 7 m hinten links“; null, wenn alles ruhig ist. */
    static @Nullable String warning(LocalPlayer p) {
        if (monsters == 0) return null;
        int at = Math.floorMod(Math.round(Mth.wrapDegrees(side - p.getYRot()) / 45), 8);
        return Component.translatable("hud.crazypc.suit_monsters", monsters, distance, Component.translatable("hud.crazypc.suit_side_" + at)).getString();
    }
}
