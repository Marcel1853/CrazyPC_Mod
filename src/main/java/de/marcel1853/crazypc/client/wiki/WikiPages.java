package de.marcel1853.crazypc.client.wiki;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Seiten des Ingame-Wikis aus {@code assets/crazypc/wiki/}. {@code index.txt} legt Kategorien und Reihenfolge fest:
 * <pre>
 * ## Kategorie
 * seitenname | Titel | crazypc:item_als_symbol
 * </pre>
 * Seiten ({@code seitenname.md}) kennen eine kleine Markdown-Auswahl:
 * {@code # Titel}, {@code ## Abschnitt}, Absätze (der erste unter dem Titel wird als Einleitung gezeigt),
 * {@code - Aufzählung}, {@code 1. Schritt}, {@code > Tipp: …} / {@code > Achtung: …} / {@code > Hinweis: …},
 * Tabellen mit {@code | a | b |}, Codeblöcke mit {@code ```lua} oder {@code ```shell}, {@code `Code`},
 * {@code **fett**}, {@code [Text](seite)} als Link und {@code @items crazypc:cpu_1 crazypc:cpu_2} als Item-Karten.
 * {@code @plan gps} zeigt die Knöpfe für das Hologramm ({@link de.marcel1853.crazypc.client.Hologram}).
 */
public final class WikiPages {
    private WikiPages() {
    }

    public enum Kind { TITLE, HEADING, PARAGRAPH, BULLET, NUMBERED, CALLOUT, TABLE, CODE, ITEMS, PLAN }

    /** Ein Baustein; bei CODE ist die erste Zeile die Sprache, bei NUMBERED steht die Nummer vor „|“. */
    public record Block(Kind kind, String text) {
    }

    public record Page(String id, String title, String category, String icon, List<Block> blocks, String searchText) {
    }

    /** Farben der Kategorien, in Index-Reihenfolge (dieselben Akzentfarben wie in CrazyOS). */
    private static final int[] CATEGORY_COLORS = {Theme.ACCENT, Theme.OK, 0xFFFF7AB6, Theme.VIOLET, Theme.WARN};

    private static Map<String, Page> pages;
    private static List<String> categories;

    /** Alle Seiten in Index-Reihenfolge (wird beim ersten Aufruf bzw. nach reload() gelesen). */
    public static synchronized Map<String, Page> all() {
        if (pages == null) load();
        return pages;
    }

    public static synchronized List<String> categories() {
        if (pages == null) load();
        return categories;
    }

    public static int categoryColor(String category) {
        int i = categories().indexOf(category);
        return CATEGORY_COLORS[Math.max(0, i) % CATEGORY_COLORS.length];
    }

    /** Seite davor bzw. danach in Index-Reihenfolge (für „Zurück / Weiter“ am Seitenende), sonst null. */
    public static Page neighbour(String id, int dir) {
        List<Page> list = new ArrayList<>(all().values());
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id().equals(id)) {
                int j = i + dir;
                return j >= 0 && j < list.size() ? list.get(j) : null;
            }
        }
        return null;
    }

    /** Neu einlesen (Handbuch/App rufen das beim Öffnen auf, damit Ressourcenpakete sofort wirken). */
    public static synchronized void reload() {
        pages = null;
    }

    /** Übersetzter Text der Oberfläche (lang-Dateien). */
    static String tr(String key) {
        return net.minecraft.client.resources.language.I18n.get(key);
    }

    private static void load() {
        pages = new LinkedHashMap<>();
        categories = new ArrayList<>();
        String category = de.marcel1853.crazypc.Lang.tr("Allgemein");
        for (String line : read("index.txt")) {
            line = line.strip();
            if (line.isEmpty() || line.startsWith("//")) continue;
            if (line.startsWith("## ")) {
                category = line.substring(3).strip();
                if (!categories.contains(category)) categories.add(category);
                continue;
            }
            String[] parts = line.split("\\|");
            String id = parts[0].strip(), title = parts.length > 1 ? parts[1].strip() : id;
            if (id.equals("zuege") && !de.marcel1853.crazypc.train.TrainSwitch.on()) continue;
            String icon = parts.length > 2 ? parts[2].strip() : null;
            List<String> src = read(id + ".md");
            if (src.isEmpty()) src = List.of("# " + title, tr("wiki.crazypc.missing"));
            if (!categories.contains(category)) categories.add(category);
            pages.put(id, new Page(id, title, category, icon, parse(src),
                    (title + "\n" + String.join("\n", src)).toLowerCase(Locale.ROOT)));
        }
    }

    /**
     * Sprache der Wiki: bei deutscher Spielsprache {@code wiki/}, sonst zuerst {@code wiki/en/} – fehlt dort eine Seite,
     * wird die deutsche gezeigt.
     */
    private static List<String> read(String name) {
        String lang = Minecraft.getInstance().getLanguageManager().getSelected();
        if (lang == null || !lang.startsWith("de")) {
            List<String> en = readFile("wiki/en/" + name);
            if (!en.isEmpty()) return en;
        }
        return readFile("wiki/" + name);
    }

    private static List<String> readFile(String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, path);
        Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(id);
        if (res.isEmpty()) return List.of();
        try (BufferedReader r = res.get().openAsReader()) {
            return r.lines().toList();
        } catch (IOException e) {
            CrazyPC.LOGGER.warn("Wiki-Seite {} nicht lesbar", path, e);
            return List.of();
        }
    }

    /** Markdown-Auswahl → Bausteine. Aufeinanderfolgende Zeilen werden zu Absatz, Hinweis oder Tabelle. */
    static List<Block> parse(List<String> lines) {
        List<Block> out = new ArrayList<>();
        StringBuilder para = new StringBuilder(), quote = new StringBuilder(), table = new StringBuilder();
        StringBuilder code = null;
        for (String raw : lines) {
            if (code != null) {
                if (raw.strip().startsWith("```")) {
                    out.add(new Block(Kind.CODE, code.toString()));
                    code = null;
                } else {
                    code.append('\n').append(raw);
                }
                continue;
            }
            String line = raw.strip();
            if (!line.startsWith(">")) flush(out, quote, Kind.CALLOUT);
            if (!line.startsWith("|")) flush(out, table, Kind.TABLE);
            if (line.startsWith("```")) {
                flush(out, para, Kind.PARAGRAPH);
                code = new StringBuilder(line.substring(3).strip());
            } else if (line.isEmpty()) {
                flush(out, para, Kind.PARAGRAPH);
            } else if (line.startsWith(">")) {
                flush(out, para, Kind.PARAGRAPH);
                quote.append(quote.isEmpty() ? "" : " ").append(line.substring(1).strip());
            } else if (line.startsWith("|")) {
                flush(out, para, Kind.PARAGRAPH);
                table.append(table.isEmpty() ? "" : "\n").append(line);
            } else if (line.startsWith("# ")) {
                flush(out, para, Kind.PARAGRAPH);
                out.add(new Block(Kind.TITLE, line.substring(2).strip()));
            } else if (line.startsWith("## ")) {
                flush(out, para, Kind.PARAGRAPH);
                out.add(new Block(Kind.HEADING, line.substring(3).strip()));
            } else if (line.startsWith("- ")) {
                flush(out, para, Kind.PARAGRAPH);
                out.add(new Block(Kind.BULLET, line.substring(2).strip()));
            } else if (line.matches("\\d+\\. .*")) {
                flush(out, para, Kind.PARAGRAPH);
                int dot = line.indexOf('.');
                out.add(new Block(Kind.NUMBERED, line.substring(0, dot) + "|" + line.substring(dot + 1).strip()));
            } else if (line.startsWith("@items ")) {
                flush(out, para, Kind.PARAGRAPH);
                out.add(new Block(Kind.ITEMS, line.substring(7).strip()));
            } else if (line.startsWith("@plan ")) {
                flush(out, para, Kind.PARAGRAPH);
                out.add(new Block(Kind.PLAN, line.substring(6).strip()));
            } else {
                para.append(para.isEmpty() ? "" : " ").append(line);
            }
        }
        if (code != null) out.add(new Block(Kind.CODE, code.toString()));
        flush(out, para, Kind.PARAGRAPH);
        flush(out, quote, Kind.CALLOUT);
        flush(out, table, Kind.TABLE);
        return out;
    }

    private static void flush(List<Block> out, StringBuilder sb, Kind kind) {
        if (sb.isEmpty()) return;
        out.add(new Block(kind, sb.toString()));
        sb.setLength(0);
    }
}
