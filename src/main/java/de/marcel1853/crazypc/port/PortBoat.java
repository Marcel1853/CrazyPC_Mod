package de.marcel1853.crazypc.port;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/** Boote mit eigener Entität je Holzart. In 1.21.1 sind Holzarten sonst ein fester Teil des Boots von Minecraft. */
public final class PortBoat {
    private PortBoat() {
    }

    public static class Plain extends Boat {
        private final Supplier<Item> drop;

        public Plain(EntityType<? extends Boat> type, Level level, Supplier<Item> drop) {
            super(type, level);
            this.drop = drop;
        }

        @Override
        public Item getDropItem() {
            return drop.get();
        }
    }

    public static class Chest extends ChestBoat {
        private final Supplier<Item> drop;

        public Chest(EntityType<? extends Boat> type, Level level, Supplier<Item> drop) {
            super(type, level);
            this.drop = drop;
        }

        @Override
        public Item getDropItem() {
            return drop.get();
        }
    }

    private static Boat place(EntityType<? extends Boat> type, Level level, Vec3 at, float yaw) {
        Boat b = type.create(level);
        b.setPos(at);
        b.xo = at.x;
        b.yo = at.y;
        b.zo = at.z;
        b.setYRot(yaw);
        return b;
    }

    /** Setzt das Boot auf die angezielte Stelle, Wasser zählt mit. */
    public static class BoatItem extends PortItem {
        private final EntityType<? extends Boat> type;

        public BoatItem(EntityType<? extends Boat> type, Properties p) {
            super(p);
            this.type = type;
        }

        @Override
        public InteractionResult portUse(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
            if (hit.getType() != HitResult.Type.BLOCK) return InteractionResult.PASS;
            Vec3 eye = player.getEyePosition();
            var near = player.getBoundingBox().expandTowards(player.getViewVector(1).scale(5)).inflate(1);
            for (var e : level.getEntities(player, near, EntitySelector.NO_SPECTATORS.and(x -> x.isPickable()))) {
                if (e.getBoundingBox().inflate(e.getPickRadius()).contains(eye)) return InteractionResult.PASS;
            }
            Boat boat = place(type, level, hit.getLocation(), player.getYRot());
            if (!level.noCollision(boat, boat.getBoundingBox())) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                level.addFreshEntity(boat);
                level.gameEvent(player, GameEvent.ENTITY_PLACE, hit.getLocation());
                stack.consume(1, player);
            }
            player.awardStat(Stats.ITEM_USED.get(this));
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }

    /** Werfer: setzt das Boot ins Wasser davor. */
    public static class Dispense extends DefaultDispenseItemBehavior {
        private final EntityType<? extends Boat> type;

        public Dispense(EntityType<? extends Boat> type) {
            this.type = type;
        }

        @Override
        protected ItemStack execute(BlockSource source, ItemStack stack) {
            Direction d = source.state().getValue(DispenserBlock.FACING);
            BlockPos to = source.pos().relative(d);
            boolean here = source.level().getFluidState(to).is(FluidTags.WATER);
            if (!here && !(source.level().getBlockState(to).isAir() && source.level().getFluidState(to.below()).is(FluidTags.WATER))) return super.execute(source, stack);
            double out = 0.5625 + type.getWidth() / 2;
            Vec3 at = source.center().add(d.getStepX() * out, d.getStepY() * 1.125 + (here ? 0.5 : -0.5), d.getStepZ() * out);
            source.level().addFreshEntity(place(type, source.level(), at, d.toYRot()));
            stack.shrink(1);
            return stack;
        }
    }
}
