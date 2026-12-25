package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.station.LockerMenu;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Fenster des Spieler-Lagers im CrazyOS-Stil: Ablage und Schalter für die Freigabe. */
public class LockerScreen extends de.marcel1853.crazypc.port.PortContainerScreen<LockerMenu> {
    private final HelpButton help = new HelpButton();
    private static final int BX = 8, BY = 22, BW = 160, BH = 18;

    public LockerScreen(LockerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 198);
    }

    private boolean over(double mx, double my) {
        return mx >= leftPos + BX && mx < leftPos + BX + BW && my >= topPos + BY && my < topPos + BY + BH;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = leftPos, y = topPos;
        Theme.window(g, x, y, imageWidth, imageHeight);
        boolean hover = menu.mine() && over(mouseX, mouseY), on = menu.released();
        Theme.card(g, x + BX, y + BY, BW, BH, 3, hover ? Theme.PANEL_LIGHT : Theme.PANEL, hover ? Theme.ACCENT : Theme.BORDER);
        g.text(font, tr("Mein Inventar freigeben"), x + BX + 7, y + BY + 5, menu.mine() ? Theme.TEXT : Theme.MUTED, false);
        int sx = x + BX + BW - 27;
        Theme.round(g, sx, y + BY + 4, 20, 10, 4, on ? Theme.OK : Theme.BORDER);
        Theme.round(g, on ? sx + 11 : sx + 1, y + BY + 5, 8, 8, 3, on ? 0xFFFFFFFF : Theme.MUTED);
        for (var slot : menu.slots) {
            boolean box = slot.index < de.marcel1853.crazypc.station.PlayerLocker.SIZE;
            Theme.card(g, x + slot.x - 1, y + slot.y - 1, 18, 18, 3, Theme.SLOT, box ? Theme.alpha(Theme.ACCENT, 0x66) : Theme.BORDER);
        }
        g.fill(x + 8, y + 108, x + imageWidth - 8, y + 109, Theme.BORDER);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 8, Theme.TEXT, false);
        String state = menu.reachable() ? tr("bereit") : menu.released() ? tr("zu weit weg") : tr("gesperrt");
        int w = font.width(state);
        Theme.dot(g, imageWidth - 14 - w, 11, menu.reachable() ? Theme.OK : menu.released() ? Theme.WARN : Theme.MUTED);
        g.text(font, state, imageWidth - 8 - w, 8, Theme.MUTED, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        help.draw(g, font, leftPos + 12 + font.width(title), topPos + 6, mouseX, mouseY, tr("Ablage zwischen Computer und dir: Gibst du dein Inventar frei, legt dir ein Programm Items aus der Ablage hinein oder räumt sie heraus, solange du in der Nähe bist. So bringt dir dein Lager auf Befehl, was du brauchst."));
        if (over(mouseX, mouseY)) g.setTooltipForNextFrame(font, Component.literal(menu.mine() ? tr("Computer dürfen dann Items in dein Inventar legen und herausholen")
                : tr("Nur der Besitzer kann sein Inventar freigeben")), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (help.click(e.x(), e.y(), "lager")) return true;
        if (!menu.mine() || !over(e.x(), e.y())) return super.mouseClicked(e, doubleClick);
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, LockerMenu.TOGGLE);
        return true;
    }
}
