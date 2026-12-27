package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.client.wiki.WikiScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Kleines Fragezeichen neben dem Fenstertitel: erklärt das Gerät und öffnet die Wiki-Seite. */
public final class HelpButton {
    private static final int SIZE = 11;
    private int x, y;

    private boolean over(double mx, double my) {
        return mx >= x && mx < x + SIZE && my >= y && my < y + SIZE;
    }

    public void draw(GuiGraphicsExtractor g, Font font, int x, int y, int mx, int my, String text) {
        this.x = x;
        this.y = y;
        boolean hover = over(mx, my);
        Theme.card(g, x, y, SIZE, SIZE, 3, hover ? Theme.alpha(Theme.ACCENT, 0x55) : Theme.PANEL_LIGHT, hover ? Theme.ACCENT : Theme.BORDER);
        g.text(font, "?", x + 3, y + 2, hover ? Theme.TEXT : Theme.MUTED, false);
        if (hover) g.setTooltipForNextFrame(font, font.split(Component.literal((text.isEmpty() ? "" : text + "\n\n") + tr("Klick: Seite im Handbuch öffnen")), 200), mx, my);
    }

    public boolean click(double mx, double my, String page) {
        if (page.isEmpty() || !over(mx, my)) return false;
        var player = Minecraft.getInstance().player;
        if (player != null) player.closeContainer();
        WikiScreen.open(page);
        return true;
    }
}
