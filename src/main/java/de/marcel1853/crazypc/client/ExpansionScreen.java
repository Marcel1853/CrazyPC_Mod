package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.expansion.ExpansionMenu;
import de.marcel1853.crazypc.expansion.ExpansionUnit;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Fenster des Erweiterungsblocks: Kartenplätze in den Farben des Teile-Fensters, darüber der zugehörige Computer. */
public class ExpansionScreen extends de.marcel1853.crazypc.port.PortContainerScreen<ExpansionMenu> {
    private static final int BX = 8, BY = 22, BW = 160, BH = 18;
    private static final int[] COLORS = {Theme.VIOLET, Theme.VIOLET, 0xFFFF7AB6, 0xFFFFB347, 0xFFFFB347, Theme.OK, 0xFF4DD8E6};
    private static final String[] HINTS = {"RAM – zusätzlicher Arbeitsspeicher", "RAM – zusätzlicher Arbeitsspeicher",
            "Grafikkarte – mehr Monitore und mehr Pixel", "Soundkarte – mehr Boxen und Subwoofer", "Soundkarte – mehr Boxen und Subwoofer",
            "Laufwerk – erscheint als Ordner /platte2", "Lüfter oder Kühlkörper – kühlt den Computer mit"};
    private static final String[] STATES = {"frei", "Computer aus", "aktiv", "Neustart nötig", "Computer hat schon einen"};
    private final HelpButton help = new HelpButton();

    public ExpansionScreen(ExpansionMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 170);
    }

    private boolean over(double mx, double my) {
        return mx >= leftPos + BX && mx < leftPos + BX + BW && my >= topPos + BY && my < topPos + BY + BH;
    }

    private int stateColor() {
        return switch (menu.state()) {
            case 2 -> Theme.OK;
            case 3, 4 -> Theme.WARN;
            default -> Theme.MUTED;
        };
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = leftPos, y = topPos;
        Theme.window(g, x, y, imageWidth, imageHeight);
        boolean hover = over(mouseX, mouseY);
        Theme.card(g, x + BX, y + BY, BW, BH, 3, hover ? Theme.PANEL_LIGHT : Theme.PANEL, hover ? Theme.ACCENT : Theme.BORDER);
        String who = menu.state() == 0 ? tr("Noch kein Computer") : tr("Gehört zu Computer") + " #" + menu.computer();
        g.text(font, who, x + BX + 7, y + BY + 5, Theme.TEXT, false);
        g.text(font, "›", x + BX + BW - 11, y + BY + 5, hover ? Theme.ACCENT : Theme.MUTED, false);
        for (var slot : menu.slots) {
            boolean card = slot.index < ExpansionUnit.SIZE, empty = slot.getItem().isEmpty();
            int color = card ? COLORS[slot.index] : Theme.BORDER;
            Theme.card(g, x + slot.x - 1, y + slot.y - 1, 18, 18, 3, Theme.SLOT, card && empty ? Theme.alpha(color, 0x66) : color);
            if (card && empty) Theme.round(g, x + slot.x + 6, y + slot.y + 6, 4, 4, 2, Theme.alpha(color, 0x55));
        }
        g.fill(x + 8, y + 81, x + imageWidth - 8, y + 82, Theme.BORDER);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 8, Theme.TEXT, false);
        Theme.dot(g, imageWidth - 14, 11, stateColor());
        String[] names = {"RAM", "GPU", tr("Ton"), "Disk", tr("Lüfter")};
        int[] at = {29, 64, 99, 134, 157};
        for (int i = 0; i < names.length; i++) g.centeredText(font, names[i], at[i], 68, Theme.MUTED);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        help.draw(g, font, leftPos + 12 + font.width(title), topPos + 6, mouseX, mouseY, tr("Mehr Platz für Karten: Der Block gehört zu einem Computer direkt daneben oder am Netzwerkkabel. Karten zählen ab dem nächsten Einschalten."));
        if (over(mouseX, mouseY)) g.setTooltipForNextFrame(font, Component.literal(tr("Klick: anderer Computer")), mouseX, mouseY);
        else if (mouseX >= leftPos + imageWidth - 20 && mouseX < leftPos + imageWidth - 4 && mouseY >= topPos + 5 && mouseY < topPos + 19)
            g.setTooltipForNextFrame(font, Component.literal(tr(STATES[Math.floorMod(menu.state(), STATES.length)])), mouseX, mouseY);
        else if (hoveredSlot != null && hoveredSlot.index < ExpansionUnit.SIZE && !hoveredSlot.hasItem())
            g.setTooltipForNextFrame(font, Component.literal(tr(HINTS[hoveredSlot.index])), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (help.click(e.x(), e.y(), "erweiterung")) return true;
        if (!over(e.x(), e.y())) return super.mouseClicked(e, doubleClick);
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ExpansionMenu.NEXT);
        return true;
    }
}
