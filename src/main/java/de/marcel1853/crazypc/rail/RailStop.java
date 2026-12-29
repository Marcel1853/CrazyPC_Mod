package de.marcel1853.crazypc.rail;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.train.Locomotive;
import de.marcel1853.crazypc.train.Train;
import de.marcel1853.crazypc.world.BlockMethods;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.station.StationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Bremst Loren genau in der Schienenmitte ab und hält sie, bis ein Programm sie losschickt. Ohne Computer rollt alles durch. */
public class RailStop extends StationBlockEntity {
    /** Anfahrtempo in Blöcken je Tick, das Höchsttempo normaler Loren. */
    private static final double START = 0.4;

    private @Nullable AbstractMinecart waiting;
    /** Bremst gerade ab. */
    private @Nullable UUID braking;
    private @Nullable Direction heading;
    private double speed;
    /** Losgeschickt, aber noch nicht von der Schiene herunter. */
    private final Set<UUID> leaving = new HashSet<>();

    public RailStop(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RAIL_STOP.get(), "rail_stop", pos, state);
    }

    private boolean stopping() {
        return getBlockState().getValue(StationBlock.ON);
    }

    public boolean isWaiting() {
        return waiting != null;
    }

    /** Muss die Lok hier anhalten? */
    public boolean blocks(Locomotive l) {
        return stopping() && !leaving.contains(l.getUUID());
    }

    private Direction.Axis axis() {
        return getBlockState().getValue(RailSensorBlock.SHAPE) == RailShape.NORTH_SOUTH ? Direction.Axis.Z : Direction.Axis.X;
    }

    @Override
    protected void tick() {
        if (!stopping() && waiting == null && leaving.isEmpty()) return;
        List<AbstractMinecart> carts = Track.carts(level, worldPosition);
        carts.removeIf(c -> Train.of(c) != null);   // Wagen zieht die Lok weiter, nur sie selbst hält hier
        leaving.removeIf(id -> carts.stream().noneMatch(c -> c.getUUID().equals(id) && (c instanceof Locomotive || c.getDeltaMovement().horizontalDistance() > 1.0e-3)));
        if (waiting != null && !carts.contains(waiting)) waiting = null;
        if (!stopping()) return;
        if (waiting != null) hold(waiting);
        else for (AbstractMinecart c : carts) if (!leaving.contains(c.getUUID())) {
            brake(c);
            break;
        }
    }

    private void hold(AbstractMinecart c) {
        c.setDeltaMovement(Vec3.ZERO);
        double x = worldPosition.getX() + 0.5, z = worldPosition.getZ() + 0.5;
        if (Math.abs(c.getX() - x) + Math.abs(c.getZ() - z) > 1.0e-3) c.setPos(x, c.getY(), z);
    }

    private void brake(AbstractMinecart c) {
        Direction.Axis a = axis();
        double v = c.getDeltaMovement().get(a), left = Vec3.atCenterOf(worldPosition).get(a) - c.position().get(a);
        if (!c.getUUID().equals(braking)) {
            braking = c.getUUID();
            speed = Math.abs(v);
            if (speed > 1.0e-3) {
                heading = Direction.get(v > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE, a);
                setChanged();
            }
        }
        if (Math.abs(v) > 1.0e-3 && v * left > 0 && Math.abs(left) > 0.05) {
            // so schnell weiter, dass sie genau in der Mitte ankommt; langsame nicht vorher ausrollen lassen
            double go = Math.min(Math.abs(left), Math.max(Math.abs(v), 0.08));
            c.setDeltaMovement(Vec3.ZERO.with(a, Math.copySign(go, v)));
            return;
        }
        waiting = c;
        braking = null;
        hold(c);
        level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.PISTON_CONTRACT, net.minecraft.sounds.SoundSource.BLOCKS, 0.2f, 1.6f);
        event("rail_stopped", RailSensor.id(c), RailSensor.name(c));
    }

    /** Schickt die wartende Lore los; ohne Richtung dorthin, wohin sie vorher fuhr. */
    public boolean send(@Nullable Direction to) {
        AbstractMinecart c = waiting;
        if (c == null) return false;
        Direction d = to != null ? to : heading != null && heading.getAxis() == axis() ? heading : Direction.get(Direction.AxisDirection.POSITIVE, axis());
        waiting = null;
        leaving.add(c.getUUID());
        if (c instanceof Locomotive l) {
            l.train.turn(to);
            return true;
        }
        c.setDeltaMovement(de.marcel1853.crazypc.port.PortUtil.vector(d).scale(Math.max(START, speed)));
        return true;
    }

    @Override
    protected void use(ServerPlayer p) {
        p.displayClientMessage(Component.translatable("message.crazypc.rail_stop_" + (waiting != null ? "waiting" : stopping() ? "on" : "off")), true);
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "stop", a -> {
            setLamp(true);
            return ret();
        });
        BlockMethods.main(m, c, "open", a -> {
            setLamp(false);
            braking = null;
            return ret(send(null));
        });
        BlockMethods.main(m, c, "send", a -> {
            Direction d = null;
            if (a.length > 0 && a[0] != null) {
                d = Direction.byName(checkString(a, 0, "send"));
                if (d == null || d.getAxis() != axis())
                    throw new LuaError(axis() == Direction.Axis.Z ? tr("Diese Schiene führt nur nach north oder south") : tr("Diese Schiene führt nur nach east oder west"));
            }
            return ret(send(d));
        });
        BlockMethods.main(m, c, "isStopping", a -> ret(stopping()));
        BlockMethods.main(m, c, "isWaiting", a -> ret(waiting != null));
        BlockMethods.main(m, c, "getCart", a -> ret(waiting == null ? null : RailSensor.describe(waiting)));
        return m;
    }

    @Override
    protected void saveAdditional(de.marcel1853.crazypc.port.ValueOutput out) {
        super.saveAdditional(out);
        if (heading != null) out.putString("Heading", heading.getName());
    }

    @Override
    protected void loadAdditional(de.marcel1853.crazypc.port.ValueInput in) {
        super.loadAdditional(in);
        heading = Direction.byName(in.getStringOr("Heading", ""));
    }
}
