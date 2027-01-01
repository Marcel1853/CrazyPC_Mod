package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.robot.RobotCore;
import de.marcel1853.crazypc.robot.RobotMenu;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Fenster des Roboters: links er selbst von oben, rechts das Inventar, unten Medium und Start. „Logs“ klappt die Ausgaben auf. */
public class RobotScreen extends LogScreen<RobotMenu> {
    private static final int PX = 8, PY = 20, PW = 84, PH = 79;
    private static final int TOOL = 0xFFFFB347;
    private static final String[] HINTS = {"Links: Werkzeug oder Modul", "Rechts: Werkzeug oder Modul", "Hinten: Modul"};

    private final HelpButton help = new HelpButton();

    public RobotScreen(RobotMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 232);
    }

    @Override
    protected void place() {
        run.at(leftPos + 31, topPos + 118, 66, 16);
        logs.at(leftPos + 101, topPos + 118, 67, 16);
    }

    @Override
    protected void window(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        Theme.window(g, x, y, imageWidth, imageHeight);
        Theme.card(g, x + PX, y + PY, PW, PH, 3, Theme.PANEL, Theme.BORDER);
        body(g, x + 34, y + 38);
        for (var slot : menu.slots) {
            boolean gear = slot.index < RobotCore.GEAR, medium = slot.index == RobotMenu.MEDIUM, plan = slot.index == RobotMenu.PLAN, empty = slot.getItem().isEmpty();
            boolean chosen = slot.index == RobotCore.GEAR + menu.selected();
            int color = gear ? slot.index == RobotCore.BACK ? Theme.VIOLET : TOOL : chosen || medium || plan ? Theme.ACCENT : Theme.BORDER;
            Theme.card(g, x + slot.x - 1, y + slot.y - 1, 18, 18, 3, Theme.SLOT, (gear || medium || plan) && empty ? Theme.alpha(color, 0x77) : color);
            if (gear && empty) Theme.round(g, x + slot.x + 6, y + slot.y + 6, 4, 4, 2, Theme.alpha(color, 0x55));
            if (medium && empty) disk(g, x + slot.x + 3, y + slot.y + 3);
            if (plan && empty) sheet(g, x + slot.x + 3, y + slot.y + 3);
        }
        double fill = menu.energy() / (double) menu.capacity();
        Theme.gauge(g, font, x + 8, y + 101, imageWidth - 16, tr("Akku"), String.format(de.marcel1853.crazypc.Lang.locale(), "%,d / %,d FE", menu.energy(), menu.capacity()),
                fill, fill < 0.15 ? Theme.BAD : Theme.OK);
        lastLine(g, y + 138);
    }

    /** Kleiner Grundriss im leeren Platz für den Bauplan. */
    private static void sheet(GuiGraphicsExtractor g, int x, int y) {
        int c = Theme.alpha(Theme.ACCENT, 0x66);
        g.fill(x, y, x + 10, y + 1, c);
        g.fill(x, y + 1, x + 1, y + 10, c);
        g.fill(x + 9, y + 1, x + 10, y + 10, c);
        g.fill(x + 1, y + 9, x + 3, y + 10, c);
        g.fill(x + 6, y + 9, x + 9, y + 10, c);
        g.fill(x + 5, y + 1, x + 6, y + 5, c);
    }

    /** Der Roboter von oben: oben die Seite mit dem Gesicht, der Pfeil zeigt nach vorn. */
    private void body(GuiGraphicsExtractor g, int x, int y) {
        Theme.round(g, x, y, 32, 34, 3, 0xFF3C424E);
        Theme.round(g, x + 1, y + 1, 30, 32, 3, 0xFF5F6675);
        g.fill(x + 1, y + 2, x + 31, y + 5, menu.isOn() ? 0xFF7FD6FF : 0xFF0C0F14);
        for (int i = 0; i < 5; i++) g.fill(x + 15 - i, y + 11 + i, x + 17 + i, y + 12 + i, Theme.VIOLET);
        g.fill(x + 15, y + 16, x + 17, y + 26, Theme.VIOLET);
    }

    // ------------------------------------------------------------------ Texte und Eingabe

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        if (menu.logOpen) return;
        g.text(font, title, 8, 7, Theme.TEXT, false);
        Theme.dot(g, imageWidth - 14, 10, menu.isOn() ? Theme.OK : Theme.MUTED);
        g.centeredText(font, tr("vorn"), 50, 25, Theme.MUTED);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        if (menu.logOpen) return;
        help.draw(g, font, leftPos + 12 + font.width(title), topPos + 5, mouseX, mouseY,
                tr("Schreib an einem Computer ein Programm und speichere es als robot.lua auf ein Speichermedium. Steck es hier unten links ein und drück Start. Du siehst den Roboter von oben: Links und rechts vom Pfeil kommt Werkzeug oder ein Modul hinein, unten, also hinten am Roboter, nur ein Modul."));
        if (hoveredSlot == null || hoveredSlot.hasItem()) return;
        String hint = hoveredSlot.index < RobotCore.GEAR ? HINTS[hoveredSlot.index] : hoveredSlot.index == RobotMenu.MEDIUM ? "Speichermedium mit der Datei robot.lua"
                : hoveredSlot.index == RobotMenu.PLAN ? "Bauplan, vorher in der Hand festsetzen" : null;
        if (hint != null) g.setTooltipForNextFrame(font, Component.literal(tr(hint)), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (!menu.logOpen && help.click(e.x(), e.y(), "roboter")) return true;
        return super.mouseClicked(e, doubleClick);
    }
}
