package de.marcel1853.crazypc.train;

import de.marcel1853.crazypc.core.init.ModEntities;
import de.marcel1853.crazypc.core.init.ModTrains;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecartContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Waggon so lang wie die Lok, mit Laderaum einer großen Kiste. Im Personenwagen sitzen zwei Leute, Schleichen öffnet dort den Laderaum. */
public class Wagon extends AbstractMinecartContainer {
    public static final int SIZE = 54;
    /** Plätze im Personenwagen, hinter der Mitte in Blöcken. */
    private static final double[] SEATS = {-0.03, 0.5};
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(Wagon.class, EntityDataSerializers.INT);

    public Wagon(EntityType<? extends Wagon> type, Level level) {
        super(type, level);
        clearItemStacks();   // sonst sind es nur 36 Fächer
    }

    public static Wagon create(Level level, Vec3 at) {
        Wagon w = new Wagon(ModEntities.WAGON.get(), level);
        w.setPos(at);
        w.xo = at.x;
        w.yo = at.y;
        w.zo = at.z;
        return w;
    }

    /** Blickrichtung entlang der Schiene. */
    static Direction along(Level level, BlockPos pos, Direction look) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof BaseRailBlock b)) return look;
        RailShape shape = b.getRailDirection(s, level, pos, null);
        boolean z = shape == RailShape.NORTH_SOUTH || shape == RailShape.ASCENDING_NORTH || shape == RailShape.ASCENDING_SOUTH;
        boolean x = shape == RailShape.EAST_WEST || shape == RailShape.ASCENDING_EAST || shape == RailShape.ASCENDING_WEST;
        return z && look.getAxis() == Direction.Axis.X || x && look.getAxis() == Direction.Axis.Z ? look.getClockWise() : look;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(LOOK, 0);
    }

    public TrainLook look() {
        return TrainLook.at(entityData.get(LOOK));
    }

    public void setLook(TrainLook l) {
        entityData.set(LOOK, l.ordinal());
    }

    private boolean seats() {
        return look() == TrainLook.RETRO;
    }

    /** Frei stehend fährt er wie eine Lore. Gedreht wird hier selbst, sonst stünde er anders herum als im Zug. */
    @Override
    public void tick() {
        float yaw = getYRot(), pitch = getXRot();
        Vec3 before = position();
        super.tick();
        if (level().isClientSide()) return;
        Vec3 way = position().subtract(before);
        double flat = way.horizontalDistance();
        if (flat > 0.01) {
            float to = (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG);
            boolean back = Math.abs(Mth.wrapDegrees(to - yaw)) > 90;
            yaw = back ? to + 180 : to;
            pitch = (float) (Math.atan2(way.y, flat) * Mth.RAD_TO_DEG) * (back ? 1 : -1);
        }
        setYRot(Mth.wrapDegrees(yaw));
        setXRot(pitch);
    }

    // ------------------------------------------------------------------ Bedienung

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (seats() && !player.isSecondaryUseActive()) {
            if (getPassengers().size() >= SEATS.length) return InteractionResult.PASS;
            return !level().isClientSide() && player.startRiding(this) ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        return interactWithContainerVehicle(player);
    }

    @Override
    protected boolean canAddPassenger(Entity e) {
        return seats() && getPassengers().size() < SEATS.length;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions size, float scale) {
        int i = Math.clamp(getPassengers().indexOf(passenger), 0, SEATS.length - 1);
        return super.getPassengerAttachmentPoint(passenger, size, scale).add(new Vec3(0, 0, -SEATS[i]).yRot(-getYRot() * Mth.DEG_TO_RAD));
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return ChestMenu.sixRows(id, inventory, this);
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    // ------------------------------------------------------------------ Abbauen und Speichern

    @Override
    public Type getMinecartType() {
        return Type.CHEST;
    }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(0.6);
    }

    @Override
    protected Item getDropItem() {
        return ModTrains.WAGON.get();
    }

    @Override
    public ItemStack getPickResult() {
        return look().put(new ItemStack(getDropItem()));
    }

    @Override
    public void destroy(DamageSource source) {
        ServerLevel level = (ServerLevel) level();
        ItemStack s = getPickResult();
        if (hasCustomName()) s.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, getCustomName());
        kill();
        if (level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOENTITYDROPS)) spawnAtLocation(s);
        chestVehicleDestroyed(source, level, this);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ValueOutput out = ValueOutput.of(tag, registryAccess());
        out.putString("Look", look().getSerializedName());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ValueInput in = ValueInput.of(tag, registryAccess());
        setLook(TrainLook.byName(in.getStringOr("Look", "")));
    }
}
