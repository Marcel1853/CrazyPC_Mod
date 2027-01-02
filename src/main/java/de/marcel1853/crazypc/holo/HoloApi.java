package de.marcel1853.crazypc.holo;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/** Lua-Methoden von Hologramm-Tisch und -Beamer. Nichts davon wartet auf den Server-Tick, sonst wären große Bilder langsam. */
final class HoloApi {
    private static final int CYAN = 0x59D9FF;

    private HoloApi() {
    }

    private static void add(LuaTable t, String name, Function<Object[], Object[]> body) {
        t.put(name, LuaFunction.of(name, (s, a) -> body.apply(a)));
    }

    private static float number(Object[] a, int i, String f, double min, double max) {
        double v = checkNumber(a, i, f);
        if (Double.isNaN(v)) throw badArg(i, f, "number", "nan");
        return (float) Math.max(min, Math.min(max, v));
    }

    private static float number(Object[] a, int i, String f, double min, double max, double def) {
        return arg(a, i) == null ? (float) def : number(a, i, f, min, max);
    }

    /** Farbe aus {@code colors} oder frei als 0xRRGGBB; ohne Angabe Türkis. */
    static int color(Object[] a, int i, String f) {
        if (arg(a, i) == null) return CYAN;
        double d = checkNumber(a, i, f);
        int v = (int) (long) d;
        if (v != d || v < 0 || v > 0xFFFFFF) throw new LuaError(tr("Farbe aus colors oder 0x000000 bis 0xFFFFFF erwartet"));
        return v > 0 && v <= 0x8000 && Integer.bitCount(v) == 1 ? Terminal.PALETTE[Integer.numberOfTrailingZeros(v)] & 0xFFFFFF : v;
    }

    private static HoloShape shape(Object[] a, String f, int kind, float w, float h, float d, int rgb, String text) {
        return new HoloShape(kind, number(a, 0, f, -8, 8), number(a, 1, f, 0, 16), number(a, 2, f, -8, 8), w, h, d, rgb, text);
    }

    private static String text(Object[] a, int i, String f) {
        String s = arg(a, i) instanceof Double || arg(a, i) instanceof Boolean ? de.marcel1853.crazypc.lua.Lua.tostringRaw(arg(a, i)) : checkString(a, i, f);
        return s.codePointCount(0, s.length()) <= HoloShape.MAX_TEXT ? s : s.substring(0, s.offsetByCodePoints(0, HoloShape.MAX_TEXT));
    }

    private static String block(Object[] a, int i) {
        String name = checkString(a, i, "block");
        ResourceLocation id = ResourceLocation.tryParse(name);
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) throw new LuaError(tr("Diesen Block gibt es nicht: ") + name);
        return id.toString();
    }

    private static double put(HologramBlockEntity be, Computer c, HoloShape shape) {
        be.require(c, be.scene.size() + 1, be.size());
        return be.scene.add(shape);
    }

    static LuaTable create(HologramBlockEntity be, Computer c) {
        HoloScene s = be.scene;
        HoloKind kind = be.kind();
        LuaTable m = new LuaTable();
        add(m, "box", a -> ret(put(be, c, shape(a, "box", optBoolean(a, 7, false) ? HoloShape.BOX : HoloShape.FRAME,
                number(a, 3, "box", 0, 16), number(a, 4, "box", 0, 16), number(a, 5, "box", 0, 16), color(a, 6, "box"), ""))));
        add(m, "ball", a -> ret(put(be, c, shape(a, "ball", optBoolean(a, 5, false) ? HoloShape.BALL : HoloShape.RING, number(a, 3, "ball", 0, 8), 0, 0, color(a, 4, "ball"), ""))));
        add(m, "line", a -> {
            HoloShape from = shape(a, "line", HoloShape.LINE, 0, 0, 0, color(a, 6, "line"), "");
            return ret(put(be, c, new HoloShape(HoloShape.LINE, from.x(), from.y(), from.z(), number(a, 3, "line", -8, 8) - from.x(),
                    number(a, 4, "line", 0, 16) - from.y(), number(a, 5, "line", -8, 8) - from.z(), from.color(), "")));
        });
        add(m, "text", a -> ret(put(be, c, shape(a, "text", HoloShape.TEXT, number(a, 5, "text", 0.5, 8, 2), 0, 0, color(a, 4, "text"), text(a, 3, "text")))));
        add(m, "block", a -> ret(put(be, c, shape(a, "block", HoloShape.BLOCK, number(a, 4, "block", 0.5, 16, 4), 0, 0, 0xFFFFFF, block(a, 3)))));
        add(m, "move", a -> ret(s.change(checkInt(a, 0, "move"), o -> o.at(number(a, 1, "move", -8, 8), number(a, 2, "move", 0, 16), number(a, 3, "move", -8, 8)))));
        add(m, "setColor", a -> ret(s.change(checkInt(a, 0, "setColor"), o -> o.colored(color(a, 1, "setColor")))));
        add(m, "setText", a -> ret(s.change(checkInt(a, 0, "setText"), o -> {
            if (o.kind() != HoloShape.TEXT) throw new LuaError(tr("Dieses Teil ist kein Text"));
            return o.says(text(a, 1, "setText"));
        })));
        add(m, "remove", a -> ret(s.remove(checkInt(a, 0, "remove"))));
        add(m, "clear", a -> {
            s.clear();
            return ret();
        });
        add(m, "getCount", a -> ret((double) s.size(), (double) HoloScene.MAX));
        add(m, "getLoad", a -> ret((double) be.card(c).used(), (double) be.card(c).max()));
        add(m, "hold", a -> {
            s.hold(true);
            return ret();
        });
        add(m, "show", a -> {
            s.hold(false);
            return ret();
        });
        add(m, "setSize", a -> {
            float size = number(a, 0, "setSize", kind.minSize, kind.maxSize);
            be.require(c, s.size(), size);
            be.setSize(size);
            return ret();
        });
        add(m, "getSize", a -> ret((double) be.size(), (double) kind.maxSize));
        add(m, "setHeight", a -> {
            be.setHeight(number(a, 0, "setHeight", 0, kind.maxHeight));
            return ret();
        });
        add(m, "getHeight", a -> ret((double) be.height(), (double) kind.maxHeight));
        add(m, "setSpin", a -> {
            be.setSpin(number(a, 0, "setSpin", -360, 360));
            return ret();
        });
        add(m, "getSpin", a -> ret((double) be.spin()));
        add(m, "setOn", a -> {
            be.setOn(checkBoolean(a, 0, "setOn"));
            return ret();
        });
        add(m, "isOn", a -> ret(be.isOn()));
        return m;
    }
}
