package de.marcel1853.crazypc.robot;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.plan.BuildPlan;
import de.marcel1853.crazypc.plan.CreateParts;
import de.marcel1853.crazypc.plan.PlanInfo;
import de.marcel1853.crazypc.plan.PlanMaterials;
import de.marcel1853.crazypc.plan.PlanPlace;
import de.marcel1853.crazypc.plan.PlanPlacer;
import de.marcel1853.crazypc.plan.PlanStore;
import de.marcel1853.crazypc.plan.PlanView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Util;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Der Bauplan im Roboter: Platz und Drehung stehen auf dem Blatt. Für Programme zählen seine Koordinaten ab 1. */
final class RobotPlan {
    static final int ENERGY = 30;

    private final RobotCore core;
    private @Nullable PlanView view;
    private @Nullable BuildPlan loaded;
    private String asked = "", ready = "";

    RobotPlan(RobotCore core) {
        this.core = core;
    }

    private record Open(PlanView view, PlanInfo info, BlockPos at) {
        BlockState state(BlockPos in) {
            return view.state(view.kind(in.getX(), in.getY(), in.getZ()));
        }
    }

    /** Der Plan, ein Text mit dem Grund, warum es nicht geht, oder null, solange er noch geladen wird. */
    private @Nullable Object open(ServerLevel level) {
        ItemStack s = core.sheet.getItem(0);
        PlanInfo info = s.get(ModComponents.PLAN.get());
        PlanPlace place = s.get(ModComponents.PLAN_PLACE.get());
        if (info == null) return tr("Kein Bauplan eingesteckt");
        if (place == null) return tr("Der Bauplan ist noch nicht festgesetzt");
        if (!place.level().equals(level.dimension())) return tr("Der Bauplan gehört in eine andere Welt");
        if (!asked.equals(info.id())) {   // große Pläne im Hintergrund lesen
            String id = asked = info.id();
            ready = "";
            view = null;
            CompletableFuture.supplyAsync(() -> PlanStore.load(level.getServer(), id), Util.backgroundExecutor()).whenCompleteAsync((p, problem) -> {
                if (!asked.equals(id)) return;
                loaded = p;
                ready = id;
            }, level.getServer());
        }
        if (!ready.equals(info.id())) return null;
        if (loaded == null) return tr("Diesen Bauplan gibt es nicht mehr");
        if (view == null || view.turn != place.turn()) view = new PlanView(loaded, place.turn());
        return new Open(view, info, place.at());
    }

    /** Antwort für Lua: Tabelle, sonst nil und der Grund; „true“ an dritter Stelle heißt: gleich noch einmal fragen. */
    private static Object[] answer(@Nullable Object problem) {
        return new Object[]{null, problem == null ? tr("Bauplan wird geladen …") : problem, problem == null};
    }

    /** Maße und wo der Roboter gerade steht. origin ist die Ecke 1, 1, 1 in der Welt. */
    Object[] info(ServerLevel level) {
        if (!(open(level) instanceof Open o)) return answer(open(level));
        BlockPos p = core.be.getBlockPos().subtract(o.at);
        LuaTable t = new LuaTable();
        t.put("name", o.info.label().getString());
        t.put("width", (double) o.view.width);
        t.put("height", (double) o.view.height);
        t.put("length", (double) o.view.length);
        t.put("blocks", (double) o.info.blocks());
        t.put("x", p.getX() + 1.0);
        t.put("y", p.getY() + 1.0);
        t.put("z", p.getZ() + 1.0);
        t.put("originX", (double) o.at.getX());
        t.put("originY", (double) o.at.getY());
        t.put("originZ", (double) o.at.getZ());
        return new Object[]{t};
    }

    /** Was in dieser Schicht noch zu bauen ist. Türen und Betten stehen nur einmal darin. */
    Object[] layer(ServerLevel level, int y) {
        if (!(open(level) instanceof Open o)) return answer(open(level));
        LuaTable out = new LuaTable();
        LuaTable[] items = new LuaTable[o.view.kinds()];
        String[] names = new String[items.length];
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int n = 0;
        for (int z = 0; z < o.view.length; z++) for (int x = 0; x < o.view.width; x++) {
            int kind = o.view.kind(x, y - 1, z);
            if (kind == 0) continue;
            BlockState want = o.view.state(kind);
            m.setWithOffset(o.at, x, y - 1, z);
            if (PlanMaterials.second(want) || level.isLoaded(m) && PlanView.same(want, level.getBlockState(m))) continue;
            if (names[kind] == null) {
                names[kind] = want.getBlock().getName().getString();
                if (possible(want)) items[kind] = table(PlanMaterials.of(want));
            }
            LuaTable t = new LuaTable();
            t.put("x", x + 1.0);
            t.put("y", (double) y);
            t.put("z", z + 1.0);
            t.put("block", BuiltInRegistries.BLOCK.getKey(want.getBlock()).toString());
            t.put("displayName", names[kind]);
            LuaTable material = CreateParts.belt(want) ? table(material(o, new BlockPos(x, y - 1, z), want)) : items[kind];
            t.put("possible", material != null);
            t.put("items", material == null ? new LuaTable() : material);
            out.set(++n, t);
        }
        return new Object[]{out};
    }

    private static boolean possible(BlockState s) {
        return PlanMaterials.possible(s) && !PlanMaterials.creativeOnly(s);
    }

    /** Material für den Block an dieser Stelle, bei Förderbändern für das ganze Band; null = dem Band fehlt ein Stück. */
    private static @Nullable Map<Item, Integer> material(Open o, BlockPos in, BlockState want) {
        if (!CreateParts.belt(want)) return PlanMaterials.of(want);
        List<BlockPos> chain = CreateParts.chain(o.view, in);
        if (chain == null) return null;
        Map<Item, Integer> all = new HashMap<>();
        for (BlockPos p : chain) PlanMaterials.of(o.state(p)).forEach((item, n) -> all.merge(item, n, Integer::sum));
        return all;
    }

    private static @Nullable LuaTable table(@Nullable Map<Item, Integer> material) {
        if (material == null) return null;
        LuaTable t = new LuaTable();
        material.forEach((item, n) -> t.put(BuiltInRegistries.ITEM.getKey(item).toString(), (double) n));
        return t;
    }

    /** Baut den Block, der laut Plan an diese Seite gehört, mit Material aus allen Fächern. Zwei Blöcke weit reicht er über freien Platz hinweg. */
    Object build(ServerLevel level, Direction dir, int distance) {
        if (!(open(level) instanceof Open o)) return answer(open(level))[1];
        BlockPos me = core.be.getBlockPos(), pos = me.relative(dir, distance);
        if (!level.isLoaded(pos)) return tr("Dort ist die Welt nicht geladen");
        BlockPos in = pos.subtract(o.at);
        int kind = o.view.kind(in.getX(), in.getY(), in.getZ());
        if (kind == 0) return tr("Hier kommt laut Bauplan nichts hin");
        BlockState want = o.view.state(kind), is = level.getBlockState(pos);
        if (PlanView.same(want, is)) return new RobotWorker(core, pos, dir, null, -1, 1, true);
        if (PlanMaterials.second(want)) return tr("Das entsteht mit der anderen Hälfte");
        if (!possible(want)) return tr("Das kann der Roboter nicht bauen: ") + want.getBlock().getName().getString();
        if (distance > 1 && !level.getBlockState(me.relative(dir)).canBeReplaced() || !is.canBeReplaced()) return tr("Da ist ein Block im Weg");
        Map<Item, Integer> need = material(o, in, want);
        if (need == null) return tr("Dem Förderband fehlt im Bauplan ein Stück");
        for (var n : need.entrySet()) if (core.items.countItem(n.getKey()) < n.getValue()) return tr("Es fehlt: ") + new ItemStack(n.getKey()).getHoverName().getString();
        BlockState state = want.getBlock() instanceof LiquidBlock ? want : PlanPlacer.prepare(level, pos, want);
        if (state == null) return tr("Der Block hält hier nicht");
        BlockPos second = PlanPlacer.second(pos, state);
        if (second != null && (!level.isLoaded(second) || !level.getBlockState(second).canBeReplaced())) return tr("Da ist ein Block im Weg");
        if (!level.isUnobstructed(state, pos, CollisionContext.empty())) return tr("Da steht jemand im Weg");
        // Förderbänder von Create lösen sich auf, wenn ein Stück fehlt: alle im selben Moment setzen
        Map<BlockPos, BlockState> rest = new LinkedHashMap<>();
        if (CreateParts.belt(want)) for (BlockPos p : CreateParts.chain(o.view, in)) {
            BlockPos to = o.at.offset(p);
            if (to.equals(pos)) continue;
            if (!level.isLoaded(to)) return tr("Dort ist die Welt nicht geladen");
            BlockState s = PlanPlacer.prepare(level, to, o.state(p));
            if (s == null || !level.getBlockState(to).canBeReplaced()) return tr("Da ist ein Block im Weg");
            if (!level.isUnobstructed(s, to, CollisionContext.empty())) return tr("Da steht jemand im Weg");
            rest.put(to, s);
        }
        Object done = RobotHand.with(level, core, dir, main(want, need), p -> {
            if (!RobotHand.mayBuild(level, p, pos, state) || second != null && !RobotHand.mayBuild(level, p, second, state)) return tr("Hier darf der Roboter nicht arbeiten");
            for (var r : rest.entrySet()) if (!RobotHand.mayBuild(level, p, r.getKey(), r.getValue())) return tr("Hier darf der Roboter nicht arbeiten");
            if (!core.pay(ENERGY * (1 + rest.size()))) return tr("Zu wenig Strom");
            if (!PlanPlacer.place(level, pos, state, p.getMainHandItem(), p)) return tr("Hier lässt sich das nicht setzen");
            rest.forEach((to, s) -> PlanPlacer.place(level, to, s, ItemStack.EMPTY, p));
            return true;
        });
        if (done instanceof String) return done;
        need.forEach(this::use);
        return new RobotWorker(core, pos, dir, null, -1, RobotWorker.SHORT, true);
    }

    /** Der Gegenstand für die Hand: der zum Block passende, sonst irgendeiner davon. */
    private ItemStack main(BlockState want, Map<Item, Integer> need) {
        Item item = need.containsKey(want.getBlock().asItem()) ? want.getBlock().asItem() : need.keySet().iterator().next();
        for (int i = 0; i < RobotCore.ITEMS; i++) if (core.items.getItem(i).is(item)) return core.items.getItem(i).copyWithCount(1);
        return new ItemStack(item);
    }

    /** Verbraucht das Material; leere Eimer kommen zurück. */
    private void use(Item item, int count) {
        for (int i = 0; i < RobotCore.ITEMS && count > 0; i++) {
            if (core.items.getItem(i).is(item)) count -= core.items.removeItem(i, count).getCount();
        }
        if (!(item instanceof BucketItem) && !(item instanceof SolidBucketItem)) return;
        ItemStack rest = core.items.addItem(new ItemStack(Items.BUCKET));
        if (!rest.isEmpty()) net.minecraft.world.level.block.Block.popResource(core.be.getLevel(), core.be.getBlockPos(), rest);
    }
}
