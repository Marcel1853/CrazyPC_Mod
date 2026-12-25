package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.MonitorBlockEntity;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.computer.PixelBuffer;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.core.init.ModBlocks;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

/** Spieltests für die Grafikkarte: ohne GPU, Pixelgrafik, Palette, Monitore, Auslastung. */
final class GpuTests {
    private GpuTests() {
    }

    private static final BlockPos PC = new BlockPos(2, 1, 2);

    private static ComputerBlockEntity withGpu(GameTestHelper h, int drive, PartKind gpu) {
        ComputerBlockEntity be = TestRig.computer(h, PC, drive);
        if (gpu != null) be.getParts().setItem(ComputerBlockEntity.SLOT_GPU, TestRig.part(gpu));
        TestRig.power(h, PC);
        return be;
    }

    /** Lua-Hilfsfunktion: alle Monitorseiten. */
    private static final String MONITORS = """
            local function monitors()
              local out = {}
              for _, side in ipairs(peripheral.getNames()) do
                if peripheral.getType(side) == "monitor" then out[#out + 1] = side end
              end
              return out
            end
            """;

    /** Ohne Grafikkarte: Graustufen, keine Pixel, nur 1 Monitor. */
    static void ohneGpu(GameTestHelper h) {
        int drive = 9501;
        ComputerBlockEntity be = withGpu(h, drive, null);
        h.setBlock(PC.east(), ModBlocks.ADVANCED_MONITOR.get());
        h.setBlock(PC.west(), ModBlocks.ADVANCED_MONITOR.get());
        TestRig.script(h, drive, MONITORS + """
                check("Stufe 0", function() assert(gpu.getTier() == 0) end)
                check("Graustufen", function() assert(term.isColor() == false) end)
                check("Keine Pixel", function()
                  local ok, err = pcall(gpu.setPixel, 1, 1, colors.red)
                  assert(not ok and tostring(err):find("Keine Grafikkarte"), tostring(err))
                end)
                check("Nur 1 Monitor", function()
                  local m = monitors() assert(#m == 2, "Monitore: " .. #m)
                  peripheral.wrap(m[1]).write("ok")
                  local ok, err = pcall(peripheral.wrap(m[2]).write, "x")
                  assert(not ok and tostring(err):find("nur 1 Monitor"), tostring(err))
                end)
                check("Monitor grau", function() assert(peripheral.wrap(monitors()[1]).isColor() == false) end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, drive, be);
    }

    /** GPU 2: Auflösung, Zeichnen, Palette; Pixel kommen beim Client an (Übertragung). */
    static void zeichnen(GameTestHelper h) {
        int drive = 9502;
        ComputerBlockEntity be = withGpu(h, drive, PartKind.GPU_2);
        TestRig.script(h, drive, """
                check("Stufe 2", function() assert(gpu.getTier() == 2) assert(term.isColor()) end)
                check("Auflösung", function()
                  local w, hh = gpu.getResolution() local cw, ch = gpu.getCellSize()
                  assert(cw == 4 and ch == 6, cw .. "x" .. ch) assert(w == 280 and hh == 150, w .. "x" .. hh)
                end)
                check("Rechteck", function()
                  gpu.clear() gpu.fillRect(1, 1, 10, 5, colors.red)
                  assert(gpu.getPixel(1, 1) == colors.red) assert(gpu.getPixel(10, 5) == colors.red)
                  assert(gpu.getPixel(11, 5) == nil)
                end)
                check("Linie und Kreis", function()
                  gpu.drawLine(1, 20, 50, 20, colors.lime) assert(gpu.getPixel(25, 20) == colors.lime)
                  gpu.drawCircle(100, 50, 10, colors.blue, true) assert(gpu.getPixel(100, 50) == colors.blue)
                  gpu.drawCircle(150, 50, 10, colors.yellow) assert(gpu.getPixel(150, 50) == nil) assert(gpu.getPixel(160, 50) == colors.yellow)
                end)
                check("Bild", function() gpu.drawImage(200, 1, {"e e", " 0 "}) assert(gpu.getPixel(200, 1) == colors.red) assert(gpu.getPixel(201, 2) == colors.white) end)
                check("Palette", function()
                  gpu.setPaletteColor(colors.red, 10, 20, 30)
                  local r, g, b = gpu.getPaletteColor(colors.red) assert(r == 10 and g == 20 and b == 30)
                end)
                check("256 Farben erst ab Stufe 3", function() assert(not pcall(gpu.setPixel, 1, 1, gpu.color(100))) end)
                """);
        CrazyGameTests.bootLater(h, be);
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, drive, "ergebnis.txt");
            if (res == null || !res.contains("FERTIG") || res.contains("FEHLER")) {
                throw new net.minecraft.gametest.framework.GameTestAssertException(res == null ? "Kein Ergebnis: " + TestRig.screen(be.getComputer().terminal) : res);
            }
            // Übertragung wie zum Spieler: schreiben und in ein neues Terminal lesen
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            be.getComputer().terminal.write(buf);
            Terminal copy = new Terminal(1, 1, false);
            copy.read(buf);
            PixelBuffer px = copy.getPixels();
            if (px == null || px.width() != 280 || px.get(0, 0) != 14) throw new net.minecraft.gametest.framework.GameTestAssertException("Pixel kamen nicht richtig an");
            if ((px.paletteColor(14) & 0xFFFFFF) != 0x0A141E) throw new net.minecraft.gametest.framework.GameTestAssertException("Palette kam nicht an");
        });
    }

    /** GPU 1: zwei farbige Monitore, auf den Monitor zeichnen. */
    static void monitore(GameTestHelper h) {
        int drive = 9503;
        ComputerBlockEntity be = withGpu(h, drive, PartKind.GPU_1);
        h.setBlock(PC.east(), ModBlocks.ADVANCED_MONITOR.get());
        h.setBlock(PC.west(), ModBlocks.ADVANCED_MONITOR.get());
        TestRig.script(h, drive, MONITORS + """
                check("2 Monitore erlaubt", function()
                  local m = monitors() assert(#m == 2)
                  for _, side in ipairs(m) do peripheral.wrap(side).write("ok") end
                  assert(gpu.getMaxMonitors() == 2)
                end)
                check("Farbige Monitore", function() assert(peripheral.wrap(monitors()[1]).isColor()) end)
                check("Auf Monitor zeichnen", function()
                  gpu.bind(monitors()[1]) assert(gpu.getBound() == monitors()[1])
                  gpu.fillRect(1, 1, 4, 4, colors.orange)
                  gpu.bind(nil)
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, drive, "ergebnis.txt");
            if (res == null || !res.contains("FERTIG") || res.contains("FEHLER")) {
                throw new net.minecraft.gametest.framework.GameTestAssertException(res == null ? "Kein Ergebnis: " + TestRig.screen(be.getComputer().terminal) : res);
            }
            int withPixels = 0;
            for (BlockPos p : new BlockPos[]{PC.east(), PC.west()}) {
                Terminal t = de.marcel1853.crazypc.gametest.PortTests.be(h, p, MonitorBlockEntity.class).terminal;
                if (t != null && t.getPixels() != null && t.getPixels().get(0, 0) == 1) withPixels++;
            }
            if (withPixels != 1) throw new net.minecraft.gametest.framework.GameTestAssertException("Pixel auf " + withPixels + " Monitoren statt 1");
        });
    }

    /** setTextScale über einen unteren Block eines Wandmonitors gilt für den ganzen Verbund (Ursprung oben). */
    static void textgroesse(GameTestHelper h) {
        int drive = 9506;
        ComputerBlockEntity be = withGpu(h, drive, PartKind.GPU_1);
        for (BlockPos p : new BlockPos[]{PC.east(), PC.east(2), PC.east().above(), PC.east(2).above()}) {
            h.setBlock(p, ModBlocks.ADVANCED_EXPANDABLE_MONITOR.get());
        }
        TestRig.script(h, drive, MONITORS + """
                check("Textgröße 2", function()
                  local m = peripheral.wrap(monitors()[1]) m.setTextScale(2)
                  assert(m.getTextScale() == 2, "getTextScale: " .. tostring(m.getTextScale()))
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, drive, "ergebnis.txt");
            if (res == null || !res.contains("FERTIG") || res.contains("FEHLER")) {
                throw new net.minecraft.gametest.framework.GameTestAssertException(res == null ? "Kein Ergebnis: " + TestRig.screen(be.getComputer().terminal) : res);
            }
            MonitorBlockEntity o = de.marcel1853.crazypc.gametest.PortTests.be(h, PC.east(), MonitorBlockEntity.class).getOrigin();
            if (o == null || o.textScale != 2) throw new net.minecraft.gametest.framework.GameTestAssertException("Ursprung hat Größe " + (o == null ? "?" : o.textScale));
        });
    }

    /** Viel Zeichnen lastet die GPU aus und kostet Strom. */
    static void auslastung(GameTestHelper h) {
        int drive = 9504;
        ComputerBlockEntity be = withGpu(h, drive, PartKind.GPU_1);
        TestRig.script(h, drive, """
                check("Viel zeichnen", function()
                  local t0 = os.clock()
                  for i = 1, 60 do gpu.fillRect(1, 1, 140, 75, colors.blue) end
                  assert(os.clock() - t0 >= 0.2, "Pixelbudget greift nicht")
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        double[] maxLoad = {0}, maxUsage = {0};
        h.onEachTick(() -> {
            maxLoad[0] = Math.max(maxLoad[0], be.getComputer().gpu.load());
            maxUsage[0] = Math.max(maxUsage[0], be.getEnergyUsage());
        });
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, drive, "ergebnis.txt");
            if (res == null || !res.contains("FERTIG") || res.contains("FEHLER")) {
                throw new net.minecraft.gametest.framework.GameTestAssertException(res == null ? "Kein Ergebnis" : res);
            }
            if (maxLoad[0] < 0.3) throw new net.minecraft.gametest.framework.GameTestAssertException("GPU-Auslastung nur " + maxLoad[0]);
            double idle = PartKind.CPU_1.feIdle + PartKind.RAM_1.feIdle + PartKind.SSD.feIdle + PartKind.GPU_1.feIdle;
            if (maxUsage[0] <= idle + 1) throw new net.minecraft.gametest.framework.GameTestAssertException("Stromverbrauch steigt beim Zeichnen nicht: " + maxUsage[0]);
        });
    }

    /** Das Demo-Programm „grafik“ läuft auf dem eigenen Bildschirm und auf einem Monitor durch (GPU 3). */
    static void demo(GameTestHelper h) {
        int drive = 9505;
        ComputerBlockEntity be = withGpu(h, drive, PartKind.GPU_3);
        h.setBlock(PC.east(), ModBlocks.ADVANCED_MONITOR.get());
        TestRig.script(h, drive, MONITORS + """
                check("Demo Bildschirm", function() os.queueEvent("key", 28, false) assert(shell.run("grafik") == true) end)
                check("Demo Monitor", function()
                  os.queueEvent("key", 28, false) assert(shell.run("grafik", monitors()[1]) == true)
                  assert(gpu.getBound() == nil, "Bindung nicht zurückgesetzt")
                end)
                check("Ohne Monitor sauber", function() shell.run("grafik", "top") assert(gpu.getBound() == nil) end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, drive, be);
    }
}
