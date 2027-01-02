package de.marcel1853.crazypc.web;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.config.WebConfig;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.security.PlayerRef;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Wer ins Internet darf, wohin und wie oft. Jede Anfrage, jede Weiterleitung und jede Nachricht geht hier durch. */
public final class WebRules {
    private WebRules() {
    }

    /** Ein Name wie beispiel.de; reine Zahlenadressen, Namen ohne Punkt und ein Punkt am Ende fallen durch. */
    private static final Pattern HOST = Pattern.compile("(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z][a-z0-9-]*[a-z0-9]");
    private static final int MAX_ADDRESS = 2_048;

    /** Warum dieser Computer gerade nicht darf, oder null. */
    static @Nullable String refusal(Computer c) {
        if (!CrazyConfig.internetEnabled()) return tr("Das Internet ist auf diesem Server abgeschaltet");
        if (!WebConfig.enabled()) return tr("Eigene Internet-Anfragen sind auf diesem Server abgeschaltet");
        if (!WebConfig.onlyListed()) return null;
        PlayerRef u = c.trust.owner(), f = c.trust.foreign();
        if (u.isNone()) return tr("Niemand hat diesen Computer gesetzt. Bau ihn ab und setze ihn neu");
        if (!allowed(c, u)) return u.name() + tr(" darf hier nicht ins Internet");
        return f == null ? null : tr("Bis zum Neustart gesperrt, hier lief ein Programm von ") + (f.isNone() ? "?" : f.name());
    }

    /** Darf dieser Spieler eigene Anfragen stellen? */
    static boolean allowed(Computer c, PlayerRef u) {
        return !WebConfig.onlyListed() || !u.isNone() && (WebConfig.listed(u.name()) || operator(c, u));
    }

    private static boolean operator(Computer c, PlayerRef u) {
        Level level = c.host.getLevel();
        MinecraftServer server = level == null ? null : level.getServer();
        if (server == null) return false;
        NameAndId id = new NameAndId(u.id(), u.name());
        return server.isSingleplayerOwner(id) || server.getPlayerList().isOp(id);
    }

    static void check(Computer c) {
        String why = refusal(c);
        if (why != null) throw new LuaError(why);
    }

    /** Prüft eine Adresse, ohne sie aufzurufen; scheme ist https oder wss. */
    public static URI address(String text, String scheme) {
        String a = text.strip();
        if (!a.contains("://")) a = scheme + "://" + a;
        if (a.length() > MAX_ADDRESS) throw new LuaError(tr("Die Adresse ist zu lang"));
        try {
            return address(URI.create(a.replace(" ", "%20")), scheme);
        } catch (IllegalArgumentException e) {
            throw new LuaError(tr("Keine gültige Adresse: ") + a);
        }
    }

    static URI address(URI u, String scheme) {
        if (!scheme.equalsIgnoreCase(u.getScheme())) throw new LuaError(tr("Die Adresse muss so anfangen: ") + scheme + "://");
        String host = u.getHost() == null ? "" : u.getHost().toLowerCase(Locale.ROOT);
        if (!HOST.matcher(host).matches() || u.getRawUserInfo() != null || u.getPort() != -1 && u.getPort() != 443) throw new LuaError(tr("Diese Adresse ist nicht erlaubt: ") + u);
        List<String> only = WebConfig.onlyHosts();
        if (covers(WebConfig.blockedHosts(), host) || !only.isEmpty() && !covers(only, host)) throw new LuaError(tr("Diese Seite ist auf diesem Server gesperrt: ") + host);
        return u;
    }

    /** beispiel.de gilt auch für www.beispiel.de. */
    private static boolean covers(List<String> list, String host) {
        for (String s : list) if (host.equals(s) || host.endsWith("." + s)) return true;
        return false;
    }

    // ------------------------------------------------------------------ Wie oft

    private static final Map<String, long[]> COUNTS = new HashMap<>();   // Beginn der Minute, Anfragen seitdem

    /** Gezählt wird je Spieler, sonst brächten mehr Computer mehr Anfragen. */
    private static String key(Computer c) {
        PlayerRef u = c.trust.owner();
        return u.isNone() ? "#" + c.getId() : u.id().toString();
    }

    private static long[] minute(Computer c, long now) {
        if (COUNTS.size() > 500) COUNTS.values().removeIf(m -> now - m[0] >= 60_000);
        long[] m = COUNTS.computeIfAbsent(key(c), k -> new long[]{now, 0});
        if (now - m[0] >= 60_000) {
            m[0] = now;
            m[1] = 0;
        }
        return m;
    }

    static int left(Computer c) {
        synchronized (COUNTS) {
            return (int) Math.max(0, WebConfig.perMinute() - minute(c, System.nanoTime() / 1_000_000)[1]);
        }
    }

    static void count(Computer c) {
        synchronized (COUNTS) {
            long[] m = minute(c, System.nanoTime() / 1_000_000);
            if (m[1] >= WebConfig.perMinute()) throw new LuaError(tr("Zu viele Anfragen, warte eine Minute. Erlaubt sind pro Minute: ") + WebConfig.perMinute());
            m[1]++;
        }
    }

    public static void forgetAll() {
        synchronized (COUNTS) {
            COUNTS.clear();
        }
    }
}
