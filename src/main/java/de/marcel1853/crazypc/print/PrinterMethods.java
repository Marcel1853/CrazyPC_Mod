package de.marcel1853.crazypc.print;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.PixelBuffer;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Lua-Funktionen des Druckers. */
final class PrinterMethods {
    private PrinterMethods() {
    }

    /** Was gedruckt werden soll: Bild, Text oder beides übereinander. */
    private record Order(@Nullable LuaTable image, boolean screen, @Nullable String text, int size, int color, @Nullable String title, int copies) {
        static Order of(LuaTable t) {
            Object image = t.get("image"), text = t.get("text"), title = t.get("title");
            if (image != null && !(image instanceof LuaTable)) throw new LuaError(tr("image muss eine Tabelle mit Zeilen sein"));
            return new Order((LuaTable) image, false, text == null ? null : text.toString(), number(t, "size", 1), color(number(t, "color", 32768)),
                    title == null ? null : title.toString(), number(t, "copies", 1));
        }

        private static int number(LuaTable t, String key, int def) {
            Object v = t.get(key);
            if (v == null) return def;
            if (v instanceof Double d) return d.intValue();
            throw new LuaError(key + tr(" muss eine Zahl sein"));
        }

        private static int color(int c) {
            if (c <= 0 || c > 32768 || Integer.bitCount(c) != 1) throw new LuaError(tr("Farbe erwartet, z. B. colors.red"));
            return Terminal.PALETTE[Integer.numberOfTrailingZeros(c)];
        }
    }

    static LuaTable create(Printer p, Computer c) {
        LuaTable m = new LuaTable();
        BlockMethods.inventory(m, p, c);
        BlockMethods.main(m, c, "print", a -> print(p, c, Order.of(checkTable(a, 0, "print"))));
        BlockMethods.main(m, c, "printText", a -> print(p, c, new Order(null, false, checkString(a, 0, "printText"), 1, 0xFF111111, optTitle(a, 1), optInt(a, 2, "printText", 1))));
        BlockMethods.main(m, c, "printImage", a -> print(p, c, new Order(checkTable(a, 0, "printImage"), false, null, 1, 0, optTitle(a, 1), optInt(a, 2, "printImage", 1))));
        BlockMethods.main(m, c, "printScreen", a -> print(p, c, new Order(null, true, null, 1, 0, optTitle(a, 0), optInt(a, 1, "printScreen", 1))));
        BlockMethods.main(m, c, "fax", a -> {
            int to = checkInt(a, 0, "fax");
            ItemStack page = arg(a, 1) == null ? scanned(p) : pages(p, c, arg(a, 1) instanceof LuaTable t ? Order.of(t)
                    : new Order(null, false, checkString(a, 1, "fax"), 1, 0xFF111111, optTitle(a, 2), 1), 1).getFirst();
            int result = Fax.send(p, to, page);
            return result == Fax.SENT ? ret(true) : ret(false, Fax.NAMES[result]);
        });
        BlockMethods.main(m, c, "copy", a -> ret(p.add(scanned(p), optInt(a, 0, "copy", 1))));
        BlockMethods.main(m, c, "getNumber", a -> ret((double) p.number()));
        BlockMethods.main(m, c, "getPaper", a -> p.paper() == 0 ? ret(0.0) : ret((double) p.paper(), p.box.getItem(Printer.PAPER).is(ModItems.PLAN_PAPER.get()) ? "plan" : "paper"));
        BlockMethods.main(m, c, "getInk", a -> {
            if (arg(a, 0) != null) {
                int bit = checkInt(a, 0, "getInk");
                if (bit <= 0 || bit > 32768 || Integer.bitCount(bit) != 1) throw new LuaError(tr("Farbe erwartet, z. B. colors.red"));
                return ret((double) p.ink.level[Integer.numberOfTrailingZeros(bit)]);
            }
            LuaTable t = new LuaTable();
            for (DyeColor d : DyeColor.values()) if (d != DyeColor.WHITE) t.put(d.getName(), (double) p.ink.level[d.getId()]);
            return ret(t);
        });
        BlockMethods.main(m, c, "getQueue", a -> ret((double) p.waiting()));
        BlockMethods.main(m, c, "getState", a -> p.state() == Printer.NO_INK ? ret("no_ink", DyeColor.byId(p.missing()).getName()) : ret(Printer.STATES[p.state()]));
        return m;
    }

    private static @Nullable String optTitle(Object[] a, int i) {
        return arg(a, i) == null ? null : arg(a, i).toString();
    }

    private static ItemStack scanned(Printer p) {
        ItemStack s = p.box.getItem(Printer.SCAN);
        if (s.isEmpty()) throw new LuaError(tr("Es liegt kein Ausdruck im Scanner"));
        return s.copyWithCount(1);
    }

    /** Druckt und gibt die Zahl der Seiten zurück; ist die Schlange voll: false und der Grund. */
    private static Object[] print(Printer p, Computer c, Order o) {
        if (!p.hasRoom(1)) return ret(false, "busy");
        List<ItemStack> pages = pages(p, c, o, Printer.MAX_JOBS);
        for (ItemStack s : pages) p.add(s, o.copies());
        return ret((double) pages.size());
    }

    private static List<ItemStack> pages(Printer p, Computer c, Order o, int max) {
        int size = Math.clamp(o.size(), 1, PrintText.MAX_SIZE);
        List<List<String>> texts = o.text() == null ? List.of() : PrintText.pages(o.text(), size, max);
        if (texts.isEmpty() && o.image() == null && !o.screen()) throw new LuaError(tr("Nichts zu drucken: text oder image fehlt"));
        if (!p.hasRoom(texts.size()) && max > 1) throw new LuaError(tr("Zu viele Seiten auf einmal: ") + texts.size());
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < Math.max(1, texts.size()); i++) {
            PrintPage page = new PrintPage();
            if (i == 0 && o.image() != null) page.image(o.image());
            if (i == 0 && o.screen()) page.screen(pixels(c));
            String title = o.title() == null || i == 0 ? o.title() : o.title() + " (" + (i + 1) + ")";
            out.add(page.toItem(p.world(), texts.isEmpty() ? null : new PrintText(texts.get(i), size, o.color()), title));
        }
        return out;
    }

    private static PixelBuffer pixels(Computer c) {
        PixelBuffer b = c.terminal.getPixels();
        if (b == null) throw new LuaError(tr("Auf dem Bildschirm ist nichts gemalt (gpu)"));
        return b;
    }
}
