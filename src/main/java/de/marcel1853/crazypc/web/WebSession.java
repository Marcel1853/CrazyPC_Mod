package de.marcel1853.crazypc.web;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.config.WebConfig;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaKilled;
import de.marcel1853.crazypc.security.PlayerRef;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;

/** Laufende Anfragen, fertige Antworten und Dauerverbindungen eines eingeschalteten Computers. Geht er aus, endet alles. */
public final class WebSession {
    private static final int RUNNING = 4, KEPT = 8;
    private static final Map<Computer, WebSession> ALL = new ConcurrentHashMap<>();
    /** Gleichzeitige Anfragen und Verbindungen auf dem ganzen Server. */
    private static final Semaphore SLOTS = new Semaphore(16), LINKS = new Semaphore(64);
    private static final Set<String> LOGGED = ConcurrentHashMap.newKeySet();

    /** Ergebnis einer Anfrage: Antwort oder Fehlertext. */
    record Result(WebCall.@Nullable Answer answer, @Nullable String error) {
    }

    private final Computer computer;
    private final Map<Integer, Thread> running = new ConcurrentHashMap<>();
    private final Map<Integer, Result> done = new LinkedHashMap<>();
    private final Map<Integer, WebLink> links = new ConcurrentHashMap<>();
    private int lastId;
    private volatile boolean ended;

    private WebSession(Computer c) {
        computer = c;
    }

    static WebSession of(Computer c) {
        WebSession s = ALL.computeIfAbsent(c, WebSession::new);
        if (c.lua() != null) return s;
        end(c);   // gerade ausgeschaltet
        throw new LuaKilled();
    }

    /** Der Computer geht aus. */
    public static void end(Computer c) {
        WebSession s = ALL.remove(c);
        if (s != null) s.drop();
    }

    /** Fremder Code läuft: Er soll auch an offene Verbindungen und Antworten nicht herankommen. */
    static void revoked(Computer c) {
        WebSession s = ALL.get(c);
        if (s != null && WebRules.refusal(c) != null) s.clear();
    }

    private void drop() {
        ended = true;
        clear();
    }

    private void clear() {
        running.values().forEach(Thread::interrupt);
        links.values().forEach(l -> l.close(tr("Die Erlaubnis ist weg")));
        links.clear();
        synchronized (done) {
            done.clear();
        }
    }

    // ------------------------------------------------------------------ Anfragen

    int start(WebCall.Ask ask, int maxBytes) {
        WebRules.check(computer);
        if (running.size() >= RUNNING) throw new LuaError(tr("Dieser Computer wartet schon auf so viele Antworten: ") + RUNNING);
        WebRules.count(computer);
        if (!SLOTS.tryAcquire()) throw new LuaError(tr("Gerade laden zu viele Computer etwas herunter, versuche es gleich noch einmal"));
        computer.trust.used();
        log(ask.method(), ask.uri());
        int id = ++lastId, max = Math.min(maxBytes, CrazyConfig.internetMaxKilobytes() * 1024);
        Supplier<String> lang = Lang.current();
        Thread t = Thread.ofVirtual().name("crazypc-web-" + computer.getId()).unstarted(() -> {
            try {
                Lang.with(lang, () -> finish(id, load(ask, max)));
            } finally {
                running.remove(id);
                SLOTS.release();
            }
        });
        running.put(id, t);
        t.start();
        // Auch wer seine Antwort nur tröpfchenweise schickt, bekommt nicht mehr Zeit
        Thread.startVirtualThread(() -> {
            try {
                if (!t.join(Duration.ofSeconds(ask.seconds()))) t.interrupt();
            } catch (InterruptedException ignored) {
                t.interrupt();
            }
        });
        return id;
    }

    private static Result load(WebCall.Ask ask, int max) {
        try {
            return new Result(WebCall.run(ask, max), null);
        } catch (LuaError e) {
            return new Result(null, e.getMessage());
        } catch (InterruptedException | java.io.InterruptedIOException | java.net.http.HttpTimeoutException e) {
            return new Result(null, tr("Seite antwortet nicht: ") + ask.uri().getHost());
        } catch (IOException | RuntimeException e) {
            return new Result(null, tr("Seite nicht erreichbar: ") + ask.uri().getHost());
        }
    }

    private void finish(int id, Result r) {
        if (ended) return;
        synchronized (done) {
            done.put(id, r);
            Iterator<Integer> old = done.keySet().iterator();
            while (done.size() > KEPT && old.hasNext()) {   // nie abgeholte Antworten belegen sonst Speicher
                old.next();
                old.remove();
            }
        }
        running.remove(id);   // erst jetzt: Sonst wäre die Antwort kurz weder unterwegs noch da
        computer.queueEvent("web_answer", (double) id, r.answer() != null);
    }

    /** Fertiges Ergebnis abholen; null, solange sie noch läuft. */
    @Nullable Result take(int id) {
        WebRules.check(computer);
        boolean onItsWay = running.containsKey(id);
        synchronized (done) {
            Result r = done.remove(id);
            if (r != null) return r;
        }
        return onItsWay ? null : new Result(null, tr("Diese Antwort gibt es nicht mehr"));
    }

    // ------------------------------------------------------------------ Dauerverbindungen

    int connect(URI uri, Map<String, String> headers) {
        WebRules.check(computer);
        links.values().removeIf(WebLink::finished);
        if (links.size() >= WebConfig.connections()) throw new LuaError(tr("Mehr Dauerverbindungen darf ein Computer hier nicht haben: ") + WebConfig.connections());
        WebRules.count(computer);
        if (!LINKS.tryAcquire()) throw new LuaError(tr("Auf diesem Server sind zu viele Dauerverbindungen offen"));
        computer.trust.used();
        log("WSS", uri);
        int id = ++lastId;
        WebLink l = new WebLink(computer, id, LINKS::release);
        links.put(id, l);
        l.open(uri, headers);
        return id;
    }

    WebLink link(int id) {
        WebRules.check(computer);
        WebLink l = links.get(id);
        if (l == null) throw new LuaError(tr("Diese Verbindung gibt es nicht mehr"));
        return l;
    }

    /** Nur die Seite, nie die ganze Adresse: Darin stehen oft Schlüssel. Jede Seite einmal je Spieler und Computer. */
    private void log(String method, URI uri) {
        if (!WebConfig.log()) return;
        PlayerRef u = computer.trust.owner();
        String line = (u.isNone() ? "?" : u.name()) + ", Computer " + computer.getId() + ": " + method + " " + uri.getHost();
        if (LOGGED.size() > 5_000) LOGGED.clear();
        if (LOGGED.add(line)) CrazyPC.LOGGER.info("CrazyPC Internet: {}", line);
    }
}
