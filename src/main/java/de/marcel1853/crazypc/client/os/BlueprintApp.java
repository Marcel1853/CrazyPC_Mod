package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.LuaCompiler;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.blueprint.NodeLibrary;
import de.marcel1853.crazypc.client.FlatButton;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import de.marcel1853.crazypc.port.CharacterEvent;
import de.marcel1853.crazypc.port.KeyEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Blueprint-Editor: Programme aus Bausteinen zusammenstecken. Beim Speichern entsteht neben
 * name.bp ein lesbares name.lua – als Programm startbar und per require("name") als Modul nutzbar.
 */
final class BlueprintApp extends OsApp {
    private static final int TOOL = 22, TABS = 17, STATUS = 14;

    final NodeLibrary lib = new NodeLibrary();
    final BlueprintFiles files = new BlueprintFiles(this);
    final BlueprintEdits edits = new BlueprintEdits(this);
    final BlueprintCanvas canvas = new BlueprintCanvas(this);
    private final BlueprintLibrary library = new BlueprintLibrary(this);
    private final BlueprintLuaView luaView = new BlueprintLuaView();
    Graph graph;
    String path;
    boolean modified, dirty = true, fitPending;
    private boolean swallowSpace, luaTab;
    private List<String> warnings = List.of();
    private String lua = "";
    PopupList popup;
    final Deque<String> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    private final FlatButton save = new FlatButton(tr("Speichern"), Theme.VIOLET, true, () -> files.save(null));
    private final FlatButton run = new FlatButton(tr("▶ Ausführen"), Theme.OK, false, () -> files.runProgram());
    final FlatButton open = new FlatButton(tr("Datei ▾"), Theme.MUTED, false, this::fileMenu);
    private final FlatButton toEditor = new FlatButton(tr("Im Editor öffnen"), Theme.ACCENT, false, () -> files.showLua());
    private int contentX, contentW;

    BlueprintApp(DesktopScreen os) {
        super(os);
    }

    @Override
    public String title() {
        return "Blueprint";
    }

    @Override
    int color() {
        return 0xFF9B7BFF;
    }

    @Override
    public void drawIcon(GuiGraphicsExtractor g, int cx, int cy, int c) {
        Theme.round(g, cx, cy + 1, 5, 5, 1, c);
        Theme.round(g, cx + 9, cy + 8, 5, 5, 1, c);
        g.fill(cx + 4, cy + 3, cx + 8, cy + 4, c);
        g.fill(cx + 7, cy + 3, cx + 8, cy + 10, c);
        g.fill(cx + 7, cy + 10, cx + 10, cy + 11, c);
    }

    DesktopScreen os() {
        return os;
    }

    /** Öffnet eine .bp-Datei (auch aus Dateien/Explorer). */
    void open(String p) {
        files.open(p);
    }

    boolean hasUnsaved() {
        return modified;
    }

    boolean popupOpen() {
        return popup != null;
    }

    String module() {
        return path == null ? "" : FsCache.name(path).replaceFirst("\\.bp$", "");
    }

    String luaPath() {
        return path.replaceFirst("\\.bp$", "") + ".lua";
    }

    int areaX() {
        return x;
    }

    int areaY() {
        return y;
    }

    int areaW() {
        return w;
    }

    int areaH() {
        return h;
    }

    void tooltip(String text, int mx, int my) {
        os.tooltip(text, mx, my);
    }

    @Override
    public void layout(int x, int y, int w, int h) {
        super.layout(x, y, w, h);
        relayout();
    }

    private void relayout() {
        library.x = x;
        library.y = y + TOOL;
        library.w = BlueprintLibrary.WIDTH;
        library.h = h - TOOL - 1;
        contentX = library.collapsed ? x : x + BlueprintLibrary.WIDTH;
        contentW = x + w - 1 - contentX;
        canvas.x = luaView.x = contentX;
        canvas.y = luaView.y = y + TOOL + TABS;
        canvas.w = luaView.w = contentW;
        canvas.h = luaView.h = h - TOOL - TABS - STATUS - 1;
    }

    @Override
    public void onShow() {
        if (graph == null) files.newGraph();
        files.refreshNodes();
    }

    // ==================================================================
    // Zeichnen
    // ==================================================================

    @Override
    public void render(GuiGraphicsExtractor g, int mx, int my) {
        if (graph == null) files.newGraph();
        if (dirty) {
            dirty = false;
            LuaCompiler.Result r = LuaCompiler.compile(graph, module().isEmpty() ? tr("programm") : module());
            warnings = r.warnings();
            lua = r.lua();
        }
        int pmx = popup != null ? -1000 : mx, pmy = popup != null ? -1000 : my;
        if (luaTab) {
            luaView.setText(lua);
            luaView.render(g, font());
        } else {
            canvas.render(g, font(), graph, library.dragging ? -1000 : pmx, pmy);
            if (fitPending) {
                fitPending = false; // Maße der Bausteine sind erst nach dem Zeichnen bekannt
                canvas.fit(graph);
            }
            drawWarnings(g, pmx, pmy);
        }
        drawToolbar(g, pmx, pmy);
        drawTabs(g, pmx, pmy);
        drawStatus(g);
        library.render(g, font(), pmx, pmy);
        library.drawHandle(g, font(), pmx, pmy, canvas.y + canvas.h / 2);
        library.drawDragGhost(g, font(), mx, my);
        if (popup != null) {
            if (popup.closed) popup = null;
            else popup.render(g, font(), mx, my);
        }
    }

    private void drawToolbar(GuiGraphicsExtractor g, int mx, int my) {
        g.fill(x, y, x + w - 1, y + TOOL, Theme.PANEL);
        g.fill(x, y + TOOL - 1, x + w - 1, y + TOOL, Theme.BORDER);
        int bx = x + 6;
        for (FlatButton b : new FlatButton[]{save, run}) {
            int bw = FlatButton.widthFor(font(), b.label);
            b.at(bx, y + 4, bw, 14).draw(g, font(), mx, my);
            bx += bw + 4;
        }
        int rx = x + w - 6;
        for (FlatButton b : new FlatButton[]{open, toEditor}) {
            int bw = FlatButton.widthFor(font(), b.label);
            rx -= bw;
            b.at(rx, y + 4, bw, 14).draw(g, font(), mx, my);
            rx -= 4;
        }
        // Dateiname in der Mitte; Klick = Speichern unter
        String name = path == null ? tr("Unbenannt.bp") : path;
        int space = rx - bx - 30;
        String shown = font().plainSubstrByWidth(name, space);
        if (shown.length() < name.length()) shown = font().plainSubstrByWidth(name, space - 6) + "…";
        int tw = font().width(shown) + (modified ? 8 : 0) + 12;
        int tx = Math.max(bx + 8, x + (w - tw) / 2);
        boolean hover = in(mx, my, tx - 4, y + 3, tw + 8, 16);
        if (hover) Theme.round(g, tx - 4, y + 3, tw + 8, 16, 3, Theme.PANEL_LIGHT);
        g.text(font(), shown, tx, y + 7, Theme.TEXT, false);
        int ex = tx + font().width(shown) + 5;
        if (modified) {
            Theme.dot(g, ex + 1, y + 11, Theme.WARN);
            ex += 8;
        }
        g.text(font(), "✎", ex, y + 7, hover ? Theme.ACCENT : Theme.MUTED, false);
        if (hover) tooltip(tr("Umbenennen / Speichern unter …"), mx, my);
    }

    private void drawTabs(GuiGraphicsExtractor g, int mx, int my) {
        int ty = y + TOOL;
        g.fill(contentX, ty, contentX + contentW, ty + TABS, 0xFF12161D);
        g.fill(contentX, ty + TABS - 1, contentX + contentW, ty + TABS, Theme.BORDER);
        int tx = contentX + 8;
        for (int i = 0; i < 2; i++) {
            String label = i == 0 ? "Graph" : "Lua";
            boolean active = (i == 1) == luaTab;
            int tw = Math.max(54, font().width(label) + 20);
            boolean hover = in(mx, my, tx, ty + 2, tw, TABS - 3);
            Theme.card(g, tx, ty + 2, tw, TABS - 3, 2, active ? 0xFF1B1F2A : hover ? Theme.PANEL_LIGHT : Theme.PANEL,
                    active ? Theme.VIOLET : Theme.BORDER);
            g.text(font(), label, tx + (tw - font().width(label)) / 2, ty + 6, active ? Theme.TEXT : Theme.MUTED, false);
            tx += tw + 4;
        }
        if (luaTab) {
            String hint = tr("Erzeugt · nur lesen · ändern im Graph");
            g.text(font(), hint, contentX + contentW - font().width(hint) - 10, ty + 5, Theme.MUTED, false);
        }
    }

    private boolean clickTabs(double mx, double my) {
        int ty = y + TOOL, tx = contentX + 8;
        for (int i = 0; i < 2; i++) {
            int tw = Math.max(54, font().width(i == 0 ? "Graph" : "Lua") + 20);
            if (in(mx, my, tx, ty + 2, tw, TABS - 3)) {
                luaTab = i == 1;
                return true;
            }
            tx += tw + 4;
        }
        return false;
    }

    private void drawStatus(GuiGraphicsExtractor g) {
        int sy = y + h - STATUS - 1;
        g.fill(contentX, sy, contentX + contentW, sy + STATUS, Theme.PANEL);
        g.fill(contentX, sy, contentX + contentW, sy + 1, Theme.BORDER);
        int sx = contentX + 8;
        sx = stat(g, sx, sy, "ZOOM", Math.round(canvas.zoom() * 100) + " %", Theme.TEXT);
        sx = stat(g, sx, sy, tr("BAUSTEINE"), String.valueOf(graph.nodes().size()), Theme.TEXT);
        sx = stat(g, sx, sy, tr("VERBINDUNGEN"), String.valueOf(graph.links.size()), Theme.TEXT);
        String state = warnings.isEmpty() ? tr("✓ bereit") : warnings.size() + (warnings.size() == 1 ? tr(" Hinweis") : tr(" Hinweise"));
        stat(g, sx, sy, "STATUS", state, warnings.isEmpty() ? Theme.OK : Theme.WARN);
        String hint = luaTab ? tr("Mausrad: scrollen") : tr("Rechtsklick: Baustein · Ziehen: verbinden · Pos1: alles");
        int hw = font().width(hint);
        if (contentX + contentW - hw - 8 > sx + 120) g.text(font(), hint, contentX + contentW - hw - 8, sy + 4, Theme.alpha(Theme.MUTED, 0xAA), false);
    }

    private int stat(GuiGraphicsExtractor g, int sx, int sy, String label, String value, int color) {
        g.text(font(), label, sx, sy + 4, Theme.alpha(Theme.MUTED, 0xCC), false);
        sx += font().width(label) + 4;
        g.text(font(), value, sx, sy + 4, color, false);
        sx += font().width(value) + 8;
        g.fill(sx, sy + 3, sx + 1, sy + STATUS - 2, Theme.BORDER);
        return sx + 8;
    }

    /** Hinweise als Pillen unten in der Fläche (links neben der Übersicht). */
    private void drawWarnings(GuiGraphicsExtractor g, int mx, int my) {
        int py = canvas.y + canvas.h - 20;
        int right = canvas.x + canvas.w - BlueprintMinimap.W - 20;
        for (int i = Math.min(2, warnings.size()) - 1; i >= 0; i--) {
            String text = font().plainSubstrByWidth(warnings.get(i), Math.max(60, right - canvas.x - 40));
            int pw = font().width(text) + 16, px = Math.max(canvas.x + 8, canvas.x + (right - canvas.x - pw) / 2);
            Theme.card(g, px, py, pw, 14, 6, 0xFF3A2A1C, Theme.alpha(Theme.WARN, 0xAA));
            g.text(font(), text, px + 8, py + 3, Theme.mix(Theme.WARN, Theme.TEXT, 0.35), false);
            if (in(mx, my, px, py, pw, 14)) tooltip(String.join("\n", warnings), mx, my);
            py -= 17;
        }
    }

    private void fileMenu() {
        List<PopupList.Item> items = new ArrayList<>();
        items.add(PopupList.Item.of(tr("Neu"), Theme.MUTED, files::newBlueprint));
        items.add(PopupList.Item.of(tr("Öffnen …"), Theme.MUTED, files::openMenu));
        items.add(PopupList.Item.of(tr("Speichern   Strg+S"), Theme.VIOLET, () -> files.save(null)));
        items.add(PopupList.Item.of(tr("Speichern unter …"), Theme.VIOLET, files::saveAs));
        items.add(PopupList.Item.of(tr("Alles zeigen   Pos1"), Theme.MUTED, () -> canvas.fit(graph)));
        items.add(PopupList.Item.of(canvas.minimap.visible ? tr("Übersicht ausblenden") : tr("Übersicht einblenden"), Theme.MUTED,
                () -> canvas.minimap.visible = !canvas.minimap.visible));
        popup = new PopupList(null, items, false).place(font(), open.x + open.w - 130, open.y + 16, x, y, w, h);
    }

    // ==================================================================
    // Eingabe
    // ==================================================================

    @Override
    public boolean mouseClicked(double mx, double my, int button, boolean doubleClick) {
        if (popup != null) {
            if (popup.mouseClicked(mx, my)) return true;
            popup = null;
            if (button != InputConstants.MOUSE_BUTTON_RIGHT) return true;
        }
        for (FlatButton b : new FlatButton[]{save, run, open, toEditor}) if (b.click(mx, my)) return true;
        if (my >= y && my < y + TOOL) {
            if (in(mx, my, x + w / 2 - 80, y, 160, TOOL)) files.saveAs();
            return true;
        }
        if (library.clickHandle(mx, my, canvas.y + canvas.h / 2)) {
            relayout();
            return true;
        }
        if (library.mouseClicked(mx, my)) return true;
        if (clickTabs(mx, my)) return true;
        if (!luaTab && canvas.contains(mx, my)) return canvas.mouseClicked(graph, mx, my, button, doubleClick);
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button) {
        if (popup != null) return false;
        if (library.dragDef != null) {
            library.mouseDragged(mx, my);
            return true;
        }
        return !luaTab && canvas.mouseDragged(mx, my);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (popup != null) return false;
        if (library.mouseReleased(mx, my)) return true;
        return !luaTab && canvas.mouseReleased(graph, mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (popup != null) popup.mouseScrolled(amount);
        else if (library.contains(mx, my)) library.mouseScrolled(amount);
        else if (luaTab) luaView.scroll(amount, false);
        else if (canvas.contains(mx, my)) canvas.mouseScrolled(mx, my, amount);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        swallowSpace = false;
        if (popup != null) return popup.keyPressed(e);
        if (library.keyPressed(e)) return true;
        int k = e.key();
        char kc = Character.toLowerCase((char) e.keycode()); // Buchstaben nach Tastaturlayout (QWERTZ)
        boolean ctrl = e.hasControlDown();
        Node sel = canvas.selected;
        if (ctrl && kc == 's') files.save(null);
        else if (ctrl && kc == 'z' && !e.hasShiftDown()) edits.undo();
        else if (ctrl && (kc == 'y' || kc == 'z')) edits.redo();
        else if (ctrl && kc == 'd' && sel != null) edits.duplicate(sel);
        else if (ctrl && kc == 'f') {
            library.collapsed = false;
            library.focused = true;
            relayout();
        } else if ((k == InputConstants.KEY_DELETE || k == InputConstants.KEY_BACKSPACE) && sel != null && !luaTab) edits.delete(sel);
        else if (k == InputConstants.KEY_F5) files.runProgram();
        else if (k == InputConstants.KEY_HOME) canvas.fit(graph);
        else if ((k == InputConstants.KEY_SPACE || k == InputConstants.KEY_TAB) && !luaTab) {
            swallowSpace = k == InputConstants.KEY_SPACE;
            edits.openPalette(canvas.x + canvas.w / 2.0 - 80, canvas.y + 20, canvas.centerX() - 50, canvas.centerY() - 20, null, null);
        } else return false;
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        if (swallowSpace && e.codepointAsString().equals(" ")) {
            swallowSpace = false;
            return true;
        }
        if (popup != null) return popup.charTyped(e);
        return library.charTyped(e);
    }
}
