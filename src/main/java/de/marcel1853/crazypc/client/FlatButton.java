package de.marcel1853.crazypc.client;

import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

/** Flacher Button im CrazyPC-Stil. Wird vom Screen selbst gezeichnet und abgefragt. */
public final class FlatButton {
    public int x, y, w, h;
    public String label;
    public int accent;
    public boolean primary;
    public boolean visible = true;
    private final Runnable action;

    public FlatButton(String label, int accent, boolean primary, Runnable action) {
        this.label = label;
        this.accent = accent;
        this.primary = primary;
        this.action = action;
    }

    public FlatButton at(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        return this;
    }

    /** Breite passend zum Text. */
    public static int widthFor(Font font, String label) {
        return font.width(label) + 14;
    }

    public boolean isHovered(double mx, double my) {
        return visible && mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public void draw(GuiGraphicsExtractor g, Font font, int mx, int my) {
        if (!visible) return;
        boolean hover = isHovered(mx, my);
        int fill, border, text, accent = Theme.tone(this.accent);
        if (primary) {
            fill = hover ? Theme.mix(accent, 0xFFFFFFFF, 0.15) : accent;
            border = fill;
            text = 0xFF0B0E13;
        } else {
            fill = hover ? Theme.alpha(accent, 0x33) : Theme.PANEL_LIGHT;
            border = hover ? accent : Theme.BORDER;
            text = hover ? Theme.TEXT : Theme.mix(Theme.TEXT, Theme.MUTED, 0.3);
        }
        Theme.card(g, x, y, w, h, 3, fill, border);
        g.text(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2 + 1, text, false);
    }

    /** Aktion ohne Klick auslösen (z. B. aus einem Menü). */
    public void run() {
        action.run();
    }

    /** Führt die Aktion aus, wenn der Klick den Button trifft. */
    public boolean click(double mx, double my) {
        if (!isHovered(mx, my)) return false;
        action.run();
        return true;
    }
}
