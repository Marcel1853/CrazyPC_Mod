package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.client.ClientComputer;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.computer.Terminal;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

import java.util.ArrayList;
import java.util.List;

/** Oberfläche „Startseite“: Kacheln und Übersicht; Programme öffnen sich im Vollbild mit Leiste oben. */
final class HomeShell extends Shell {
    private static final int BG = 0xFF101318, CARD = 0xFF181C24, CARD_HOVER = 0xFF222836, BAR = 22, GAP = 6;

    private record Tile(OsApp app, int x, int y, int w, int h) {
    }

    /** Zeile in „Zuletzt geöffnet“ bzw. der Trefferliste. */
    private record Row(String title, String sub, OsApp app, String path) {
    }

    private OsApp active;   // null = Startseite
    private String query = "";
    private int pad, top, rowH, rightX, rightW;
    private final List<Tile> tiles = new ArrayList<>();
    private List<Row> rows = List.of();
    private int listX, listY, listW;

    HomeShell(DesktopScreen os) {
        super(os);
    }

    @Override
    void layout(int x, int y, int w, int h) {
        super.layout(x, y, w, h);
        for (OsApp app : os.apps) app.layout(x, y + BAR, w + 1, h - BAR + 1);
        pad = Math.max(10, w / 27);
        top = y + 58;
        rowH = (h - 58 - 14 - 2 * GAP) / 3;
        int left = (w - 2 * pad - 14) * 43 / 100, big = (left - GAP) * 3 / 5, small = left - GAP - big;
        rightX = x + pad + left + 14;
        rightW = w - 2 * pad - left - 14;
        tiles.clear();
        OsApp[] order = {os.files, os.terminal, os.editor, os.blueprint, os.system, os.wiki};
        for (int i = 0; i < 6; i++) {
            boolean first = i % 2 == 0, wide = i == 0 || i == 3 || i == 5;
            int tw = wide ? big : small;
            tiles.add(new Tile(order[i], first ? x + pad : x + pad + left - tw, top + i / 2 * (rowH + GAP), tw, rowH));
        }
    }

    @Override
    void show(OsApp app) {
        active = app;
        query = "";
        app.onShow();
    }

    @Override
    OsApp focused() {
        return active;
    }

    @Override
    boolean showsDevices() {
        return active == null;
    }

    // ---------------- Zeichnen ----------------

    @Override
    void render(GuiGraphicsExtractor g, int mx, int my) {
        g.fill(x, y, x + w, y + h, BG);
        if (os.computer.state == ClientComputer.OFF) {
            os.drawPowerOff(g, x + w / 2, y + h / 2, mx, my);
            return;
        }
        if (active != null) {
            drawBar(g, mx, my);
            active.render(g, mx, my);
            return;
        }
        drawHead(g, mx, my);
        for (Tile t : tiles) drawTile(g, t, mx, my);
        drawGauges(g);
        int half = (rightW - GAP) / 2, y2 = top + rowH + GAP;
        drawList(g, rightX, y2, half, 2 * rowH + GAP, mx, my);
        drawTerminal(g, rightX + half + GAP, y2, rightW - half - GAP, rowH);
        drawDevices(g, rightX + half + GAP, y2 + rowH + GAP, rightW - half - GAP, rowH);
    }

    /** Leiste über einem offenen Programm: zurück zur Startseite, Programme wechseln, Messwerte. */
    private void drawBar(GuiGraphicsExtractor g, int mx, int my) {
        g.fill(x, y, x + w, y + BAR, CARD);
        g.fill(x, y + BAR - 1, x + w, y + BAR, Theme.BORDER);
        boolean home = in(mx, my, x + 4, y + 3, 52, 15);
        Theme.round(g, x + 4, y + 3, 52, 15, 4, home ? CARD_HOVER : Theme.PANEL_LIGHT);
        for (int i = 0; i < 4; i++) g.fill(x + 10 + i % 2 * 4, y + 7 + i / 2 * 4, x + 13 + i % 2 * 4, y + 10 + i / 2 * 4, Theme.ACCENT);
        g.text(os.font(), "Start", x + 23, y + 7, Theme.TEXT, false);
        for (int i = 0; i < os.apps.size(); i++) {
            OsApp app = os.apps.get(i);
            int ix = x + 64 + i * 21;
            boolean hover = in(mx, my, ix, y + 2, 20, 18);
            if (app == active || hover) Theme.round(g, ix, y + 2, 20, 17, 4, app == active ? Theme.alpha(app.color(), 0x40) : Theme.PANEL_LIGHT);
            app.drawIcon(g, ix + 3, y + 3, app == active ? app.color() : hover ? Theme.TEXT : Theme.MUTED);
            if (hover) os.tooltip(app.title(), mx, my);
        }
        chips(g, x + w - 6, y + 4);
    }

    private void drawHead(GuiGraphicsExtractor g, int mx, int my) {
        Font f = os.font();
        int hour = Integer.parseInt(os.clock().substring(0, 2));
        String hello = (hour < 5 || hour >= 22 ? tr("Gute Nacht, ") : hour < 11 ? tr("Guten Morgen, ") : hour < 18 ? tr("Guten Tag, ") : tr("Guten Abend, ")) + os.playerName();
        int bx = x + w - pad - 20, sw = Math.min(150, w / 4), sx = bx - 2 * 24 - sw + 18;
        g.pose().pushMatrix();
        g.pose().translate(x + pad, y + 14);
        g.pose().scale(2, 2);
        g.text(f, cut(hello, (sx - x - pad - 10) / 2), 0, 0, Theme.TEXT, false);
        g.pose().popMatrix();
        g.text(f, cut(tr("Tag ") + os.day() + " · " + os.clock() + " · " + os.computerName(), sx - x - pad - 10), x + pad, y + 36, Theme.MUTED, false);

        Theme.card(g, sx, y + 14, sw, 20, 6, CARD, query.isEmpty() ? CARD : Theme.ACCENT);
        ring(g, sx + 12, y + 23, 4, 1, 1, Theme.MUTED, Theme.MUTED);
        for (int i = 0; i < 3; i++) g.fill(sx + 15 + i, y + 26 + i, sx + 17 + i, y + 27 + i, Theme.MUTED);
        g.text(f, query.isEmpty() ? cut(tr("Einfach tippen …"), sw - 30) : cut(query, sw - 34) + "_", sx + 24, y + 20, query.isEmpty() ? Theme.MUTED : Theme.TEXT, false);

        roundButton(g, bx - 24, mx, my, tr("Einstellungen"));
        os.settings.drawIcon(g, bx - 21, y + 17, Theme.MUTED);
        roundButton(g, bx, mx, my, tr("Ausschalten"));
        powerIcon(g, bx + 4, y + 18, Theme.BAD);
    }

    private void roundButton(GuiGraphicsExtractor g, int bx, int mx, int my, String tip) {
        boolean hover = in(mx, my, bx, y + 14, 20, 20);
        Theme.round(g, bx, y + 14, 20, 20, 6, hover ? CARD_HOVER : Theme.PANEL_LIGHT);
        if (hover) os.tooltip(tip, mx, my);
    }

    private void drawTile(GuiGraphicsExtractor g, Tile t, int mx, int my) {
        boolean hover = in(mx, my, t.x, t.y, t.w, t.h);
        int c = t.app.color();
        Theme.round(g, t.x, t.y, t.w, t.h, 7, Theme.mix(c, BG, hover ? 0.2 : 0.38));
        icon(g, t.app, t.x + t.w - 38, t.y + 9, 2, 0xFFFFFFFF);
        g.text(os.font(), t.app.title(), t.x + 9, t.y + t.h - 26, 0xFFFFFFFF, false);
        g.text(os.font(), cut(status(t.app), t.w - 16), t.x + 9, t.y + t.h - 14, Theme.mix(c, 0xFFFFFFFF, 0.65), false);
    }

    private String status(OsApp app) {
        if (app == os.files) {
            List<FsCache.Entry> l = os.cache.get("");
            long n = l == null ? 0 : l.stream().filter(e -> !e.readOnly()).count();
            return n == 0 ? tr("noch leer") : n == 1 ? tr("1 Eintrag") : n + tr(" Einträge");
        }
        if (app == os.terminal) return os.computer.isRunning() ? tr("bereit") : tr("abgestürzt");
        if (app == os.editor) return os.editor.currentName() == null ? tr("leer") : os.editor.currentName();
        if (app == os.blueprint) return os.blueprint.module().isEmpty() ? tr("neues Blueprint") : os.blueprint.module();
        if (app == os.system) return heatColor() == Theme.OK && energyColor() != Theme.BAD ? tr("alles gut") : tr("bitte prüfen");
        return tr("Anleitung");
    }

    private void drawGauges(GuiGraphicsExtractor g) {
        ClientComputer c = os.computer;
        Theme.round(g, rightX, top, rightW, rowH, 7, CARD);
        double heat = Math.max(0, Math.min(1, (c.temperature - 20) / 100));
        gauge(g, 0, "CPU", percent(c.cpu), c.cpu, Theme.ACCENT);
        gauge(g, 1, "RAM", percent(c.ram), c.ram, Theme.VIOLET);
        gauge(g, 2, tr("Temperatur"), c.heatEnabled ? String.format("%.0f°", c.temperature) : "–", c.heatEnabled ? heat : 0, heatColor());
        gauge(g, 3, tr("Strom"), c.energyEnabled ? percent(energyFill()) : "–", c.energyEnabled ? energyFill() : 0, energyFill() < 0.15 ? Theme.BAD : Theme.WARN);
    }

    private void gauge(GuiGraphicsExtractor g, int i, String label, String value, double v, int color) {
        int r = Math.min(22, (rowH - 22) / 2), cx = rightX + rightW * (2 * i + 1) / 8, cy = top + 6 + r;
        ring(g, cx, cy, r, 5, v, color, 0xFF2A303C);
        g.centeredText(os.font(), value, cx + 1, cy - 4, Theme.TEXT);
        g.centeredText(os.font(), label, cx, top + rowH - 13, Theme.MUTED);
    }

    private void head(GuiGraphicsExtractor g, String title, int cx, int cy, int cw, int ch) {
        Theme.round(g, cx, cy, cw, ch, 7, CARD);
        g.text(os.font(), cut(title, cw - 16), cx + 9, cy + 8, Theme.MUTED, false);
    }

    private void drawList(GuiGraphicsExtractor g, int cx, int cy, int cw, int ch, int mx, int my) {
        rows = query.isEmpty() ? recent() : search();
        boolean recent = query.isEmpty() && !Recent.of(os.computer).isEmpty();
        head(g, !query.isEmpty() ? tr("Treffer") : recent ? tr("Zuletzt geöffnet") : tr("Deine Dateien"), cx, cy, cw, ch);
        listX = cx + 6;
        listY = cy + 21;
        listW = cw - 12;
        rows = rows.subList(0, Math.min(rows.size(), Math.max(1, (ch - 23) / 28)));
        if (rows.isEmpty()) g.text(os.font(), query.isEmpty() ? tr("Noch keine Dateien") : tr("Nichts gefunden"), listX + 4, listY + 4, Theme.MUTED, false);
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int ry = listY + i * 28;
            boolean hover = in(mx, my, listX, ry, listW, 25) || !query.isEmpty() && i == 0;
            Theme.round(g, listX, ry, listW, 25, 5, hover ? CARD_HOVER : 0xFF1D222C);
            if (r.app != null) r.app.drawIcon(g, listX + 6, ry + 5, r.app.color());
            else Icons.file(g, listX + 9, ry + 7, Icons.fileColor(r.path));
            g.text(os.font(), cut(r.title, listW - 30), listX + 26, ry + 4, Theme.TEXT, false);
            g.text(os.font(), cut(r.sub, listW - 30), listX + 26, ry + 14, Theme.MUTED, false);
        }
    }

    private List<Row> recent() {
        List<Row> out = new ArrayList<>();
        for (Recent.Item i : Recent.of(os.computer)) out.add(new Row(FsCache.name(i.path()), i.ago(), null, i.path()));
        List<FsCache.Entry> all = os.cache.get("");
        if (out.isEmpty() && all != null) {
            for (FsCache.Entry e : all) if (!e.dir() && !e.readOnly()) out.add(new Row(e.name(), FsCache.formatSize(e.size()), null, e.path()));
        }
        return out;
    }

    private List<Row> search() {
        String q = query.toLowerCase();
        List<Row> out = new ArrayList<>();
        for (OsApp app : os.apps) if (app.title().toLowerCase().contains(q)) out.add(new Row(app.title(), tr("Programm"), app, null));
        for (FsCache.Entry e : os.cache.loadedFiles()) if (e.name().toLowerCase().contains(q)) out.add(new Row(e.name(), "/" + e.path(), null, e.path()));
        return out;
    }

    private void open(Row r) {
        if (r.app != null) show(r.app);
        else os.openFile(r.path);
    }

    /** Die letzten Zeilen des Terminals. */
    private void drawTerminal(GuiGraphicsExtractor g, int cx, int cy, int cw, int ch) {
        head(g, tr("Im Terminal"), cx, cy, cw, ch);
        Terminal t = os.computer.terminal;
        int max = Math.max(1, (ch - 24) / 11);
        List<String> lines = new ArrayList<>();
        for (int i = t.getHeight() - 1; i >= 0 && lines.size() < max; i--) {
            StringBuilder b = new StringBuilder();
            for (int k = 0; k < t.getWidth(); k++) b.append(t.charAt(k, i));
            String s = b.toString().stripTrailing();
            if (!s.isBlank()) lines.add(0, s);
        }
        for (int i = 0; i < lines.size(); i++) g.text(os.font(), cut(lines.get(i), cw - 18), cx + 9, cy + 21 + i * 11, Theme.TEXT, false);
    }

    private void drawDevices(GuiGraphicsExtractor g, int cx, int cy, int cw, int ch) {
        List<DeviceList.Device> l = os.devices.get();
        head(g, l.isEmpty() ? tr("Angeschlossen") : tr("Angeschlossen (") + l.size() + ")", cx, cy, cw, ch);
        if (l.isEmpty()) g.text(os.font(), cut(tr("Keine Geräte"), cw - 18), cx + 9, cy + 21, Theme.MUTED, false);
        int max = Math.max(1, (ch - 22) / 13);
        for (int i = 0; i < Math.min(max, l.size()); i++) {
            int ry = cy + 21 + i * 13;
            Theme.round(g, cx + 9, ry + 2, 4, 4, 2, Theme.OK);
            g.text(os.font(), cut(l.get(i).label() + " (" + l.get(i).name() + ")", cw - 26), cx + 18, ry, Theme.TEXT, false);
        }
    }

    // ---------------- Eingabe ----------------

    @Override
    boolean mouseClicked(double mx, double my, int button, boolean doubleClick) {
        if (active != null) {
            if (my >= y + BAR) return active.mouseClicked(mx, my, button, doubleClick);
            if (in(mx, my, x + 4, y + 3, 52, 15)) active = null;
            int i = (int) Math.floor((mx - x - 64) / 21);
            if (i >= 0 && i < os.apps.size()) show(os.apps.get(i));
            return true;
        }
        int bx = x + w - pad - 20;
        if (in(mx, my, bx, y + 14, 20, 20)) os.confirm(tr("Computer ausschalten?"), tr("Laufende Programme werden beendet."), tr("Ausschalten"), os.power::run);
        else if (in(mx, my, bx - 24, y + 14, 20, 20)) show(os.settings);
        for (Tile t : tiles) {
            if (in(mx, my, t.x, t.y, t.w, t.h)) {
                show(t.app);
                return true;
            }
        }
        if (in(mx, my, rightX, top, rightW, rowH)) show(os.system);
        int i = (int) Math.floor((my - listY) / 28);
        if (mx >= listX && mx < listX + listW && i >= 0 && i < rows.size()) open(rows.get(i));
        return true;
    }

    @Override
    void mouseReleased(double mx, double my, int button) {
        if (active != null) active.mouseReleased(mx, my, button);
    }

    @Override
    void mouseDragged(double mx, double my, int button) {
        if (active != null) active.mouseDragged(mx, my, button);
    }

    @Override
    void mouseScrolled(double mx, double my, double amount) {
        if (active != null) active.mouseScrolled(mx, my, amount);
    }

    @Override
    boolean keyPressed(KeyEvent e) {
        if (active != null) return false;
        if (e.key() == InputConstants.KEY_BACKSPACE && !query.isEmpty()) query = query.substring(0, query.length() - 1);
        if (e.key() == InputConstants.KEY_RETURN && !query.isEmpty() && !rows.isEmpty()) open(rows.get(0));
        return true;
    }

    @Override
    boolean charTyped(String s) {
        if (active != null) return false;
        if (query.length() < 30) query += s;
        return true;
    }
}
