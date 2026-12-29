package de.marcel1853.crazypc.client.os;

import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

/** Kurze Meldung unten rechts, verschwindet von selbst. */
final class Toast {
    private String text;
    private int color;
    private long until;

    void show(String text, int color) {
        this.text = text;
        this.color = color;
        until = Util.getMillis() + 2500;
    }

    /** {@code right} = rechter Rand der Meldung. */
    void draw(GuiGraphicsExtractor g, Font font, int right, int y) {
        if (text == null || Util.getMillis() > until) return;
        int w = font.width(text) + 18, x = right - w;
        Theme.card(g, x, y, w, 18, 4, Theme.PANEL_LIGHT, Theme.BORDER);
        g.fill(x + 1, y + 4, x + 3, y + 14, color);
        g.text(font, text, x + 10, y + 5, Theme.TEXT, false);
    }
}
