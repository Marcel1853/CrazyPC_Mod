package de.marcel1853.crazypc.client.suit;

import de.marcel1853.crazypc.suit.Suit;
import de.marcel1853.crazypc.suit.SuitItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.WeakHashMap;

/** Lässt das Visier gleiten statt springen. */
final class VisorMotion {
    /** Dauer in Ticks. */
    private static final float TIME = 6;
    /** Spieler → Stand und Zeitpunkt. */
    private static final Map<LivingEntity, float[]> MOVING = new WeakHashMap<>();

    private VisorMotion() {
    }

    /** 0 = zu, 1 = offen. */
    static float open(LivingEntity e, float partial) {
        ItemStack helmet = e.getItemBySlot(EquipmentSlot.HEAD);
        if (!(helmet.getItem() instanceof SuitItem)) return 0;
        float goal = Suit.open(helmet) ? 1 : 0, now = e.tickCount + partial;
        float[] m = MOVING.computeIfAbsent(e, k -> new float[]{goal, now});
        float step = Math.max(0, now - m[1]) / TIME;
        m[0] = m[0] < goal ? Math.min(goal, m[0] + step) : Math.max(goal, m[0] - step);
        m[1] = now;
        return m[0] * m[0] * (3 - 2 * m[0]);   // sanft anfahren und abbremsen
    }
}
