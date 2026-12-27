package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.block.MonitorBlock;
import de.marcel1853.crazypc.block.MonitorTouch;
import de.marcel1853.crazypc.computer.Pointer;
import de.marcel1853.crazypc.keyboard.KeyboardLink;
import de.marcel1853.crazypc.network.ComputerActionPayload;
import de.marcel1853.crazypc.network.MonitorInputPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import de.marcel1853.crazypc.port.ClientPacketDistributor;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Maus im Tippmodus: Der Zeiger bedient den Monitor, auf den er in der Welt zeigt, oder das kleine Vorschaubild. */
final class TypingMouse {
    /** So oft (Ticks) meldet eine ruhig gehaltene Taste, dass sie noch gedrückt ist. */
    private static final int KEEP = 5;
    /** Projektion mal Blickdrehung des letzten Bildes. */
    private static final Matrix4f VIEW = new Matrix4f();
    private final ClientComputer computer;
    private double mx, my;
    private int button, quiet;
    private boolean onPreview;
    private @Nullable Vec3 last;
    private int lastX = -1, lastY = -1;
    /** Vorschaubild: Ecke und Größe eines Zeichenfelds; cell = 0, wenn sie aus ist. */
    private double px, py, cell;

    TypingMouse(ClientComputer computer) {
        this.computer = computer;
    }

    static void register(net.neoforged.bus.api.IEventBus bus) {
        bus.addListener((RenderLevelStageEvent e) -> {
            if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) e.getProjectionMatrix().mul(e.getModelViewMatrix(), VIEW);
        });
    }

    void preview(double x, double y, double scale) {
        px = x;
        py = y;
        cell = scale;
    }

    void moved(double x, double y) {
        mx = x;
        my = y;
    }

    private int @Nullable [] previewAt() {
        if (cell <= 0) return null;
        int x = (int) Math.floor((mx - px) / cell / TerminalView.CELL_W * Pointer.STEPS), y = (int) Math.floor((my - py) / cell / TerminalView.CELL_H * Pointer.STEPS);
        var t = computer.terminal;
        return x < 0 || y < 0 || x >= t.getWidth() * Pointer.STEPS || y >= t.getHeight() * Pointer.STEPS ? null : new int[]{x, y};
    }

    /** Vorderseite eines erweiterten Monitors unter dem Mauszeiger. */
    private static @Nullable BlockHitResult target(double mx, double my) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        var camera = mc.gameRenderer.getMainCamera();
        double w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        return clip(mc, camera.getPosition(), ray(VIEW, (float) (2 * mx / w - 1), (float) (1 - 2 * my / h), new Vector3f(0, 0, -1).rotate(camera.rotation())));
    }

    /** Blickrichtung durch einen Punkt des Fensters (−1 bis 1), immer nach vorn. */
    static Vector3f ray(Matrix4f viewProjection, float x, float y, Vector3f look) {
        Vector3f dir = viewProjection.invert(new Matrix4f()).transformProject(new Vector3f(x, y, 0.5f)).normalize();
        return dir.dot(look) < 0 ? dir.negate() : dir;
    }

    private static @Nullable BlockHitResult clip(Minecraft mc, Vec3 from, Vector3f dir) {
        Vec3 to = from.add(dir.x * KeyboardLink.MOUSE_RANGE, dir.y * KeyboardLink.MOUSE_RANGE, dir.z * KeyboardLink.MOUSE_RANGE);
        BlockHitResult hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
        if (hit.getType() != HitResult.Type.BLOCK) return null;
        BlockState st = mc.level.getBlockState(hit.getBlockPos());
        return st.getBlock() instanceof MonitorBlock b && b.advanced && hit.getDirection() == st.getValue(MonitorBlock.FACING) ? hit : null;
    }

    private void terminal(int action, int a, int[] at) {
        ClientPacketDistributor.sendToServer(new ComputerActionPayload(computer.pos, computer.slot, action, a, at[0], at[1], ""));
    }

    private static void monitor(BlockPos pos, Vec3 hit, int action, int amount) {
        ClientPacketDistributor.sendToServer(new MonitorInputPayload(pos, hit, action, amount));
    }

    void click(double x, double y, int b) {
        moved(x, y);
        release();
        int[] at = previewAt();
        if (at != null) {
            button = b;
            onPreview = true;
            remember(at);
            terminal(ComputerActionPayload.MOUSE_CLICK, b, at);
            return;
        }
        BlockHitResult hit = target(mx, my);
        if (hit == null) return;
        button = b;
        onPreview = false;
        last = hit.getLocation();
        quiet = 0;
        monitor(hit.getBlockPos(), last, MonitorTouch.TOUCH, b);
    }

    void release() {
        if (button == 0) return;
        if (onPreview) terminal(ComputerActionPayload.MOUSE_UP, button, new int[]{lastX, lastY});
        else monitor(BlockPos.ZERO, Vec3.ZERO, MonitorTouch.UP, 0);
        button = 0;
    }

    void scroll(double x, double y, double amount) {
        if (amount == 0) return;
        moved(x, y);
        int dir = amount > 0 ? -1 : 1;
        int[] at = previewAt();
        if (at != null) {
            terminal(ComputerActionPayload.MOUSE_SCROLL, dir, at);
            return;
        }
        BlockHitResult hit = target(mx, my);
        if (hit != null) monitor(hit.getBlockPos(), hit.getLocation(), MonitorTouch.SCROLL, dir);
    }

    private void remember(int[] at) {
        lastX = at[0];
        lastY = at[1];
    }

    /** Bewegung melden, höchstens 20-mal pro Sekunde. */
    void tick() {
        int[] at = previewAt();
        if (at != null || button != 0 && onPreview) {
            if (button != 0 && onPreview && at != null && Math.abs(at[0] - lastX) + Math.abs(at[1] - lastY) >= 4) {
                remember(at);
                terminal(ComputerActionPayload.MOUSE_DRAG, button, at);
            }
            return;
        }
        BlockHitResult hit = target(mx, my);
        quiet++;
        if (hit == null || last != null && last.distanceToSqr(hit.getLocation()) < 1e-6 && (button == 0 || quiet < KEEP)) return;
        quiet = 0;
        last = hit.getLocation();
        monitor(hit.getBlockPos(), last, button != 0 ? MonitorTouch.DRAG : MonitorTouch.MOVE, 0);
    }
}
