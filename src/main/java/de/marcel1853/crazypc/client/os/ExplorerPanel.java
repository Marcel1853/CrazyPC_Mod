package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.network.FsRequestPayload;
import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Dateibaum links im Editor („Explorer“): Ordner auf- und zuklappen, Dateien öffnen, neu anlegen. */
final class ExplorerPanel {
    private static final int ROW = 12, HEAD = 18;

    private record Row(FsCache.Entry entry, int depth) {
    }

    private final DesktopScreen os;
    private final Consumer<String> openFile, createFile;
    private final Set<String> expanded = new HashSet<>(Set.of(""));
    private final List<Row> rows = new ArrayList<>();
    private int x, y, w, h, scroll;
    String selectedDir = "";
    String activeFile;

    ExplorerPanel(DesktopScreen os, Consumer<String> openFile, Consumer<String> createFile) {
        this.os = os;
        this.openFile = openFile;
        this.createFile = createFile;
    }

    void layout(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    private void build(String dir, int depth) {
        List<FsCache.Entry> list = os.cache.get(dir);
        if (list == null) return;
        for (FsCache.Entry e : list) {
            rows.add(new Row(e, depth));
            if (e.dir() && expanded.contains(e.path())) build(e.path(), depth + 1);
        }
    }

    void render(GuiGraphicsExtractor g, Font font, int mx, int my) {
        g.fill(x, y, x + w, y + h, Theme.PANEL);
        g.fill(x + w - 1, y, x + w, y + h, Theme.BORDER);
        g.text(font, "EXPLORER", x + 8, y + 6, Theme.MUTED, false);
        // Knöpfe: neue Datei, neuer Ordner
        int bx = x + w - 30;
        headButton(g, bx, mx, my, true, tr("Neue Datei"));
        headButton(g, bx + 13, mx, my, false, tr("Neuer Ordner"));

        rows.clear();
        build("", 0);
        int maxScroll = Math.max(0, rows.size() * ROW - (h - HEAD - 4));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        g.enableScissor(x, y + HEAD, x + w - 1, y + h);
        int ry = y + HEAD - scroll;
        for (Row r : rows) {
            if (ry > y + h) break;
            if (ry + ROW >= y + HEAD) drawRow(g, font, r, ry, mx, my);
            ry += ROW;
        }
        if (rows.isEmpty()) g.text(font, os.cache.get("") == null ? tr("Lädt …") : tr("Leer"), x + 10, y + HEAD + 2, Theme.MUTED, false);
        g.disableScissor();
    }

    private void headButton(GuiGraphicsExtractor g, int bx, int mx, int my, boolean file, String tip) {
        int by = y + 4;
        boolean hover = mx >= bx && mx < bx + 11 && my >= by && my < by + 11;
        if (hover) {
            Theme.round(g, bx, by, 11, 11, 2, Theme.PANEL_LIGHT);
            os.tooltip(tip, mx, my);
        }
        int c = hover ? Theme.TEXT : Theme.MUTED;
        if (file) Icons.plus(g, bx + 2, by + 2, c);
        else {
            Icons.folder(g, bx, by + 2, c);
            g.fill(bx + 6, by + 4, bx + 7, by + 9, Theme.PANEL);
            g.fill(bx + 4, by + 6, bx + 9, by + 7, Theme.PANEL);
        }
    }

    private void drawRow(GuiGraphicsExtractor g, Font font, Row r, int ry, int mx, int my) {
        FsCache.Entry e = r.entry();
        boolean hover = mx >= x && mx < x + w - 1 && my >= ry && my < ry + ROW && my >= y + HEAD;
        boolean active = e.path().equals(activeFile);
        if (active) g.fill(x, ry, x + w - 1, ry + ROW, Theme.alpha(Theme.ACCENT, 0x30));
        else if (hover) g.fill(x, ry, x + w - 1, ry + ROW, Theme.PANEL_LIGHT);
        int ix = x + 6 + r.depth() * 8;
        if (e.dir()) {
            Icons.chevron(g, ix, ry + 4, expanded.contains(e.path()), Theme.MUTED);
            Icons.folder(g, ix + 7, ry + 2, Icons.FOLDER);
        } else {
            Icons.file(g, ix + 8, ry + 1, Icons.fileColor(e.name()));
        }
        String name = e.name();
        int maxW = x + w - 6 - (ix + 20);
        if (font.width(name) > maxW) name = font.plainSubstrByWidth(name, maxW - 6) + "…";
        g.text(font, name, ix + 20, ry + 2, active ? Theme.TEXT : e.readOnly() ? Theme.MUTED : Theme.mix(Theme.TEXT, Theme.MUTED, 0.2), false);
    }

    boolean mouseClicked(double mx, double my) {
        if (mx < x || mx >= x + w || my < y || my >= y + h) return false;
        int bx = x + w - 30;
        if (my >= y + 4 && my < y + 15) {
            if (mx >= bx && mx < bx + 11) newFile();
            else if (mx >= bx + 13 && mx < bx + 24) newFolder();
            return true;
        }
        int i = (int) ((my - y - HEAD + scroll) / ROW);
        if (my < y + HEAD || i < 0 || i >= rows.size()) return true;
        FsCache.Entry e = rows.get(i).entry();
        if (e.dir()) {
            selectedDir = e.path();
            if (!expanded.remove(e.path())) {
                expanded.add(e.path());
                os.cache.refresh(e.path());
            }
        } else {
            selectedDir = FsCache.parent(e.path());
            openFile.accept(e.path());
        }
        return true;
    }

    boolean mouseScrolled(double mx, double my, double amount) {
        if (mx < x || mx >= x + w || my < y || my >= y + h) return false;
        scroll -= (int) (amount * ROW * 2);
        return true;
    }

    void newFile() {
        String dir = selectedDir;
        os.prompt(tr("Neue Datei in /") + dir, tr("programm.lua"), name -> {
            String path = FsCache.join(dir, name);
            expanded.add(dir);
            createFile.accept(path);
        });
    }

    void newFolder() {
        String dir = selectedDir;
        os.prompt(tr("Neuer Ordner in /") + dir, tr("ordner"), name -> {
            String path = FsCache.join(dir, name);
            os.request(FsRequestPayload.MKDIR, path, "", r -> {
                if (!r.ok()) os.toast(r.text(), Theme.BAD);
                expanded.add(dir);
                os.cache.refresh(dir);
            });
        });
    }

    /** Ordner ausklappen und Datei markieren (z. B. nach dem Öffnen). */
    void reveal(String path) {
        activeFile = path;
        String p = FsCache.parent(path);
        while (true) {
            expanded.add(p);
            if (p.isEmpty()) break;
            p = FsCache.parent(p);
        }
    }
}
