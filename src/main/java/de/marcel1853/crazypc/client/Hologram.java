package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.gps.GpsPlan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Bauplan der GPS-Station als Hologramm in der Welt, gestartet aus dem Handbuch und nur für einen selbst sichtbar.
 * Schritt für Schritt zeigt immer die unterste unfertige Ebene, sonst ist alles zugleich zu sehen.
 */
public final class Hologram {
    /** Durchsichtiger Block; {@code blocked} = dort steht noch etwas anderes. */
    public record Ghost(BlockPos at, BlockState state, boolean blocked) {
    }

    /** Hinweis, der an einer Stelle in der Welt schwebt. */
    public record Label(Vec3 at, Component text) {
    }

    /** Vorschlag im Plan; beide dürfen auch woanders auf bzw. im Fundament stehen. */
    private static final BlockPos PORT = new BlockPos(1, 0, -3), CONSOLE = new BlockPos(-2, 1, -3);
    private static final int REACH = 24, NEAR = 32;

    private static boolean steps, placing;
    private static @Nullable BlockPos center;
    private static @Nullable Level world;
    private static List<Ghost> ghosts = List.of();
    private static List<Label> labels = List.of();
    private static int ticks;

    private Hologram() {
    }

    public static List<Ghost> ghosts() {
        return ghosts;
    }

    public static List<Label> labels() {
        return labels;
    }

    /** Knöpfe im Handbuch: steps, all, remove. Ein schon stehendes Hologramm wechselt nur die Ansicht. */
    public static void command(String what) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.player.closeContainer();
        if (what.equals("remove")) {
            clear();
            return;
        }
        steps = what.equals("steps");
        if (center == null || world != mc.level) {
            clear();
            placing = true;
            world = mc.level;
        }
        ticks = 0;
    }

    static void clear() {
        placing = false;
        center = null;
        world = null;
        ghosts = List.of();
        labels = List.of();
    }

    /** Beim Aufstellen gehört der Rechtsklick dem Hologramm. */
    static void click(InputEvent.InteractionKeyMappingTriggered e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (!placing || p == null || !e.isUseItem()) return;
        e.setCanceled(true);
        e.setSwingHand(false);
        if (p.isShiftKeyDown()) clear();
        else if (center != null) placing = false;
        ticks = 0;
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (world == null) return;
        if (mc.level != world || mc.player == null) {
            clear();
            return;
        }
        if (placing) {
            aim(mc.player);
            if (ticks % 20 == 0) mc.player.displayClientMessage(Component.literal(tr("Rechtsklick: Hologramm hier hinstellen · Schleichen + Rechtsklick: abbrechen")), true);
        }
        if (center != null && (placing || ticks % 5 == 0)) build(mc.player, center);
        ticks++;
    }

    private static void aim(LocalPlayer p) {
        HitResult hit = p.pick(REACH, 1, false);
        if (!(hit instanceof BlockHitResult b) || hit.getType() != HitResult.Type.BLOCK) {
            center = null;
            ghosts = List.of();
            labels = List.of();
            return;
        }
        BlockState s = p.level().getBlockState(b.getBlockPos());
        center = s.canBeReplaced() || GpsPlan.isFloor(s) ? b.getBlockPos() : b.getBlockPos().relative(b.getDirection());
    }

    /** Was fehlt noch, und was davon gehört zum aktuellen Schritt? */
    private static void build(LocalPlayer p, BlockPos mid) {
        Level level = p.level();
        boolean port = false, console = false;
        for (GpsPlan.Spot s : GpsPlan.SPOTS) {
            if (s.part() != GpsPlan.Part.FOUNDATION) continue;
            BlockPos at = mid.offset(s.at());
            port |= level.getBlockState(at).is(ModBlocks.GPS_PORT.get());
            console |= level.getBlockState(at.above()).is(ModBlocks.GPS_CONSOLE.get());
        }
        List<Ghost> out = new ArrayList<>();
        List<Label> notes = new ArrayList<>();
        Map<GpsPlan.Part, Integer> count = new EnumMap<>(GpsPlan.Part.class);
        int step = -1;
        for (int y = 0; y <= GpsPlan.DISH_Y && (step < 0 || !steps || placing); y++) {
            boolean open = false;
            for (GpsPlan.Spot s : GpsPlan.SPOTS) {
                if (s.at().getY() != y) continue;
                BlockPos at = mid.offset(s.at());
                BlockState now = level.getBlockState(at);
                if (!port && s.at().equals(PORT)) {
                    if (!now.is(ModBlocks.GPS_FOUNDATION.get())) out.add(ghost(at, now, ModBlocks.GPS_PORT.get().defaultBlockState()));
                    notes.add(note(at, "Anschlussblock: Diesen Platz kannst du frei wählen, er darf jedes Fundament ersetzen"));
                    if (step < 0) count.merge(GpsPlan.Part.PORT, 1, Integer::sum);
                    open = true;
                    continue;
                }
                if (s.fits(now)) continue;
                boolean extra = s.at().equals(GpsPlan.SECOND_AMPLIFIER);
                if (extra && now.is(de.marcel1853.crazypc.core.init.ModBlocks.GPS_RAIL.get())) continue;   // Schiene statt zweitem Verstärker ist erlaubt
                out.add(ghost(at, now, s.state()));
                if (extra) notes.add(note(at, "Zweiter Signalverstärker: Atomuhr wird doppelt so schnell warm, darf fehlen"));
                open |= !extra;
                if (step < 0) count.merge(s.part(), 1, Integer::sum);
            }
            if (y == 1 && !console) {
                BlockPos at = mid.offset(CONSOLE);
                out.add(ghost(at, level.getBlockState(at), ModBlocks.GPS_CONSOLE.get().defaultBlockState()));
                notes.add(note(at, "Steuerpult: geht an jeder freien Stelle auf dem Fundament"));
                open = true;
            }
            if (open && step < 0) step = y;
            if (step < 0 && steps && !placing) {   // Ebene fertig bis auf den freiwilligen Verstärker
                out.clear();
                notes.clear();
                count.clear();
            }
        }
        ghosts = List.copyOf(out);
        labels = List.copyOf(notes);
        if (placing || ticks % 20 != 0 || !p.blockPosition().closerThan(mid, NEAR)) return;
        if (step < 0) {
            p.displayClientMessage(Component.literal(tr("GPS-Station fertig gebaut")), true);
            clear();
        } else if (steps) {
            String need = count.entrySet().stream().map(e -> e.getValue() + " × " + tr(e.getKey().label)).collect(Collectors.joining(", "));
            if (step == 1 && !console) need += (need.isEmpty() ? "" : ", ") + "1 × " + tr("Steuerpult");
            p.displayClientMessage(Component.literal(tr("Schritt ") + (step + 1) + tr(" von ") + (GpsPlan.DISH_Y + 1) + ": " + need), true);
        }
    }

    private static Ghost ghost(BlockPos at, BlockState now, BlockState state) {
        // Falscher Block: voller Würfel statt des Bauteils, sonst verschwindet ein dünnes Teil im Block
        boolean blocked = !now.canBeReplaced();
        return new Ghost(at, blocked ? net.minecraft.world.level.block.Blocks.SNOW_BLOCK.defaultBlockState() : state, blocked);
    }

    private static Label note(BlockPos at, String text) {
        return new Label(Vec3.atBottomCenterOf(at).add(0, 1.9, 0), Component.literal(tr(text)));
    }
}
