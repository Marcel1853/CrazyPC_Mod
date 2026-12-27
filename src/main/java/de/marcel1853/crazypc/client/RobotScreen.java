package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.network.RobotLogPayload;
import de.marcel1853.crazypc.robot.RobotCore;
import de.marcel1853.crazypc.robot.RobotLog;
import de.marcel1853.crazypc.robot.RobotMenu;
import io.netty.buffer.Unpooled;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Fenster des Roboters: links er selbst von oben, rechts das Inventar, unten Medium und Start. „Logs“ klappt die Ausgaben auf. */
public class RobotScreen extends AbstractContainerScreen<RobotMenu> {
    private static final int PX = 8, PY = 20, PW = 84, PH = 79;
    private static final int TOOL = 0xFFFFB347;
    private static final String[] HINTS = {"Links: Werkzeug oder Modul", "Rechts: Werkzeug oder Modul", "Hinten: Modul"};
    // Aufgeklappte Logs
    private static final int LW = RobotLog.WIDTH * TerminalView.CELL_W + 12, TERM_Y = 36, LH = TERM_Y + RobotLog.HEIGHT * TerminalView.CELL_H + 23, TAB_H = 13;

    private final HelpButton help = new HelpButton();
    private final FlatButton run = new FlatButton(tr("Start"), Theme.OK, true, () -> press(RobotMenu.RUN));
    private final FlatButton logs = new FlatButton(tr("Logs"), Theme.ACCENT, false, () -> showLog(0));
    private final FlatButton back = new FlatButton(tr("Zurück"), Theme.ACCENT, false, this::closeLog);

    private @Nullable RobotLogPayload read;
    private Terminal full = new Terminal(RobotLog.WIDTH, RobotLog.HEIGHT, true), view = full;
    private int tab, up;   // up = so viele Zeilen zurückgeblättert

    public RobotScreen(RobotMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 232);
    }

    private void press(int button) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    private int lx() {
        return (width - LW) / 2;
    }

    private int ly() {
        return Math.max(0, (height - LH) / 2);
    }

    private void showLog(int index) {
        tab = index;
        up = 0;
        menu.logOpen = true;
        press(RobotMenu.TABS + index);
        place();
    }

    private void closeLog() {
        menu.logOpen = false;
        press(RobotMenu.CLOSE_LOG);
        place();
    }

    private void place() {
        if (menu.logOpen) {
            int y = ly() + LH - 18;
            run.at(lx() + 6, y, 70, 13);
            back.at(lx() + LW - 76, y, 70, 13);
        } else {
            run.at(leftPos + 31, topPos + 118, 66, 16);
            logs.at(leftPos + 101, topPos + 118, 67, 16);
        }
    }

    @Override
    protected void init() {
        super.init();
        place();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        run.label = menu.isOn() ? tr("Stopp") : tr("Start");
        run.accent = menu.isOn() ? Theme.BAD : Theme.OK;
        if (menu.logOpen) log(g, mouseX, mouseY);
        else window(g, mouseX, mouseY);
        run.draw(g, font, mouseX, mouseY);
    }

    private void window(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        Theme.window(g, x, y, imageWidth, imageHeight);
        Theme.card(g, x + PX, y + PY, PW, PH, 3, Theme.PANEL, Theme.BORDER);
        body(g, x + 34, y + 38);
        for (var slot : menu.slots) {
            boolean gear = slot.index < RobotCore.GEAR, medium = slot.index == RobotMenu.MEDIUM, empty = slot.getItem().isEmpty();
            boolean chosen = slot.index == RobotCore.GEAR + menu.selected();
            int color = gear ? slot.index == RobotCore.BACK ? Theme.VIOLET : TOOL : chosen || medium ? Theme.ACCENT : Theme.BORDER;
            Theme.card(g, x + slot.x - 1, y + slot.y - 1, 18, 18, 3, Theme.SLOT, (gear || medium) && empty ? Theme.alpha(color, 0x77) : color);
            if (gear && empty) Theme.round(g, x + slot.x + 6, y + slot.y + 6, 4, 4, 2, Theme.alpha(color, 0x55));
            if (medium && empty) disk(g, x + slot.x + 3, y + slot.y + 3);
        }
        double fill = menu.energy() / (double) menu.capacity();
        Theme.gauge(g, font, x + 8, y + 101, imageWidth - 16, tr("Akku"), String.format(de.marcel1853.crazypc.Lang.locale(), "%,d / %,d FE", menu.energy(), menu.capacity()),
                fill, fill < 0.15 ? Theme.BAD : Theme.OK);
        logs.draw(g, font, mouseX, mouseY);
        RobotLogPayload p = menu.log;
        if (p != null && !p.last().isEmpty())
            g.text(font, font.plainSubstrByWidth(p.last(), imageWidth - 16), x + 8, y + 138, p.color() == 0 ? Theme.MUTED : Terminal.displayColor(p.color(), true), false);
    }

    /** Der Roboter von oben: oben die Seite mit dem Gesicht, der Pfeil zeigt nach vorn. */
    private void body(GuiGraphicsExtractor g, int x, int y) {
        Theme.round(g, x, y, 32, 34, 3, 0xFF3C424E);
        Theme.round(g, x + 1, y + 1, 30, 32, 3, 0xFF5F6675);
        g.fill(x + 1, y + 2, x + 31, y + 5, menu.isOn() ? 0xFF7FD6FF : 0xFF0C0F14);
        for (int i = 0; i < 5; i++) g.fill(x + 15 - i, y + 11 + i, x + 17 + i, y + 12 + i, Theme.VIOLET);
        g.fill(x + 15, y + 16, x + 17, y + 26, Theme.VIOLET);
    }

    /** Umriss einer Diskette im leeren Platz. */
    private static void disk(GuiGraphicsExtractor g, int x, int y) {
        int c = Theme.alpha(Theme.ACCENT, 0x66);
        g.fill(x, y, x + 10, y + 1, c);
        g.fill(x, y + 9, x + 10, y + 10, c);
        g.fill(x, y + 1, x + 1, y + 9, c);
        g.fill(x + 9, y + 1, x + 10, y + 9, c);
        g.fill(x + 3, y + 1, x + 7, y + 3, c);   // Schieber
        g.fill(x + 2, y + 5, x + 8, y + 9, c);   // Etikett
    }

    // ------------------------------------------------------------------ Logs

    private List<String> tabs() {
        return menu.log == null ? List.of("Log") : menu.log.tabs();
    }

    private int tabWidth() {
        return Math.min(90, (LW - 12) / tabs().size());
    }

    private void log(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        RobotLogPayload p = menu.log;
        if (p != null && p != read && p.screen().length > 0) {
            read = p;
            tab = p.shown();
            int before = full.getHeight();
            full = new Terminal(1, 1, true);
            full.readText(new FriendlyByteBuf(Unpooled.wrappedBuffer(p.screen())));
            scroll(up > 0 ? full.getHeight() - before : 0);   // beim Zurückblättern an der Stelle bleiben
        }
        int x = lx(), y = ly(), w = tabWidth();
        Theme.window(g, x, y, LW, LH);
        g.text(font, title, x + 8, y + 7, Theme.TEXT, false);
        Theme.dot(g, x + LW - 14, y + 10, menu.isOn() ? Theme.OK : Theme.MUTED);
        for (int i = 0; i < tabs().size(); i++) {
            int tx = x + 6 + i * w;
            boolean here = i == tab, hover = tabAt(mouseX, mouseY) == i;
            g.fill(tx, y + TERM_Y - TAB_H, tx + w - 2, y + TERM_Y, here ? Theme.SCREEN : hover ? Theme.PANEL_LIGHT : Theme.PANEL);
            if (here) g.fill(tx, y + TERM_Y - TAB_H, tx + w - 2, y + TERM_Y - TAB_H + 1, Theme.ACCENT);
            g.text(font, font.plainSubstrByWidth(tabs().get(i), w - 10), tx + 4, y + TERM_Y - 9, here ? Theme.TEXT : Theme.MUTED, false);
        }
        TerminalView.draw(g, font, view, x + 6, y + TERM_Y, false);
        int more = full.getHeight() - RobotLog.HEIGHT, room = RobotLog.HEIGHT * TerminalView.CELL_H;
        if (more > 0) {   // Balken rechts zeigt, wo man gerade ist
            int bar = Math.max(8, room * RobotLog.HEIGHT / full.getHeight()), top = (room - bar) * (more - up) / more;
            g.fill(x + LW - 5, y + TERM_Y + top, x + LW - 3, y + TERM_Y + top + bar, Theme.MUTED);
        }
        back.draw(g, font, mouseX, mouseY);
    }

    private void scroll(int lines) {
        int more = Math.max(0, full.getHeight() - RobotLog.HEIGHT);
        up = Math.clamp(up + lines, 0, more);
        view = full.part(more - up, RobotLog.HEIGHT);
    }

    private int tabAt(double mx, double my) {
        int i = (int) Math.floor((mx - lx() - 6) / tabWidth());
        return my >= ly() + TERM_Y - TAB_H && my < ly() + TERM_Y && i >= 0 && i < tabs().size() ? i : -1;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (!menu.logOpen) return super.mouseScrolled(mx, my, sx, sy);
        scroll((int) Math.signum(sy) * 3);
        return true;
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
        String hint = hoveredSlot.index < RobotCore.GEAR ? HINTS[hoveredSlot.index] : hoveredSlot.index == RobotMenu.MEDIUM ? "Speichermedium mit der Datei robot.lua" : null;
        if (hint != null) g.setTooltipForNextFrame(font, Component.literal(tr(hint)), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (run.click(e.x(), e.y())) return true;
        if (menu.logOpen) {
            int i = tabAt(e.x(), e.y());
            if (i >= 0) showLog(i);
            else back.click(e.x(), e.y());
            return true;
        }
        if (help.click(e.x(), e.y(), "roboter") || logs.click(e.x(), e.y())) return true;
        return super.mouseClicked(e, doubleClick);
    }
}
