package de.marcel1853.crazypc.ticket;

import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Kasse: nimmt den Preis aus dem Inventar des Käufers. Heraus kommt das Geld nur im Fenster des Besitzers. */
final class Till {
    static final int SIZE = 27, MAX_PRICE = 64;

    enum Result {PAID, POOR, FULL}

    private final Runnable changed;
    SimpleContainer box = new SimpleContainer(SIZE);

    Till(Runnable changed) {
        this.changed = changed;
    }

    /** Nimmt alles oder nichts. */
    Result pay(Player p, Item item, int count) {
        if (count <= 0) return Result.PAID;
        Inventory inv = p.getInventory();
        SimpleContainer after = new SimpleContainer(SIZE);
        for (int i = 0; i < SIZE; i++) after.setItem(i, box.getItem(i).copy());
        Map<Integer, Integer> take = new LinkedHashMap<>();
        int open = count;
        for (int i = 0; i < Inventory.INVENTORY_SIZE && open > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(item)) continue;
            int n = Math.min(open, s.getCount());
            if (!after.addItem(s.copyWithCount(n)).isEmpty()) return Result.FULL;
            take.put(i, n);
            open -= n;
        }
        if (open > 0) return Result.POOR;
        take.forEach((slot, n) -> inv.getItem(slot).shrink(n));
        inv.setChanged();
        box = after;
        changed.run();
        return Result.PAID;
    }

    /** Einnahmen ins Inventar; was nicht hineinpasst, bleibt in der Kasse. Liefert false, wenn etwas übrig ist. */
    boolean collect(Player p) {
        for (int i = 0; i < SIZE; i++) {
            ItemStack s = box.getItem(i);
            if (!s.isEmpty()) p.getInventory().add(s);
            if (s.isEmpty()) box.setItem(i, ItemStack.EMPTY);
        }
        p.inventoryMenu.broadcastChanges();
        changed.run();
        return box.isEmpty();
    }

    private Map<Item, Integer> sums() {
        Map<Item, Integer> m = new LinkedHashMap<>();
        for (ItemStack s : box.getItems()) if (!s.isEmpty()) m.merge(s.getItem(), s.getCount(), Integer::sum);
        return m;
    }

    /** Für das Fenster, z. B. „12 × Smaragd“; den Namen setzt der Client ein. */
    String text() {
        List<String> parts = new ArrayList<>();
        sums().forEach((i, n) -> {
            if (!parts.isEmpty()) parts.add(", ");
            parts.add(n + " × ");
            parts.add(itemName(i));
        });
        return parts.isEmpty() ? "nichts" : de.marcel1853.crazypc.station.DevicePanel.parts(parts.toArray(String[]::new));
    }

    LuaTable lua() {
        LuaTable t = new LuaTable();
        sums().forEach((i, n) -> t.put(BuiltInRegistries.ITEM.getKey(i).toString(), (double) n));
        return t;
    }

    static String itemName(Item i) {
        return "item:" + BuiltInRegistries.ITEM.getKey(i);
    }

    void save(ValueOutput out) {
        ContainerHelper.saveAllItems(out, box.getItems());
    }

    void load(ValueInput in) {
        box.getItems().clear();
        ContainerHelper.loadAllItems(in, box.getItems());
    }
}
