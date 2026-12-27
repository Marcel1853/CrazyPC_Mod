package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.enet.RadioBlockEntity;
import de.marcel1853.crazypc.enet.RadioKind;
import de.marcel1853.crazypc.enet.RadioStatusMenu;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Fenster von Funkmodul, Funkantenne und Sendemast: oben die Reichweite mit laufenden Funkwellen, darunter Zustand und Weiterleiten. */
public class RadioStatusScreen extends de.marcel1853.crazypc.port.PortContainerScreen<RadioStatusMenu> {
    private static final int WAVE_Y = 21, WAVE_H = 30, RELAY_Y = 98, NET_X = 124, NET_Y = 126, NET_W = 44;

    public RadioStatusScreen(RadioStatusMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 144);
    }

    private boolean overRelay(double mx, double my) {
        int x = (int) mx - leftPos, y = (int) my - topPos;
        return menu.kind().relay && x >= 8 && x < 168 && y >= RELAY_Y && y < RELAY_Y + 16;
    }

    private boolean overNet(double mx, double my) {
        int x = (int) mx - leftPos, y = (int) my - topPos;
        return x >= NET_X && x < NET_X + NET_W && y >= NET_Y && y < NET_Y + 14;
    }

    private static String num(int n) {
        return String.format(de.marcel1853.crazypc.Lang.locale(), "%,d", n);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = leftPos, y = topPos, mid = y + WAVE_Y + WAVE_H / 2;
        Theme.window(g, x, y, imageWidth, imageHeight);
        Theme.card(g, x + 8, y + WAVE_Y, 160, WAVE_H, 3, Theme.SLOT, menu.active() ? Theme.ACCENT : Theme.BORDER);
        g.fill(x + 19, mid - 7, x + 21, mid + 9, Theme.TEXT);   // kleine Antenne
        g.fill(x + 16, mid + 9, x + 24, mid + 11, Theme.TEXT);
        g.fill(x + 18, mid - 9, x + 22, mid - 6, menu.active() ? Theme.OK : Theme.BAD);
        int phase = (int) (System.currentTimeMillis() / 250 % 4);
        for (int i = 0; i < 3; i++) {   // Funkwellen als Bögen, beim Senden laufen sie nach außen
            int col = !menu.active() ? Theme.BORDER : i == phase ? Theme.ACCENT : Theme.alpha(Theme.ACCENT, 0x50), r = 4 + i * 3, wx = x + 25 + i * 4;
            g.fill(wx, mid - 8 - r / 2, wx + 1, mid - 5 - r / 2 + 1, col);
            g.fill(wx + 1, mid - 5 - r / 2 + 1, wx + 2, mid - 10 + r / 2 + 1, col);
            g.fill(wx, mid - 10 + r / 2 + 1, wx + 1, mid - 7 + r / 2 + 1, col);
        }
        Theme.card(g, x + NET_X, y + NET_Y, NET_W, 14, 3, overNet(mouseX, mouseY) ? Theme.PANEL_LIGHT : Theme.SLOT, menu.openNet() ? Theme.WARN : Theme.OK);
        if (menu.kind().relay) {
            Theme.card(g, x + 8, y + RELAY_Y, 160, 16, 3, overRelay(mouseX, mouseY) ? Theme.PANEL_LIGHT : Theme.SLOT, menu.relay() ? Theme.OK : Theme.BORDER);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 7, Theme.TEXT, false);
        String state = !menu.complete() ? tr("unvollständig") : !menu.active() ? tr("kein Strom") : menu.onAir() ? tr("auf Sendung") : tr("bereit");
        int sw = font.width(state);
        Theme.dot(g, imageWidth - 14 - sw, 10, menu.active() ? Theme.OK : Theme.BAD);
        g.text(font, state, imageWidth - 8 - sw, 7, Theme.MUTED, false);

        g.text(font, tr("Reichweite: ") + num(menu.range()) + tr(" Blöcke"), 44, WAVE_Y + 6, Theme.TEXT, false);
        g.text(font, tr("Funkgeräte darin: ") + menu.others(), 44, WAVE_Y + 17, menu.others() > 0 ? Theme.OK : Theme.MUTED, false);
        double fill = menu.energy() / (double) menu.capacity();
        Theme.gauge(g, font, 8, 57, 160, tr("Strom") + "  −" + menu.drain() + " FE/t", num(menu.energy()) + " FE", fill, fill < 0.15 ? Theme.BAD : Theme.ACCENT);
        g.text(font, tr("Computer: ") + menu.computers(), 8, 75, Theme.MUTED, false);
        boolean mast = menu.kind() == RadioKind.MAST;
        if (mast) {
            right(g, tr("Briefkasten: ") + menu.mail() + "/" + RadioBlockEntity.MAIL_MAX, 75);
            g.text(font, menu.complete() ? tr("Gitterteile: ") + menu.segments() + "/" + RadioKind.MAST_MAX_SEGMENTS : tr("Oben fehlt die Mastspitze"), 8, 86,
                    menu.complete() ? Theme.MUTED : Theme.WARN, false);
            if (menu.chunkLoaded()) right(g, tr("Chunk aktiv"), 86);
        } else {
            g.text(font, menu.computers() > 0 ? tr("Sendet und empfängt mit enet") : tr("Stell einen Computer daneben"), 8, 86, menu.computers() > 0 ? Theme.MUTED : Theme.WARN, false);
        }
        if (menu.kind().relay) {
            g.centeredText(font, menu.relay() ? tr("Weiterleiten: an") : tr("Weiterleiten: aus"), 88, RELAY_Y + 4, menu.relay() ? Theme.OK : Theme.TEXT);
            String filter = (menu.password() ? tr("Mit Passwort") : tr("Ohne Passwort")) + " · " + (menu.protocols() < 0 ? tr("alle Protokolle") : menu.protocols() + tr(" Protokolle"));
            g.text(font, filter, 8, 118, Theme.MUTED, false);
        } else {
            g.text(font, tr("Leitet nichts weiter – das kann"), 8, 100, Theme.MUTED, false);
            g.text(font, tr("die Funkantenne."), 8, 110, Theme.MUTED, false);
        }
        g.text(font, menu.secured() ? tr("Sicherheitsblock an") : tr("Kein Sicherheitsblock"), 8, 129, menu.secured() ? Theme.OK : Theme.WARN, false);
        g.centeredText(font, tr("Netz-ID"), NET_X + NET_W / 2, NET_Y + 3, menu.openNet() ? Theme.WARN : Theme.TEXT);
    }

    private void right(GuiGraphicsExtractor g, String text, int y) {
        g.text(font, text, 168 - font.width(text), y, Theme.MUTED, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        if (overNet(mouseX, mouseY)) g.setTooltipForNextFrame(font, font.split(Component.literal(tr("Netz-ID einstellen: Nur Funkgeräte mit derselben ID verbinden sich.")), 180), mouseX, mouseY);
        if (overRelay(mouseX, mouseY)) {
            Component tip = Component.literal(tr("Gibt Nachrichten anderer Computer von selbst weiter. Passwort und Protokolle stellst du am Computer ein (Wiki: Ender-Netz)."));
            g.setTooltipForNextFrame(font, font.split(tip, 180), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (overRelay(e.x(), e.y()) && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, RadioStatusMenu.RELAY);
            return true;
        }
        if (overNet(e.x(), e.y()) && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, RadioStatusMenu.NETWORK);
            return true;
        }
        return super.mouseClicked(e, doubleClick);
    }
}
