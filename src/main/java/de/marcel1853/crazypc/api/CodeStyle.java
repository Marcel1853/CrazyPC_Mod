package de.marcel1853.crazypc.api;

import java.util.Set;

/**
 * Farben einer Sprache im Editor. Zusammenstellen mit {@code CodeStyle.of("#").keywords("if", "else").constants("True")}.
 *
 * @param lineComment  Beginn eines Zeilenkommentars oder leer (auch für „Auskommentieren“ im Editor)
 * @param blockStart   Beginn und Ende mehrzeiliger Kommentare oder beide leer
 * @param quotes       Zeichen, die Texte einschließen
 */
public record CodeStyle(Set<String> keywords, Set<String> constants, Set<String> builtins, String lineComment,
                        String blockStart, String blockEnd, String quotes, boolean ignoreCase) {
    /** Keine Farben. */
    public static final CodeStyle NONE = of("");

    public static CodeStyle of(String lineComment) {
        return new CodeStyle(Set.of(), Set.of(), Set.of(), lineComment, "", "", "\"'", false);
    }

    public CodeStyle keywords(String... words) {
        return new CodeStyle(Set.of(words), constants, builtins, lineComment, blockStart, blockEnd, quotes, ignoreCase);
    }

    public CodeStyle constants(String... words) {
        return new CodeStyle(keywords, Set.of(words), builtins, lineComment, blockStart, blockEnd, quotes, ignoreCase);
    }

    public CodeStyle builtins(String... words) {
        return new CodeStyle(keywords, constants, Set.of(words), lineComment, blockStart, blockEnd, quotes, ignoreCase);
    }

    public CodeStyle blockComment(String start, String end) {
        return new CodeStyle(keywords, constants, builtins, lineComment, start, end, quotes, ignoreCase);
    }

    public CodeStyle quotes(String chars) {
        return new CodeStyle(keywords, constants, builtins, lineComment, blockStart, blockEnd, chars, ignoreCase);
    }

    /** Groß- und Kleinschreibung der Wörter ist egal; die Wortlisten dann klein schreiben. */
    public CodeStyle anyCase() {
        return new CodeStyle(keywords, constants, builtins, lineComment, blockStart, blockEnd, quotes, true);
    }
}
