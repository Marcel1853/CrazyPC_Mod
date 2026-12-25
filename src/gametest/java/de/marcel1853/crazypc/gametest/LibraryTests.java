package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

/** Spieltest: Bibliotheken, die viele ComputerCraft-Programme erwarten (Fenster, Malen, Einstellungen, JSON, Vektoren, Bits). */
final class LibraryTests {
    private LibraryTests() {
    }

    static void bibliotheken(GameTestHelper h) {
        BlockPos pc = new BlockPos(2, 1, 2);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9875);
        TestRig.power(h, pc);
        h.setBlock(pc.west(), de.marcel1853.crazypc.core.init.ModBlocks.SPEAKER.get());
        TestRig.script(h, 9875, """
                local function same(a, b) assert(a == b, tostring(a) .. " statt " .. tostring(b)) end
                check("erst bei Bedarf", function() same(rawget(_G, "window"), nil) same(gibtsnicht, nil) same(type(window), "table") end)
                check("JSON", function()
                  local t = textutils.unserializeJSON(' {"a": [1, -2.5e1, true, null, "x"], "b": {"c\\\\n": "\\\\u00e4\\\\ud83d\\\\ude00\\\\/"}, "d": [], "e": false} ')
                  same(t.a[1], 1) same(t.a[2], -25) same(t.a[3], true) same(t.a[4], nil) same(t.a[5], "x")
                  same(t.b["c\\n"], "ä😀/") same(#t.d, 0) same(t.e, false)
                  for _, s in ipairs({"", "{", "[1,]", "[1 2]", '{"a" 1}', '"x', "1 2", "nul", '"\\\\q"', ("["):rep(5000)}) do
                    local v, why = textutils.unserializeJSON(s) assert(v == nil and why:find("JSON"), s:sub(1, 9) .. ": " .. tostring(why))
                  end
                  same(textutils.unserializeJSON(textutils.serializeJSON({x = {1, 2, 'q"\\\\'}})).x[3], 'q"\\\\')
                end)
                check("Fenster", function()
                  local old = term.current()
                  term.clear()
                  local w = window.create(old, 3, 2, 10, 3)
                  w.write("Hallo Welt, zu lang")
                  same(old.getLine(2):sub(1, 14), "  Hallo Welt  ")
                  w.setVisible(false) w.setCursorPos(1, 2) w.blit("abc", "0e1", "fff")
                  same(old.getLine(3):sub(3, 5), "   ") same(w.getLine(2), "abc       ")
                  w.setVisible(true) same(old.getLine(3):sub(3, 5), "abc")
                  w.scroll(1) same(w.getLine(1), "abc       ") same(w.getLine(3), (" "):rep(10))
                  w.reposition(5, 4, 4, 2) same(w.getSize(), 4) same(old.getLine(4):sub(5, 8), "abc ")
                  local prev = term.redirect(w) term.setCursorPos(1, 1) print("eins") print("zwei") print("drei") term.redirect(prev)
                  same(w.getLine(1), "drei")
                  w.setCursorPos(1, 2) w.write("a世b") same(w.getLine(2), "a世b") same(select(1, w.getCursorPos()), 5)
                  w.setCursorPos(3, 2) w.write("x") same(w.getLine(2), "a xb")
                  assert(not pcall(window.create, term, 1, 1, 2, 2))
                end)
                check("Malen", function()
                  local w = window.create(term.current(), 1, 1, 8, 4)
                  local prev = term.redirect(w)
                  paintutils.drawBox(1, 1, 8, 4, colors.red) paintutils.drawLine(2, 2, 5, 3, colors.lime) paintutils.drawFilledBox(5, 3, 3, 2)
                  local img = paintutils.parseImage("0 f\\n e") paintutils.drawImage(img, 2, 2)
                  term.redirect(prev)
                  same(img[1][1], colors.white) same(img[1][2], 0) same(img[2][2], colors.red)
                  same(w.getBackgroundColor(), colors.red)
                end)
                check("Einstellungen", function()
                  settings.define("stufe", {default = 3, type = "number"}) same(settings.get("stufe"), 3)
                  assert(not pcall(settings.set, "stufe", "viel")) settings.set("stufe", 5) settings.set("liste", {1, 2})
                  assert(settings.save()) settings.clear() same(settings.get("stufe"), 3)
                  assert(settings.load()) same(settings.get("stufe"), 5) same(settings.get("liste")[2], 2) same(settings.get("weg", "x"), "x")
                end)
                check("Vektor", function()
                  local v = (vector.new(1, 2, 3) + vector.new(3, 2, 1)) * 2
                  same(v, vector.new(8, 8, 8)) same(tostring(vector.new(1, 0, 0):cross(vector.new(0, 1, 0))), "0,0,1") same(vector.new(3, 4, 0):length(), 5)
                end)
                check("Bits", function()
                  same(bit32.bnot(0), 0xFFFFFFFF) same(bit32.band(12, 10), 8) same(bit32.bxor(12, 10), 6) same(bit32.lshift(1, 32), 0)
                  same(bit32.arshift(0x80000000, 4), 0xF8000000) same(bit32.lrotate(0x80000001, 1), 3) same(bit32.extract(0xAB, 4, 4), 10)
                  same(bit32.replace(0xAB, 1, 4, 4), 0x1B) same(bit32.band(-1), 0xFFFFFFFF)
                end)
                check("Farben, Suche, Gerät", function()
                  same(colors.fromBlit("e"), colors.red) same(colors.packRGB(1, 0, 0.5), 0xFF0080) same(select(1, colors.unpackRGB(0xFF0080)), 1)
                  fs.makeDir("a/b") for _, n in ipairs({"a/b/x.lua", "a/b/y.txt"}) do fs.open(n, "w").close() end
                  same(table.concat(fs.find("a/*/?.lua"), " "), "a/b/x.lua") same(#fs.find("a/b/*"), 2) same(#fs.find("nix/*"), 0)
                  local side for _, s in ipairs(peripheral.getNames()) do if peripheral.getType(s) == "speaker" then side = s end end
                  assert(side) same(peripheral.getName(peripheral.find("speaker")), side) same(peripheral.getName({}), nil)
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9875, be);
    }
}
