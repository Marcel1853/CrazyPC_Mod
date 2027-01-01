package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.print.Fax;
import de.marcel1853.crazypc.print.Printer;
import de.marcel1853.crazypc.print.PrinterMenu;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.KeyEvent;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;

/** Fenster des Druckers: Vorräte links, fertige Seiten oben, darunter Kopieren und Faxen. */
public class PrinterScreen extends de.marcel1853.crazypc.port.PortContainerScreen<PrinterMenu> {
    private static final int W = 176, FIELD_X = 98, INK_X = 28, INK_Y = 48, ROW_Y = 79, ROW_H = 18;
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
        for (int i = 1; i < 16; i++) {   // ein Tank je Farbe
            int tx = x + INK_X + (i - 1) * 4, n = menu.ink(i), fill = n == 0 ? 0 : Math.clamp((int) Math.round(Math.sqrt(n / 128.0) * 16), 1, 16);
            int color = i == 15 ? 0xFF4A5264 : 0xFF000000 | Terminal.PALETTE[i];
            g.fill(tx, y + INK_Y, tx + 3, y + INK_Y + 16, menu.missing() == i ? Theme.alpha(Theme.BAD, 0x88) : Theme.alpha(color, 0x38));   // leer = blass
            g.fill(tx, y + INK_Y + 16 - fill, tx + 3, y + INK_Y + 16, color);
        }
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

    private static String color(int id) {
        return Component.translatable("color.minecraft." + DyeColor.byId(id).getName()).getString();
    }

    private String state() {
        return switch (menu.state()) {
            case Printer.PRINTING -> tr("druckt … ") + menu.waiting();
            case Printer.NO_PAPER -> menu.getSlot(Printer.PAPER).hasItem() ? tr("Papier falsch") : tr("Papier fehlt");
            case Printer.NO_INK -> menu.missing() < 1 ? tr("Tinte fehlt") : color(menu.missing()) + tr(" fehlt");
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
                case Printer.PAPER -> tr("Papier, für Baupläne Blaupausenpapier");
                case Printer.INK -> tr("Tinte: Farbstoff in jeder Farbe oder Tintenbeutel, einer reicht für 8 Seiten. Weiß ist das Papier.");
                default -> tr("Scanner: Ausdruck zum Kopieren oder Faxen");
            };
        }
        if (menu.message() == 0 && menu.state() == Printer.NO_PAPER && mouseX >= leftPos + W - 8 - font.width(state()) && mouseX < leftPos + W - 8 && mouseY >= topPos + 51 && mouseY < topPos + 62)
            tip = menu.plan() ? tr("Der Bauplan braucht Blaupausenpapier") : tr("Die nächste Seite braucht weißes Papier");
        int ink = Math.floorDiv(mouseX - leftPos - INK_X, 4) + 1;
        if (ink >= 1 && ink < 16 && mouseY >= topPos + INK_Y && mouseY < topPos + INK_Y + 16) tip = color(ink) + ": " + menu.ink(ink) + tr(" Seiten");
        if (tip != null) g.setTooltipForNextFrame(font, font.split(Component.literal(tip), 180), mouseX, mouseY);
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

    /** Ziffer einer Taste (Zahlenreihe oder Ziffernblock), sonst -1. Die Codes liegen nicht der Reihe nach. */
    static int digit(int key) {
        int i = DoorScreen.DIGITS.indexOf(key);
        return i < 0 ? -1 : i % 10;
    }
}
