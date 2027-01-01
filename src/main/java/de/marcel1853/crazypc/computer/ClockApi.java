package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.lua.Args.checkInt;
import static de.marcel1853.crazypc.lua.Args.checkNumber;
import static de.marcel1853.crazypc.lua.Args.optNumber;
import static de.marcel1853.crazypc.lua.Args.optString;
import static de.marcel1853.crazypc.lua.Args.ret;

import de.marcel1853.crazypc.lua.Lua;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.IsoFields;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;

/** Echtes Datum ({@code os.date}) und Wecker nach Minecraft-Uhrzeit ({@code os.setAlarm}). */
public final class ClockApi {
    private ClockApi() {
    }

    private static final int MAX_FORMAT = 1024;
    private static final long DAY = 24000;

    static void install(LuaTable os, Computer c) {
        Apis.reg(os, "date", (s, a) -> {
            String format = optString(a, 0, "date", "%c");
            double at = optNumber(a, 1, "date", System.currentTimeMillis() / 1000.0);
            return ret(date(format, at, ZoneId.systemDefault()));
        });
        Apis.reg(os, "setAlarm", (s, a) -> {
            double time = checkNumber(a, 0, "setAlarm");
            if (!(time >= 0 && time < 24)) throw new LuaError("bad argument #1 to 'setAlarm' (number out of range)");
            return ret((double) c.alarms.set(time));
        });
        Apis.reg(os, "cancelAlarm", (s, a) -> {
            c.alarms.cancel(checkInt(a, 0, "cancelAlarm"));
            return Lua.NONE;
        });
    }

    /** Wie in Lua: „!“ vorn = UTC, „*t“ = Tabelle, sonst Text mit Platzhaltern. */
    public static Object date(String format, double seconds, ZoneId zone) {
        String f = format;
        if (f.startsWith("!")) {
            f = f.substring(1);
            zone = ZoneOffset.UTC;
        }
        if (f.length() > MAX_FORMAT) throw new LuaError("bad argument #1 to 'date' (format too long)");
        ZonedDateTime t;
        try {
            t = Instant.ofEpochSecond((long) Math.floor(seconds)).atZone(zone);
        } catch (DateTimeException e) {
            throw new LuaError("bad argument #2 to 'date' (time out of range)");
        }
        return f.startsWith("*t") ? table(t) : text(f, t);
    }

    /** Gegenstück zu date("*t"): Sekunden zu einer Tabelle mit year, month, day und wahlweise hour, min, sec. */
    static double seconds(LuaTable t, ZoneId zone) {
        try {
            return java.time.LocalDateTime.of(field(t, "year", null), 1, 1, 0, 0)
                    .plusMonths(field(t, "month", null) - 1).plusDays(field(t, "day", null) - 1)
                    .plusHours(field(t, "hour", 12)).plusMinutes(field(t, "min", 0)).plusSeconds(field(t, "sec", 0))
                    .atZone(zone).toEpochSecond();
        } catch (DateTimeException | ArithmeticException e) {
            throw new LuaError("time result cannot be represented");
        }
    }

    private static int field(LuaTable t, String name, Integer def) {
        Double v = Lua.toNumber(t.get(name));
        if (v == null && def == null) throw new LuaError("field '" + name + "' missing in date table");
        return v == null ? def : (int) Math.floor(v);
    }

    private static LuaTable table(ZonedDateTime t) {
        LuaTable r = new LuaTable();
        r.put("year", (double) t.getYear());
        r.put("month", (double) t.getMonthValue());
        r.put("day", (double) t.getDayOfMonth());
        r.put("hour", (double) t.getHour());
        r.put("min", (double) t.getMinute());
        r.put("sec", (double) t.getSecond());
        r.put("wday", (double) (t.getDayOfWeek().getValue() % 7 + 1));   // Sonntag = 1
        r.put("yday", (double) t.getDayOfYear());
        r.put("isdst", t.getZone().getRules().isDaylightSavings(t.toInstant()));
        return r;
    }

    private static String text(String f, ZonedDateTime t) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < f.length(); i++) {
            char ch = f.charAt(i);
            if (ch != '%') out.append(ch);
            else out.append(part(++i < f.length() ? f.charAt(i) : ' ', t));
        }
        return out.toString();
    }

    private static String part(char k, ZonedDateTime t) {
        int year = t.getYear(), sunday = t.getDayOfWeek().getValue() % 7, monday = t.getDayOfWeek().getValue() - 1, yday = t.getDayOfYear() - 1;
        return switch (k) {
            case 'a' -> java(t, "EEE");
            case 'A' -> java(t, "EEEE");
            case 'b', 'h' -> java(t, "MMM");
            case 'B' -> java(t, "MMMM");
            case 'c' -> text("%a %b %e %H:%M:%S %Y", t);
            case 'C' -> two(Math.floorDiv(year, 100));
            case 'd' -> two(t.getDayOfMonth());
            case 'D', 'x' -> text("%m/%d/%y", t);
            case 'e' -> String.format(Locale.ROOT, "%2d", t.getDayOfMonth());
            case 'F' -> text("%Y-%m-%d", t);
            case 'g' -> two(Math.floorMod(t.get(IsoFields.WEEK_BASED_YEAR), 100));
            case 'G' -> String.valueOf(t.get(IsoFields.WEEK_BASED_YEAR));
            case 'H' -> two(t.getHour());
            case 'I' -> two((t.getHour() + 11) % 12 + 1);
            case 'j' -> String.format(Locale.ROOT, "%03d", yday + 1);
            case 'm' -> two(t.getMonthValue());
            case 'M' -> two(t.getMinute());
            case 'n' -> "\n";
            case 'p' -> t.getHour() < 12 ? "AM" : "PM";
            case 'r' -> text("%I:%M:%S %p", t);
            case 'R' -> text("%H:%M", t);
            case 's' -> String.valueOf(t.toEpochSecond());
            case 'S' -> two(t.getSecond());
            case 't' -> "\t";
            case 'T', 'X' -> text("%H:%M:%S", t);
            case 'u' -> String.valueOf(monday + 1);
            case 'U' -> two((yday + 7 - sunday) / 7);
            case 'V' -> two(t.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
            case 'w' -> String.valueOf(sunday);
            case 'W' -> two((yday + 7 - monday) / 7);
            case 'y' -> two(Math.floorMod(year, 100));
            case 'Y' -> String.valueOf(year);
            case 'z' -> java(t, "xx");
            case 'Z' -> java(t, "zzz");
            case '%' -> "%";
            default -> throw new LuaError("bad argument #1 to 'date' (invalid conversion specifier '%" + k + "')");
        };
    }

    private static String java(ZonedDateTime t, String pattern) {
        return DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH).format(t);
    }

    private static String two(int n) {
        return String.format(Locale.ROOT, "%02d", n);
    }

    /** Gestellte Wecker eines Computers; das Ziel wird erst im nächsten Tick berechnet, dann stimmt die Uhrzeit sicher. */
    public static final class Alarms {
        private static final class Alarm {
            final double time;
            long target = -1;

            Alarm(double time) {
                this.time = time;
            }
        }

        private final Map<Integer, Alarm> map = new ConcurrentHashMap<>();
        private final AtomicInteger next = new AtomicInteger(1);

        public int set(double time) {
            int id = next.getAndIncrement();
            map.put(id, new Alarm(time));
            return id;
        }

        public void cancel(int id) {
            map.remove(id);
        }

        void clear() {
            map.clear();
        }

        /** dayTime = Weltzeit in Ticks (0 = 6 Uhr); Springen der Zeit (Schlafen, /time) wird mitgemacht. */
        public void tick(long dayTime, IntConsumer ring) {
            if (map.isEmpty()) return;
            long now = dayTime + 6000;
            map.forEach((id, a) -> {
                if (a.target < 0 || a.target - now > DAY) {
                    a.target = Math.floorDiv(now, DAY) * DAY + Math.round(a.time * 1000);
                    if (a.target <= now) a.target += DAY;
                } else if (now >= a.target && map.remove(id, a)) {
                    ring.accept(id);
                }
            });
        }
    }
}
