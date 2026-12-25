package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.enet.EnderMenu;
import de.marcel1853.crazypc.enet.RadioBlockEntity;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Fenster des Ender-Senders: oben Zustand und Weiterleiten, darunter der Treibstoff je Zieldimension. */
public class EnderScreen extends de.marcel1853.crazypc.port.PortContainerScreen<EnderMenu> {
    private static final int RELAY_Y = 62, FUEL_Y = 102, ROW = 18, TAKE_Y = 126;

    public EnderScreen(EnderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 252);
    }

    /** Menü-Knopf unter der Maus oder −1. */
    private int buttonAt(double mx, double my) {
        int x = (int) mx - leftPos, y = (int) my - topPos;
        if (x >= 8 && x < 168 && y >= RELAY_Y && y < RELAY_Y + 16) return EnderMenu.RELAY;
        if (x >= EnderMenu.FUEL_X - 1 && x < EnderMenu.FUEL_X + 17 && y >= TAKE_Y && y < TAKE_Y + 18) return EnderMenu.TAKE;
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
        for (int i = 0; i < EnderMenu.DIMS.size(); i++) {
            Theme.card(g, x + 8, y + FUEL_Y + i * ROW, 138, 17, 3, Theme.SLOT, menu.messages(i) != 0 ? Theme.BORDER : Theme.alpha(Theme.WARN, 0x90));
            if (menu.messages(i) >= 0) g.item(new ItemStack(menu.fuelItem(i)), x + 10, y + FUEL_Y + i * ROW);
        }
        Theme.card(g, x + EnderMenu.FUEL_X - 1, y + EnderMenu.FUEL_Y - 1, 18, 18, 3, Theme.SLOT, Theme.VIOLET);
        // Treibstoff herausnehmen: Pfeil nach oben über einem Strich
        Theme.card(g, x + EnderMenu.FUEL_X - 1, y + TAKE_Y, 18, 18, 3, hover == EnderMenu.TAKE ? Theme.PANEL_LIGHT : Theme.SLOT, Theme.BORDER);
        int cx = x + EnderMenu.FUEL_X + 8, col = hover == EnderMenu.TAKE ? Theme.TEXT : Theme.MUTED;
        for (int i = 0; i < 4; i++) g.fill(cx - 1 - i, y + TAKE_Y + 5 + i, cx + 1 + i, y + TAKE_Y + 6 + i, col);
        g.fill(cx - 4, y + TAKE_Y + 11, cx + 4, y + TAKE_Y + 12, col);
        for (int i = 0; i < 27; i++) slot(g, x + 7 + i % 9 * 18, y + EnderMenu.INV_Y - 1 + i / 9 * 18);
        for (int i = 0; i < 9; i++) slot(g, x + 7 + i * 18, y + EnderMenu.INV_Y + 57);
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
        g.text(font, menu.secured() ? tr("Verschlüsselt (Sicherheitsblock)") : tr("Offen: ohne Sicherheitsblock"), 8, 91, menu.secured() ? Theme.OK : Theme.WARN, false);

        String[] names = {"Nether", tr("End"), tr("Oberwelt")};
        for (int i = 0; i < names.length; i++) {
            int n = menu.messages(i), ty = FUEL_Y + 4 + i * ROW;
            g.text(font, names[i], 30, ty, Theme.TEXT, false);
            String left = n < 0 ? tr("kostenlos") : num(n) + tr(" Nachr.");
            g.text(font, left, 142 - font.width(left), ty, n == 0 ? Theme.WARN : Theme.MUTED, false);
        }
        g.text(font, playerInventoryTitle, 8, EnderMenu.INV_Y - 11, Theme.MUTED, false);
    }

    private void right(GuiGraphicsExtractor g, String text, int y) {
        g.text(font, text, 168 - font.width(text), y, Theme.MUTED, false);
    }

    private @Nullable Component tip(int button, double mx, double my) {
        if (button == EnderMenu.RELAY) return Component.literal(tr("Gibt Nachrichten anderer Computer von selbst weiter. Passwort und Protokolle stellst du am Computer ein (Wiki: Ender-Netz)."));
        if (button == EnderMenu.TAKE) return Component.literal(tr("Treibstoff herausnehmen"));
        if (hoveredSlot != null && hoveredSlot.index == 0 && !hoveredSlot.hasItem()) return Component.literal(tr("Treibstoff hier einlegen"));
        int x = (int) mx - leftPos, i = Math.floorDiv((int) my - topPos - FUEL_Y, ROW);
        if (x < 8 || x >= 146 || i < 0 || i >= EnderMenu.DIMS.size()) return null;
        if (menu.messages(i) < 0) return Component.literal(tr("In diese Dimension kostet es nichts."));
        return Component.literal(tr("Treibstoff für Nachrichten in diese Dimension: ")).append(new ItemStack(menu.fuelItem(i)).getHoverName());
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
