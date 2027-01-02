package de.marcel1853.crazypc.web;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.WebAccess;
import de.marcel1853.crazypc.lua.LuaError;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Eine Anfrage samt Weiterleitungen. Läuft auf einem Hintergrund-Thread und prüft jede Station neu. */
public final class WebCall {
    private WebCall() {
    }

    static final Set<String> METHODS = Set.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS");
    /** Regeln die Verbindung selbst; Host, Content-Length und ähnliche lehnt Java schon ab. */
    private static final Set<String> RESERVED = Set.of("host", "connection", "content-length", "transfer-encoding", "te", "trailer", "upgrade", "expect", "proxy-authorization", "proxy-connection");
    private static final int MAX_REDIRECTS = 3, MAX_HEADERS = 32, MAX_HEADER_TEXT = 8_192;

    /** Eine Anfrage; body ist leer, wenn nichts mitgeht. */
    public record Ask(URI uri, String method, Map<String, String> headers, byte[] body, int seconds) {
    }

    /** Eine einzelne Antwort ohne Weiterleitung. */
    public record Reply(int code, Map<String, List<String>> headers, InputStream body) {
    }

    record Answer(int code, Map<String, String> headers, byte[] data, URI uri) {
    }

    /** Die Leitung nach draußen; in den Spieltests ausgetauscht. */
    public interface Line {
        Reply send(Ask ask) throws IOException, InterruptedException;
    }

    public static volatile Line line = WebCall::online;

    static final class Client {
        static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
    }

    private static Reply online(Ask a) throws IOException, InterruptedException {
        WebAccess.requirePublic(a.uri().getHost());
        HttpRequest.Builder b = HttpRequest.newBuilder(a.uri()).timeout(Duration.ofSeconds(a.seconds()))
                .method(a.method(), a.body().length == 0 ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(a.body()));
        b.setHeader("User-Agent", "Minecraft-Mod");
        headers(b::setHeader, a.headers());
        HttpResponse<InputStream> r = Client.HTTP.send(b.build(), HttpResponse.BodyHandlers.ofInputStream());
        return new Reply(r.statusCode(), r.headers().map(), r.body());
    }

    /** Java lehnt Felder ab, die die Verbindung selbst regeln (Host, Content-Length …). */
    static void headers(java.util.function.BiConsumer<String, String> to, Map<String, String> headers) {
        headers.forEach((k, v) -> {
            try {
                to.accept(k, v);
            } catch (IllegalArgumentException e) {
                throw new LuaError(tr("Dieses Kopffeld ist nicht erlaubt: ") + k);
            }
        });
    }

    /** Kopffelder aus einem Programm: wenige, kurze und ohne Zeilenumbruch, sonst ließe sich eine zweite Anfrage unterschieben. */
    static void checkHeaders(Map<String, String> headers) {
        int sum = 0;
        for (Map.Entry<String, String> e : headers.entrySet()) {
            sum += e.getKey().length() + e.getValue().length();
            if (RESERVED.contains(e.getKey().toLowerCase(Locale.ROOT)) || !e.getKey().matches("[A-Za-z0-9!#$%&'*+.^_`|~-]+") || !e.getValue().matches("[ -~\\t\\u00A0-\\u00FF]*")) throw new LuaError(tr("Dieses Kopffeld ist nicht erlaubt: ") + e.getKey());
        }
        if (headers.size() > MAX_HEADERS || sum > MAX_HEADER_TEXT) throw new LuaError(tr("Zu viele Kopffelder"));
    }

    static Answer run(Ask first, int maxBytes) throws IOException, InterruptedException {
        Ask a = first;
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            Reply r = line.send(a);
            try (InputStream in = r.body()) {
                String to = r.headers().entrySet().stream().filter(e -> e.getKey().equalsIgnoreCase("location") && !e.getValue().isEmpty()).map(e -> e.getValue().getFirst()).findFirst().orElse(null);
                if (r.code() >= 300 && r.code() < 400 && to != null) {
                    a = follow(a, r.code(), to);
                    continue;
                }
                byte[] data = in.readNBytes(maxBytes + 1);
                if (data.length > maxBytes) throw new LuaError(tr("Die Antwort ist zu groß, erlaubt sind KB: ") + maxBytes / 1024);
                return new Answer(r.code(), flat(r.headers()), data, a.uri());
            }
        }
        throw new LuaError(tr("Zu viele Weiterleitungen"));
    }

    /** Auf einer fremden Seite haben Kopffelder (oft mit Passwort oder Schlüssel) und Daten nichts verloren. */
    private static Ask follow(Ask a, int code, String to) {
        URI next;
        try {
            next = WebRules.address(a.uri().resolve(to), "https");
        } catch (IllegalArgumentException e) {
            throw new LuaError(tr("Keine gültige Adresse: ") + to);
        }
        boolean same = next.getHost().equalsIgnoreCase(a.uri().getHost()), keep = code == 307 || code == 308;
        if (!same && keep && a.body().length > 0) throw new LuaError(tr("Die Seite leitet die Daten an eine andere Seite weiter: ") + next.getHost());
        String method = keep || a.method().equals("HEAD") ? a.method() : "GET";
        return new Ask(next, method, same ? a.headers() : Map.of(), keep ? a.body() : new byte[0], a.seconds());
    }

    private static Map<String, String> flat(Map<String, List<String>> headers) {
        Map<String, String> out = new LinkedHashMap<>();
        int sum = 0;
        for (Map.Entry<String, List<String>> e : headers.entrySet()) {
            String v = String.join(", ", e.getValue());
            sum += e.getKey().length() + v.length();
            if (sum > 2 * MAX_HEADER_TEXT) break;
            out.put(e.getKey().toLowerCase(Locale.ROOT), v);
        }
        return out;
    }
}
