package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.client.settings.SettingsScreen;
import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Kleiner Lautsprecher-Knopf in Radio- und Boxenfenstern: öffnet die Seite „Ton“ in {@link SettingsScreen}. */
final class SoundButton {
    static final int SIZE = 11;
    private int x, y;

    private boolean over(double mx, double my) {
        return mx >= x && mx < x + SIZE && my >= y && my < y + SIZE;
    }

    void draw(GuiGraphicsExtractor g, Font font, int x, int y, int mx, int my) {
        this.x = x;
        this.y = y;
        boolean hover = over(mx, my);
        int c = hover ? Theme.TEXT : Theme.MUTED;
        Theme.card(g, x, y, SIZE, SIZE, 3, hover ? Theme.alpha(Theme.ACCENT, 0x55) : Theme.PANEL_LIGHT, hover ? Theme.ACCENT : Theme.BORDER);
        g.fill(x + 2, y + 4, x + 4, y + 7, c);          // Lautsprecher mit Schallwelle
        g.fill(x + 4, y + 3, x + 5, y + 8, c);
        g.fill(x + 5, y + 2, x + 6, y + 9, c);
        g.fill(x + 7, y + 4, x + 8, y + 7, c);
        if (hover) g.setTooltipForNextFrame(font, font.split(Component.literal(tr("Ton-Einstellungen: eigene Lautstärke, Bass, Bewegung der Boxen und Vorgaben des Servers")), 180), mx, my);
    }

    boolean click(double mx, double my) {
        if (!over(mx, my)) return false;
        SettingsScreen.openSound();
        return true;
    }
}
