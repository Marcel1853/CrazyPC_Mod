package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.print.Fax;
import de.marcel1853.crazypc.print.Printer;
import de.marcel1853.crazypc.print.PrinterMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Fenster des Druckers: Vorräte links, fertige Seiten oben, darunter Kopieren und Faxen. */
public class PrinterScreen extends AbstractContainerScreen<PrinterMenu> {
    private static final int W = 176, FIELD_X = 98, ROW_Y = 79, ROW_H = 18;
    private String number = "";
    private final FlatButton copy = new FlatButton(tr("Kopie"), Theme.ACCENT, false, () -> press(PrinterMenu.COPY));
    private final FlatButton send = new FlatButton(tr("Faxen"), Theme.OK, false, this::fax);

    public PrinterScreen(PrinterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, W, 204);
    }

    private void press(int id) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private void fax() {
        if (!number.isEmpty()) press(PrinterMenu.SEND + Integer.parseInt(number));
    }

    private boolean overToggle(double mx, double my) {
        return mx >= leftPos + 28 && mx < leftPos + W - 8 && my >= topPos + 102 && my < topPos + 114;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = leftPos, y = topPos;
        Theme.window(g, x, y, imageWidth, imageHeight);
        for (var slot : menu.slots) {
            boolean own = slot.index < Printer.SIZE;
            Theme.card(g, x + slot.x - 1, y + slot.y - 1, 18, 18, 3, Theme.SLOT, own ? Theme.alpha(Theme.ACCENT, 0x66) : Theme.BORDER);
        }
        g.text(font, tr("Papier"), x + 28, y + 30, Theme.MUTED, false);
        g.text(font, tr("Tinte"), x + 28, y + 48, Theme.MUTED, false);
        Theme.bar(g, x + 28, y + 59, 60, 4, menu.ink() / (double) Printer.PAGES_PER_INK, menu.ink() > 0 ? Theme.ACCENT : Theme.BAD);
        g.fill(x + 8, y + 71, x + W - 8, y + 72, Theme.BORDER);

        boolean page = !menu.slots.get(Printer.SCAN).getItem().isEmpty();
        copy.accent = page ? Theme.ACCENT : Theme.MUTED;
        send.accent = page && !number.isEmpty() ? Theme.OK : Theme.MUTED;
        copy.at(x + 28, y + ROW_Y, 44, ROW_H).draw(g, font, mouseX, mouseY);
        Theme.card(g, x + FIELD_X - 22, y + ROW_Y, 46, ROW_H, 3, Theme.SLOT, number.isEmpty() ? Theme.BORDER : Theme.ACCENT);
        g.text(font, number.isEmpty() ? tr("Nr.") : number + (System.currentTimeMillis() / 500 % 2 == 0 ? "_" : ""), x + FIELD_X - 17, y + ROW_Y + 5, number.isEmpty() ? Theme.MUTED : Theme.TEXT, false);
        send.at(x + FIELD_X + 28, y + ROW_Y, W - 8 - FIELD_X - 28, ROW_H).draw(g, font, mouseX, mouseY);

        Theme.dot(g, x + 32, y + 108, menu.faxes() ? Theme.OK : Theme.BAD);
        g.text(font, menu.faxes() ? tr("Faxe annehmen: an") : tr("Faxe annehmen: aus"), x + 39, y + 104, overToggle(mouseX, mouseY) && menu.mine() ? Theme.TEXT : Theme.MUTED, false);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 8, Theme.TEXT, false);
        String nr = tr("Fax-Nr. ") + menu.number();
        g.text(font, nr, W - 8 - font.width(nr), 8, Theme.ACCENT, false);
        String s = message();
        int color = menu.message() == Fax.SENT || menu.message() == Fax.COPIED ? Theme.OK : menu.message() > 0 ? Theme.BAD : menu.state() > Printer.PRINTING ? Theme.WARN : Theme.MUTED;
        g.text(font, s, W - 8 - font.width(s), 52, color, false);
    }

    private String message() {
        return switch (menu.message()) {
            case Fax.SENT -> tr("Fax gesendet");
            case Fax.COPIED -> menu.state() == Printer.IDLE ? tr("fertig") : state();
            case Fax.UNREACHABLE -> tr("Nicht erreichbar");
            case Fax.REFUSED -> tr("Nimmt nichts an");
            case Fax.BUSY -> tr("Zu viele Aufträge");
            case Fax.SELF -> tr("Eigene Nummer");
            default -> state();
        };
    }

    private String state() {
        return switch (menu.state()) {
            case Printer.PRINTING -> tr("druckt … ") + menu.waiting();
            case Printer.NO_PAPER -> tr("Papier fehlt");
            case Printer.NO_INK -> tr("Tinte fehlt");
            case Printer.FULL -> tr("Ausgabe voll");
            default -> tr("bereit");
        };
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        String tip = null;
        if (overToggle(mouseX, mouseY) && !menu.mine()) tip = tr("Nur der Besitzer kann das ändern");
        else if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < Printer.OUT) {
            tip = switch (hoveredSlot.index) {
                case Printer.PAPER -> tr("Papier");
                case Printer.INK -> tr("Tinte: Tintenbeutel oder Farbstoff, reicht für 8 Seiten");
                default -> tr("Scanner: Ausdruck zum Kopieren oder Faxen");
            };
        }
        if (tip != null) g.setTooltipForNextFrame(font, Component.literal(tip), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (copy.click(e.x(), e.y()) || send.click(e.x(), e.y())) return true;
        if (menu.mine() && overToggle(e.x(), e.y())) {
            press(PrinterMenu.FAXES);
            return true;
        }
        return super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int d = digit(e.key());
        if (d >= 0) {
            if (number.length() < 5) number += d;
            return true;
        }
        if (e.key() == InputConstants.KEY_BACKSPACE && !number.isEmpty()) {
            number = number.substring(0, number.length() - 1);
            return true;
        }
        if (e.key() == InputConstants.KEY_RETURN) {
            fax();
            return true;
        }
        return super.keyPressed(e);
    }

    static int digit(int key) {
        if (key >= InputConstants.KEY_0 && key <= InputConstants.KEY_9) return key - InputConstants.KEY_0;
        return key >= InputConstants.KEY_NUMPAD0 && key <= InputConstants.KEY_NUMPAD9 ? key - InputConstants.KEY_NUMPAD0 : -1;
    }
}
