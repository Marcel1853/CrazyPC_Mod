package de.marcel1853.crazypc.web;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.WebAccess;
import de.marcel1853.crazypc.lua.LuaError;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.net.URI;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

/** Eine Dauerverbindung (WebSocket). Ungelesene Nachrichten stauen sich bei der Gegenstelle, nicht im Speicher des Servers. */
public final class WebLink implements WebSocket.Listener {
    static final int MAX_MESSAGE = 64 * 1024, MAX_WAITING = 16, PER_SECOND = 20;

    public record Message(String text, boolean binary) {
    }

    /** Baut die Verbindung auf; in den Spieltests ausgetauscht. */
    public interface Dialer {
        CompletableFuture<WebSocket> dial(URI uri, Map<String, String> headers, WebSocket.Listener listener) throws IOException;
    }

    public static volatile Dialer dialer = WebLink::online;

    private final Computer computer;
    private final int id;
    private final Runnable release;
    private final Supplier<String> lang = Lang.current();
    private final ArrayDeque<Message> waiting = new ArrayDeque<>();
    private final StringBuilder part = new StringBuilder();
    private @Nullable WebSocket socket;
    private CompletableFuture<?> sending = CompletableFuture.completedFuture(null);
    private int unsent, sentNow;
    private long second;
    private boolean paused, closed;
    private String reason = "";

    WebLink(Computer computer, int id, Runnable release) {
        this.computer = computer;
        this.id = id;
        this.release = release;
    }

    private static CompletableFuture<WebSocket> online(URI uri, Map<String, String> headers, WebSocket.Listener l) throws IOException {
        WebAccess.requirePublic(uri.getHost());
        WebSocket.Builder b = WebCall.Client.HTTP.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(10));
        b.header("User-Agent", "Minecraft-Mod");
        WebCall.headers(b::header, headers);
        return b.buildAsync(uri, l);
    }

    void open(URI uri, Map<String, String> headers) {
        Thread.startVirtualThread(() -> Lang.with(lang, () -> {
            try {
                dialer.dial(uri, headers, this).whenComplete((ws, e) -> {
                    if (e != null) close(Lang.tr(lang.get(), "Seite nicht erreichbar: ") + uri.getHost());
                    else opened(ws);
                });
            } catch (LuaError e) {
                close(e.getMessage());
            } catch (IOException | RuntimeException e) {
                close(tr("Seite nicht erreichbar: ") + uri.getHost());
            }
        }));
    }

    private void opened(WebSocket ws) {
        synchronized (this) {
            if (closed) {   // inzwischen aufgelegt
                ws.abort();
                return;
            }
            socket = ws;
        }
        computer.queueEvent("web_open", (double) id);
    }

    synchronized boolean isOpen() {
        return socket != null && !closed;
    }

    synchronized boolean isClosed() {
        return closed;
    }

    /** Zu und alles gelesen. */
    synchronized boolean finished() {
        return closed && waiting.isEmpty();
    }

    synchronized String reason() {
        return closed ? reason : "";
    }

    void close(String why) {
        WebSocket ws;
        synchronized (this) {
            if (closed) return;
            closed = true;
            reason = why;
            ws = socket;
            part.setLength(0);
        }
        release.run();
        if (ws != null) ws.abort();
        computer.queueEvent("web_closed", (double) id, why);
    }

    // ------------------------------------------------------------------ Senden

    synchronized void send(byte[] data, boolean binary) {
        if (!isOpen()) throw new LuaError(tr("Die Verbindung ist zu"));
        if (data.length > MAX_MESSAGE) throw new LuaError(tr("Die Nachricht ist zu groß, erlaubt sind KB: ") + MAX_MESSAGE / 1024);
        long now = System.nanoTime() / 1_000_000_000L;
        if (now != second) {
            second = now;
            sentNow = 0;
        }
        if (++sentNow > PER_SECOND || unsent >= MAX_WAITING) throw new LuaError(tr("Zu viele Nachrichten, erlaubt sind pro Sekunde: ") + PER_SECOND);
        unsent++;
        WebSocket ws = socket;
        sending = sending.thenCompose(x -> binary ? ws.sendBinary(ByteBuffer.wrap(data), true) : ws.sendText(new String(data, StandardCharsets.UTF_8), true))
                .whenComplete((x, e) -> {
                    synchronized (this) {
                        unsent--;
                    }
                    if (e != null) close(Lang.tr(lang.get(), "Die Verbindung ist abgebrochen"));
                });
    }

    // ------------------------------------------------------------------ Empfangen

    /** Nächste Nachricht oder null. */
    synchronized @Nullable Message poll() {
        Message m = waiting.poll();
        if (paused && waiting.size() < MAX_WAITING / 2 && socket != null) {
            paused = false;
            socket.request(1);
        }
        return m;
    }

    private void add(WebSocket ws, CharSequence data, boolean last, boolean binary) {
        if (WebRules.refusal(computer) != null) {
            close(Lang.tr(lang.get(), "Die Erlaubnis ist weg"));
            return;
        }
        boolean big = false;
        synchronized (this) {
            if (closed) return;
            part.append(data);
            if (part.length() > MAX_MESSAGE) big = true;
            else if (last) {
                waiting.add(new Message(part.toString(), binary));
                part.setLength(0);
            }
            paused = waiting.size() >= MAX_WAITING;
            if (!big && !paused) ws.request(1);
        }
        if (big) close(Lang.tr(lang.get(), "Die Gegenstelle schickt zu große Nachrichten"));
        else if (last) computer.queueEvent("web_message", (double) id);
    }

    @Override
    public @Nullable CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
        add(ws, data, last, false);
        return null;
    }

    @Override
    public @Nullable CompletionStage<?> onBinary(WebSocket ws, ByteBuffer data, boolean last) {
        byte[] b = new byte[data.remaining()];
        data.get(b);
        add(ws, new String(b, StandardCharsets.ISO_8859_1), last, true);
        return null;
    }

    @Override
    public @Nullable CompletionStage<?> onClose(WebSocket ws, int code, String why) {
        close(why == null || why.isBlank() ? Lang.tr(lang.get(), "Die Gegenstelle hat aufgelegt") : why.length() > 200 ? why.substring(0, 200) : why);
        return null;
    }

    @Override
    public void onError(WebSocket ws, Throwable e) {
        close(Lang.tr(lang.get(), "Die Verbindung ist abgebrochen"));
    }
}
