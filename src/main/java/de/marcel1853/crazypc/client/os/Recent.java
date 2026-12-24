package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.client.ClientComputer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Zuletzt geöffnete Dateien je Computer, solange man in der Welt ist. */
public final class Recent {
    record Item(String path, long time) {
        /** „gerade eben“, „vor 5 Min.“, „vor 2 Std.“ */
        String ago() {
            long min = (Util.getMillis() - time) / 60000;
            return min < 1 ? tr("gerade eben") : min < 60 ? tr("vor ") + min + tr(" Min.") : tr("vor ") + min / 60 + tr(" Std.");
        }
    }

    private static final int MAX = 12;
    private static final Map<String, List<Item>> ITEMS = new HashMap<>();

    private Recent() {
    }

    static String key(ClientComputer c) {
        var level = Minecraft.getInstance().level;
        return (level == null ? "" : level.dimension().toString()) + c.pos.asLong() + "/" + c.slot;
    }

    static void add(ClientComputer c, String path) {
        List<Item> l = ITEMS.computeIfAbsent(key(c), k -> new ArrayList<>());
        l.removeIf(i -> i.path().equals(path));
        l.add(0, new Item(path, Util.getMillis()));
        if (l.size() > MAX) l.remove(l.size() - 1);
    }

    static List<Item> of(ClientComputer c) {
        return ITEMS.getOrDefault(key(c), List.of());
    }

    public static void clear() {
        ITEMS.clear();
        DeskShell.forget();
    }
}
