package de.marcel1853.crazypc.web;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.config.WebConfig;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaState;
import de.marcel1853.crazypc.lua.LuaTable;
import org.jspecify.annotations.Nullable;

import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Grundfunktionen der Lua-API {@code web}; die bequemen Funktionen darüber stehen in rom/apis/web.lua. Regeln: {@link WebRules}. */
public final class WebApi {
    private WebApi() {
    }

    private static final int DEFAULT_SECONDS = 15, MAX_SECONDS = 30;

    /** Wie {@link LuaFunction.Body}, Fehler werden zu nil und dem Grund. */
    private static void soft(LuaTable t, String name, @Nullable Object fail, LuaFunction.Body body) {
        t.put(name, LuaFunction.of(name, (s, a) -> {
            try {
                return body.call(s, a);
            } catch (Refused e) {
                return ret(fail, e.getMessage());
            }
        }));
    }

    /** Abgelehnt oder fehlgeschlagen; falsche Argumente bleiben echte Fehler. */
    private static final class Refused extends RuntimeException {
        Refused(LuaError e) {
            super(e.getMessage(), null, false, false);
        }
    }

    private interface Try<T> {
        T get();
    }

    private static <T> T ask(Try<T> t) {
        try {
            return t.get();
        } catch (LuaError e) {
            throw new Refused(e);
        }
    }

    public static LuaTable create(Computer c) {
        LuaTable api = new LuaTable();
        soft(api, "allowed", false, (s, a) -> {
            String address = optString(a, 0, "allowed", null);
            ask(() -> {
                WebRules.check(c);
                return address == null ? null : WebRules.address(address, address.toLowerCase(Locale.ROOT).startsWith("wss:") ? "wss" : "https");
            });
            return ret(true);
        });
        // Name des Spielers ohne Erlaubnis, der gerade tippt: Das Programm „web“ ruft für ihn nichts ab
        api.put("guest", LuaFunction.of("guest", (s, a) -> ret(c.trust.guest() == null ? null : c.trust.guest().name())));
        api.put("left", LuaFunction.of("left", (s, a) -> ret((double) WebRules.left(c), (double) WebConfig.perMinute())));
        api.put("encode", LuaFunction.of("encode", (s, a) -> ret(URLEncoder.encode(checkString(a, 0, "encode"), StandardCharsets.UTF_8).replace("+", "%20"))));
        soft(api, "start", null, (s, a) -> start(c, s, a));
        soft(api, "take", null, (s, a) -> {
            int id = checkInt(a, 0, "take");
            boolean binary = optBoolean(a, 1, false);
            WebSession.Result r = ask(() -> WebSession.of(c).take(id));
            if (r == null) return ret(false);
            if (r.answer() == null) return ret(null, r.error());
            return ret(answer(s, r.answer(), binary));
        });
        soft(api, "connect", null, (s, a) -> {
            String address = checkString(a, 0, "connect");
            Map<String, String> headers = headers(a.length > 1 && a[1] instanceof LuaTable t ? t : new LuaTable());
            return ret((double) ask(() -> {
                WebCall.checkHeaders(headers);
                return WebSession.of(c).connect(WebRules.address(address, "wss"), headers);
            }));
        });
        soft(api, "transmit", null, (s, a) -> {
            int id = checkInt(a, 0, "transmit");
            boolean binary = optBoolean(a, 2, false);
            byte[] data = checkString(a, 1, "transmit").getBytes(charset(binary));
            return ret(ask(() -> {
                WebSession.of(c).link(id).send(data, binary);
                return true;
            }));
        });
        soft(api, "poll", null, (s, a) -> {
            int id = checkInt(a, 0, "poll");
            WebLink l = ask(() -> WebSession.of(c).link(id));
            WebLink.Message m = l.poll();
            if (m != null) {
                s.checkStringLength(m.text().length());
                return ret(m.text(), m.binary());
            }
            return l.finished() ? ret(null, l.reason()) : ret(false);
        });
        soft(api, "state", null, (s, a) -> {
            int id = checkInt(a, 0, "state");
            WebLink l = ask(() -> WebSession.of(c).link(id));
            return l.isOpen() ? ret("open") : l.isClosed() ? ret("closed", l.reason()) : ret("wait");
        });
        soft(api, "hangup", null, (s, a) -> {
            int id = checkInt(a, 0, "hangup");
            ask(() -> {
                WebSession.of(c).link(id).close(tr("Aufgelegt"));
                return true;
            });
            return ret(true);
        });
        return api;
    }

    private static Charset charset(boolean binary) {
        return binary ? StandardCharsets.ISO_8859_1 : StandardCharsets.UTF_8;
    }

    private static Object[] start(Computer c, LuaState s, Object[] a) {
        String address = checkString(a, 0, "start");
        LuaTable o = a.length > 1 && a[1] instanceof LuaTable t ? t : new LuaTable();
        boolean binary = Boolean.TRUE.equals(o.get("binary"));
        String data = o.get("data") instanceof String d ? d : "", method = o.get("method") instanceof String m ? m.toUpperCase(Locale.ROOT) : data.isEmpty() ? "GET" : "POST";
        if (!WebCall.METHODS.contains(method)) throw new LuaError(tr("Diese Methode gibt es nicht: ") + method);
        byte[] body = data.getBytes(charset(binary));
        int seconds = o.get("timeout") instanceof Double n ? (int) Math.clamp(n, 1, MAX_SECONDS) : DEFAULT_SECONDS;
        Map<String, String> headers = headers(o.get("headers") instanceof LuaTable t ? t : new LuaTable());
        int id = ask(() -> {
            WebCall.checkHeaders(headers);
            if (body.length > WebConfig.uploadBytes()) throw new LuaError(tr("So viel darf eine Anfrage nicht mitschicken, erlaubt sind KB: ") + WebConfig.uploadBytes() / 1024);
            return WebSession.of(c).start(new WebCall.Ask(WebRules.address(address, "https"), method, headers, body, seconds), s.maxStringLength);
        });
        return ret((double) id);
    }

    private static Map<String, String> headers(LuaTable t) {
        Map<String, String> out = new LinkedHashMap<>();
        for (Object[] e = t.next(null); e != null && e[0] != null; e = t.next(e[0])) {
            if (!(e[0] instanceof String k) || e[1] instanceof LuaTable) throw new LuaError(tr("Kopffelder brauchen Namen und Text"));
            out.put(k, de.marcel1853.crazypc.lua.Lua.tostringRaw(e[1]));
        }
        return out;
    }

    private static LuaTable answer(LuaState s, WebCall.Answer r, boolean binary) {
        LuaTable t = new LuaTable(), h = new LuaTable();
        r.headers().forEach(h::put);
        String text = new String(r.data(), charset(binary));
        s.checkStringLength(text.length());
        t.put("ok", r.code() >= 200 && r.code() < 300);
        t.put("code", (double) r.code());
        t.put("text", text);
        t.put("headers", h);
        t.put("address", r.uri().toString());
        return t;
    }
}
