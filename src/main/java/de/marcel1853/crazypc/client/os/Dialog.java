package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.client.FlatButton;
import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.Util;

import java.util.function.Consumer;

/** Kleines Dialogfenster über dem Desktop: Texteingabe (prompt) oder Bestätigung (confirm). */
final class Dialog {
    private static final int MIN_W = 220, H = 78;

    private final String title, message;
    private final boolean input;
    private final Consumer<String> onOk;
    private final FlatButton ok, cancel;
    private final boolean danger;
    /** Freie Eingabe: alle Zeichen erlaubt, leer erlaubt (für Werte und Code statt Dateinamen). */
    private boolean free;
    /** Vorschlag ist markiert: erstes getipptes Zeichen ersetzt ihn (wie in anderen Programmen). */
    private boolean replaceAll;
    private String text;
    private int cursor;
    boolean closed;
    private int x, y, w = MIN_W;

    private Dialog(String title, String message, String initial, boolean input, boolean danger, String okLabel, Consumer<String> onOk) {
        this.title = title;
        this.message = message;
        this.input = input;
        this.danger = danger;
        this.onOk = onOk;
        this.text = initial == null ? "" : initial;
        this.cursor = text.length();
        this.replaceAll = !text.isEmpty();
        ok = new FlatButton(okLabel, danger ? Theme.BAD : Theme.ACCENT, true, this::submit);
        cancel = new FlatButton(tr("Abbrechen"), Theme.MUTED, false, () -> closed = true);
    }

    static Dialog prompt(String title, String initial, Consumer<String> onOk) {
        return new Dialog(title, null, initial, true, false, "OK", onOk);
    }

    static Dialog text(String title, String initial, Consumer<String> onOk) {
        Dialog d = new Dialog(title, null, initial, true, false, "OK", onOk);
        d.free = true;
        return d;
    }

    static Dialog confirm(String title, String message, String okLabel, Runnable onOk) {
        return new Dialog(title, message, "", false, true, okLabel, s -> onOk.run());
    }

    /** Bestätigung, bei der nichts verloren geht: blauer statt roter Knopf. */
    static Dialog ask(String title, String message, String okLabel, Runnable onOk) {
        return new Dialog(title, message, "", false, false, okLabel, s -> onOk.run());
    }

    private void submit() {
        if (input && !free && text.isBlank()) return;
        closed = true;
        onOk.accept(free ? text : text.trim());
    }

    void render(GuiGraphicsExtractor g, Font font, int sw, int sh, int mx, int my) {
        g.fill(0, 0, sw, sh, 0x88000000);
        w = Math.min(sw - 8, Math.max(MIN_W, 20 + Math.max(font.width(title), message == null ? 0 : font.width(message))));
        x = (sw - w) / 2;
        y = (sh - H) / 2;
        Theme.window(g, x, y, w, H);
        g.text(font, title, x + 10, y + 9, Theme.TEXT, false);
        if (input) {
            Theme.card(g, x + 10, y + 24, w - 20, 16, 3, Theme.SLOT, Theme.ACCENT);
            g.enableScissor(x + 12, y + 24, x + w - 12, y + 40);
            String shown = text;
            int tw = font.width(shown.substring(0, cursor));
            int off = Math.max(0, tw - (w - 34));
            if (replaceAll) g.fill(x + 14 - off, y + 27, x + 16 - off + font.width(shown), y + 37, Theme.alpha(Theme.ACCENT, 0x55));
            g.text(font, shown, x + 15 - off, y + 28, Theme.TEXT, false);
            if ((Util.getMillis() / 500) % 2 == 0) g.fill(x + 15 - off + tw, y + 27, x + 16 - off + tw, y + 37, Theme.ACCENT);
            g.disableScissor();
        } else if (message != null) {
            g.text(font, message, x + 10, y + 28, Theme.MUTED, false);
        }
        int bw = FlatButton.widthFor(font, ok.label), cw = FlatButton.widthFor(font, cancel.label);
        ok.at(x + w - 10 - bw, y + H - 24, bw, 15);
        cancel.at(x + w - 14 - bw - cw, y + H - 24, cw, 15);
        ok.draw(g, font, mx, my);
        cancel.draw(g, font, mx, my);
    }

    boolean mouseClicked(double mx, double my) {
        if (ok.click(mx, my) || cancel.click(mx, my)) return true;
        return true; // modal: alles abfangen
    }

    boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (k == InputConstants.KEY_LEFT || k == InputConstants.KEY_RIGHT || k == InputConstants.KEY_HOME || k == InputConstants.KEY_END) {
            replaceAll = false;
        }
        if (k == InputConstants.KEY_ESCAPE) closed = true;
        else if (k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER) submit();
        else if (!input) return true;
        else if (e.isPaste()) {
            String clip = net.minecraft.client.Minecraft.getInstance().keyboardHandler.getClipboard();
            if (clip != null && !clip.isEmpty()) {
                if (replaceAll) {   // markierter Vorschlag wird ersetzt, wie beim Tippen
                    replaceAll = false;
                    text = "";
                    cursor = 0;
                }
                clip = clip.replace("\r", "").replace("\n", free ? "; " : " ");
                if (!free) clip = clip.replaceAll("[\\\\:*?\"]", "");
                clip = clip.substring(0, Math.min(clip.length(), Math.max(0, (free ? 400 : 64) - text.length())));
                text = text.substring(0, cursor) + clip + text.substring(cursor);
                cursor += clip.length();
            }
        }
        else if (replaceAll && (k == InputConstants.KEY_BACKSPACE || k == InputConstants.KEY_DELETE)) {
            replaceAll = false;
            text = "";
            cursor = 0;
        } else if (k == InputConstants.KEY_BACKSPACE && cursor > 0) {
            text = text.substring(0, cursor - 1) + text.substring(cursor);
            cursor--;
        } else if (k == InputConstants.KEY_DELETE && cursor < text.length()) {
            text = text.substring(0, cursor) + text.substring(cursor + 1);
        } else if (k == InputConstants.KEY_LEFT) cursor = Math.max(0, cursor - 1);
        else if (k == InputConstants.KEY_RIGHT) cursor = Math.min(text.length(), cursor + 1);
        else if (k == InputConstants.KEY_HOME) cursor = 0;
        else if (k == InputConstants.KEY_END) cursor = text.length();
        return true;
    }

    boolean charTyped(CharacterEvent e) {
        if (!input || text.length() >= (free ? 400 : 64)) return true;
        String c = e.codepointAsString();
        if (replaceAll) {
            replaceAll = false;
            text = "";
            cursor = 0;
        }
        if (!free && (c.equals("\\") || c.equals(":") || c.equals("*") || c.equals("?") || c.equals("\""))) return true;
        text = text.substring(0, cursor) + c + text.substring(cursor);
        cursor += c.length();
        return true;
    }
}
