package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.MonitorBlock;
import de.marcel1853.crazypc.block.MonitorBlockEntity;
import de.marcel1853.crazypc.block.MonitorTouch;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.computer.Pointer;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.music.PcmSources;
import de.marcel1853.crazypc.music.Tone;
import it.unimi.dsi.fastutil.floats.FloatConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;

/** Maus und Touch mit Pixelangabe, die Lua-Bausteine ui und die Klangregler. */
final class UiTests {
    private UiTests() {
    }

    /** Antippen, Ziehen, Loslassen und Scrollen auf einem Wandmonitor kommen mit Pixel und Spielername in Lua an. */
    static void touch(GameTestHelper h) {
        BlockPos pc = new BlockPos(3, 1, 3), mon = pc.above();
        ComputerBlockEntity be = TestRig.computer(h, pc, 9791);
        be.getParts().setItem(6, TestRig.part(PartKind.GPU_2));
        TestRig.power(h, pc);
        h.setBlock(mon, ModBlocks.ADVANCED_MONITOR.get().defaultBlockState().setValue(MonitorBlock.FACING, Direction.SOUTH));
        TestRig.script(h, 9791, """
                for i = 1, 40 do if peripheral.getType("top") == "monitor" then break end sleep(0.1) end
                gpu.bind("top")
                gpu.clear(colors.black)
                os.setComputerLabel("bereit")
                local function warte(name)
                  local t = os.startTimer(8)
                  while true do
                    local e = table.pack(os.pullEvent())
                    if e[1] == name then return e end
                    assert(not (e[1] == "timer" and e[2] == t), name .. " fehlt")
                  end
                end
                local w, h = gpu.getResolution()
                local x0
                check("tippen", function()
                  local e = warte("monitor_touch")
                  assert(e[2] == "top" and e[3] == 8 and e[4] == 5, e[3] .. "/" .. e[4])
                  assert(math.abs(e[5] - w / 2) <= 2 and math.abs(e[6] - h / 2) <= 5, e[5] .. "/" .. e[6] .. " von " .. w .. "/" .. h)
                  assert(type(e[7]) == "string" and #e[7] > 0, "kein Spieler")
                  x0 = e[5]
                end)
                check("ziehen", function() local e = warte("monitor_drag") assert(e[5] > x0 + 5, e[5]) end)
                check("loslassen", function() assert(warte("monitor_up")[2] == "top") end)
                check("scrollen", function() local e = warte("monitor_scroll") assert(e[2] == "top" and e[3] == 1 and e[4] == 8) end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        boolean[] done = new boolean[1];
        h.onEachTick(() -> {
            if (done[0] || !"bereit".equals(be.getComputer().host.getLabel())) return;
            done[0] = true;
            Player p = h.makeMockPlayer(GameType.CREATIVE);
            BlockPos at = h.absolutePos(mon);
            p.setPos(at.getX() + 0.5, at.getY() - 1, at.getZ() + 2.5);
            MonitorBlockEntity m = de.marcel1853.crazypc.gametest.PortTests.be(h, mon, MonitorBlockEntity.class);
            Vec3 mid = new Vec3(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 1);
            MonitorTouch.touch(m, mid, p);
            MonitorTouch.touch(m, mid, p);   // Wiederholung beim Halten: kein zweites Antippen
            MonitorTouch.input(h.getLevel(), p, at, mid.add(0.25, 0, 0), MonitorTouch.DRAG, 0);
            MonitorTouch.input(h.getLevel(), p, at, mid, MonitorTouch.UP, 0);
            MonitorTouch.input(h.getLevel(), p, at, mid, MonitorTouch.SCROLL, 3);
        });
        TestRig.succeedWhenScriptPassed(h, 9791, be);
    }

    /** Alle Bausteine über künstliche Mausereignisse bedienen. */
    static void teile(GameTestHelper h) {
        Object[] ev = Pointer.event("mouse_click", 3.5, 99, new Terminal(10, 5, true), "Test", 1.0);
        h.assertTrue(Arrays.equals(ev, new Object[]{"mouse_click", 1.0, 4.0, 5.0, null, null, "Test"}), Arrays.toString(ev));
        BlockPos pc = new BlockPos(3, 1, 3);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9792);
        be.getParts().setItem(6, TestRig.part(PartKind.GPU_2));
        TestRig.power(h, pc);
        TestRig.script(h, 9792, """
                local ui = require("ui")
                local app = ui.new()
                local cw, ch = gpu.getCellSize()
                local log = {}
                local function maus(name, x, y, px, py) app:event(name, 1, x, y, px, py, "Test") end
                local function klick(x, y) maus("mouse_click", x, y) maus("mouse_up", x, y) app:draw() end
                check("Knopf", function()
                  app:button{x = 2, y = 2, w = 8, h = 3, text = "Los", onClick = function(_, wer) log.knopf = wer end}
                  app:draw()
                  klick(4, 3)
                  assert(log.knopf == "Test")
                  log.knopf = nil
                  maus("mouse_click", 4, 3) maus("mouse_drag", 40, 20) maus("mouse_up", 40, 20)
                  assert(not log.knopf, "löst auch außerhalb aus")
                end)
                check("Schalter", function()
                  local s = app:switch{x = 2, y = 6, text = "Licht", onChange = function(_, v) log.licht = v end}
                  klick(3, 6)
                  assert(log.licht == true and s.value)
                  klick(3, 6)
                  assert(log.licht == false)
                end)
                check("Schieber", function()
                  local s = app:slider{x = 2, y = 8, w = 20, step = 1}
                  maus("mouse_click", 2, 8)
                  maus("mouse_drag", 60, 8)
                  assert(s.value == 100, s.value)
                  maus("mouse_drag", 12, 8, 11 * cw, 8 * ch)
                  assert(math.abs(s.value - 50) <= 3, s.value)
                  maus("mouse_up", 12, 8)
                  app:event("mouse_scroll", -1, 5, 8, nil, nil, "Test")
                  assert(s.value > 53, "Mausrad " .. s.value)
                  local v = app:slider{x = 60, y = 2, vertical = true, h = 8}
                  klick(60, 2)
                  assert(v.value == 100 or v.value > 90, "senkrecht " .. v.value)
                end)
                check("Drehregler", function()
                  local k = app:knob{x = 30, y = 2, w = 9, h = 5, text = "Bass"}
                  maus("mouse_click", 34, 2)
                  assert(math.abs(k.value - 50) <= 4, "oben " .. k.value)
                  maus("mouse_drag", 38, 4)
                  assert(k.value > 75, "rechts " .. k.value)
                  maus("mouse_up", 38, 4)
                end)
                check("Liste", function()
                  local items = {}
                  for i = 1, 20 do items[i] = "Lied " .. i end
                  local l = app:list{x = 2, y = 10, w = 20, h = 5, items = items, onSelect = function(_, n, t) log.lied = t end}
                  klick(4, 12)
                  assert(log.lied == "Lied 3" and l.selected == 3, tostring(log.lied))
                  maus("mouse_click", 4, 14) maus("mouse_drag", 4, 11) maus("mouse_up", 4, 11)
                  assert(l.first == 4 and l.selected == 3, "ziehen " .. l.first)
                  l:scrollTo(99)
                  assert(l.first == 16)
                end)
                check("Eingabe", function()
                  local i = app:input{x = 30, y = 9, w = 12, onEnter = function(_, t) log.text = t end}
                  klick(31, 9)
                  for c in ("Hey!"):gmatch(".") do app:event("char", c) end
                  app:event("key", keys.backspace) app:event("key", keys.enter)
                  assert(log.text == "Hey", tostring(log.text))
                end)
                check("Fenster", function()
                  local win = app:window{x = 1, y = 1, w = 20, h = 8, title = "Test", onClose = function() log.zu = true end}
                  win:button{x = 2, y = 2, text = "Drin", onClick = function() log.drin = true end}
                  log.knopf = nil
                  klick(4, 3)
                  assert(log.drin and not log.knopf, "Klick geht durchs Fenster")
                  maus("mouse_click", 5, 1) maus("mouse_drag", 15, 11) maus("mouse_up", 15, 11)
                  assert(win.wx == 11 and win.wy == 11, win.wx .. "/" .. win.wy)
                  app:draw()
                  klick(29, 11)
                  assert(log.zu and #app.windows == 0)
                end)
                check("Schleife", function()
                  app:every(0.1, function() app:stop() end)
                  app:run()
                end)
                check("Regler", function()
                  music.setVolume(30) music.setBass(250) music.setTreble(-5)
                  sleep(0.1)
                  assert(music.getVolume() == 30 and music.getBass() == 100 and music.getTreble() == 0)
                end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, 9792, be);
    }

    /** Klangregler: neutral ändert nichts, Bass hebt 60 Hz, Höhen dämpfen 8 kHz, Lautstärke wirkt, nichts übersteuert. */
    static void klang(GameTestHelper h) {
        Tone t = new Tone();
        double low = level(t, 60, 0.2), high = level(t, 8000, 0.2);
        h.assertTrue(Math.abs(low - 0.2) < 0.01 && Math.abs(high - 0.2) < 0.01, "neutral: " + low + " " + high);
        t.bass = 100;
        t.treble = 0;
        double low2 = level(t, 60, 0.2), mid2 = level(t, 1000, 0.2), high2 = level(t, 8000, 0.2);
        h.assertTrue(low2 > 1.8 * mid2 && high2 < 0.6 * mid2, "Bass 100, Höhen 0: " + low2 + " " + mid2 + " " + high2);
        t.sub = 3;
        h.assertTrue(level(t, 60, 0.2) > 1.2 * low2, "Subwoofer: " + level(t, 60, 0.2));
        // Volle Lautstärke, alles aufgedreht: leiser geregelt, aber noch ein sauberer Sinus (Spitze zu Mittelwert = Wurzel 2)
        double peak = level(t, 60, 1), rms = rms(t, 60, 1);
        h.assertTrue(peak < 0.9 && Math.abs(peak / rms - Math.sqrt(2)) < 0.02, "übersteuert: " + peak + " / " + rms);
        t.reset();
        t.volume = 50;
        h.assertTrue(Math.abs(level(t, 440, 0.2) - 0.05) < 0.005, "halbe Lautstärke: " + level(t, 440, 0.2));
        t.bass = 77;
        Tone c = Tone.of(t.pack());
        h.assertTrue(c.volume == 50 && c.bass == 77 && c.treble == 50 && c.sub == 0 && Tone.of(3 << 21).sub == 3, "gepackt");
        h.succeed();
    }

    private static double level(Tone tone, double hz, double loud) {
        return measure(tone, hz, loud)[0];
    }

    private static double rms(Tone tone, double hz, double loud) {
        return measure(tone, hz, loud)[1];
    }

    /** Spitze und Mittelwert eines Sinustons nach dem Einschwingen. */
    private static double[] measure(Tone tone, double hz, double loud) {
        PcmSources.Source src = new PcmSources.Source() {
            private int i;

            public int channels() { return 1; }

            public float rate() { return 44100; }

            public boolean next(FloatConsumer out) {
                for (int k = 0; k < 4410; k++) out.accept((float) (loud * Math.sin(2 * Math.PI * hz * i++ / 44100)));
                return i < 44100;
            }

            public void close() { }
        };
        double[] max = {0}, sum = {0};
        int[] n = {0};
        try {
            PcmSources.Source s = tone.apply(src, true);
            boolean more = true;
            while (more) more = s.next(v -> { if (n[0]++ < 22050) return; max[0] = Math.max(max[0], Math.abs(v)); sum[0] += v * v; });
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return new double[]{max[0], Math.sqrt(sum[0] / (n[0] - 22050))};
    }
}
