package de.marcel1853.crazypc.enet;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tank eines Ender-Senders. Die eingelegte Sorte bestimmt die eine Welt, in die er sendet. Angebrochene Items
 * (übrige Nachrichten) merkt er sich je Sorte. Sender aus älteren Versionen können noch mehrere Sorten enthalten:
 * Es zählt die erste, herausnehmen lassen sich alle.
 */
final class EnderTank {
    static final int MAX = 256;

    private final Map<EnetFuel.Kind, Integer> items = new LinkedHashMap<>();
    private final Map<EnetFuel.Kind, Integer> charges = new LinkedHashMap<>();
    private EnetFuel.@Nullable Kind kind;

    EnetFuel.@Nullable Kind kind() {
        return kind;
    }

    int count() {
        return kind == null ? 0 : items.getOrDefault(kind, 0);
    }

    Map<EnetFuel.Kind, Integer> items() {
        return items;
    }

    @Nullable ResourceKey<Level> target() {
        return kind == null ? null : EnetFuel.target(kind);
    }

    /** Einfüllen; eine andere Sorte kommt dafür heraus und landet in {@code back}. Liefert, wie viele Items genommen wurden. */
    int add(ItemStack stack, List<ItemStack> back) {
        EnetFuel.Kind k = EnetFuel.kind(stack);
        if (k == null) return 0;
        if (!k.equals(kind)) {
            back.addAll(takeAll());
            kind = k;
        }
        int have = count(), take = Math.min(stack.getCount(), MAX - have);
        if (take <= 0) return 0;
        items.put(k, have + take);
        return take;
    }

    List<ItemStack> takeAll() {
        List<ItemStack> out = new ArrayList<>();
        items.forEach((k, n) -> {
            for (int max = k.item().getDefaultMaxStackSize(); n > 0; n -= max) out.add(k.stack(Math.min(n, max)));
        });
        items.clear();
        if (kind != null && charges.getOrDefault(kind, 0) <= 0) kind = null;
        return out;
    }

    /** So viele Nachrichten gehen noch in die Zielwelt; −1 = wird nicht verbraucht. */
    int messagesLeft() {
        if (kind == null) return 0;
        EnetFuel.Rule r = EnetFuel.rule(kind);
        if (r.free()) return count() > 0 ? -1 : 0;
        return charges.getOrDefault(kind, 0) + count() / r.count() * r.messages();
    }

    /** Eine Nachricht in die Zielwelt bezahlen. */
    boolean pay() {
        if (kind == null) return false;
        EnetFuel.Rule r = EnetFuel.rule(kind);
        int have = count();
        if (r.free()) return have > 0;
        int left = charges.getOrDefault(kind, 0);
        if (left <= 0) {
            if (have < r.count()) return false;
            if (have == r.count()) items.remove(kind);
            else items.put(kind, have - r.count());
            left = r.messages();
        }
        charges.put(kind, left - 1);
        return true;
    }

    // ------------------------------------------------------------------ Speichern: „item[@welt]=anzahl=übrig;…“, die aktive Sorte zuerst

    String save() {
        StringBuilder sb = new StringBuilder();
        if (kind != null) save(sb, kind);
        for (EnetFuel.Kind k : items.keySet()) if (!k.equals(kind)) save(sb, k);
        charges.forEach((k, c) -> {
            if (c > 0 && !k.equals(kind) && !items.containsKey(k)) save(sb, k);
        });
        return sb.toString();
    }

    private void save(StringBuilder sb, EnetFuel.Kind k) {
        sb.append(BuiltInRegistries.ITEM.getKey(k.item()));
        if (k.bound() != null) sb.append('@').append(k.bound().location());
        sb.append('=').append(items.getOrDefault(k, 0)).append('=').append(charges.getOrDefault(k, 0)).append(';');
    }

    void load(String text) {
        items.clear();
        charges.clear();
        kind = null;
        for (String part : text.split(";")) {
            String[] f = part.split("=");
            if (f.length != 3) continue;
            String[] name = f[0].split("@", 2);
            ResourceLocation id = ResourceLocation.tryParse(name[0]), dim = name.length > 1 ? ResourceLocation.tryParse(name[1]) : null;
            Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
            if (item == Items.AIR || name.length > 1 && dim == null) continue;
            EnetFuel.Kind k = new EnetFuel.Kind(item, dim == null ? null : DimensionNames.key(dim.toString()));
            try {
                int n = Integer.parseInt(f[1]), c = Integer.parseInt(f[2]);
                if (n > 0) items.put(k, n);
                if (c > 0) charges.put(k, c);
                if (kind == null) kind = k;
            } catch (NumberFormatException ignored) {
            }
        }
    }
}
