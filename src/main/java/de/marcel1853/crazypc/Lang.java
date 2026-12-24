package de.marcel1853.crazypc;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Deutsch und Englisch für alle festen Texte. Im Code steht der deutsche Text, {@code texts/en.json} enthält die
 * englische Fassung. Wer keinen Rahmen mit {@link #with} setzt, bekommt die Sprache des Spiels.
 */
public final class Lang {
    public static final String GERMAN = "de_de";
    private static final Map<String, String> ENGLISH = load();
    /** Sprache des Computers oder Spielers, für den gerade gearbeitet wird; Koroutinen erben sie. */
    private static final InheritableThreadLocal<Supplier<String>> CURRENT = new InheritableThreadLocal<>();
    /** Der Client setzt hier die eingestellte Spielsprache ein. */
    private static volatile Supplier<String> fallback = () -> GERMAN;

    private Lang() {
    }

    private static Map<String, String> load() {
        try (InputStream in = Lang.class.getResourceAsStream("/assets/crazypc/texts/en.json")) {
            if (in == null) return Map.of();
            return Map.copyOf(new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), new TypeToken<Map<String, String>>() {
            }));
        } catch (IOException e) {
            return Map.of();
        }
    }

    public static void setFallback(Supplier<String> language) {
        fallback = language;
    }

    public static boolean german() {
        Supplier<String> s = CURRENT.get();
        String l = s == null ? null : s.get();
        if (l == null) l = fallback.get();
        return l == null || l.startsWith("de");
    }

    /** Text in der gerade gültigen Sprache; ohne Übersetzung bleibt er deutsch. */
    public static String tr(String text) {
        return german() ? text : ENGLISH.getOrDefault(text, text);
    }

    /** Text in einer bestimmten Sprache (null = Sprache des Spiels). */
    public static String tr(String language, String text) {
        String l = language == null ? fallback.get() : language;
        return l == null || l.startsWith("de") ? text : ENGLISH.getOrDefault(text, text);
    }

    /** Für Zahlen: 1.234,5 oder 1,234.5. */
    public static Locale locale() {
        return german() ? Locale.GERMANY : Locale.US;
    }

    /** Sprache, die hier gerade gilt (null = die des Spiels) – zum Weitergeben an einen anderen Thread. */
    public static Supplier<String> current() {
        return CURRENT.get();
    }

    /** Ab jetzt gilt in diesem Thread diese Sprache (für den Lua-Thread eines Computers). */
    public static void enter(Supplier<String> language) {
        CURRENT.set(language);
    }

    /** Führt etwas in einer bestimmten Sprache aus. */
    public static void with(Supplier<String> language, Runnable task) {
        Supplier<String> old = CURRENT.get();
        CURRENT.set(language);
        try {
            task.run();
        } finally {
            if (old == null) CURRENT.remove();
            else CURRENT.set(old);
        }
    }
}
