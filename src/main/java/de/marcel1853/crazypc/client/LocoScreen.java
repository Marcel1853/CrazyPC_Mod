package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.train.LocoMenu;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Programmfenster der Automatik-Lok: Medium mit train.lua, Start und Logs. */
public class LocoScreen extends LogScreen<LocoMenu> {
    private final HelpButton help = new HelpButton();

    public LocoScreen(LocoMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 162);
    }

    @Override
    protected void place() {
        run.at(leftPos + 31, topPos + 45, 66, 16);
        logs.at(leftPos + 101, topPos + 45, 67, 16);
    }

    @Override
    protected void window(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        Theme.window(g, x, y, imageWidth, imageHeight);
        for (var slot : menu.slots) {
            boolean medium = slot.index == 0, empty = !slot.hasItem();
            Theme.card(g, x + slot.x - 1, y + slot.y - 1, 18, 18, 3, Theme.SLOT, medium ? empty ? Theme.alpha(Theme.ACCENT, 0x77) : Theme.ACCENT : Theme.BORDER);
            if (medium && empty) disk(g, x + slot.x + 3, y + slot.y + 3);
        }
        double fill = menu.charge() / 1000.0;
        Theme.gauge(g, font, x + 8, y + 22, imageWidth - 16, tr("Akku"), menu.charge() / 10 + " %", fill, fill < 0.15 ? Theme.BAD : Theme.OK);
        lastLine(g, y + 67);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        if (menu.logOpen) return;
        g.text(font, title, 8, 7, Theme.TEXT, false);
        Theme.dot(g, imageWidth - 14, 10, menu.isOn() ? Theme.OK : Theme.MUTED);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        if (menu.logOpen) return;
        help.draw(g, font, leftPos + 12 + font.width(title), topPos + 5, mouseX, mouseY,
                tr("Schreib an einem Computer ein Programm und speichere es als train.lua auf ein Speichermedium. Steck es hier ein und drück Start. Solange es läuft, fährt nur noch dein Programm."));
        if (hoveredSlot != null && hoveredSlot.index == 0 && !hoveredSlot.hasItem())
            g.setTooltipForNextFrame(font, Component.literal(tr("Speichermedium mit der Datei train.lua")), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (!menu.logOpen && help.click(e.x(), e.y(), "zuege")) return true;
        return super.mouseClicked(e, doubleClick);
    }
}
