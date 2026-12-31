package de.marcel1853.crazypc.client.plan;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.network.PlanPlacePayload;
import de.marcel1853.crazypc.plan.BuildPlan;
import de.marcel1853.crazypc.plan.BuildPlanItem;
import de.marcel1853.crazypc.plan.PlanCapture;
import de.marcel1853.crazypc.plan.PlanInfo;
import de.marcel1853.crazypc.plan.PlanPlace;
import de.marcel1853.crazypc.plan.PlanView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Hologramm des Bauplans in der Hand. Noch nicht festgesetzt folgt es dem Blick; danach vergleicht es sich mit der Welt:
 * Fertiges verschwindet, Falsches wird rot. Gerechnet wird in kleinen Stücken je Tick und nur mit dem Plan in der Hand.
 */
public final class PlanHologram {
    private PlanHologram() {
    }

    /** Ort im Bauwerk, offene Seiten als Bits; wrong = hier steht etwas anderes. */
    public record Ghost(int x, int y, int z, BlockState state, int sides, boolean wrong) {
    }

    private static final int REACH = 48, MAX_QUADS = 16_000, WORK = 60_000, MIN_RADIUS = 12, MAX_RADIUS = 160;

    private static @Nullable PlanView view;
    private static @Nullable BlockPos origin;
    private static List<Ghost> ghosts = List.of();
    /** Drehung, solange der Plan noch dem Blick folgt. */
    private static int turn;
    private static boolean fixed;
    private static int ticks;

    // laufender Durchgang
    private static List<Ghost> next = new ArrayList<>();
    private static int cell, quads, radius = 64;
    private static int[] missing = {};
    private static int far;
    // Ergebnis des letzten ganzen Durchgangs
    private static int @Nullable [] open;
    private static int unloaded;

    public static List<Ghost> ghosts() {
        return origin == null ? List.of() : ghosts;
    }

    public static @Nullable BlockPos origin() {
        return origin;
    }

    static @Nullable PlanView view() {
        return view;
    }

    /** Je Blockzustand: wie viele fehlen noch? null, solange noch gezählt wird. */
    static int @Nullable [] open() {
        return open;
    }

    /** Blöcke in Gegenden, die gerade nicht geladen sind. */
    static int unloaded() {
        return unloaded;
    }

    static @Nullable InteractionHand hand(LocalPlayer p) {
        for (InteractionHand h : InteractionHand.values()) {
            ItemStack s = p.getItemInHand(h);
            if (s.getItem() instanceof BuildPlanItem && s.has(ModComponents.PLAN.get())) return h;
        }
        return null;
    }

    public static void reset() {
        view = null;
        origin = null;
        restart(true);
        ClientPlans.reset();
    }

    private static void restart(boolean blank) {
        next = new ArrayList<>();
        cell = quads = far = 0;
        missing = new int[view == null ? 0 : view.kinds()];
        open = null;
        if (blank) ghosts = List.of();
    }

    public static void tick() {
        LocalPlayer p = Minecraft.getInstance().player;
        InteractionHand hand = p == null ? null : hand(p);
        if (hand == null) {
            origin = null;
            return;
        }
        ticks++;
        ItemStack s = p.getItemInHand(hand);
        PlanInfo info = s.get(ModComponents.PLAN.get());
        PlanPlace place = s.get(ModComponents.PLAN_PLACE.get());
        BuildPlan plan = ClientPlans.get(info.id());
        if (plan == null) {
            origin = null;
            if (ticks % 20 == 0) say(p, ClientPlans.lost(info.id()) ? tr("Diesen Bauplan gibt es nicht mehr") : tr("Bauplan wird geladen …"));
            return;
        }
        int now = place == null ? turn : place.turn();
        if (view == null || view.plan != plan || view.turn != now) {
            view = new PlanView(plan, now);
            restart(true);
        }
        BlockPos at = place == null ? aim(p) : place.level().equals(p.level().dimension()) ? place.at() : null;
        if (fixed != (place != null) || place != null && !place.at().equals(origin)) restart(false);
        fixed = place != null;
        if (place == null) {
            open = null;
            if (ticks % 40 == 1) say(p, tr("Rechtsklick: festsetzen · Schleichen + Mausrad: drehen"));
        }
        origin = at;
        if (at != null) scan(p, at, place != null);
    }

    private static void say(LocalPlayer p, String text) {
        p.sendOverlayMessage(Component.literal(text));
    }

    private static @Nullable BlockPos aim(LocalPlayer p) {
        HitResult hit = p.pick(REACH, 1, false);
        if (!(hit instanceof BlockHitResult b) || hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos base = p.level().getBlockState(b.getBlockPos()).canBeReplaced() ? b.getBlockPos() : b.getBlockPos().relative(b.getDirection());
        return PlanPlace.ahead(base, p.getDirection(), view.width, view.length);
    }

    /** Ein Stück des Bauwerks durchgehen; am Ende das Ergebnis zeigen und von vorn beginnen. */
    private static void scan(LocalPlayer p, BlockPos at, boolean compare) {
        Level level = p.level();
        double ex = p.getX() - at.getX(), ey = p.getEyeY() - at.getY(), ez = p.getZ() - at.getZ();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int work = WORK, cells = view.cells();
        while (work > 0 && cell < cells) {
            int c = cell++, kind = view.kind(c);
            work--;
            if (kind == 0) continue;
            work -= 6;
            view.pos(c, m);
            int x = m.getX(), y = m.getY(), z = m.getZ();
            BlockState want = view.state(kind);
            boolean wrong = false;
            if (compare) {
                m.move(at);
                if (PlanCapture.loaded(level, m)) {
                    BlockState is = level.getBlockState(m);
                    if (PlanView.same(want, is)) continue;
                    wrong = !is.canBeReplaced() && !is.is(want.getBlock());
                } else {
                    far++;
                }
            }
            missing[kind]++;
            double dx = x + 0.5 - ex, dy = y + 0.5 - ey, dz = z + 0.5 - ez;
            if (dx * dx + dy * dy + dz * dz > radius * radius || quads >= MAX_QUADS) continue;
            int sides = wrong ? 63 : view.openSides(x, y, z);
            if (sides == 0) continue;   // ganz verdeckt
            next.add(new Ghost(x, y, z, want, sides, wrong));
            quads += wrong || view.full(kind) ? Integer.bitCount(sides) : 10;
        }
        if (cell < cells) return;
        // zu viel für ein Bild: beim nächsten Mal nur näher am Spieler, sonst wieder weiter
        if (quads >= MAX_QUADS) radius = Math.max(MIN_RADIUS, radius * 3 / 4);
        else if (quads < MAX_QUADS / 2) radius = Math.min(MAX_RADIUS, radius * 5 / 4);
        List<Ghost> found = next;
        int[] left = missing;
        int away = far;
        restart(false);
        if (!found.equals(ghosts)) ghosts = found;   // gleiche Liste behalten, dann muss das Bild nicht neu entstehen
        open = compare ? left : null;
        unloaded = away;
    }

    // ---------------- Bedienung ----------------

    /** Rechtsklick mit dem Bauplan: festsetzen, danach das Fenster öffnen. */
    public static void click(InteractionHand hand) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || hand(p) != hand || view == null) return;
        if (p.getItemInHand(hand).has(ModComponents.PLAN_PLACE.get()) || origin == null) {
            PlanScreen.open(hand);
            return;
        }
        put(p, hand, new PlanPlace(p.level().dimension(), origin, turn));
        say(p, tr("Festgesetzt · Schleichen + Mausrad: verschieben · Rechtsklick: Material"));
    }

    /** Schleichen + Mausrad: drehen oder, wenn es festgesetzt ist, in Blickrichtung schieben. */
    public static void scroll(InputEvent.MouseScrollingEvent e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (e.isCanceled() || mc.gui.screen() != null || p == null || !p.isShiftKeyDown() || e.getScrollDeltaY() == 0) return;
        InteractionHand hand = hand(p);
        if (hand == null) return;
        int step = e.getScrollDeltaY() > 0 ? 1 : -1;
        PlanPlace place = p.getItemInHand(hand).get(ModComponents.PLAN_PLACE.get());
        if (place == null) {
            turn = turn + step & 3;
        } else {
            Direction look = Direction.orderedByNearest(p)[0];
            put(p, hand, new PlanPlace(place.level(), place.at().relative(look, step), place.turn()));
        }
        e.setCanceled(true);   // die Schnellleiste soll dabei stehen bleiben
    }

    /** Dreht den Plan in der Hand um seine Mitte. */
    static void rotate(LocalPlayer p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        PlanPlace place = s.get(ModComponents.PLAN_PLACE.get());
        PlanInfo info = s.get(ModComponents.PLAN.get());
        if (place == null || info == null) turn = turn + 1 & 3;
        else put(p, hand, place.turned(info));
    }

    /** Löst den Plan: Das Hologramm folgt wieder dem Blick und behält seine Drehung. */
    static void release(LocalPlayer p, InteractionHand hand) {
        PlanPlace place = p.getItemInHand(hand).get(ModComponents.PLAN_PLACE.get());
        if (place != null) turn = place.turn();
        put(p, hand, null);
    }

    private static void put(LocalPlayer p, InteractionHand hand, @Nullable PlanPlace place) {
        BlockPos at = place == null ? null : place.at();
        BuildPlanItem.place(p, hand, at, place == null ? 0 : place.turn());   // gleich zeigen, der Server zieht nach
        ClientPacketDistributor.sendToServer(new PlanPlacePayload(hand == InteractionHand.OFF_HAND, at != null, at == null ? BlockPos.ZERO : at, place == null ? 0 : place.turn()));
    }
}
