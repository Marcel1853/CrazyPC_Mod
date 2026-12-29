package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.network.RobotLogPayload;
import de.marcel1853.crazypc.robot.LogMenu;
import de.marcel1853.crazypc.robot.RobotLog;
import io.netty.buffer.Unpooled;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Grundlage für Fenster mit Start und Logs (Roboter, Automatik-Lok). „Logs“ klappt die Ausgaben auf. */
abstract class LogScreen<M extends LogMenu> extends de.marcel1853.crazypc.port.PortContainerScreen<M> {
    private static final int LW = RobotLog.WIDTH * TerminalView.CELL_W + 12, TERM_Y = 36, LH = TERM_Y + RobotLog.HEIGHT * TerminalView.CELL_H + 23, TAB_H = 13;

    protected final FlatButton run = new FlatButton(tr("Start"), Theme.OK, true, () -> press(LogMenu.RUN));
    protected final FlatButton logs = new FlatButton(tr("Logs"), Theme.ACCENT, false, () -> showLog(0));
    private final FlatButton back = new FlatButton(tr("Zurück"), Theme.ACCENT, false, this::closeLog);

    private @Nullable RobotLogPayload read;
    private Terminal full = new Terminal(RobotLog.WIDTH, RobotLog.HEIGHT, true), view = full;
    private int tab, up;   // up = so viele Zeilen zurückgeblättert

    LogScreen(M menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title, width, height);
    }

    /** Setzt die Knöpfe „Start“ und „Logs“ im zugeklappten Fenster. */
    protected abstract void place();

    protected abstract void window(GuiGraphicsExtractor g, int mouseX, int mouseY);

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
        press(LogMenu.TABS + index);
        arrange();
    }

    private void closeLog() {
        menu.logOpen = false;
        press(LogMenu.CLOSE_LOG);
        arrange();
    }

    private void arrange() {
        if (!menu.logOpen) {
            place();
            return;
        }
        int y = ly() + LH - 18;
        run.at(lx() + 6, y, 70, 13);
        back.at(lx() + LW - 76, y, 70, 13);
    }

    @Override
    protected void init() {
        super.init();
        arrange();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        run.label = menu.isOn() ? tr("Stopp") : tr("Start");
        run.accent = menu.isOn() ? Theme.BAD : Theme.OK;
        if (menu.logOpen) log(g, mouseX, mouseY);
        else {
            window(g, mouseX, mouseY);
            logs.draw(g, font, mouseX, mouseY);
        }
        run.draw(g, font, mouseX, mouseY);
    }

    /** Letzte Zeile der Ausgabe unter den Knöpfen. */
    protected void lastLine(GuiGraphicsExtractor g, int y) {
        RobotLogPayload p = menu.log;
        if (p != null && !p.last().isEmpty())
            g.text(font, font.plainSubstrByWidth(p.last(), imageWidth - 16), leftPos + 8, y, p.color() == 0 ? Theme.MUTED : Terminal.displayColor(p.color(), true), false);
    }

    /** Umriss einer Diskette im leeren Platz. */
    protected static void disk(GuiGraphicsExtractor g, int x, int y) {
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

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (run.click(e.x(), e.y())) return true;
        if (menu.logOpen) {
            int i = tabAt(e.x(), e.y());
            if (i >= 0) showLog(i);
            else back.click(e.x(), e.y());
            return true;
        }
        return logs.click(e.x(), e.y()) || super.mouseClicked(e, doubleClick);
    }
}
