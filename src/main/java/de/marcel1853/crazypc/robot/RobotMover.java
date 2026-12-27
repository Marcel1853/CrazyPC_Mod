package de.marcel1853.crazypc.robot;

import static de.marcel1853.crazypc.Lang.tr;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Fahren und Drehen des Roboters. Jede Methode liefert null oder den Grund, warum es nicht geht. */
final class RobotMover {
    private RobotMover() {
    }

    static @Nullable String run(ServerLevel level, RobotCore core, String what) {
        Direction facing = core.be.getFacing();
        return switch (what) {
            case "forward" -> move(level, core, facing);
            case "back" -> move(level, core, facing.getOpposite());
            case "up" -> move(level, core, Direction.UP);
            case "down" -> move(level, core, Direction.DOWN);
            case "turnLeft" -> turn(level, core, facing.getCounterClockWise(), -1);
            default -> turn(level, core, facing.getClockWise(), 1);
        };
    }

    /** Was steht im Weg? null = frei. */
    static @Nullable String blocked(ServerLevel level, BlockPos to) {
        if (level.isOutsideBuildHeight(to) || !level.getWorldBorder().isWithinBounds(to)) return tr("Hier ist die Welt zu Ende");
        if (!level.isLoaded(to) || !level.shouldTickBlocksAt(to)) return tr("Dort ist die Welt nicht geladen");
        if (!level.getBlockState(to).canBeReplaced()) return tr("Da ist ein Block im Weg");
        if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(to), e -> e.isAlive() && !e.isSpectator()).isEmpty()) return tr("Da steht jemand im Weg");
        return null;
    }

    private static @Nullable String move(ServerLevel level, RobotCore core, Direction dir) {
        RobotBlockEntity old = core.be;
        BlockPos from = old.getBlockPos(), to = from.relative(dir);
        String problem = blocked(level, to);
        if (problem != null) return problem;
        if (!RobotHand.with(level, core, dir, net.minecraft.world.item.ItemStack.EMPTY, p -> RobotHand.mayBuild(level, p, to, old.getBlockState()))) return tr("Hier darf der Roboter nicht hin");
        if (!core.pay(RobotCore.MOVE_ENERGY)) return tr("Zu wenig Strom");
        BlockState there = level.getBlockState(to), state = old.getBlockState();
        if (!there.isAir() && there.getFluidState().isEmpty()) level.destroyBlock(to, true);   // Gras, Schnee …
        // Erst umziehen, dann den Nachbarn Bescheid sagen: So sehen sie nie einen leeren zweiten Roboter
        level.setBlock(to, state, Block.UPDATE_CLIENTS);
        if (!(level.getBlockEntity(to) instanceof RobotBlockEntity next)) return tr("Da ist ein Block im Weg");
        next.takeOver(old);
        core.motion = new RobotCore.Motion(core.motion.id() + 1, dir.get3DDataValue(), 0, level.getGameTime());
        level.setBlock(from, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        finish(level, core);
        return null;
    }

    private static @Nullable String turn(ServerLevel level, RobotCore core, Direction facing, int side) {
        if (!core.pay(RobotCore.TURN_ENERGY)) return tr("Zu wenig Strom");
        core.motion = new RobotCore.Motion(core.motion.id() + 1, 0, side, level.getGameTime());
        level.setBlock(core.be.getBlockPos(), core.be.getBlockState().setValue(RobotBlock.FACING, facing), Block.UPDATE_CLIENTS);
        finish(level, core);
        return null;
    }

    private static void finish(ServerLevel level, RobotCore core) {
        core.be.lookChanged();
        core.be.notifyRedstone();
        core.be.getComputer().scanPeripherals(true);   // was jetzt daneben steht, kennt das Programm sofort
    }
}
