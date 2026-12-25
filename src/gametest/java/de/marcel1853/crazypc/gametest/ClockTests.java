package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.computer.ClockApi;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** Spieltest: Datum, Wecker nach Uhrzeit und alte Bibliotheken, wie ComputerCraft-Programme sie benutzen. */
final class ClockTests {
    private ClockTests() {
    }

    static void uhr(GameTestHelper h) {
        ZoneId berlin = ZoneId.of("Europe/Berlin");
        double t = 1766617445;   // 24.12.2025 23:04:05 UTC, ein Mittwoch
        date(h, "!%F %R", t, berlin, "2025-12-24 23:04");
        date(h, "%d.%m.%Y %T", t, berlin, "25.12.2025 00:04:05");
        date(h, "!%c", t, berlin, "Wed Dec 24 23:04:05 2025");
        date(h, "!%I %p %j %y %U %W %V %w %u %%", t, berlin, "11 PM 358 25 51 51 52 3 3 %");
        date(h, "%z", t, berlin, "+0100");

        ClockApi.Alarms alarms = new ClockApi.Alarms();
        List<Integer> rang = new ArrayList<>();
        int noon = alarms.set(12), six = alarms.set(6), gone = alarms.set(7);
        alarms.cancel(gone);
        for (long now : new long[]{0, 5999}) alarms.tick(now, rang::add);   // 6 Uhr ist genau jetzt, also erst morgen
        h.assertTrue(rang.isEmpty(), "zu früh: " + rang);
        alarms.tick(6000, rang::add);
        h.assertTrue(rang.equals(List.of(noon)), "12 Uhr: " + rang);
        alarms.tick(24010, rang::add);   // über Nacht geschlafen
        h.assertTrue(rang.equals(List.of(noon, six)), "6 Uhr: " + rang);

        ComputerBlockEntity be = TestRig.computer(h, new BlockPos(2, 1, 2), 9873);
        TestRig.power(h, new BlockPos(2, 1, 2));
        TestRig.writeFile(h, 9873, "log.lua", """
                format = "%F %R"
                function zeile(text) return string.format("[%s]", os.date(format)) .. string.format("[%s]", nil) .. text end
                """);
        TestRig.script(h, 9873, """
                check("Bibliothek mit Datum", function()
                  assert(os.loadAPI("log.lua"))
                  local z = log.zeile("Hallo")
                  assert(z:match("^%[%d%d%d%d%-%d%d%-%d%d %d%d:%d%d%]%[nil%]Hallo$"), z)
                  os.unloadAPI("log") assert(log == nil, "noch da")
                end)
                check("Tabelle", function()
                  local d = os.date("!*t", 0)
                  assert(d.year == 1970 and d.month == 1 and d.day == 1 and d.hour == 0 and d.wday == 5 and d.yday == 1 and d.isdst == false)
                end)
                check("falsches Zeichen", function() assert(not pcall(os.date, "%Q")) assert(not pcall(os.date, "%")) end)
                check("Wecker", function()
                  assert(not pcall(os.setAlarm, 24)) assert(not pcall(os.setAlarm, 0/0))
                  os.cancelAlarm(os.setAlarm(5))
                  local id, ende = os.setAlarm((os.time() + 0.05) % 24), os.startTimer(15)
                  while true do
                    local ev, got = os.pullEvent()
                    if ev == "alarm" then assert(got == id) return end
                    assert(ev ~= "timer" or got ~= ende, "klingelt nicht")
                  end
                end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, 9873, be);
    }

    private static void date(GameTestHelper h, String format, double at, ZoneId zone, String want) {
        Object got = ClockApi.date(format, at, zone);
        h.assertTrue(want.equals(got), format + " → " + got + " statt " + want);
    }
}
