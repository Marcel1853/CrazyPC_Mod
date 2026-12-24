package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.conduit.ConduitGeometry;
import de.marcel1853.crazypc.conduit.ConduitMenu;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Fenster eines Leitungsanschlusses: rechts ein Reiter je Leitung, in der Mitte die Schalter Einfügen und Entnehmen. */
public class ConduitScreen extends AbstractContainerScreen<ConduitMenu> {
    private static final int TAB = 22, ROW_Y = 42, ROW_H = 20;
    private int slot = -1;

    public ConduitScreen(ConduitMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 184, 112);
    }

    /** Gewählter Reiter; am Anfang die Leitung, auf die geklickt wurde. */
    private int slot() {
        if (slot >= 0 && menu.type(slot) >= 0) return slot;
        if (menu.type(menu.aimedSlot()) >= 0) return menu.aimedSlot();
        for (int i = 0; i < 4; i++) if (menu.type(i) >= 0) return i;
        return -1;
    }

    private static ItemStack icon(int type) {
        return new ItemStack(ModItems.CONDUITS.get(type).get());
    }

    /** Nummer des Reiters unter der Maus als Platz oder −1. */
    private int tabAt(double mx, double my) {
        int row = 0;
        for (int i = 0; i < 4; i++) {
            if (menu.type(i) < 0) continue;
            int x = leftPos + imageWidth - 2, y = topPos + 8 + row++ * (TAB + 2);
            if (mx >= x && mx < x + TAB && my >= y && my < y + TAB) return i;
        }
        return -1;
    }

    private boolean inRow(double mx, double my, int row) {
        int y = topPos + ROW_Y + row * (ROW_H + 4);
        return mx >= leftPos + 8 && mx < leftPos + imageWidth - 8 && my >= y && my < y + ROW_H;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int now = slot(), row = 0;
        for (int i = 0; i < 4; i++) {
            if (menu.type(i) < 0) continue;
            int x = leftPos + imageWidth - 2, y = topPos + 8 + row++ * (TAB + 2);
            Theme.card(g, x, y, TAB, TAB, 3, i == now ? Theme.PANEL_LIGHT : Theme.WINDOW, i == now ? Theme.ACCENT : Theme.BORDER);
            g.item(icon(menu.type(i)), x + 3, y + 3);
        }
        Theme.window(g, leftPos, topPos, imageWidth, imageHeight);
        if (now < 0) return;
        int off = menu.blocked(now);
        if (ConduitMenu.directional(menu.type(now))) {
            row(g, 0, "Einfügen", "ins Gerät", (off & ConduitGeometry.NO_INSERT) == 0, mouseX, mouseY);
            row(g, 1, "Entnehmen", "aus dem Gerät", (off & ConduitGeometry.NO_EXTRACT) == 0, mouseX, mouseY);
        } else {
            row(g, 0, "Verbunden", menu.type(now) == ConduitTypes.WATER ? "Kreislauf" : "Netzwerk", off != ConduitGeometry.OFF, mouseX, mouseY);
        }
    }

    /** Zeile mit Schalter: Beschriftung, kurze Erklärung, rechts der Schieber. */
    private void row(GuiGraphicsExtractor g, int row, String label, String hint, boolean on, int mx, int my) {
        int x = leftPos + 8, y = topPos + ROW_Y + row * (ROW_H + 4), w = imageWidth - 16;
        boolean hover = inRow(mx, my, row);
        Theme.card(g, x, y, w, ROW_H, 3, hover ? Theme.PANEL_LIGHT : Theme.PANEL, hover ? Theme.ACCENT : Theme.BORDER);
        g.text(font, label, x + 7, y + 6, on ? Theme.TEXT : Theme.MUTED, false);
        g.text(font, hint, x + w - 34 - font.width(hint), y + 6, Theme.MUTED, false);
        int sx = x + w - 27;
        Theme.round(g, sx, y + 5, 20, 10, 4, on ? Theme.OK : Theme.BORDER);
        Theme.round(g, on ? sx + 11 : sx + 1, y + 6, 8, 8, 3, on ? 0xFFFFFFFF : Theme.MUTED);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, "Anschluss: " + title.getString(), 8, 8, Theme.TEXT, false);
        int now = slot();
        if (now < 0) return;
        int type = menu.type(now), off = menu.blocked(now);
        g.text(font, icon(type).getHoverName(), 8, 24, Theme.MUTED, false);
        String state = off == ConduitGeometry.OFF ? "getrennt" : !ConduitMenu.directional(type) || off == 0 ? "" :
                off == ConduitGeometry.NO_INSERT ? "nur Entnehmen" : "nur Einfügen";
        g.text(font, state, imageWidth - 8 - font.width(state), 24, off == ConduitGeometry.OFF ? Theme.BAD : Theme.WARN, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        int tab = tabAt(mouseX, mouseY);
        if (tab >= 0) g.setTooltipForNextFrame(font, icon(menu.type(tab)).getHoverName(), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        int tab = tabAt(e.x(), e.y());
        if (tab >= 0) {
            slot = tab;
            return true;
        }
        int now = slot();
        if (now >= 0) {
            boolean two = ConduitMenu.directional(menu.type(now));
            for (int r = 0; r < (two ? 2 : 1); r++) {
                if (!inRow(e.x(), e.y(), r)) continue;
                int action = !two ? ConduitMenu.CONNECT : r == 0 ? ConduitMenu.INSERT : ConduitMenu.EXTRACT;
                slot = now;
                if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, now * 4 + action);
                return true;
            }
        }
        return super.mouseClicked(e, doubleClick);
    }

    /** Klick auf einen Reiter neben dem Fenster gilt nicht als „außerhalb“. */
    @Override
    protected boolean hasClickedOutside(double mx, double my, int left, int top) {
        return tabAt(mx, my) < 0 && super.hasClickedOutside(mx, my, left, top);
    }
}
