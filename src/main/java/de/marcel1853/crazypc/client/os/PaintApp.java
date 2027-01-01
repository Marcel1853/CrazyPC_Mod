package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.client.FlatButton;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.network.FsRequestPayload;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import de.marcel1853.crazypc.port.KeyEvent;

import java.util.ArrayList;
import java.util.List;

/** App „Malen“: Bilder aus Punkten in den 16 Grundfarben, für den Drucker, den Bildschirm und eigene Programme. */
final class PaintApp extends OsApp {
    private static final int TOOL = 22, SIDE = 64, STATUS = 16, SWATCH = 12;
    private static final int PEN = 0, LINE = 1, RECT = 2, CIRCLE = 3, FILL = 4, PICK = 5;
    private static final String[] TOOLS = {"Stift", "Linie", "Rechteck", "Kreis", "Füllen", "Pipette"};
    private static final int[] SIZES = {16, 32, 48, 64, 128};

    private PaintCanvas canvas = new PaintCanvas(32, 32);
    private String path;
    private boolean modified;
    private int tool, brush = 1, color = 14;
    private int cell = 4, ox, oy;
    /** Laufender Strich: Anfang, letzter Punkt und Farbe. */
    private boolean drawing;
    private int sx, sy, lx, ly;
    private byte ink;
    private PopupList popup;

    private final FlatButton save = new FlatButton(tr("Speichern"), Theme.ACCENT, false, () -> save(null));
    private final FlatButton print = new FlatButton(tr("Drucken"), Theme.OK, false, () -> save(() -> os.run("/rom/programs/drucken.lua \"/" + path + "\"")));
    private final FlatButton menu = new FlatButton(tr("Datei"), Theme.MUTED, false, this::menu);

    PaintApp(DesktopScreen os) {
        super(os);
    }

    @Override
    public String title() {
        return tr("Malen");
    }

    @Override
    int color() {
        return 0xFFFF8FB3;
    }

    @Override
    int minW() {
        return 320;
    }

    @Override
    int minH() {
        return 220;
    }

    @Override
    public void drawIcon(GuiGraphicsExtractor g, int cx, int cy, int c) {
        // Farbpalette mit Klecksen und Pinsel
        Theme.round(g, cx, cy + 3, 12, 10, 4, c);
        g.fill(cx + 2, cy + 6, cx + 4, cy + 8, 0xFF151922);
        g.fill(cx + 5, cy + 5, cx + 7, cy + 7, 0xFF151922);
        g.fill(cx + 3, cy + 9, cx + 5, cy + 11, 0xFF151922);
        for (int i = 0; i < 6; i++) g.fill(cx + 13 - i, cy + i, cx + 14 - i + 1, cy + i + 2, Theme.mix(c, 0xFFFFFFFF, 0.5));
    }

    boolean hasUnsaved() {
        return modified;
    }

    // ------------------------------------------------------------------ Dateien

    void open(String p) {
        os.request(FsRequestPayload.READ, p, "", r -> {
            if (!r.ok()) {
                os.toast(tr("Konnte ") + p + tr(" nicht öffnen"), Theme.BAD);
                return;
            }
            canvas = PaintCanvas.parse(r.text());
            path = p;
            modified = false;
        });
    }

    private void create(int size) {
        Runnable go = () -> {
            canvas = new PaintCanvas(size, size);
            path = null;
            modified = false;
        };
        if (modified) os.confirm(tr("Ungespeicherte Änderungen"), tr("Verwerfen und neu anfangen?"), tr("Verwerfen"), go);
        else go.run();
    }

    private void save(Runnable then) {
        if (path == null) {
            askName(then);
            return;
        }
        String target = path;
        os.request(FsRequestPayload.WRITE, target, canvas.save(), r -> {
            if (!r.ok()) {
                os.toast(tr("Speichern fehlgeschlagen: ") + r.text(), Theme.BAD);
                return;
            }
            if (target.equals(path)) modified = false;
            os.cache.refresh(FsCache.parent(target));
            os.toast(tr("Gespeichert"), Theme.OK);
            if (then != null) then.run();
        });
    }

    private void askName(Runnable then) {
        os.prompt(tr("Bild speichern als"), path == null ? tr("bild") : path.replaceFirst("\\.img$", ""), n -> {
            String target = n.replaceFirst("\\.img$", "") + ".img";
            os.request(FsRequestPayload.LIST, FsCache.parent(target), "", r -> {
                Runnable go = () -> {
                    path = target;
                    save(then);
                };
                boolean exists = !target.equals(path) && r.entries().stream().anyMatch(e -> e.startsWith("f:" + FsCache.name(target) + ":"));
                if (exists) os.confirm(tr("Datei existiert schon"), target + tr(" überschreiben?"), tr("Überschreiben"), go);
                else go.run();
            });
        });
    }

    private void menu() {
        List<PopupList.Item> items = new ArrayList<>();
        items.add(PopupList.Item.header(tr("Neues Bild"), Theme.MUTED));
        for (int s : SIZES) items.add(PopupList.Item.of(s + " × " + s, Theme.ACCENT, () -> create(s)));
        items.add(PopupList.Item.header(tr("Datei"), Theme.MUTED));
        items.add(PopupList.Item.of(tr("Öffnen …"), Theme.MUTED, this::openMenu));
        items.add(PopupList.Item.of(tr("Speichern unter …"), Theme.MUTED, () -> askName(null)));
        popup = new PopupList(null, items, false).place(font(), menu.x, menu.y + 16, x, y, w, h);
    }

    private void openMenu() {
        os.request(FsRequestPayload.LIST, "", "", r -> {
            if (!r.ok()) {
                os.toast(r.text(), Theme.BAD);
                return;
            }
            List<PopupList.Item> items = new ArrayList<>();
            for (String e : r.entries()) {
                String name = e.startsWith("f:") ? e.substring(2, e.lastIndexOf(':')) : "";
                if (!name.endsWith(".img")) continue;
                items.add(PopupList.Item.of(name, color(), () -> {
                    if (modified) os.confirm(tr("Ungespeicherte Änderungen"), tr("Verwerfen und ") + name + tr(" öffnen?"), tr("Öffnen"), () -> open(name));
                    else open(name);
                }));
            }
            if (items.isEmpty()) os.toast(tr("Noch keine Bilder gespeichert"), Theme.MUTED);
            else popup = new PopupList(tr("Bild öffnen"), items, false).place(font(), menu.x, menu.y + 16, x, y, w, h);
        });
    }

    // ------------------------------------------------------------------ Zeichnen

    private int swatchX(int i) {
        return x + 5 + i % 4 * SWATCH;
    }

    private int swatchY(int i) {
        return y + TOOL + 6 + i / 4 * SWATCH;
    }

    private int toolY(int i) {
        return y + TOOL + 74 + i * 14;
    }

    private int toolRow() {
        return y + TOOL + 74 + TOOLS.length * 14 + 6;
    }

    @Override
    public void render(GuiGraphicsExtractor g, int mx, int my) {
        int pmx = popup != null ? -1000 : mx, pmy = popup != null ? -1000 : my;
        drawToolbar(g, pmx, pmy);
        drawSide(g, pmx, pmy);
        int ax = x + SIDE, ay = y + TOOL, aw = w - 1 - SIDE, ah = h - 1 - TOOL - STATUS;
        g.fill(ax, ay, ax + aw, ay + ah, Theme.SCREEN);
        cell = Math.max(1, Math.min((aw - 12) / canvas.w, (ah - 12) / canvas.h));
        ox = ax + (aw - cell * canvas.w) / 2;
        oy = ay + (ah - cell * canvas.h) / 2;
        drawPicture(g);
        int cx = Math.floorDiv(pmx - ox, cell), cy = Math.floorDiv(pmy - oy, cell);
        if (drawing && tool >= LINE && tool <= CIRCLE) preview(g);
        if (canvas.inside(cx, cy)) {
            int o = (brush - 1) / 2, s = tool == FILL || tool == PICK ? 1 : brush, bx = ox + (cx - (s == 1 ? 0 : o)) * cell, by = oy + (cy - (s == 1 ? 0 : o)) * cell;
            g.outline(bx - 1, by - 1, s * cell + 2, s * cell + 2, Theme.ACCENT);
        }
        int sy = y + h - 1 - STATUS;
        g.fill(ax, sy, ax + aw, sy + STATUS, Theme.PANEL);
        g.fill(ax, sy, ax + aw, sy + 1, Theme.BORDER);
        String size = canvas.w + " × " + canvas.h + (canvas.inside(cx, cy) ? "   x " + (cx + 1) + "  y " + (cy + 1) : "");
        g.text(font(), size, ax + 8, sy + 5, Theme.TEXT, false);
        String hint = tr("Rechtsklick: radieren · Strg+Z: zurück");
        if (aw > font().width(size) + font().width(hint) + 40) g.text(font(), hint, ax + aw - font().width(hint) - 8, sy + 5, Theme.MUTED, false);
        if (popup != null) {
            if (popup.closed) popup = null;
            else popup.render(g, font(), mx, my);
        }
    }

    private void drawToolbar(GuiGraphicsExtractor g, int mx, int my) {
        g.fill(x, y, x + w - 1, y + TOOL, Theme.PANEL);
        g.fill(x, y + TOOL - 1, x + w - 1, y + TOOL, Theme.BORDER);
        int bx = x + 6;
        for (FlatButton b : new FlatButton[]{menu, save, print}) {
            int bw = FlatButton.widthFor(font(), b.label);
            b.at(bx, y + 4, bw, 14).draw(g, font(), mx, my);
            bx += bw + 4;
        }
        String name = font().plainSubstrByWidth(path == null ? tr("Unbenannt.img") : path, Math.max(20, x + w - bx - 24));
        g.text(font(), name, bx + 8, y + 7, Theme.TEXT, false);
        if (modified) Theme.dot(g, bx + 14 + font().width(name), y + 11, Theme.WARN);
    }

    private void drawSide(GuiGraphicsExtractor g, int mx, int my) {
        g.fill(x, y + TOOL, x + SIDE, y + h - 1, Theme.PANEL);
        g.fill(x + SIDE - 1, y + TOOL, x + SIDE, y + h - 1, Theme.BORDER);
        for (int i = 0; i < 16; i++) {
            int px = swatchX(i), py = swatchY(i);
            if (i == color) g.fill(px - 1, py - 1, px + SWATCH, py + SWATCH, Theme.TEXT);
            g.fill(px, py, px + SWATCH - 1, py + SWATCH - 1, Terminal.PALETTE[i]);
        }
        // Feld „durchsichtig“
        int cy = swatchY(16);
        checker(g, x + 5, cy, 4 * SWATCH - 1, 11);
        if (color < 0) g.outline(x + 4, cy - 1, 4 * SWATCH + 1, 13, Theme.TEXT);
        if (in(mx, my, x + 5, cy, 47, 11)) os.tooltip(tr("Radierer"), mx, my);
        for (int i = 0; i < TOOLS.length; i++) {
            boolean on = i == tool, hover = in(mx, my, x + 4, toolY(i), SIDE - 9, 13);
            if (on || hover) Theme.round(g, x + 4, toolY(i), SIDE - 9, 13, 2, on ? Theme.alpha(Theme.ACCENT, 0x55) : Theme.PANEL_LIGHT);
            String label = font().plainSubstrByWidth(tr(TOOLS[i]), SIDE - 14);
            g.text(font(), label, x + 7, toolY(i) + 3, on ? Theme.TEXT : Theme.MUTED, false);
            if (hover && label.length() < tr(TOOLS[i]).length()) os.tooltip(tr(TOOLS[i]), mx, my);
        }
        for (int i = 0; i < 4; i++) {
            int bx = x + 5 + i * 12, by = toolRow();
            Theme.card(g, bx, by, 11, 11, 2, i + 1 == brush ? Theme.alpha(Theme.ACCENT, 0x55) : Theme.SLOT, i + 1 == brush ? Theme.ACCENT : Theme.BORDER);
            g.fill(bx + 5 - i / 2, by + 5 - i / 2, bx + 6 + (i + 1) / 2, by + 6 + (i + 1) / 2, Theme.TEXT);
            if (in(mx, my, bx, by, 11, 11)) os.tooltip(tr("Strichstärke ") + (i + 1), mx, my);
        }
    }

    private static void checker(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF2B303B);
        for (int yy = 0; yy < h; yy += 4) {
            for (int xx = yy / 4 % 2 * 4; xx < w; xx += 8) g.fill(x + xx, y + yy, Math.min(x + w, x + xx + 4), Math.min(y + h, y + yy + 4), 0xFF3A404E);
        }
    }

    /** Gleiche Farben einer Zeile werden zu einem Streifen zusammengefasst. */
    private void drawPicture(GuiGraphicsExtractor g) {
        g.outline(ox - 1, oy - 1, cell * canvas.w + 2, cell * canvas.h + 2, Theme.BORDER);
        checker(g, ox, oy, cell * canvas.w, cell * canvas.h);
        for (int py = 0; py < canvas.h; py++) {
            int start = 0;
            byte cur = canvas.get(0, py);
            for (int px = 1; px <= canvas.w; px++) {
                byte c = px < canvas.w ? canvas.get(px, py) : -2;
                if (c == cur) continue;
                if (cur >= 0) g.fill(ox + start * cell, oy + py * cell, ox + px * cell, oy + (py + 1) * cell, Terminal.PALETTE[cur]);
                start = px;
                cur = c;
            }
        }
    }

    /** Vorschau der Form, bevor die Maus losgelassen wird. */
    private void preview(GuiGraphicsExtractor g) {
        PaintCanvas t = new PaintCanvas(canvas.w, canvas.h);
        shape(t, (byte) 0);
        int c = ink < 0 ? 0xFF6B7385 : Terminal.PALETTE[ink];
        for (int i = 0; i < t.px.length; i++) {
            if (t.px[i] != 0) continue;
            int px = ox + i % t.w * cell, py = oy + i / t.w * cell;
            g.fill(px, py, px + cell, py + cell, c);
        }
    }

    private void shape(PaintCanvas c, byte ink) {
        if (tool == LINE) c.line(sx, sy, lx, ly, brush, ink);
        else if (tool == RECT) c.rect(sx, sy, lx, ly, brush, ink);
        else c.ellipse(sx, sy, lx, ly, brush, ink);
    }

    // ------------------------------------------------------------------ Eingabe

    @Override
    public boolean mouseClicked(double mx, double my, int button, boolean doubleClick) {
        if (popup != null) {
            if (!popup.mouseClicked(mx, my)) popup = null;
            return true;
        }
        for (FlatButton b : new FlatButton[]{menu, save, print}) if (b.click(mx, my)) return true;
        for (int i = 0; i < 16; i++) if (in(mx, my, swatchX(i), swatchY(i), SWATCH, SWATCH)) color = i;
        if (in(mx, my, x + 5, swatchY(16), 47, 11)) color = PaintCanvas.CLEAR;
        for (int i = 0; i < TOOLS.length; i++) if (in(mx, my, x + 4, toolY(i), SIDE - 9, 13)) tool = i;
        for (int i = 0; i < 4; i++) if (in(mx, my, x + 5 + i * 12, toolRow(), 11, 11)) brush = i + 1;
        int cx = (int) Math.floor((mx - ox) / cell), cy = (int) Math.floor((my - oy) / cell);
        if (!canvas.inside(cx, cy)) return true;
        ink = button == InputConstants.MOUSE_BUTTON_RIGHT ? PaintCanvas.CLEAR : (byte) color;
        if (tool == PICK) {
            color = canvas.get(cx, cy);
            tool = PEN;
            return true;
        }
        canvas.remember();
        modified = true;
        if (tool == FILL) {
            canvas.fill(cx, cy, ink);
            return true;
        }
        drawing = true;
        sx = lx = cx;
        sy = ly = cy;
        if (tool == PEN) canvas.dot(cx, cy, brush, ink);
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button) {
        if (!drawing) return false;
        int cx = Math.clamp((int) Math.floor((mx - ox) / cell), -1, canvas.w), cy = Math.clamp((int) Math.floor((my - oy) / cell), -1, canvas.h);
        if (tool == PEN) canvas.line(lx, ly, cx, cy, brush, ink);
        lx = cx;
        ly = cy;
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (!drawing) return false;
        drawing = false;
        if (tool >= LINE && tool <= CIRCLE) shape(canvas, ink);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (popup != null) popup.mouseScrolled(amount);
        else brush = Math.clamp(brush + (amount > 0 ? 1 : -1), 1, 4);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (popup != null) return popup.keyPressed(e);
        char c = Character.toLowerCase((char) e.keycode());
        if (!e.hasControlDown() || drawing) return false;
        if (c == 's') save(null);
        else if (c == 'z' && !e.hasShiftDown()) modified |= canvas.undo();
        else if (c == 'y' || c == 'z') modified |= canvas.redo();
        else return false;
        return true;
    }
}
