package de.marcel1853.crazypc.client.plan;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.plan.PlanCapture;
import de.marcel1853.crazypc.plan.PlanPaperItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.InputEvent;
import org.jspecify.annotations.Nullable;

/** Rahmen um ein eigenes Bauwerk: zwei Ecken mit Blaupausenpapier anklicken, danach speichern. Bleibt ganz auf dem PC des Spielers. */
public final class PlanFrame {
    private PlanFrame() {
    }

    /** Der Bereich zum Zeichnen: kleinste Ecke und Maße. */
    public record Box(BlockPos at, int width, int height, int length, boolean fits) {
        String size() {
            return width + " × " + height + " × " + length;
        }
    }

    private static final int REACH = 48;

    private static @Nullable ResourceKey<Level> level;
    private static @Nullable BlockPos first, second;
    private static @Nullable Box box;
    private static int ticks;

    /** Der Rahmen oder null, wenn nichts zu zeigen ist. */
    public static @Nullable Box box() {
        return box;
    }

    static @Nullable BlockPos first() {
        return first;
    }

    static @Nullable BlockPos second() {
        return second;
    }

    public static void reset() {
        level = null;
        first = second = null;
        box = null;
    }

    private static boolean holding(LocalPlayer p) {
        return p.getMainHandItem().getItem() instanceof PlanPaperItem || p.getOffhandItem().getItem() instanceof PlanPaperItem;
    }

    public static void tick() {
        LocalPlayer p = Minecraft.getInstance().player;
        box = null;
        if (p == null || first == null || !holding(p) || !p.level().dimension().equals(level)) return;
        BlockPos end = second != null ? second : aim(p);   // vor dem zweiten Klick folgt der Rahmen dem Blick
        if (end == null) end = first;
        box = new Box(BlockPos.min(first, end), Math.abs(first.getX() - end.getX()) + 1, Math.abs(first.getY() - end.getY()) + 1,
                Math.abs(first.getZ() - end.getZ()) + 1, PlanCapture.fits(first, end));
        if (ticks++ % 10 != 0) return;
        String help = !box.fits ? tr("zu groß") : second == null ? tr("Rechtsklick: zweite Ecke") : tr("Rechtsklick: speichern · Schleichen + Mausrad: Ecke verschieben");
        say(p, box.size() + " · " + help);
    }

    private static void say(LocalPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    private static @Nullable BlockPos aim(LocalPlayer p) {
        HitResult hit = p.pick(REACH, 1, false);
        return hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK ? b.getBlockPos() : null;
    }

    /** Rechtsklick mit dem Papier: erste Ecke, zweite Ecke, danach das Fenster zum Speichern. */
    public static void click() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        if (!p.level().dimension().equals(level)) reset();
        if (second != null) {
            PlanSaveScreen.open();
            return;
        }
        BlockPos at = aim(p);
        if (at == null) {
            say(p, tr("Schau auf einen Block"));
            return;
        }
        ticks = 0;
        if (first == null) {
            first = at;
            level = p.level().dimension();
        } else {
            second = at;
        }
    }

    /** Schleichen + Mausrad schiebt die zweite Ecke in Blickrichtung, zum Beispiel nach oben in die Luft. */
    public static void scroll(InputEvent.MouseScrollingEvent e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (e.isCanceled() || mc.screen != null || p == null || second == null || box == null || !p.isShiftKeyDown() || e.getScrollDeltaY() == 0) return;
        BlockPos to = second.relative(Direction.orderedByNearest(p)[0], e.getScrollDeltaY() > 0 ? 1 : -1);
        if (p.level().isInWorldBounds(to)) second = to;
        ticks = 0;
        e.setCanceled(true);
    }
}
