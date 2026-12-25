package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.client.ClientComputer;
import de.marcel1853.crazypc.client.FlatButton;
import de.marcel1853.crazypc.client.KeyCodes;
import de.marcel1853.crazypc.client.TerminalView;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.computer.Pointer;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.network.ComputerActionPayload;
import net.minecraft.client.Minecraft;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import de.marcel1853.crazypc.port.CharacterEvent;
import de.marcel1853.crazypc.port.KeyEvent;

import java.util.HashSet;
import java.util.Set;

/** Das Lua-Terminal als App: alle Eingaben gehen als Ereignisse an den Computer. */
final class TerminalApp extends OsApp {
    private final Set<Integer> heldKeys = new HashSet<>();
    private final FlatButton terminate;
    private int lastX, lastY, sentX, sentY, dragBtn = -1;
    private long lastDrag;
    private final TerminalSelection selection = new TerminalSelection();
    private boolean selecting;
    private float tx, ty, termScale = 1;

    TerminalApp(DesktopScreen os) {
        super(os);
        terminate = new FlatButton(tr("Abbrechen  Strg+T"), Theme.WARN, false, () -> os.send(ComputerActionPayload.TERMINATE));
    }

    @Override
    public String title() {
        return "Terminal";
    }

    @Override
    int color() {
        return 0xFF5FD3A0;
    }

    @Override
    public void drawIcon(GuiGraphicsExtractor g, int cx, int cy, int c) {
        // Rahmen einzeln, damit das Zeichen darin auf jedem Untergrund lesbar bleibt
        g.fill(cx + 1, cy + 1, cx + 13, cy + 2, c);
        g.fill(cx + 1, cy + 12, cx + 13, cy + 13, c);
        g.fill(cx, cy + 2, cx + 1, cy + 12, c);
        g.fill(cx + 13, cy + 2, cx + 14, cy + 12, c);
        for (int i = 0; i < 5; i++) g.fill(cx + 3 + Math.min(i, 4 - i), cy + 4 + i, cx + 4 + Math.min(i, 4 - i), cy + 5 + i, c);
        g.fill(cx + 7, cy + 9, cx + 11, cy + 10, c);
    }

    private Terminal term() {
        return os.computer.terminal;
    }

    @Override
    public void render(GuiGraphicsExtractor g, int mx, int my) {
        Terminal t = term();
        int tw = t.getWidth() * TerminalView.CELL_W, th = t.getHeight() * TerminalView.CELL_H;
        // Kopfzeile wie ein Fenster-Tab
        g.fill(x, y, x + w - 1, y + 18, Theme.PANEL);
        Theme.round(g, x + 6, y + 3, font().width("Shell") + 20, 15, 3, Theme.SCREEN);
        Theme.round(g, x + 11, y + 8, 4, 4, 2, os.computer.isRunning() ? Theme.OK : Theme.BAD);
        g.text(font(), "Shell", x + 19, y + 7, Theme.TEXT, false);
        int bw = FlatButton.widthFor(font(), terminate.label);
        terminate.visible = os.computer.isRunning();
        terminate.at(x + w - bw - 8, y + 3, bw, 13);
        terminate.draw(g, font(), mx, my);

        g.fill(x, y + 18, x + w - 1, y + h - 1, Theme.SCREEN);
        // im großen Fenster mitwachsen (Viertel-Stufen, damit die Schrift sauber bleibt)
        float fit = Math.min((w - 16) / (float) tw, (h - 18 - 12) / (float) th);
        termScale = Math.max(1f, (float) Math.floor(fit * 4) / 4f);
        tx = x + (w - tw * termScale) / 2f;
        ty = y + 18 + (h - 18 - th * termScale) / 2f;
        g.pose().pushMatrix();
        g.pose().translate(tx, ty);
        g.pose().scale(termScale, termScale);
        TerminalView.draw(g, font(), t, 0, 0, os.computer.isRunning());
        selection.draw(g, t);
        g.pose().popMatrix();
        if (os.computer.state == ClientComputer.CRASHED) {
            Theme.card(g, x + w / 2 - 90, y + h - 30, 180, 20, 4, Theme.alpha(Theme.BAD, 0x33), Theme.BAD);
            g.centeredText(font(), tr("Abgestürzt – oben auf „Neustart“ klicken"), x + w / 2, y + h - 24, Theme.TEXT);
        }
    }

    /** Position unter der Maus in 1/64 Zeichenfeld (ab 0) oder null. */
    private int[] at(double mx, double my) {
        int px = (int) Math.floor((mx - tx) / termScale / TerminalView.CELL_W * Pointer.STEPS);
        int py = (int) Math.floor((my - ty) / termScale / TerminalView.CELL_H * Pointer.STEPS);
        if (px < 0 || py < 0 || px >= term().getWidth() * Pointer.STEPS || py >= term().getHeight() * Pointer.STEPS) return null;
        return new int[]{px, py};
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button, boolean doubleClick) {
        if (terminate.click(mx, my)) return true;
        int[] p = at(mx, my);
        selection.clear();
        if (p != null && button == InputConstants.MOUSE_BUTTON_LEFT && net.minecraft.client.gui.screens.Screen.hasShiftDown()) {   // Umschalt + Ziehen: Text markieren
            selecting = true;
            selection.start(p[0] / Pointer.STEPS, p[1] / Pointer.STEPS);
            return true;
        }
        if (p == null || !os.computer.isRunning()) return false;
        dragBtn = KeyCodes.mouseButton(button);
        lastX = sentX = p[0];
        lastY = sentY = p[1];
        os.send(ComputerActionPayload.MOUSE_CLICK, dragBtn, lastX, lastY, "");
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (selecting) {
            selecting = false;
            copySelection();
            return true;
        }
        if (dragBtn < 0) return false;
        int[] p = at(mx, my);
        if (p != null) {
            lastX = p[0];
            lastY = p[1];
        }
        drag(true);
        os.send(ComputerActionPayload.MOUSE_UP, dragBtn, lastX, lastY, "");
        dragBtn = -1;
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button) {
        int[] p = at(mx, my);
        if (selecting) {
            if (p != null) selection.drag(p[0] / Pointer.STEPS, p[1] / Pointer.STEPS);
            return true;
        }
        if (dragBtn < 0 || p == null) return false;
        lastX = p[0];
        lastY = p[1];
        drag(false);
        return true;
    }

    private void copySelection() {
        String s = selection.text(term());
        if (s.isBlank()) {
            selection.clear();
            return;
        }
        os.setClipboard(s);
        os.toast(tr("Kopiert"), Theme.OK);
    }

    /** Ziehen melden: höchstens 20-mal pro Sekunde, damit die Ereignisliste des Computers nicht überläuft. */
    private void drag(boolean now) {
        long t = System.currentTimeMillis();
        if (Math.abs(lastX - sentX) + Math.abs(lastY - sentY) < 4 || !now && t - lastDrag < 50) return;
        lastDrag = t;
        sentX = lastX;
        sentY = lastY;
        os.send(ComputerActionPayload.MOUSE_DRAG, dragBtn, lastX, lastY, "");
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        int[] p = at(mx, my);
        if (p == null || !os.computer.isRunning() || amount == 0) return false;
        os.send(ComputerActionPayload.MOUSE_SCROLL, amount > 0 ? -1 : 1, p[0], p[1], "");
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (selection.active() && e.isCopy()) {
            copySelection();
            return true;
        }
        if (!os.computer.isRunning()) return true;
        if (e.hasControlDown() && e.key() == InputConstants.KEY_T) {
            os.send(ComputerActionPayload.TERMINATE);
            return true;
        }
        if (e.isPaste()) {
            String clip = os.clipboard();
            if (!clip.isEmpty()) os.send(ComputerActionPayload.PASTE, 0, 0, 0, clip.length() > 4096 ? clip.substring(0, 4096) : clip);
            return true;
        }
        int key = KeyCodes.toComputer(e.key());
        if (key < 0) return true;
        if (!e.hasControlDown() && !e.hasShiftDown()) selection.clear();
        boolean repeat = !heldKeys.add(key);
        os.send(ComputerActionPayload.KEY, key, repeat ? 1 : 0, 0, "");
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent e) {
        int key = KeyCodes.toComputer(e.key());
        if (heldKeys.remove(key) && os.computer.isRunning()) os.send(ComputerActionPayload.KEY_UP, key, 0, 0, "");
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        int cp = e.codepoint();
        if (os.computer.isRunning() && de.marcel1853.crazypc.computer.Unicode.typeable(cp)) os.send(ComputerActionPayload.CHAR, 0, 0, 0, e.codepointAsString());
        return true;
    }
}
