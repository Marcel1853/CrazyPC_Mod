package de.marcel1853.crazypc.robot;

import static de.marcel1853.crazypc.Lang.tr;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

/** Zuschlagen mit Schwert, Axt oder einem anderen Werkzeug – nie auf Spieler, Haustiere oder alles mit Namensschild. */
final class RobotFighter {
    private RobotFighter() {
    }

    /** Schlägt sofort zu; liefert die Arbeit, die bis zum nächsten Schlag dauert, oder den Grund, warum es nicht geht. */
    static Object attack(ServerLevel level, RobotCore core, BlockPos pos, Direction dir) {
        Vec3 from = Vec3.atCenterOf(core.be.getBlockPos());
        AABB reach = new AABB(pos).inflate(0.25);
        LivingEntity target = level.getEntitiesOfClass(LivingEntity.class, reach, RobotFighter::fair).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
        if (target == null) return tr("Da ist niemand zum Angreifen");
        // Die Waffe mit dem meisten Schaden pro Sekunde
        int best = -1;
        double power = 0, speed = 1;
        for (int i = 0; i < RobotCore.BACK; i++) {
            ItemStack tool = core.gear.getItem(i);
            if (tool.isEmpty() || tool.getItem() instanceof RobotModuleItem) continue;
            double[] now = RobotHand.with(level, core, dir, tool.copy(), p -> new double[]{p.getAttributeValue(Attributes.ATTACK_DAMAGE), p.getAttributeValue(Attributes.ATTACK_SPEED)});
            if (now[0] <= 1 || now[0] * now[1] <= power) continue;
            power = now[0] * now[1];
            speed = now[1];
            best = i;
        }
        if (best < 0) return tr("Dafür fehlt eine Waffe");
        if (!core.pay(RobotCore.DIG_ENERGY)) return tr("Zu wenig Strom");
        int side = best;
        Set<Integer> before = new HashSet<>();
        AABB around = reach.inflate(1);
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, around)) before.add(e.getId());
        String problem = RobotHand.with(level, core, dir, core.gear.getItem(side).copy(), p -> {
            if (!level.mayInteract(p, target.blockPosition())) return tr("Hier darf der Roboter nicht arbeiten");
            var swing = p.getAttribute(Attributes.ATTACK_SPEED);
            double usual = swing.getBaseValue();
            swing.setBaseValue(1024);   // immer voll ausgeholt; die Pause danach hält der Roboter selbst ein
            p.setOnGround(false);       // kein Rundumschlag, der träfe auch Umstehende
            float health = target.getHealth();
            try {
                p.attack(target);
            } finally {
                swing.setBaseValue(usual);
            }
            core.gear.setItem(side, p.getMainHandItem().copy());
            return target.isAlive() && target.getHealth() >= health ? tr("Der Schlag hat nichts bewirkt") : null;
        });
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, around)) if (!before.contains(e.getId())) RobotWorker.pickUp(core, e);
        return new RobotWorker(core, pos, dir, null, side, Math.max(RobotWorker.SHORT, (int) Math.ceil(20 / speed)), problem == null ? true : problem);
    }

    private static boolean fair(LivingEntity e) {
        return e.isAlive() && e.isAttackable() && !(e instanceof Player) && !(e instanceof ArmorStand) && !e.hasCustomName()
                && !(e instanceof OwnableEntity pet && pet.getOwnerReference() != null);
    }
}
