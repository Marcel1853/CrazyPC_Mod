package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.client.FlatButton;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.network.FsRequestPayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

import java.util.ArrayList;
import java.util.List;

/** Code-Editor im Stil moderner IDEs: Explorer, Tabs, Zeilennummern, Syntaxfarben, Ausführen. */
final class EditorApp extends OsApp {
    private static final int EXPLORER_W = 108, TABS = 18, STATUS = 13;

    private final ExplorerPanel explorer;
    private final CodeView view = new CodeView();
    private final List<CodeView.Tab> tabs = new ArrayList<>();
    private CodeView.Tab current;
    private final FlatButton run, save, welcomeNew, welcomeFiles;
    private boolean selecting, mapDrag;

    EditorApp(DesktopScreen os) {
        super(os);
        explorer = new ExplorerPanel(os, this::open, this::create);
        run = new FlatButton(tr("   Ausführen"), Theme.OK, true, this::runCurrent);
        save = new FlatButton(tr("Speichern"), Theme.ACCENT, false, () -> save(current, null));
        welcomeNew = new FlatButton(tr("Neue Datei"), Theme.ACCENT, true, explorer::newFile);
        welcomeFiles = new FlatButton(tr("Dateien öffnen"), Theme.ACCENT, false, () -> os.show(os.files));
    }

    @Override
    public String title() {
        return "Editor";
    }

    @Override
    int color() {
        return 0xFF4F8DFF;
    }

    @Override
    int minW() {
        return 400;
    }

    @Override
    int minH() {
        return 200;
    }

    @Override
    public void drawIcon(GuiGraphicsExtractor g, int cx, int cy, int c) {
        g.text(font(), "</>", cx - 1, cy + 3, c, false);
    }

    @Override
    public void layout(int x, int y, int w, int h) {
        super.layout(x, y, w, h);
        explorer.layout(x, y, EXPLORER_W, h - 1);
        view.layout(x + EXPLORER_W, y + TABS, w - EXPLORER_W - 1, h - TABS - STATUS - 1);
    }

    /** Name der offenen Datei oder null. */
    String currentName() {
        return current == null ? null : current.name();
    }

    boolean hasUnsaved() {
        for (CodeView.Tab t : tabs) if (t.buf.modified) return true;
        return false;
    }

    // ==================================================================
    // Dateien
    // ==================================================================

    void open(String path) {
        for (CodeView.Tab t : tabs) {
            if (t.path.equals(path)) {
                select(t);
                return;
            }
        }
        CodeView.Tab tab = new CodeView.Tab(path);
        tabs.add(tab);
        select(tab);
        os.request(FsRequestPayload.READ, path, "", r -> {
            if (!r.ok()) {
                os.toast(r.text(), Theme.BAD);
                close(tab);
                return;
            }
            tab.buf = new EditorBuffer(r.text());
            tab.loading = false;
        });
    }

    private void create(String path) {
        os.request(FsRequestPayload.WRITE, path, "", r -> {
            if (!r.ok()) {
                os.toast(r.text(), Theme.BAD);
                return;
            }
            os.cache.refresh(FsCache.parent(path));
            open(path);
        });
    }

    private void select(CodeView.Tab t) {
        current = t;
        if (t != null) explorer.reveal(t.path);
    }

    private void save(CodeView.Tab t, Runnable after) {
        if (t == null || t.loading) return;
        String text = t.buf.text();
        int version = t.buf.version;
        os.request(FsRequestPayload.WRITE, t.path, text, r -> {
            if (!r.ok()) {
                os.toast(tr("Fehler: ") + r.text(), Theme.BAD);
                return;
            }
            if (t.buf.version == version) t.buf.modified = false;
            os.cache.refresh(FsCache.parent(t.path));
            if (after != null) after.run();
            else os.toast(tr("Gespeichert: ") + t.name(), Theme.OK);
        });
    }

    private void runCurrent() {
        CodeView.Tab t = current;
        if (t == null || t.loading) return;
        if (t.buf.modified) save(t, () -> os.run(t.path));
        else os.run(t.path);
    }

    private void close(CodeView.Tab t) {
        Runnable doClose = () -> {
            int i = tabs.indexOf(t);
            tabs.remove(t);
            if (current == t) select(tabs.isEmpty() ? null : tabs.get(Math.max(0, i - 1)));
        };
        if (t.buf.modified) os.confirm(tr("„") + t.name() + tr("“ ist nicht gespeichert"), tr("Änderungen verwerfen?"), tr("Verwerfen"), doClose);
        else doClose.run();
    }

    // ==================================================================
    // Zeichnen
    // ==================================================================

    @Override
    public void render(GuiGraphicsExtractor g, int mx, int my) {
        explorer.render(g, font(), mx, my);
        int ex = x + EXPLORER_W, ew = w - EXPLORER_W - 1;
        g.fill(ex, y, ex + ew, y + TABS, Theme.PANEL);
        g.fill(ex, y + TABS - 1, ex + ew, y + TABS, Theme.BORDER);
        if (current == null) {
            drawWelcome(g, ex, ew, mx, my);
            return;
        }
        drawTabs(g, ex, ew, mx, my);
        view.render(g, font(), current, mx, my);
        drawStatus(g, ex, ew);
    }

    private void drawTabs(GuiGraphicsExtractor g, int ex, int ew, int mx, int my) {
        int rw = FlatButton.widthFor(font(), run.label), sw = FlatButton.widthFor(font(), save.label);
        run.at(ex + ew - rw - 4, y + 2, rw, 13);
        save.at(run.x - sw - 4, y + 2, sw, 13);
        int tx = ex;
        g.enableScissor(ex, y, save.x - 4, y + TABS);
        for (CodeView.Tab t : tabs) {
            int tw = font().width(t.name()) + 30;
            boolean sel = t == current;
            boolean hover = in(mx, my, tx, y, tw, TABS - 1);
            g.fill(tx, y, tx + tw, y + TABS - 1, sel ? CodeView.BG : hover ? Theme.PANEL_LIGHT : Theme.PANEL);
            if (sel) g.fill(tx, y, tx + tw, y + 1, Theme.ACCENT);
            g.fill(tx + tw, y + 3, tx + tw + 1, y + TABS - 4, Theme.BORDER);
            Icons.file(g, tx + 5, y + 4, Icons.fileColor(t.name()));
            g.text(font(), t.name(), tx + 16, y + 5, sel ? Theme.TEXT : Theme.MUTED, false);
            int cx = tx + tw - 10;
            boolean closeHover = in(mx, my, cx - 2, y + 3, 9, 11);
            if (t.buf.modified && !closeHover) Theme.round(g, cx, y + 7, 4, 4, 2, Theme.TEXT);
            else if (sel || hover) g.text(font(), "×", cx, y + 4, closeHover ? Theme.TEXT : Theme.MUTED, false);
            tx += tw + 1;
        }
        g.disableScissor();
        save.draw(g, font(), mx, my);
        run.draw(g, font(), mx, my);
        Icons.play(g, run.x + 6, run.y + 3, 0xFF0B0E13);
    }

    private void drawStatus(GuiGraphicsExtractor g, int ex, int ew) {
        int sy = y + h - STATUS - 1;
        g.fill(ex, sy, ex + ew, sy + STATUS, Theme.PANEL);
        g.fill(ex, sy, ex + ew, sy + 1, Theme.BORDER);
        EditorBuffer b = current.buf;
        String left = (current.isLua() ? "Lua" : "Text") + tr("   Zeile ") + (b.line + 1) + tr(", Spalte ") + (b.col + 1);
        if (b.hasSelection()) left += "   (" + b.selectedText().length() + tr(" ausgewählt)");
        g.text(font(), left, ex + 6, sy + 3, Theme.MUTED, false);
        String right = b.modified ? tr("● Nicht gespeichert") : tr("✓ Gespeichert");
        g.text(font(), right, ex + ew - 6 - font().width(right), sy + 3, b.modified ? Theme.WARN : Theme.OK, false);
    }

    private void drawWelcome(GuiGraphicsExtractor g, int ex, int ew, int mx, int my) {
        g.fill(ex, y + TABS, ex + ew, y + h - 1, CodeView.BG);
        int cx = ex + ew / 2, cy = y + h / 2 - 50;
        g.centeredText(font(), "CrazyOS Editor", cx, cy, Theme.TEXT);
        g.centeredText(font(), tr("Programme in Lua schreiben und starten"), cx, cy + 12, Theme.MUTED);
        welcomeNew.at(cx - 86, cy + 30, 82, 16);
        welcomeFiles.at(cx + 4, cy + 30, 82, 16);
        welcomeNew.draw(g, font(), mx, my);
        welcomeFiles.draw(g, font(), mx, my);
        String[][] keys = {{tr("Strg+S"), tr("Speichern")}, {"F5", tr("Ausführen")}, {tr("Strg+Z / Strg+Y"), tr("Rückgängig / Wiederholen")},
                {tr("Strg+/"), tr("Auskommentieren")}, {"Tab / Shift+Tab", tr("Einrücken / Ausrücken")}, {tr("Strg+W"), tr("Tab schließen")}};
        int ky = cy + 62;
        for (String[] k : keys) {
            g.text(font(), k[0], cx - 4 - font().width(k[0]), ky, Theme.ACCENT, false);
            g.text(font(), k[1], cx + 4, ky, Theme.MUTED, false);
            ky += 11;
        }
    }

    // ==================================================================
    // Eingabe
    // ==================================================================

    @Override
    public boolean mouseClicked(double mx, double my, int button, boolean doubleClick) {
        if (explorer.mouseClicked(mx, my)) return true;
        if (current == null) return welcomeNew.click(mx, my) || welcomeFiles.click(mx, my);
        if (run.click(mx, my) || save.click(mx, my)) return true;
        if (my >= y && my < y + TABS) {
            int tx = x + EXPLORER_W;
            for (CodeView.Tab t : new ArrayList<>(tabs)) {
                int tw = font().width(t.name()) + 30;
                if (mx >= tx && mx < tx + tw) {
                    if (mx >= tx + tw - 12 || button == 2) close(t);
                    else select(t);
                    return true;
                }
                tx += tw + 1;
            }
            return true;
        }
        if (view.onMap(mx, my) && !current.loading) {
            view.mapJump(current, my);
            mapDrag = true;
            return true;
        }
        if (view.contains(mx, my) && !current.loading) {
            int[] p = view.hit(font(), current, mx, my);
            EditorBuffer b = current.buf;
            b.beginMove(false);
            b.moveTo(p[0], p[1]);
            if (doubleClick) b.selectWord();
            else {
                b.anchorLine = b.line;
                b.anchorCol = b.col;
            }
            selecting = true;
            view.touched();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button) {
        if (mapDrag && current != null) {
            view.mapJump(current, my);
            return true;
        }
        if (!selecting || current == null) return false;
        int[] p = view.hit(font(), current, mx, my);
        current.buf.moveTo(p[0], p[1]);
        view.reveal(font(), current);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        selecting = false;
        mapDrag = false;
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (explorer.mouseScrolled(mx, my, amount)) return true;
        if (current != null && view.contains(mx, my)) view.scroll(current, amount);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        boolean ctrl = e.hasControlDown(), shift = e.hasShiftDown();
        // Buchstaben-Kürzel nach Tastaturlayout (keycode), damit Strg+Z/Y auch auf QWERTZ stimmen
        char letter = Character.toLowerCase((char) e.keycode());
        if (ctrl && letter == 'n') {
            explorer.newFile();
            return true;
        }
        if (current == null || current.loading) return false;
        EditorBuffer b = current.buf;
        if (ctrl) {
            switch (letter) {
                case 's' -> save(current, null);
                case 'z' -> {
                    if (shift) b.redo();
                    else b.undo();
                }
                case 'y' -> b.redo();
                case 'a' -> b.selectAll();
                case 'c' -> {
                    if (b.hasSelection()) os.setClipboard(b.selectedText());
                }
                case 'x' -> {
                    if (b.hasSelection()) {
                        os.setClipboard(b.selectedText());
                        b.backspace(false);
                    }
                }
                case 'v' -> b.insert(os.clipboard());
                case 'w' -> close(current);
                case '/', '#', '7' -> b.toggleComment();
                default -> {
                    if (k == InputConstants.KEY_TAB) {
                        if (tabs.size() > 1) select(tabs.get((tabs.indexOf(current) + 1) % tabs.size()));
                    } else if (!navigate(b, k, shift, true)) {
                        return false;
                    }
                }
            }
        } else if (k == InputConstants.KEY_F5) {
            runCurrent();
        } else if (!navigate(b, k, shift, false)) {
            return false;
        }
        view.touched();
        if (current != null) view.reveal(font(), current);
        return true;
    }

    /** Cursortasten, Löschen, Enter, Tab. */
    private boolean navigate(EditorBuffer b, int k, boolean shift, boolean ctrl) {
        switch (k) {
            case InputConstants.KEY_LEFT -> {
                if (b.hasSelection() && !shift) collapse(b, true);
                else move(b, shift, () -> b.left(ctrl));
            }
            case InputConstants.KEY_RIGHT -> {
                if (b.hasSelection() && !shift) collapse(b, false);
                else move(b, shift, () -> b.right(ctrl));
            }
            case InputConstants.KEY_UP -> move(b, shift, () -> b.moveTo(b.line - 1, b.col));
            case InputConstants.KEY_DOWN -> move(b, shift, () -> b.moveTo(b.line + 1, b.col));
            case InputConstants.KEY_PAGEUP -> move(b, shift, () -> b.moveTo(b.line - view.visibleLines(), b.col));
            case InputConstants.KEY_PAGEDOWN -> move(b, shift, () -> b.moveTo(b.line + view.visibleLines(), b.col));
            case InputConstants.KEY_HOME -> move(b, shift, () -> {
                if (ctrl) b.moveTo(0, 0);
                else b.home();
            });
            case InputConstants.KEY_END -> move(b, shift, () -> {
                if (ctrl) b.moveTo(b.lines.size() - 1, Integer.MAX_VALUE);
                else b.col = b.cur().length();
            });
            case InputConstants.KEY_BACKSPACE -> b.backspace(ctrl);
            case InputConstants.KEY_DELETE -> b.delete(ctrl);
            case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> b.newline();
            case InputConstants.KEY_TAB -> b.indent(shift);
            default -> {
                return false;
            }
        }
        return true;
    }

    private static void move(EditorBuffer b, boolean shift, Runnable r) {
        b.beginMove(shift);
        r.run();
    }

    /** Pfeiltaste bei Auswahl: an den Anfang bzw. das Ende der Auswahl springen. */
    private static void collapse(EditorBuffer b, boolean toStart) {
        int[] s = b.selection();
        b.anchorLine = -1;
        if (toStart) b.moveTo(s[0], s[1]);
        else b.moveTo(s[2], s[3]);
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        if (current == null || current.loading) return false;
        int cp = e.codepoint();
        if (cp < 32 || cp == 127) return false;
        current.buf.insert(e.codepointAsString());
        view.touched();
        view.reveal(font(), current);
        return true;
    }
}
