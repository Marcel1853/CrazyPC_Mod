package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.client.FlatButton;
import de.marcel1853.crazypc.api.CrazyPcApi;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.network.FsRequestPayload;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import de.marcel1853.crazypc.port.KeyEvent;

import java.util.ArrayList;
import java.util.List;

/** Dateimanager: Ordner durchsuchen, Dateien öffnen, starten, umbenennen, löschen. */
final class FilesApp extends OsApp {
    private static final int TOOL = 24, HEAD = 14, ROW = 14, ACTIONS = 24;

    private String dir = "";
    private FsCache.Entry selected;
    private int scroll;
    private final FlatButton up, load, newFolder, newFile, open, run, rename, delete, toDisk, fromDisk;
    private final List<int[]> crumbs = new ArrayList<>(); // x, Breite je Pfadteil
    private final List<String> crumbPaths = new ArrayList<>();

    FilesApp(DesktopScreen os) {
        super(os);
        up = new FlatButton("↑", Theme.ACCENT, false, () -> navigate(FsCache.parent(dir)));
        load = new FlatButton(tr("Importieren"), Theme.ACCENT, false, this::importFile);
        newFolder = new FlatButton(tr("Neuer Ordner"), Theme.ACCENT, false, this::createFolder);
        newFile = new FlatButton(tr("Neue Datei"), Theme.ACCENT, true, this::createFile);
        open = new FlatButton(tr("Öffnen"), Theme.ACCENT, true, () -> activate(selected));
        run = new FlatButton(tr("Ausführen"), Theme.OK, false, () -> os.runFile(selected.path()));
        rename = new FlatButton(tr("Umbenennen"), Theme.ACCENT, false, this::renameSelected);
        toDisk = new FlatButton(tr("Alles hierher kopieren"), Theme.ACCENT, false, () -> transfer("", selected.path()));
        fromDisk = new FlatButton(tr("Auf den Computer"), Theme.ACCENT, false, () -> transfer(selected.path(), ""));
        delete = new FlatButton(tr("Löschen"), Theme.BAD, false, this::deleteSelected);
    }

    @Override
    public String title() {
        return tr("Dateien");
    }

    @Override
    int color() {
        return 0xFFE8B75A;
    }

    @Override
    int minW() {
        return 380;
    }

    @Override
    int minH() {
        return 170;
    }

    @Override
    public void drawIcon(GuiGraphicsExtractor g, int cx, int cy, int c) {
        g.fill(cx, cy + 2, cx + 6, cy + 4, c);
        g.fill(cx, cy + 4, cx + 14, cy + 13, c);
        g.fill(cx + 1, cy + 6, cx + 13, cy + 7, Theme.alpha(0xFF000000, 0x55));
    }

    @Override
    public void onShow() {
        os.cache.refresh(dir);
    }

    void navigate(String path) {
        dir = path;
        selected = null;
        scroll = 0;
        os.cache.refresh(path);
    }

    private void activate(FsCache.Entry e) {
        if (e == null) return;
        if (e.dir()) navigate(e.path());
        else os.openFile(e.path());
    }

    // ---------------- Aktionen ----------------

    private void createFolder() {
        String d = dir;
        os.prompt(tr("Neuer Ordner in /") + d, tr("ordner"), name -> fsOp(FsRequestPayload.MKDIR, FsCache.join(d, name), "", null));
    }

    private void createFile() {
        String d = dir;
        os.prompt(tr("Neue Datei in /") + d, tr("programm.lua"), name -> fsOp(FsRequestPayload.CREATE, FsCache.join(d, name), "", null));
    }

    /** Programm von Pastebin oder GitHub in den offenen Ordner holen. */
    private void importFile() {
        String d = dir;
        os.promptText(tr("Pastebin-Code oder GitHub-Adresse"), "", address -> {
            if (address.isBlank()) return;
            os.toast(tr("Lade …"), Theme.ACCENT);
            os.request(FsRequestPayload.IMPORT, d, address, r -> {
                os.toast(r.ok() ? tr("Gespeichert: ") + "/" + r.path() : r.text(), r.ok() ? Theme.OK : Theme.BAD);
                os.cache.refresh(d);
            });
        });
    }

    private void renameSelected() {
        FsCache.Entry e = selected;
        if (e == null || e.readOnly()) return;
        os.prompt(tr("Umbenennen"), e.name(), name -> fsOp(FsRequestPayload.MOVE, e.path(), FsCache.join(dir, name), tr("Umbenannt")));
    }

    private void deleteSelected() {
        FsCache.Entry e = selected;
        if (e == null || e.readOnly()) return;
        os.confirm(tr("„") + e.name() + tr("“ löschen?"), e.dir() ? tr("Der Ordner und sein Inhalt werden gelöscht.") : tr("Das kann nicht rückgängig gemacht werden."), tr("Löschen"),
                () -> fsOp(FsRequestPayload.DELETE, e.path(), "", tr("Gelöscht")));
    }

    /** Ordner eines Mediums im Laufwerk: disk, disk2 … */
    private static boolean isMedium(FsCache.Entry e) {
        return e != null && e.dir() && e.path().matches("disk\\d*");
    }

    /** Umzug auf eine neue Festplatte oder von ihr: alle Dateien auf einmal. */
    private void transfer(String from, String to) {
        String title = to.isEmpty() ? tr("Alles auf den Computer kopieren?") : tr("Alles nach /") + to + tr(" kopieren?");
        os.ask(title, tr("Dateien, die es dort schon gibt, bleiben unverändert."), tr("Kopieren"), () -> os.request(FsRequestPayload.TRANSFER, from, to, r -> {
            String[] n = r.text().split("\\|");
            os.toast(!r.ok() ? r.text() : n[0] + (n[0].equals("1") ? tr(" Datei kopiert") : tr(" Dateien kopiert")) + (n[1].equals("0") ? "" : ", " + n[1] + tr(" gab es schon")), r.ok() ? Theme.OK : Theme.BAD);
            os.cache.refresh(dir);
        }));
    }

    private void fsOp(int op, String path, String arg, String okMsg) {
        String d = dir;
        os.request(op, path, arg, r -> {
            if (!r.ok()) os.toast(r.text(), Theme.BAD);
            else if (okMsg != null) os.toast(okMsg, Theme.OK);
            selected = null;
            os.cache.refresh(d);
        });
    }

    // ---------------- Zeichnen ----------------

    @Override
    public void render(GuiGraphicsExtractor g, int mx, int my) {
        g.fill(x, y, x + w - 1, y + h - 1, CodeView.BG);
        drawToolbar(g, mx, my);
        int ly = y + TOOL;
        g.fill(x, ly, x + w - 1, ly + HEAD, Theme.PANEL);
        int cName = x + 12, cSize = x + w - 170, cType = x + w - 110;
        g.text(font(), "Name", cName + 16, ly + 3, Theme.MUTED, false);
        g.text(font(), tr("Größe"), cSize, ly + 3, Theme.MUTED, false);
        g.text(font(), tr("Typ"), cType, ly + 3, Theme.MUTED, false);

        List<FsCache.Entry> list = os.cache.get(dir);
        int top = ly + HEAD, bottom = y + h - 1 - ACTIONS;
        if (list == null) {
            g.centeredText(font(), tr("Lädt …"), x + w / 2, top + 20, Theme.MUTED);
        } else if (list.isEmpty()) {
            g.centeredText(font(), tr("Dieser Ordner ist leer"), x + w / 2, top + 20, Theme.MUTED);
        } else {
            scroll = Math.max(0, Math.min(scroll, Math.max(0, list.size() * ROW - (bottom - top))));
            g.enableScissor(x, top, x + w - 1, bottom);
            int ry = top - scroll;
            for (FsCache.Entry e : list) {
                if (ry + ROW > top && ry < bottom) drawRow(g, e, ry, cName, cSize, cType, mx, my, top, bottom);
                ry += ROW;
            }
            g.disableScissor();
        }
        drawActions(g, list, mx, my);
    }

    private void drawToolbar(GuiGraphicsExtractor g, int mx, int my) {
        g.fill(x, y, x + w - 1, y + TOOL, Theme.PANEL);
        g.fill(x, y + TOOL - 1, x + w - 1, y + TOOL, Theme.BORDER);
        up.visible = !dir.isEmpty();
        up.at(x + 6, y + 5, 15, 14);
        up.draw(g, font(), mx, my);
        // Brotkrumen: Computer › ordner › unterordner
        crumbs.clear();
        crumbPaths.clear();
        int cx = x + 26;
        List<String> parts = new ArrayList<>();
        parts.add("Computer");
        if (!dir.isEmpty()) parts.addAll(List.of(dir.split("/")));
        String acc = "";
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                acc = FsCache.join(acc, parts.get(i));
                g.text(font(), "›", cx, y + 8, Theme.MUTED, false);
                cx += 8;
            }
            String p = parts.get(i);
            int pw = font().width(p);
            boolean last = i == parts.size() - 1;
            boolean hover = !last && in(mx, my, cx - 2, y + 5, pw + 4, 14);
            if (hover) Theme.round(g, cx - 3, y + 5, pw + 6, 14, 3, Theme.PANEL_LIGHT);
            g.text(font(), p, cx, y + 8, last ? Theme.TEXT : Theme.MUTED, false);
            crumbs.add(new int[]{cx - 2, pw + 4});
            crumbPaths.add(acc);
            cx += pw + 6;
        }
        int bw = FlatButton.widthFor(font(), newFile.label), fw = FlatButton.widthFor(font(), newFolder.label);
        newFile.at(x + w - bw - 8, y + 5, bw, 14);
        newFolder.at(newFile.x - fw - 4, y + 5, fw, 14);
        newFile.draw(g, font(), mx, my);
        newFolder.draw(g, font(), mx, my);
        int lw = FlatButton.widthFor(font(), load.label);
        load.at(newFolder.x - lw - 4, y + 5, lw, 14);
        load.draw(g, font(), mx, my);
    }

    private void drawRow(GuiGraphicsExtractor g, FsCache.Entry e, int ry, int cName, int cSize, int cType, int mx, int my, int top, int bottom) {
        boolean sel = selected != null && selected.path().equals(e.path());
        boolean hover = my >= Math.max(ry, top) && my < Math.min(ry + ROW, bottom) && mx >= x && mx < x + w - 1;
        if (sel) Theme.round(g, x + 4, ry, w - 9, ROW, 3, Theme.alpha(Theme.ACCENT, 0x33));
        else if (hover) Theme.round(g, x + 4, ry, w - 9, ROW, 3, Theme.PANEL_LIGHT);
        if (e.dir()) Icons.folder(g, cName, ry + 3, Icons.FOLDER);
        else Icons.file(g, cName + 1, ry + 2, Icons.fileColor(e.name()));
        g.text(font(), e.name(), cName + 16, ry + 3, Theme.TEXT, false);
        if (!e.dir()) g.text(font(), FsCache.formatSize(e.size()), cSize, ry + 3, Theme.MUTED, false);
        g.text(font(), type(e), cType, ry + 3, Theme.MUTED, false);
    }

    private static String type(FsCache.Entry e) {
        String t = e.dir() ? tr("Ordner") : e.name().endsWith(".lua") ? tr("Lua-Programm") : CrazyPcApi.isProgram(e.name()) ? CrazyPcApi.languageOf(e.name()).name() : e.name().endsWith(".bp") ? "Blueprint" : e.name().endsWith(".img") ? tr("Bild") : tr("Datei");
        return e.readOnly() ? t + tr(" (nur lesen)") : t;
    }

    private void drawActions(GuiGraphicsExtractor g, List<FsCache.Entry> list, int mx, int my) {
        int ay = y + h - 1 - ACTIONS;
        g.fill(x, ay, x + w - 1, y + h - 1, Theme.PANEL);
        g.fill(x, ay, x + w - 1, ay + 1, Theme.BORDER);
        String info = list == null ? "" : list.size() + (list.size() == 1 ? tr(" Element") : tr(" Elemente"));
        if (selected != null) info = selected.name() + (selected.readOnly() ? tr("  (schreibgeschützt)") : "");
        g.text(font(), info, x + 10, ay + 8, Theme.MUTED, false);
        FsCache.Entry e = selected;
        open.visible = e != null;
        run.visible = e != null && !e.dir() && CrazyPcApi.isProgram(e.name());
        toDisk.visible = fromDisk.visible = isMedium(e);
        rename.visible = delete.visible = e != null && !e.readOnly() && !isMedium(e);
        int bx = x + w - 8;
        for (FlatButton b : new FlatButton[]{delete, rename, run, toDisk, fromDisk, open}) {
            if (!b.visible) continue;
            int bw = FlatButton.widthFor(font(), b.label);
            bx -= bw;
            b.at(bx, ay + 5, bw, 14);
            b.draw(g, font(), mx, my);
            bx -= 4;
        }
    }

    // ---------------- Eingabe ----------------

    @Override
    public boolean mouseClicked(double mx, double my, int button, boolean doubleClick) {
        for (FlatButton b : new FlatButton[]{up, load, newFolder, newFile, open, run, rename, delete, toDisk, fromDisk}) if (b.click(mx, my)) return true;
        for (int i = 0; i < crumbs.size() - 1; i++) {
            int[] c = crumbs.get(i);
            if (in(mx, my, c[0], y + 5, c[1], 14)) {
                navigate(crumbPaths.get(i));
                return true;
            }
        }
        List<FsCache.Entry> list = os.cache.get(dir);
        int top = y + TOOL + HEAD, bottom = y + h - 1 - ACTIONS;
        if (list == null || my < top || my >= bottom) return false;
        int i = (int) ((my - top + scroll) / ROW);
        if (i < 0 || i >= list.size()) {
            selected = null;
            return true;
        }
        FsCache.Entry e = list.get(i);
        if (doubleClick && selected != null && selected.path().equals(e.path())) activate(e);
        else selected = e;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        scroll -= (int) (amount * ROW * 2);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        switch (e.key()) {
            case InputConstants.KEY_RETURN -> activate(selected);
            case InputConstants.KEY_DELETE -> deleteSelected();
            case InputConstants.KEY_BACKSPACE -> {
                if (!dir.isEmpty()) navigate(FsCache.parent(dir));
            }
            case InputConstants.KEY_F2 -> renameSelected();
            case InputConstants.KEY_F5 -> os.cache.refresh(dir);
            default -> {
                return false;
            }
        }
        return true;
    }
}
