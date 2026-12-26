package de.marcel1853.crazypc.client.os;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Textinhalt einer Datei im Editor: Zeilen, Cursor, Auswahl, Rückgängig/Wiederholen. */
final class EditorBuffer {
    private record Snapshot(String text, int line, int col) {
    }

    final List<String> lines = new ArrayList<>();
    int line, col;          // Cursor
    int anchorLine = -1, anchorCol; // Auswahlanfang, -1 = keine Auswahl
    boolean modified;
    int version;            // ändert sich bei jeder Bearbeitung (für die Syntaxfarben)
    private final Deque<Snapshot> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    private String lastKind = "";

    EditorBuffer(String text) {
        setText(text);
        modified = false;
    }

    void setText(String text) {
        lines.clear();
        for (String l : text.replace("\r\n", "\n").replace("\r", "\n").replace("\t", "  ").split("\n", -1)) lines.add(l);
        if (lines.isEmpty()) lines.add("");
        line = Math.min(line, lines.size() - 1);
        col = Math.min(col, lines.get(line).length());
        anchorLine = -1;
        version++;
    }

    String text() {
        return String.join("\n", lines);
    }

    String cur() {
        return lines.get(line);
    }

    // ---------------- Rückgängig ----------------

    /** Merkt den Zustand vor einer Änderung; Tippen derselben Art wird zusammengefasst. */
    private void checkpoint(String kind) {
        if (!kind.equals(lastKind) || kind.equals("other")) {
            undo.push(new Snapshot(text(), line, col));
            if (undo.size() > 200) undo.removeLast();
            redo.clear();
        }
        lastKind = kind;
        modified = true;
        version++;
    }

    void breakUndoGroup() {
        lastKind = "";
    }

    void undo() {
        if (undo.isEmpty()) return;
        redo.push(new Snapshot(text(), line, col));
        restore(undo.pop());
    }

    void redo() {
        if (redo.isEmpty()) return;
        undo.push(new Snapshot(text(), line, col));
        restore(redo.pop());
    }

    private void restore(Snapshot s) {
        setText(s.text());
        line = Math.min(s.line(), lines.size() - 1);
        col = Math.min(s.col(), lines.get(line).length());
        modified = true;
        lastKind = "";
    }

    // ---------------- Auswahl ----------------

    boolean hasSelection() {
        return anchorLine >= 0 && (anchorLine != line || anchorCol != col);
    }

    /** {startLine, startCol, endLine, endCol} der Auswahl. */
    int[] selection() {
        boolean anchorFirst = anchorLine < line || (anchorLine == line && anchorCol < col);
        return anchorFirst ? new int[]{anchorLine, anchorCol, line, col} : new int[]{line, col, anchorLine, anchorCol};
    }

    String selectedText() {
        if (!hasSelection()) return "";
        int[] s = selection();
        if (s[0] == s[2]) return lines.get(s[0]).substring(s[1], s[3]);
        StringBuilder sb = new StringBuilder(lines.get(s[0]).substring(s[1]));
        for (int i = s[0] + 1; i < s[2]; i++) sb.append('\n').append(lines.get(i));
        return sb.append('\n').append(lines.get(s[2]), 0, s[3]).toString();
    }

    private void deleteSelectionRaw() {
        int[] s = selection();
        String head = lines.get(s[0]).substring(0, s[1]), tail = lines.get(s[2]).substring(s[3]);
        for (int i = s[2]; i > s[0]; i--) lines.remove(i);
        lines.set(s[0], head + tail);
        line = s[0];
        col = s[1];
        anchorLine = -1;
    }

    void selectAll() {
        anchorLine = 0;
        anchorCol = 0;
        line = lines.size() - 1;
        col = cur().length();
    }

    /** Vor einer Cursorbewegung: Auswahl beginnen (Shift) oder aufheben. */
    void beginMove(boolean select) {
        if (select) {
            if (anchorLine < 0) {
                anchorLine = line;
                anchorCol = col;
            }
        } else {
            anchorLine = -1;
        }
        breakUndoGroup();
    }

    // ---------------- Bearbeiten ----------------

    void insert(String s) {
        checkpoint(s.length() == 1 && !s.equals("\n") ? "type" : "other");
        if (hasSelection()) deleteSelectionRaw();
        anchorLine = -1;
        String[] parts = s.replace("\r", "").replace("\t", "  ").split("\n", -1);
        String head = cur().substring(0, col), tail = cur().substring(col);
        if (parts.length == 1) {
            lines.set(line, head + parts[0] + tail);
            col += parts[0].length();
            return;
        }
        lines.set(line, head + parts[0]);
        for (int i = 1; i < parts.length; i++) lines.add(line + i, parts[i]);
        line += parts.length - 1;
        col = parts[parts.length - 1].length();
        lines.set(line, cur() + tail);
    }

    /** Ersetzt den Text der Zeile ab Spalte from bis zum Cursor; „¦“ im neuen Text ist die Stelle für den Cursor. */
    void replaceBefore(int from, String text) {
        String indent = cur().substring(0, cur().length() - cur().stripLeading().length());
        if (indent.length() > from) indent = indent.substring(0, from);
        text = text.replace("\n", "\n" + indent);
        int mark = text.indexOf('¦');
        anchorLine = line;
        anchorCol = from;
        breakUndoGroup();
        insert(text.replace("¦", ""));
        breakUndoGroup();
        if (mark < 0) return;
        String rest = text.substring(mark + 1);
        for (int i = 0; i < rest.length(); i++) left(false);
    }

    /** Neue Zeile mit gleicher Einrückung (nach do/then/function/{ eine Stufe mehr). */
    void newline() {
        String before = cur().substring(0, col);
        String indent = before.replaceAll("^(\\s*).*$", "$1");
        String t = before.trim();
        if (t.endsWith("do") || t.endsWith("then") || t.endsWith("{") || t.endsWith("(") || t.matches(".*\\bfunction\\b.*\\)\\s*$")
                || t.equals("else") || t.equals("repeat")) indent += "  ";
        insert("\n" + indent);
    }

    void backspace(boolean word) {
        if (hasSelection()) {
            checkpoint("other");
            deleteSelectionRaw();
            return;
        }
        if (col == 0 && line == 0) return;
        checkpoint("delete");
        if (col == 0) {
            String rest = cur();
            lines.remove(line);
            line--;
            col = cur().length();
            lines.set(line, cur() + rest);
            return;
        }
        int to = word ? wordLeft() : cur().offsetByCodePoints(col, -1);
        String c = cur();
        // Einrückung in 2er-Schritten löschen
        if (!word && c.substring(0, col).isBlank() && col >= 2) to = col - 2 + (col % 2);
        lines.set(line, c.substring(0, to) + c.substring(col));
        col = to;
    }

    void delete(boolean word) {
        if (hasSelection()) {
            checkpoint("other");
            deleteSelectionRaw();
            return;
        }
        String c = cur();
        if (col >= c.length()) {
            if (line + 1 >= lines.size()) return;
            checkpoint("delete");
            lines.set(line, c + lines.remove(line + 1));
            return;
        }
        checkpoint("delete");
        int to = word ? wordRight() : cur().offsetByCodePoints(col, 1);
        lines.set(line, c.substring(0, col) + c.substring(to));
    }

    /** Tab: Einrücken (bei Auswahl alle Zeilen), Shift+Tab: Ausrücken. */
    void indent(boolean out) {
        checkpoint("other");
        int from = line, to = line;
        if (hasSelection()) {
            int[] s = selection();
            from = s[0];
            to = s[2];
        } else if (!out) {
            insertRawSpaces();
            return;
        }
        for (int i = from; i <= to; i++) {
            String l = lines.get(i);
            if (out) {
                int n = l.startsWith("  ") ? 2 : l.startsWith(" ") ? 1 : 0;
                lines.set(i, l.substring(n));
                if (i == line) col = Math.max(0, col - n);
                if (i == anchorLine) anchorCol = Math.max(0, anchorCol - n);
            } else {
                lines.set(i, "  " + l);
                if (i == line) col += 2;
                if (i == anchorLine) anchorCol += 2;
            }
        }
    }

    private void insertRawSpaces() {
        String c = cur();
        int n = 2 - (col % 2);
        lines.set(line, c.substring(0, col) + " ".repeat(n) + c.substring(col));
        col += n;
    }

    /** Strg+/: Zeilen aus- oder einkommentieren; {@code mark} beginnt in dieser Sprache einen Kommentar. */
    void toggleComment(String mark) {
        if (mark.isEmpty()) return;
        checkpoint("other");
        int from = line, to = line;
        if (hasSelection()) {
            int[] s = selection();
            from = s[0];
            to = s[2];
        }
        boolean allCommented = true;
        for (int i = from; i <= to; i++) if (!lines.get(i).trim().startsWith(mark) && !lines.get(i).isBlank()) allCommented = false;
        for (int i = from; i <= to; i++) {
            String l = lines.get(i);
            if (l.isBlank()) continue;
            int ind = l.length() - l.stripLeading().length();
            String body = l.substring(ind);
            if (allCommented) body = body.substring(body.startsWith(mark + " ") ? mark.length() + 1 : mark.length());
            else body = mark + " " + body;
            lines.set(i, l.substring(0, ind) + body);
        }
        col = Math.min(col, cur().length());
        if (anchorLine >= 0) anchorCol = Math.min(anchorCol, lines.get(anchorLine).length());
    }

    // ---------------- Bewegen ----------------

    static boolean isWord(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    int wordLeft() {
        String c = cur();
        int i = col;
        while (i > 0 && !isWord(c.charAt(i - 1))) i--;
        while (i > 0 && isWord(c.charAt(i - 1))) i--;
        return i;
    }

    int wordRight() {
        String c = cur();
        int i = col;
        while (i < c.length() && !isWord(c.charAt(i))) i++;
        while (i < c.length() && isWord(c.charAt(i))) i++;
        return i;
    }

    void left(boolean word) {
        if (col > 0) col = word ? wordLeft() : cur().offsetByCodePoints(col, -1);
        else if (line > 0) {
            line--;
            col = cur().length();
        }
    }

    void right(boolean word) {
        if (col < cur().length()) col = word ? wordRight() : cur().offsetByCodePoints(col, 1);
        else if (line + 1 < lines.size()) {
            line++;
            col = 0;
        }
    }

    /** Pos1: erst zum ersten Zeichen, dann ganz an den Anfang. */
    void home() {
        int first = cur().length() - cur().stripLeading().length();
        col = col == first ? 0 : first;
    }

    void moveTo(int l, int c) {
        line = Math.max(0, Math.min(lines.size() - 1, l));
        col = Math.max(0, Math.min(cur().length(), c));
    }

    /** Doppelklick: Wort unter dem Cursor markieren. */
    void selectWord() {
        String c = cur();
        int a = col, b = col;
        while (a > 0 && isWord(c.charAt(a - 1))) a--;
        while (b < c.length() && isWord(c.charAt(b))) b++;
        anchorLine = line;
        anchorCol = a;
        col = b;
    }
}
