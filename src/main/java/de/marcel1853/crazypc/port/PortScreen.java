package de.marcel1853.crazypc.port;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Fenster mit den Methoden neuerer Minecraft-Versionen (extractRenderState, KeyEvent, …). */
public abstract class PortScreen extends Screen {
    private final ClickState clicks = new ClickState();

    protected PortScreen(Component title) {
        super(title);
    }

    @Override
    public final void render(GuiGraphics real, int mx, int my, float a) {
        GuiGraphicsExtractor g = new GuiGraphicsExtractor(real);
        extractBackground(g, mx, my, a);
        real.drawManaged(() -> extractRenderState(g, mx, my, a));   // sammelt gleichartige Flächen und Texte, viel schneller
        g.finish();
    }

    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        for (Renderable r : renderables) r.render(g.real, mx, my, a);
    }

    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
        renderBackground(g.real, mx, my, a);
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
