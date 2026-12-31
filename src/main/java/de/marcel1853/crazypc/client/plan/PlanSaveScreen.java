package de.marcel1853.crazypc.client.plan;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.client.FlatButton;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.plan.BuildPlan;
import de.marcel1853.crazypc.plan.PlanCapture;
import de.marcel1853.crazypc.plan.PlanException;
import de.marcel1853.crazypc.plan.PlanUploads;
import de.marcel1853.crazypc.plan.PlanWriter;
import net.minecraft.client.Minecraft;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import de.marcel1853.crazypc.port.KeyEvent;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.Util;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

/** Kleines Fenster nach dem Anklicken beider Ecken: Name eintippen, speichern. */
public class PlanSaveScreen extends de.marcel1853.crazypc.port.PortScreen {
    private static final int W = 250, H = 100;

    private final FlatButton save = new FlatButton(tr("Speichern"), Theme.ACCENT, true, this::save);
    private final FlatButton again = new FlatButton(tr("Neue Ecken"), Theme.WARN, false, this::again);
    private @Nullable EditBox name;
    private @Nullable BuildPlan plan;
    private @Nullable String error;
    private boolean busy;

    private PlanSaveScreen() {
        super(Component.literal(tr("Bauwerk speichern")));
        try {
            plan = PlanCapture.read(Minecraft.getInstance().level, PlanFrame.first(), PlanFrame.second());
        } catch (PlanException e) {
            error = e.getMessage();
        }
    }

    static void open() {
        Minecraft.getInstance().setScreen(new PlanSaveScreen());
    }

    @Override
    protected void init() {
        String old = name == null ? "" : name.getValue();
        name = new EditBox(font, (width - W) / 2 + 16, (height - H) / 2 + 47, W - 32, 12, title);
        name.setMaxLength(60);
        name.setBordered(false);
        name.setValue(old);
        name.visible = plan != null;
        addWidget(name);
        if (plan != null) setInitialFocus(name);
    }

    private void again() {
        PlanFrame.reset();
        onClose();
    }

    /** Packen und Schreiben im Hintergrund, große Bauwerke hielten sonst das Bild an. */
    private void save() {
        if (plan == null || busy) return;
        busy = true;
        BuildPlan p = plan;
        String title = name.getValue();
        CompletableFuture.supplyAsync(() -> {
            byte[] data = PlanWriter.write(p);
            if (data.length > PlanUploads.MAX_BYTES) return new Saved(null, "Das Bauwerk ist zu groß");
            try {
                return new Saved(PlanFolder.save(title, data), null);
            } catch (IOException | RuntimeException e) {
                CrazyPC.LOGGER.warn("Bauwerk {} kann nicht gespeichert werden", title, e);
                return new Saved(null, "Das Bauwerk kann nicht gespeichert werden");
            }
        }, Util.backgroundExecutor()).thenAcceptAsync(s -> {
            busy = false;
            error = s.error;
            if (s.file == null) return;
            PlanFrame.reset();
            var player = Minecraft.getInstance().player;
            if (player != null) player.displayClientMessage(Component.literal(tr("Gespeichert, zum Drucken in der App „Baupläne“: ") + s.file), true);
            if (Minecraft.getInstance().screen == this) onClose();
        }, Minecraft.getInstance());
    }

    private record Saved(@Nullable String file, @Nullable String error) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        super.extractRenderState(g, mx, my, a);
        int x = (width - W) / 2, y = (height - H) / 2;
        Theme.window(g, x, y, W, H);
        g.text(font, title.getString(), x + 10, y + 9, Theme.TEXT, false);
        if (plan != null) {
            g.text(font, plan.width + " × " + plan.height + " × " + plan.length + "   " + String.format(Lang.locale(), "%,d", plan.blocks()) + tr(" Blöcke"), x + 10, y + 22, Theme.MUTED, false);
            Theme.round(g, x + 10, y + 41, W - 20, 18, 3, Theme.PANEL_LIGHT);
            if (name.getValue().isEmpty()) g.text(font, tr("Name des Bauwerks"), x + 18, y + 46, Theme.MUTED, false);
            name.render(g.real, mx, my, a);
        }
        if (error != null) g.text(font, font.plainSubstrByWidth(tr(error), W - 20), x + 10, y + (plan == null ? 40 : 65), Theme.BAD, false);
        int sw = FlatButton.widthFor(font, save.label), aw = FlatButton.widthFor(font, again.label);
        save.visible = plan != null && !busy;
        save.at(x + W - 10 - sw, y + H - 21, sw, 15);
        if (save.visible) save.draw(g, font, mx, my);
        again.at(x + 10, y + H - 21, aw, 15).draw(g, font, mx, my);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        return save.click(e.x(), e.y()) || again.click(e.x(), e.y()) || super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER) {
            save();
            return true;
        }
        return super.keyPressed(e);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
