package de.marcel1853.crazypc.train;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModEntities;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.core.init.ModTrains;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.rail.RailSensor;
import de.marcel1853.crazypc.robot.RobotModule;
import de.marcel1853.crazypc.robot.RobotModuleItem;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.security.Security;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Elektrische Lok: fährt mit Strom aus ihrem Akku, zieht Loren und gehorcht dem Spieler am Steuer oder einer Zugleitstelle. */
public class Locomotive extends AbstractMinecart implements DevicePanel {
    public static final int CAPACITY = 200_000;
    /** Akku in Promille und Kennnummern der Loren für die gezeichneten Kupplungen. */
    private static final EntityDataAccessor<Integer> CHARGE = SynchedEntityData.defineId(Locomotive.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> WAGONS = SynchedEntityData.defineId(Locomotive.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> LIGHT = SynchedEntityData.defineId(Locomotive.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(Locomotive.class, EntityDataSerializers.INT);

    /** Alle geladenen Loks je Welt; nur Server-Thread. */
    private static final Map<Level, Set<Locomotive>> ALL = new WeakHashMap<>();

    public final Train train = new Train(this);
    public final TrainDriver driver = new TrainDriver(this);
    /** Bordrechner; nur die Automatik-Lok benutzt ihn. */
    public final LocoComputer computer = new LocoComputer(this);
    private final TrainChunks chunks = new TrainChunks(this);
    private int energy;
    private PlayerRef owner = PlayerRef.NONE;
    public boolean chunkModule;
    /** Nur Client: so weit hat sich die Lok seit dem letzten Mal gedreht. */
    private float turn, lastYaw;
    /** Aus den Daten beim Erschaffen: die Loren dahinter gleich ankuppeln (Ausstellung). */
    private boolean coupleSoon;
    /** Bahnhofsschiene, aus der gerade geladen wird. */
    @Nullable StationRail source;

    public Locomotive(EntityType<? extends Locomotive> type, Level level) {
        super(type, level);
    }

    static List<Locomotive> all(Level level) {
        Set<Locomotive> s = ALL.getOrDefault(level, Set.of());
        List<Locomotive> out = new ArrayList<>();
        for (Locomotive l : s) if (l.isAlive() && l.level() == level) out.add(l);
        out.sort(java.util.Comparator.comparing(Locomotive::label));
        return out;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(CHARGE, 0);
        data.define(WAGONS, "");
        data.define(LIGHT, false);
        data.define(LOOK, 0);
    }

    /** Automatik-Lok: kein Sitz, dafür ein Fenster zum Losschicken. */
    public boolean automatic() {
        return getType() == ModEntities.AUTO_LOCOMOTIVE.get();
    }

    public TrainLook look() {
        return TrainLook.at(entityData.get(LOOK));
    }

    public void setLook(TrainLook l) {
        entityData.set(LOOK, l.ordinal());
    }

    private Item item() {
        return automatic() ? ModTrains.AUTO_LOCOMOTIVE.get() : ModTrains.LOCOMOTIVE.get();
    }

    public PlayerRef owner() {
        return owner;
    }

    public void setOwner(PlayerRef p) {
        owner = p;
    }

    /** Name vom Amboss oder aus dem Programm, sonst die Kennung. */
    public String label() {
        return hasCustomName() ? getCustomName().getString() : "Lok " + RailSensor.id(this).substring(0, 4);
    }

    /** So viele Chunks hält die Lok gerade selbst geladen. */
    public int chunksHeld() {
        return chunks.count();
    }

    // ------------------------------------------------------------------ Strom

    public int energy() {
        return energy;
    }

    public void setEnergy(int fe) {
        energy = Math.clamp(fe, 0, CAPACITY);
    }

    /** Lädt höchstens {@code max} FE und liefert, wie viel hineinging. */
    public int charge(int max) {
        int take = Math.clamp(max, 0, CAPACITY - energy);
        energy += take;
        return take;
    }

    /** Fahrstrom für einen Tick: mehr Wagen und mehr Tempo kosten mehr, je Block bleibt es gleich. */
    boolean pay(double want, int wagons) {
        if (!Train.powered()) return true;
        int cost = (int) Math.ceil((10 + 5 * wagons) * Math.max(0.1, Math.min(want, Math.max(train.speed(), 0.1)) / Train.FAST));
        if (energy < cost) return false;
        energy -= cost;
        return true;
    }

    // ------------------------------------------------------------------ Tick

    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel sl)) {
            super.tick();
            turn = isVehicle() ? turn + Mth.wrapDegrees(getYRot() - lastYaw) : 0;
            lastYaw = getYRot();
            return;
        }
        ALL.computeIfAbsent(sl, l -> Collections.newSetFromMap(new java.util.IdentityHashMap<>())).add(this);
        if (getHurtTime() > 0) setHurtTime(getHurtTime() - 1);
        if (getDamage() > 0) setDamage(getDamage() - 1);
        checkBelowWorld();
        if (!train.tick(sl)) super.tick();
        if (coupleSoon && (train.couple() > 0 || tickCount > 40)) coupleSoon = false;
        if (automatic()) computer.tick();
        TrainPower.charge(sl, this);
        chunks.tick(sl);
        if (tickCount % 10 == 0) {
            entityData.set(CHARGE, energy * 1000 / CAPACITY);
            entityData.set(LIGHT, !Train.powered() || energy > 0);
            if (getFirstPassenger() instanceof ServerPlayer p) p.displayClientMessage(status(), true);
        }
    }

    /** In Kurven dreht sich der Blick des Fahrers mit. */
    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        super.positionRider(rider, move);
        if (turn == 0 || !(rider instanceof Player p) || !p.isLocalPlayer()) return;
        p.setYRot(p.getYRot() + turn);
        p.setYHeadRot(p.getYHeadRot() + turn);
        turn = 0;
    }

    /** Je nach Aussehen ist der Fahrerplatz weiter hinten. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions size, float scale) {
        return super.getPassengerAttachmentPoint(passenger, size, scale).add(new Vec3(0, 0, -look().seat).yRot(-getYRot() * Mth.DEG_TO_RAD));
    }

    void syncWagons() {
        entityData.set(WAGONS, String.join(",", train.wagons().stream().map(c -> "" + c.getId()).toList()));
    }

    /** Client: Kennnummern der angehängten Loren von vorn nach hinten. */
    public int[] wagonIds() {
        String s = entityData.get(WAGONS);
        return s.isEmpty() ? new int[0] : java.util.Arrays.stream(s.split(",")).mapToInt(Integer::parseInt).toArray();
    }

    public float chargeShown() {
        return entityData.get(CHARGE) / 1000f;
    }

    public boolean lightOn() {
        return entityData.get(LIGHT);
    }

    private Component status() {
        if (!TrainSwitch.on()) return Component.translatable("message.crazypc.trains_off");
        String to = driver.target();
        Component state = Component.translatable("message.crazypc.train." + driver.state());
        int kmh = (int) Math.round(train.speed() * 72), percent = (int) (energy * 100L / CAPACITY);
        return to.isEmpty() ? Component.translatable("message.crazypc.train", label(), state, kmh, percent, train.wagons().size())
                : Component.translatable("message.crazypc.train_to", label(), state, to, kmh, percent, train.wagons().size());
    }

    // ------------------------------------------------------------------ Bedienung

    /** Vorwärtstaste des Spielers: 1, −1 oder 0. */
    static float forwardKey(ServerPlayer p) {
        return Math.signum(p.zza);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        InteractionResult result = super.interact(player, hand);
        if (result.consumesAction()) return result;
        ItemStack item = player.getItemInHand(hand);
        if (item.getItem() instanceof RobotModuleItem m && m.module == RobotModule.CHUNKS && !chunkModule) {
            if (player instanceof ServerPlayer) {
                chunkModule = true;
                item.consume(1, player);
            }
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            if (player instanceof ServerPlayer p) p.displayClientMessage(status(), true);
            return InteractionResult.SUCCESS;
        }
        if (automatic()) {
            if (player instanceof ServerPlayer p) DeviceMenu.open(p, this);
            return InteractionResult.SUCCESS;
        }
        if (isVehicle()) return InteractionResult.PASS;
        return !level().isClientSide() && player.startRiding(this) ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    @Override
    public Type getMinecartType() {
        return Type.RIDEABLE;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1 + 1.5 * wagonIds().length);   // die Kupplungen gehören zum Bild der Lok
    }

    @Override
    public void push(Entity entity) {
        if (!train.onTrack()) super.push(entity);   // auf Schienen schiebt niemand eine Lok weg
    }

    @Override
    protected boolean canAddPassenger(Entity e) {
        return !automatic() && super.canAddPassenger(e);
    }

    @Override
    public String wikiPage() {
        return "zuege";
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        TrainPanel.rows(r, this);
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        TrainPanel.action(p, this, id, value);
    }

    @Override
    public boolean mayEdit(ServerPlayer p) {
        return owner.isNone() || owner.is(p.getUUID()) || Security.bypass(p);
    }

    // ------------------------------------------------------------------ Programme

    /** Ereignis an das eigene Programm und alle Zugleitstellen dieses Besitzers. */
    void report(String event, String station) {
        computer.event(event, label(), station);
        reportToControls(event, station);
    }

    void reportToControls(String event, String value) {
        TrainControl.report(this, event, value);
    }

    LuaTable describe() {
        LuaTable t = new LuaTable();
        t.put("id", RailSensor.id(this));
        t.put("name", label());
        t.put("x", (double) blockPosition().getX());
        t.put("y", (double) blockPosition().getY());
        t.put("z", (double) blockPosition().getZ());
        t.put("speed", Math.round(train.speed() * 200) / 10.0);
        t.put("forward", train.direction() > 0);
        t.put("energy", (double) energy);
        t.put("capacity", (double) CAPACITY);
        t.put("state", driver.state());
        t.put("target", driver.target());
        t.put("station", driver.station());
        t.put("timetable", driver.planned());
        if (getFirstPassenger() instanceof Player p) t.put("player", p.getScoreboardName());
        LuaTable w = new LuaTable();
        int i = 1;
        for (AbstractMinecart c : train.wagons()) w.set(i++, RailSensor.describe(c));
        t.put("wagons", w);
        return t;
    }

    // ------------------------------------------------------------------ Abbauen und Speichern

    @Override
    protected Item getDropItem() {
        return item();
    }

    @Override
    public ItemStack getPickResult() {
        return look().put(new ItemStack(item()));
    }

    @Override
    protected void destroy(DamageSource source) {
        ServerLevel level = (ServerLevel) level();
        ItemStack s = getPickResult();
        if (hasCustomName()) s.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, getCustomName());
        if (energy > 0) s.set(ModComponents.TABLET_CHARGE.get(), energy);
        kill();
        if (!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOENTITYDROPS)) return;
        spawnAtLocation(s);
        if (chunkModule) spawnAtLocation(new ItemStack(ModItems.ROBOT_CHUNKS.get()));
        if (!computer.medium.isEmpty()) spawnAtLocation(computer.medium.getItem(0));
    }

    /** Auch beim Entladen des Gebiets: der Bordrechner darf nicht allein weiterlaufen. */
    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        computer.unload();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl) {
            train.release();
            chunks.release(sl);
            Set<Locomotive> s = ALL.get(sl);
            if (s != null) s.remove(this);
        }
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ValueOutput out = ValueOutput.of(tag, registryAccess());
        out.putInt("Energy", energy);
        out.putBoolean("ChunkModule", chunkModule);
        out.putString("Look", look().getSerializedName());
        out.putIntArray("Chunks", chunks.save());
        if (!owner.isNone()) out.store("Owner", PlayerRef.CODEC, owner);
        if (automatic()) computer.save(out);
        train.save(out);
        driver.save(out);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ValueInput in = ValueInput.of(tag, registryAccess());
        energy = Math.clamp(in.getIntOr("Energy", 0), 0, CAPACITY);
        coupleSoon = in.getBooleanOr("Couple", false);
        setLook(TrainLook.byName(in.getStringOr("Look", "")));
        chunkModule = in.getBooleanOr("ChunkModule", false);
        chunks.anchor = in.read("Anchor", net.minecraft.core.BlockPos.CODEC).orElse(null);
        chunks.load(in.getIntArray("Chunks").orElse(new int[0]));
        owner = in.read("Owner", PlayerRef.CODEC).orElse(PlayerRef.NONE);
        if (automatic()) computer.load(in);
        train.load(in);
        driver.load(in);
    }

    public static Locomotive create(Level level, Vec3 at, boolean automatic) {
        Locomotive l = new Locomotive(automatic ? ModEntities.AUTO_LOCOMOTIVE.get() : ModEntities.LOCOMOTIVE.get(), level);
        l.setPos(at);
        l.xo = at.x;
        l.yo = at.y;
        l.zo = at.z;
        return l;
    }

    /** Welt geschlossen, siehe {@link de.marcel1853.crazypc.core.WorldMemory}. */
    public static void forgetAll() {
        ALL.clear();
    }
}
