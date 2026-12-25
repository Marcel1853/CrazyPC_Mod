package de.marcel1853.crazypc.port;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jspecify.annotations.Nullable;

/** Fenster mit Item-Plätzen und den Methoden neuerer Minecraft-Versionen. */
public abstract class PortContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    private final ClickState clicks = new ClickState();
    private @Nullable GuiGraphicsExtractor current;

    protected PortContainerScreen(T menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    protected PortContainerScreen(T menu, Inventory inventory, Component title, int w, int h) {
        super(menu, inventory, title);
        imageWidth = w;
        imageHeight = h;
        inventoryLabelY = h - 94;
    }

    private GuiGraphicsExtractor wrap(GuiGraphics real) {
        return current != null && current.real == real ? current : new GuiGraphicsExtractor(real);
    }

    @Override
    public final void render(GuiGraphics real, int mx, int my, float a) {
        GuiGraphicsExtractor g = current = new GuiGraphicsExtractor(real);
        extractRenderState(g, mx, my, a);
        g.finish();
        current = null;
    }

    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        super.render(g.real, mx, my, a);
        extractTooltip(g, mx, my);
    }

    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        renderTooltip(g.real, mx, my);
    }

    @Override
    public final void renderBackground(GuiGraphics real, int mx, int my, float a) {
        extractBackground(wrap(real), mx, my, a);
    }

    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
        super.renderBackground(g.real, mx, my, a);
    }

    @Override
    protected final void renderBg(GuiGraphics g, float a, int mx, int my) {
    }

    @Override
    protected final void renderLabels(GuiGraphics real, int mx, int my) {
        real.drawManaged(() -> extractLabels(wrap(real), mx, my));
    }

    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        super.renderLabels(g.real, mx, my);
    }

    @Override
    public final boolean mouseClicked(double x, double y, int button) {
        return mouseClicked(MouseButtonEvent.now(x, y, button), clicks.isDouble(button));
    }

    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        return super.mouseClicked(e.x(), e.y(), e.button());
    }

    @Override
    public final boolean mouseReleased(double x, double y, int button) {
        return mouseReleased(MouseButtonEvent.now(x, y, button));
    }

    public boolean mouseReleased(MouseButtonEvent e) {
        return super.mouseReleased(e.x(), e.y(), e.button());
    }

    @Override
    public final boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return mouseDragged(MouseButtonEvent.now(x, y, button), dx, dy);
    }

    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        return super.mouseDragged(e.x(), e.y(), e.button(), dx, dy);
    }

    @Override
    public final boolean keyPressed(int key, int scan, int mods) {
        return keyPressed(new KeyEvent(key, scan, mods));
    }

    public boolean keyPressed(KeyEvent e) {
        return super.keyPressed(e.key(), e.scancode(), e.modifiers());
    }

    @Override
    public final boolean keyReleased(int key, int scan, int mods) {
        return keyReleased(new KeyEvent(key, scan, mods));
    }

    public boolean keyReleased(KeyEvent e) {
        return super.keyReleased(e.key(), e.scancode(), e.modifiers());
    }

    @Override
    public final boolean charTyped(char c, int mods) {
        int code = clicks.codepoint(c);
        return code < 0 || charTyped(new CharacterEvent(code));
    }

    public boolean charTyped(CharacterEvent e) {
        boolean used = false;
        for (char c : e.codepointAsString().toCharArray()) used |= super.charTyped(c, 0);
        return used;
    }
}
