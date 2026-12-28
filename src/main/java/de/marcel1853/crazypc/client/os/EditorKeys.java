package de.marcel1853.crazypc.client.os;

import com.mojang.blaze3d.platform.InputConstants;

/** Tasten im Texteditor: Cursor, Löschen, Enter, Tab. */
final class EditorKeys {
    private EditorKeys() {
    }

    /** Führt die Taste aus; false = keine davon. {@code page} = Zeilen für Bild auf und ab. */
    static boolean press(EditorBuffer b, int k, boolean shift, boolean ctrl, int page) {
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
            case InputConstants.KEY_PAGEUP -> move(b, shift, () -> b.moveTo(b.line - page, b.col));
            case InputConstants.KEY_PAGEDOWN -> move(b, shift, () -> b.moveTo(b.line + page, b.col));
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
}
