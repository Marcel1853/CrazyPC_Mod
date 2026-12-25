package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.client.FlatButton;
import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

/** Startseite des Editors ohne offene Datei, dazu die Statuszeile unten. */
final class EditorWelcome {
    private final FlatButton create, files;

    EditorWelcome(Runnable newFile, Runnable openFiles) {
        create = new FlatButton(tr("Neue Datei"), Theme.ACCENT, true, newFile);
        files = new FlatButton(tr("Dateien öffnen"), Theme.ACCENT, false, openFiles);
    }

    boolean click(double mx, double my) {
        return create.click(mx, my) || files.click(mx, my);
    }

    void render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int mx, int my) {
        g.fill(x, y, x + w, y + h, CodeView.BG);
        int cx = x + w / 2, cy = y + h / 2 - 60;
        g.centeredText(font, "CrazyOS Editor", cx, cy, Theme.TEXT);
        g.centeredText(font, tr("Programme in Lua schreiben und starten"), cx, cy + 12, Theme.MUTED);
        create.at(cx - 86, cy + 30, 82, 16);
        files.at(cx + 4, cy + 30, 82, 16);
        create.draw(g, font, mx, my);
        files.draw(g, font, mx, my);
        String[][] keys = {{tr("Strg+S"), tr("Speichern")}, {"F5", tr("Ausführen")}, {tr("Strg+Z / Strg+Y"), tr("Rückgängig / Wiederholen")},
                {tr("Strg+/"), tr("Auskommentieren")}, {"Tab / Shift+Tab", tr("Einrücken / Ausrücken")}, {tr("Strg+W"), tr("Tab schließen")}, EditorHints.shortcut()};
        int ky = cy + 62;
        for (String[] k : keys) {
            g.text(font, k[0], cx - 4 - font.width(k[0]), ky, Theme.ACCENT, false);
            g.text(font, k[1], cx + 4, ky, Theme.MUTED, false);
            ky += 11;
        }
    }

    static void status(GuiGraphicsExtractor g, Font font, CodeView.Tab current, int ex, int sy, int ew, int h) {
        g.fill(ex, sy, ex + ew, sy + h, Theme.PANEL);
        g.fill(ex, sy, ex + ew, sy + 1, Theme.BORDER);
        EditorBuffer b = current.buf;
        String left = (current.isLua() ? "Lua" : "Text") + tr("   Zeile ") + (b.line + 1) + tr(", Spalte ") + (b.col + 1);
        if (b.hasSelection()) left += "   (" + b.selectedText().length() + tr(" ausgewählt)");
        g.text(font, left, ex + 6, sy + 3, Theme.MUTED, false);
        String right = b.modified ? tr("● Nicht gespeichert") : tr("✓ Gespeichert");
        g.text(font, right, ex + ew - 6 - font.width(right), sy + 3, b.modified ? Theme.WARN : Theme.OK, false);
    }
}
