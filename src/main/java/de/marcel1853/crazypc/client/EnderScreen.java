package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.enet.DimensionNames;
import de.marcel1853.crazypc.enet.EnderMenu;
import de.marcel1853.crazypc.enet.RadioBlockEntity;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/** Fenster des Ender-Senders: oben Zustand und Weiterleiten, darunter die Zielwelt mit ihrem Treibstoff. */
public class EnderScreen extends de.marcel1853.crazypc.port.PortContainerScreen<EnderMenu> {
    private static final int RELAY_Y = 62, FUEL_Y = 102, FUEL_H = 53, TAKE_Y = 126, NET_X = 124, NET_Y = 88, NET_W = 44;

    public EnderScreen(EnderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 252);
    }

    /** Menü-Knopf unter der Maus oder −1. */
    private int buttonAt(double mx, double my) {
        int x = (int) mx - leftPos, y = (int) my - topPos;
        if (x >= 8 && x < 168 && y >= RELAY_Y && y < RELAY_Y + 16) return EnderMenu.RELAY;
        if (x >= EnderMenu.FUEL_X - 1 && x < EnderMenu.FUEL_X + 17 && y >= TAKE_Y && y < TAKE_Y + 18) return EnderMenu.TAKE;
        if (x >= NET_X && x < NET_X + NET_W && y >= NET_Y && y < NET_Y + 13) return EnderMenu.NETWORK;
        return -1;
    }

    private static String num(int n) {
        return String.format(de.marcel1853.crazypc.Lang.locale(), "%,d", n);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = leftPos, y = topPos, hover = buttonAt(mouseX, mouseY);
        Theme.window(g, x, y, imageWidth, imageHeight);
        Theme.card(g, x + 8, y + RELAY_Y, 160, 16, 3, hover == EnderMenu.RELAY ? Theme.PANEL_LIGHT : Theme.SLOT, menu.relay() ? Theme.OK : Theme.BORDER);
        Theme.card(g, x + 8, y + FUEL_Y, 138, FUEL_H, 3, Theme.SLOT, warn() ? Theme.alpha(Theme.WARN, 0x90) : Theme.BORDER);
        Theme.card(g, x + EnderMenu.FUEL_X - 1, y + EnderMenu.FUEL_Y - 1, 18, 18, 3, Theme.SLOT, Theme.VIOLET);
        Theme.card(g, x + NET_X, y + NET_Y, NET_W, 13, 3, hover == EnderMenu.NETWORK ? Theme.PANEL_LIGHT : Theme.SLOT, menu.openNet() ? Theme.WARN : Theme.OK);
        // Treibstoff herausnehmen: Pfeil nach oben über einem Strich
        Theme.card(g, x + EnderMenu.FUEL_X - 1, y + TAKE_Y, 18, 18, 3, hover == EnderMenu.TAKE ? Theme.PANEL_LIGHT : Theme.SLOT, Theme.BORDER);
        int cx = x + EnderMenu.FUEL_X + 8, col = hover == EnderMenu.TAKE ? Theme.TEXT : Theme.MUTED;
        for (int i = 0; i < 4; i++) g.fill(cx - 1 - i, y + TAKE_Y + 5 + i, cx + 1 + i, y + TAKE_Y + 6 + i, col);
        g.fill(cx - 4, y + TAKE_Y + 11, cx + 4, y + TAKE_Y + 12, col);
        for (int i = 0; i < 27; i++) slot(g, x + 7 + i % 9 * 18, y + EnderMenu.INV_Y - 1 + i / 9 * 18);
        for (int i = 0; i < 9; i++) slot(g, x + 7 + i * 18, y + EnderMenu.INV_Y + 57);
    }

    /** Kein Ziel, eigene Welt als Ziel oder Treibstoff leer. */
    private boolean warn() {
        return menu.target() == null || menu.messages() == 0 || menu.messages() == EnderMenu.SAME_WORLD;
    }

    private static void slot(GuiGraphicsExtractor g, int x, int y) {
        Theme.card(g, x, y, 18, 18, 3, Theme.SLOT, Theme.BORDER);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 7, Theme.TEXT, false);
        String state = menu.active() ? tr("sendebereit") : tr("kein Strom");
        int sw = font.width(state);
        Theme.dot(g, imageWidth - 14 - sw, 10, menu.active() ? Theme.OK : Theme.BAD);
        g.text(font, state, imageWidth - 8 - sw, 7, Theme.MUTED, false);

        double fill = menu.energy() / (double) menu.capacity();
        Theme.gauge(g, font, 8, 21, 160, tr("Strom") + "  −" + menu.drain() + " FE/t", num(menu.energy()) + " FE", fill, fill < 0.15 ? Theme.BAD : Theme.ACCENT);
        g.text(font, tr("Andere Sender: ") + menu.others(), 8, 39, menu.others() > 0 ? Theme.TEXT : Theme.MUTED, false);
        right(g, tr("Computer: ") + menu.computers(), 39);
        g.text(font, tr("Briefkasten: ") + menu.mail() + "/" + RadioBlockEntity.MAIL_MAX, 8, 50, Theme.MUTED, false);
        if (menu.chunkLoaded()) right(g, tr("Chunk aktiv"), 50);

        g.centeredText(font, menu.relay() ? tr("Weiterleiten: an") : tr("Weiterleiten: aus"), 88, RELAY_Y + 4, menu.relay() ? Theme.OK : Theme.TEXT);
        String filter = (menu.password() ? tr("Mit Passwort") : tr("Ohne Passwort")) + " · " + (menu.protocols() < 0 ? tr("alle Protokolle") : menu.protocols() + tr(" Protokolle"));
        g.text(font, filter, 8, 81, Theme.MUTED, false);
        g.text(font, menu.secured() ? tr("Sicherheitsblock an") : tr("Kein Sicherheitsblock"), 8, 91, menu.secured() ? Theme.OK : Theme.WARN, false);
        g.centeredText(font, tr("Netz-ID"), NET_X + NET_W / 2, NET_Y + 3, menu.openNet() ? Theme.WARN : Theme.TEXT);

        var target = menu.target();
        if (target == null) {
            int ty = FUEL_Y + 6;
            g.text(font, tr("Kein Ziel"), 14, ty, Theme.WARN, false);
            for (var line : font.split(Component.literal(tr("Leg den Gegenstand der Welt ein, in die er senden soll.")), 126)) g.text(font, line, 14, ty += 11, Theme.MUTED, false);
        } else {
            int n = menu.messages();
            fit(g, "→ " + DimensionNames.name(target).getString(), 34, FUEL_Y + 5, Theme.TEXT);
            fit(g, menu.fuelCount() + "× " + menu.fuelItem().getHoverName().getString(), 34, FUEL_Y + 16, Theme.MUTED);
            String left = n == EnderMenu.SAME_WORLD ? tr("Er steht schon hier") : n < 0 ? tr("wird nicht verbraucht") : num(n) + tr(" Nachrichten übrig");
            fit(g, left, 14, FUEL_Y + 36, warn() ? Theme.WARN : Theme.OK);
        }
        g.text(font, playerInventoryTitle, 8, EnderMenu.INV_Y - 11, Theme.MUTED, false);
    }

    /** Text in der Karte, zu lange Namen enden mit „…“. */
    private void fit(GuiGraphicsExtractor g, String text, int x, int y, int color) {
        int room = 142 - x;
        g.text(font, font.width(text) <= room ? text : font.plainSubstrByWidth(text, room - font.width("…")) + "…", x, y, color, false);
    }

    private void right(GuiGraphicsExtractor g, String text, int y) {
        g.text(font, text, 168 - font.width(text), y, Theme.MUTED, false);
    }

    private @Nullable Component tip(int button, double mx, double my) {
        if (button == EnderMenu.RELAY) return Component.literal(tr("Gibt Nachrichten anderer Computer von selbst weiter. Passwort und Protokolle stellst du am Computer ein (Wiki: Ender-Netz)."));
        if (button == EnderMenu.NETWORK) return Component.literal(tr("Netz-ID einstellen: Nur Funkgeräte mit derselben ID verbinden sich."));
        if (button == EnderMenu.TAKE) return Component.literal(tr("Treibstoff herausnehmen"));
        if (hoveredSlot != null && hoveredSlot.index == 0 && !hoveredSlot.hasItem()) return Component.literal(tr("Hier einlegen: Lohenrute für den Nether, Enderperle für das End, Grasblock für die Oberwelt, Weltensplitter für jede andere Welt."));
        int x = (int) mx - leftPos, y = (int) my - topPos;
        if (x < 8 || x >= 146 || y < FUEL_Y || y >= FUEL_Y + FUEL_H || menu.target() == null || hoveredSlot != null) return null;
        return DimensionNames.name(menu.target()).copy().append("\n").append(tr("Jeder Ender-Sender sendet nur in eine andere Welt. Für weitere Welten stellst du weitere Sender auf. Empfangen kann er aus allen."));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        Component tip = tip(buttonAt(mouseX, mouseY), mouseX, mouseY);
        if (tip != null) g.setTooltipForNextFrame(font, font.split(tip, 180), mouseX, mouseY);
        extractTooltip(g, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        int b = buttonAt(e.x(), e.y());
        if (b >= 0 && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, b);
            return true;
        }
        return super.mouseClicked(e, doubleClick);
    }
}
