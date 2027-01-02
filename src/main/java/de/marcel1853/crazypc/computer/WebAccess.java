package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaKilled;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lädt Text aus dem Internet (Pastebin, GitHub): nur lesen, nur https, nur von den Seiten aus der Konfiguration, begrenzte Größe.
 * Auch jede Weiterleitung wird geprüft, und Adressen im eigenen Netz des Servers sind immer gesperrt.
 */
public final class WebAccess {
    private WebAccess() {
    }

    private static final int MAX_REDIRECTS = 3, SECONDS = 20;
    private static final Pattern PASTE = Pattern.compile("(?:https?://(?:www\\.)?pastebin\\.com/(?:raw/|dl/)?)?([A-Za-z0-9]{8})/?");
    private static final Pattern GITHUB = Pattern.compile("https?://(?:www\\.)?github\\.com/([^/]+/[^/]+)/(?:blob|raw)/(.+)");
    private static final Pattern GIST = Pattern.compile("https?://gist\\.github\\.com/([^/]+/[0-9a-fA-F]+)/?");
    private static final Pattern SHORT = Pattern.compile("([A-Za-z0-9-]+/[A-Za-z0-9._-]+)/(.+)");

    /** Antwort einer einzelnen Anfrage. */
    public record Reply(int status, @Nullable String location, InputStream body) {
    }

    /** Eine einzelne Anfrage ohne Weiterleitung; in den Spieltests ausgetauscht, damit sie kein Internet brauchen. */
    public interface Transport {
        Reply send(URI uri) throws IOException, InterruptedException;
    }

    /** Aufgelöste Adresse und ein passender Dateiname. */
    public record Source(URI uri, String name) {
    }

    public static volatile Transport transport = WebAccess::request;

    private static final ExecutorService THREADS = Executors.newVirtualThreadPerTaskExecutor();
    /** Höchstens so viele Anfragen gleichzeitig auf dem ganzen Server. */
    private static final Semaphore SLOTS = new Semaphore(8);

    private static final class Client {
        static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
    }

    /** Pastebin-Code, GitHub-Seite, „nutzer/projekt/datei.lua“ oder volle Adresse. */
    public static Source resolve(String address) {
        String a = address.strip();
        Matcher m = PASTE.matcher(a);
        if (m.matches()) return new Source(uri("https://pastebin.com/raw/" + m.group(1)), "pastebin_" + m.group(1) + ".lua");
        if ((m = GITHUB.matcher(a)).matches()) return named("https://raw.githubusercontent.com/" + m.group(1) + "/" + m.group(2));
        if ((m = GIST.matcher(a)).matches()) return named("https://gist.githubusercontent.com/" + m.group(1) + "/raw");
        if (a.toLowerCase(Locale.ROOT).startsWith("http://")) a = "https://" + a.substring(7);
        if (a.toLowerCase(Locale.ROOT).startsWith("https://")) return named(a);
        if ((m = SHORT.matcher(a)).matches()) return named("https://raw.githubusercontent.com/" + m.group(1) + "/HEAD/" + m.group(2));
        throw new LuaError(tr("Keine gültige Adresse: ") + a);
    }

    private static Source named(String url) {
        URI u = uri(url);
        String path = u.getPath() == null ? "" : u.getPath(), name = path.substring(path.lastIndexOf('/') + 1).replaceAll("[^\\p{L}0-9._ -]", "_");
        if (name.isBlank() || name.startsWith(".")) name = "import";
        return new Source(u, name.contains(".") ? name : name + ".lua");
    }

    private static URI uri(String s) {
        try {
            return URI.create(s.replace(" ", "%20"));
        } catch (IllegalArgumentException e) {
            throw new LuaError(tr("Keine gültige Adresse: ") + s);
        }
    }

    /** Wirft einen Fehler, wenn diese Adresse nicht erlaubt ist. */
    public static void check(URI u) {
        if (!CrazyConfig.internetEnabled()) throw new LuaError(tr("Das Internet ist auf diesem Server abgeschaltet"));
        String host = u.getHost() == null ? "" : u.getHost().toLowerCase(Locale.ROOT);
        if (!"https".equalsIgnoreCase(u.getScheme()) || u.getRawUserInfo() != null || u.getPort() != -1 && u.getPort() != 443
                || !CrazyConfig.internetHosts().contains(host)) {
            throw new LuaError(tr("Diese Seite ist nicht erlaubt: ") + (host.isEmpty() ? u : host));
        }
    }

    private static Reply request(URI u) throws IOException, InterruptedException {
        requirePublic(u.getHost());
        HttpRequest r = HttpRequest.newBuilder(u).timeout(Duration.ofSeconds(10)).header("User-Agent", "Minecraft-Mod").GET().build();
        HttpResponse<InputStream> h = Client.HTTP.send(r, HttpResponse.BodyHandlers.ofInputStream());
        return new Reply(h.statusCode(), h.headers().firstValue("location").orElse(null), h.body());
    }

    /**
     * Bricht ab, wenn der Name ins Heimnetz oder auf den Server selbst zeigt. Löst sich der Name kurz danach anders auf, hilft das
     * auch nicht: Es geht nur mit https auf Port 443, und ein Gerät im Heimnetz hat kein gültiges Zertifikat für diesen Namen.
     */
    public static void requirePublic(String host) throws IOException {
        for (InetAddress a : InetAddress.getAllByName(host)) {
            if (!isPublic(a) || java.net.NetworkInterface.getByInetAddress(a) != null) throw new IOException("private address");
        }
    }

    /** Keine Adresse im Heimnetz, auf dem Server selbst oder aus einem anderen besonderen Bereich. */
    public static boolean isPublic(InetAddress a) {
        if (a.isAnyLocalAddress() || a.isLoopbackAddress() || a.isLinkLocalAddress() || a.isSiteLocalAddress() || a.isMulticastAddress()) return false;
        byte[] b = a.getAddress();
        int first = b[0] & 0xFF, second = b[1] & 0xFF, third = b[2] & 0xFF;
        // Nur 2000::/3, ohne Teredo (2001::/32) und 6to4 (2002::/16): Darin können Heimnetz-Adressen stecken
        if (a instanceof Inet6Address) return (first & 0xE0) == 0x20 && !(first == 0x20 && (second == 2 || second == 1 && third == 0 && b[3] == 0));
        if (first == 100 && second >= 64 && second < 128 || first == 198 && (second & 0xFE) == 18) return false;   // Anbieternetze, Messnetze
        return first != 0 && first < 240 && !(first == 192 && second == 0 && third == 0);
    }

    /** Lädt im Hintergrund; der Fehler im Future ist immer ein {@link LuaError}. */
    private static Future<String> start(URI uri) {
        check(uri);
        if (!SLOTS.tryAcquire()) throw new LuaError(tr("Gerade laden zu viele Computer etwas herunter, versuche es gleich noch einmal"));
        java.util.function.Supplier<String> lang = de.marcel1853.crazypc.Lang.current();
        try {
            return THREADS.submit(() -> {
                String[] out = new String[1];
                try {
                    LuaError[] failed = new LuaError[1];
                    de.marcel1853.crazypc.Lang.with(lang, () -> {
                        try {
                            out[0] = load(uri);
                        } catch (LuaError e) {
                            failed[0] = e;
                        } catch (IOException | InterruptedException e) {
                            failed[0] = new LuaError(tr("Seite nicht erreichbar: ") + uri.getHost());
                        }
                    });
                    if (failed[0] != null) throw failed[0];
                    return out[0];
                } finally {
                    SLOTS.release();
                }
            });
        } catch (RuntimeException e) {
            SLOTS.release();
            throw e;
        }
    }

    /** Wartet auf den Text – nur auf einem Computer- oder Hintergrund-Thread aufrufen, nie auf dem Server-Thread. */
    public static String fetch(URI uri) {
        Future<String> f = start(uri);
        try {
            return f.get(SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            f.cancel(true);
            Thread.currentThread().interrupt();
            throw new LuaKilled();
        } catch (TimeoutException e) {
            f.cancel(true);
            throw new LuaError(tr("Seite antwortet nicht: ") + uri.getHost());
        } catch (ExecutionException e) {
            throw e.getCause() instanceof LuaError le ? le : new LuaError(tr("Fehler: ") + e.getCause());
        }
    }

    private static String load(URI uri) throws IOException, InterruptedException {
        URI at = uri;
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            check(at);
            Reply r = transport.send(at);
            try (InputStream in = r.body()) {
                if (r.status() >= 300 && r.status() < 400 && r.location() != null) {
                    try {
                        at = at.resolve(r.location());
                    } catch (IllegalArgumentException e) {
                        throw new LuaError(tr("Keine gültige Adresse: ") + r.location());
                    }
                    continue;
                }
                if (r.status() == 404) throw new LuaError(tr("Nicht gefunden: ") + at);
                if (r.status() != 200) throw new LuaError(tr("Seite antwortet mit Fehler ") + r.status());
                int max = CrazyConfig.internetMaxKilobytes() * 1024;
                byte[] data = in.readNBytes(max + 1);
                if (data.length > max) throw new LuaError(tr("Datei ist zu groß, erlaubt sind KB: ") + max / 1024);
                return DirMount.decode(data);
            }
        }
        throw new LuaError(tr("Zu viele Weiterleitungen"));
    }

    /** Lädt ein Programm für das Fenster „Dateien“: task läuft danach auf dem Hintergrund-Thread (Text oder Fehler). */
    public static void download(Source s, java.util.function.BiConsumer<@Nullable String, @Nullable String> task) {
        java.util.function.Supplier<String> lang = de.marcel1853.crazypc.Lang.current();
        THREADS.submit(() -> de.marcel1853.crazypc.Lang.with(lang, () -> {
            try {
                task.accept(program(fetch(s.uri())), null);
            } catch (LuaError e) {
                task.accept(null, e.getMessage());
            }
        }));
    }

    /** Ganze Internetseiten statt Code abweisen (z. B. Anmelde- oder Fehlerseiten). */
    static String program(String text) {
        String start = text.stripLeading().toLowerCase(Locale.ROOT);
        if (start.startsWith("<!doctype") || start.startsWith("<html")) throw new LuaError(tr("Das ist eine Internetseite, kein Programm"));
        return text;
    }
}
