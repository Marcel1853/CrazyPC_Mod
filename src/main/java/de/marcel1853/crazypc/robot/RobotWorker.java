package de.marcel1853.crazypc.robot;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/** Eine Arbeit des Roboters: abbauen, setzen, aufheben, Kisten füllen und leeren. Dauert einige Ticks, dann steht das Ergebnis fest. */
final class RobotWorker {
    static final int SHORT = 4;

    private final RobotCore core;
    private final BlockPos pos;
    private final Direction dir;
    /** Nur beim Abbauen. */
    private final @Nullable BlockState digging;
    /** Steckplatz des Werkzeugs, −1 = ohne. */
    final int side;
    private final int ticks;
    int left;
    /** true, eine Anzahl oder als Text der Grund, warum es nicht ging. */
    private final Object result;

    RobotWorker(RobotCore core, BlockPos pos, Direction dir, @Nullable BlockState digging, int side, int ticks, Object result) {
        this.core = core;
        this.pos = pos;
        this.dir = dir;
        this.digging = digging;
        this.side = side;
        this.ticks = this.left = ticks;
        this.result = result;
    }

    /** Beginnt die Arbeit; ein Text ist der Grund, warum es nicht geht. */
    static Object start(ServerLevel level, RobotCore core, RobotCore.Order o) {
        if (o.what().equals("scan")) {
            Object found = RobotSensor.scan(level, core, o.count(), o.direction());
            return found instanceof String ? found : new RobotWorker(core, core.be.getBlockPos(), Direction.UP, null, -1, RobotSensor.TICKS, found);
        }
        Direction dir = o.direction() == null ? core.be.getFacing() : RobotApi.direction(core.be.getFacing(), o.direction());
        BlockPos pos = core.be.getBlockPos().relative(dir);
        if (!level.isLoaded(pos)) return tr("Dort ist die Welt nicht geladen");
        if (o.what().equals("build")) return core.plan.build(level, dir, o.count());
        if (o.what().equals("dig")) return dig(level, core, pos, dir);
        if (o.what().equals("attack")) return RobotFighter.attack(level, core, pos, dir);
        Object result = switch (o.what()) {
            case "place" -> place(level, core, pos, dir);
            case "put" -> put(level, core, pos, dir, o.count());
            case "take" -> take(level, core, pos, dir, o.count(), o.item());
            case "drop" -> drop(level, core, pos, dir, o.count());
            default -> collect(level, core);
        };
        if (result instanceof String) return result;
        if (!core.pay(RobotCore.WORK_ENERGY)) return tr("Zu wenig Strom");
        return new RobotWorker(core, pos, dir, null, -1, SHORT, result);
    }

    // ------------------------------------------------------------------ Abbauen

    private static Object dig(ServerLevel level, RobotCore core, BlockPos pos, Direction dir) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) return tr("Da ist nichts zum Abbauen");
        if (state.getDestroySpeed(level, pos) < 0) return tr("Das lässt sich nicht abbauen");
        // Das schnellste Werkzeug, mit dem auch etwas herausfällt; ohne Werkzeug wie mit der bloßen Hand
        int best = -2;
        float speed = 0;
        for (int i = -1; i < RobotCore.BACK; i++) {
            ItemStack tool = i < 0 ? ItemStack.EMPTY : core.gear.getItem(i);
            if (i >= 0 && (tool.isEmpty() || tool.getItem() instanceof RobotModuleItem)) continue;
            float now = RobotHand.with(level, core, dir, tool.copy(), p -> state.canHarvestBlock(level, pos, p) ? state.getDestroyProgress(p, level, pos) : 0f);
            if (now <= speed) continue;
            speed = now;
            best = i;
        }
        if (best == -2) return tr("Dafür fehlt das richtige Werkzeug");
        if (!core.pay(RobotCore.DIG_ENERGY)) return tr("Zu wenig Strom");
        return new RobotWorker(core, pos, dir, state, best, Math.max(SHORT, (int) Math.ceil(1 / speed)), true);
    }

    /** Ein Tick weiter; liefert am Ende das Ergebnis, vorher null. */
    @Nullable Object tick(ServerLevel level) {
        left--;
        if (digging == null) return left > 0 ? null : result;
        if (!level.isLoaded(pos) || level.getBlockState(pos).getBlock() != digging.getBlock()) {
            stop(level);
            return tr("Der Block ist nicht mehr da");
        }
        if (left > 0) {
            int done = ticks - left;
            level.destroyBlockProgress(crack(), pos, Math.min(9, done * 10 / ticks));
            if (done % 4 == 1) {
                var sound = digging.getSoundType(level, pos, null);
                level.playSound(null, pos, sound.getHitSound(), SoundSource.BLOCKS, (sound.getVolume() + 1) / 8, sound.getPitch() * 0.5f);
            }
            return null;
        }
        stop(level);
        ItemStack tool = side < 0 ? ItemStack.EMPTY : core.gear.getItem(side);
        AABB around = new AABB(pos).inflate(1);
        Set<Integer> before = new HashSet<>();
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, around)) before.add(e.getId());
        boolean ok = RobotHand.with(level, core, dir, tool.copy(), p -> {
            boolean gone = level.mayInteract(p, pos) && p.gameMode.destroyBlock(pos);
            if (gone && side >= 0) core.gear.setItem(side, p.getMainHandItem().copy());
            return gone;
        });
        if (!ok) return tr("Hier darf der Roboter nicht arbeiten");
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, around)) if (!before.contains(e.getId())) pickUp(core, e);
        return true;
    }

    /** Risse wieder weg, auch wenn er mittendrin angehalten wird. */
    void stop(ServerLevel level) {
        if (digging != null) level.destroyBlockProgress(crack(), pos, -1);
    }

    private int crack() {
        return System.identityHashCode(core) | Integer.MIN_VALUE;   // negativ: kommt keinem Lebewesen in die Quere
    }

    // ------------------------------------------------------------------ Setzen und Aufheben

    private static Object place(ServerLevel level, RobotCore core, BlockPos pos, Direction dir) {
        ItemStack stack = core.items.getItem(core.selected);
        if (stack.isEmpty()) return tr("Das gewählte Fach ist leer");
        if (!(stack.getItem() instanceof BlockItem)) return tr("Das ist kein Block");
        if (!level.getBlockState(pos).canBeReplaced()) return tr("Da ist ein Block im Weg");
        return RobotHand.with(level, core, dir, stack.copy(), p -> {
            if (!level.mayInteract(p, pos)) return tr("Hier darf der Roboter nicht arbeiten");
            if (!p.getMainHandItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, RobotHand.hit(pos, dir))).consumesAction()) return tr("Hier lässt sich das nicht setzen");
            core.items.setItem(core.selected, p.getMainHandItem().copy());
            return true;
        });
    }

    private static Object collect(ServerLevel level, RobotCore core) {
        int n = 0;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(core.be.getBlockPos()).inflate(1), e -> e.isAlive() && !e.hasPickUpDelay())) n += pickUp(core, e);
        return n;
    }

    /** Ins Inventar; was nicht passt, bleibt liegen. Liefert die Anzahl. */
    static int pickUp(RobotCore core, ItemEntity e) {
        ItemStack s = e.getItem();
        ItemStack rest = core.items.addItem(s.copy());
        int n = s.getCount() - rest.getCount();
        if (rest.isEmpty()) e.discard();
        else if (n > 0) e.setItem(rest);
        return n;
    }

    // ------------------------------------------------------------------ Kisten

    /** Inventar des Blocks an dieser Seite oder der Grund, warum er nicht daran kommt. */
    private static Object box(ServerLevel level, RobotCore core, BlockPos pos, Direction dir) {
        ResourceHandler<ItemResource> h = level.getCapability(Capabilities.Item.BLOCK, pos, dir.getOpposite());
        if (h == null) return tr("Da ist keine Kiste");
        return RobotHand.with(level, core, dir, ItemStack.EMPTY, p -> RobotHand.mayUse(level, p, pos, dir)) ? h : tr("Hier darf der Roboter nicht arbeiten");
    }

    @SuppressWarnings("unchecked")
    private static Object put(ServerLevel level, RobotCore core, BlockPos pos, Direction dir, int count) {
        if (core.items.getItem(core.selected).isEmpty()) return tr("Das gewählte Fach ist leer");
        Object box = box(level, core, pos, dir);
        if (box instanceof String) return box;
        int n = BlockMethods.moveSlot(VanillaContainerWrapper.of(core.items), core.selected, (ResourceHandler<ItemResource>) box, -1, count);
        return n > 0 ? n : tr("Die Kiste ist voll");
    }

    @SuppressWarnings("unchecked")
    private static Object take(ServerLevel level, RobotCore core, BlockPos pos, Direction dir, int count, @Nullable String item) {
        Object box = box(level, core, pos, dir);
        if (box instanceof String) return box;
        ResourceHandler<ItemResource> from = (ResourceHandler<ItemResource>) box, to = VanillaContainerWrapper.of(core.items);
        int n = 0;
        boolean something = false;
        for (int i = 0; i < from.size() && n < count; i++) {
            if (item != null && !item.equals(BuiltInRegistries.ITEM.getKey(from.getResource(i).getItem()).toString())) continue;
            something |= from.getAmountAsLong(i) > 0;
            n += BlockMethods.moveSlot(from, i, to, -1, count - n);
        }
        return n > 0 ? n : something ? tr("Kein Platz im Inventar") : item != null ? tr("Das ist nicht in der Kiste") : tr("Die Kiste ist leer");
    }

    private static Object drop(ServerLevel level, RobotCore core, BlockPos pos, Direction dir, int count) {
        ItemStack stack = core.items.getItem(core.selected);
        if (stack.isEmpty()) return tr("Das gewählte Fach ist leer");
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) return tr("Da ist ein Block im Weg");
        int n = Math.min(count, stack.getCount());
        ItemStack out = core.items.removeItem(core.selected, n);
        Vec3 at = Vec3.atCenterOf(pos);
        ItemEntity e = new ItemEntity(level, at.x, at.y - 0.2, at.z, out, 0, 0, 0);   // ohne Schwung, damit collect() es wieder erreicht
        e.setDefaultPickUpDelay();
        level.addFreshEntity(e);
        return n;
    }
}
