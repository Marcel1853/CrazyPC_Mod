package de.marcel1853.crazypc.compat.create;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.compat.create.CreateCompat.type;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour.RequestType;
import com.simibubi.create.content.logistics.stockTicker.PackageOrder;
import com.simibubi.create.content.logistics.stockTicker.StockCheckingBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import de.marcel1853.crazypc.api.BlockAccess;
import de.marcel1853.crazypc.api.LuaApiException;
import de.marcel1853.crazypc.api.LuaArguments;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Filter, Lagerbestand, Bestellungen und Pakete von Create. */
final class CreateGoods {
    private CreateGoods() {
    }

    static void register() {
        type("create_filter", SmartBlockEntity.class, be -> be.getBehaviour(FilteringBehaviour.TYPE) != null, (be, t) -> {
            FilteringBehaviour f = be.getBehaviour(FilteringBehaviour.TYPE);
            t.put("filter", name(f.getFilter(Direction.UP)));
            if (f.isCountVisible()) t.put("filterAmount", f.count);
        }).add("getFilter", (be, a, b) -> name(be.getBehaviour(FilteringBehaviour.TYPE).getFilter(side(a, 0, b))))
                .add("setFilter", (be, a, b) -> filter(be, a, b));

        type("create_stock", StockCheckingBlockEntity.class, be -> true, (be, t) -> {
        }).add("getStock", (be, a, b) -> stock(be.getAccurateSummary(), a.getString(0, "")))
                .add("request", (be, a, b) -> request(be, item(a.getString(0)), a.getInt(1), a.getString(2)));

        type("create_packager", PackagerBlockEntity.class, be -> true, (be, t) -> {
            t.put("hasPackage", !be.heldBox.isEmpty());
            if (!be.heldBox.isEmpty()) t.put("address", PackageItem.getAddress(be.heldBox));
        }).add("getStock", (be, a, b) -> stock(be.getAvailableItems(), a.getString(0, "")))
                .add("makePackage", (be, a, b) -> {
                    if (!be.heldBox.isEmpty()) return false;
                    be.activate();
                    if (be.heldBox.isEmpty()) return false;
                    if (a.has(0)) {
                        PackageItem.addAddress(be.heldBox, a.getString(0));
                        be.notifyUpdate();
                    }
                    return true;
                });
    }

    private static @Nullable String name(ItemStack s) {
        return s.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    private static Item item(String name) {
        ResourceLocation id = ResourceLocation.tryParse(name);
        Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
        if (item == Items.AIR) throw new LuaApiException(tr("Diesen Gegenstand gibt es nicht: ") + name);
        return item;
    }

    /** Messingtunnel haben je Seite einen Filter; ohne Angabe gilt die Seite, an der der Computer sitzt. */
    private static Direction side(LuaArguments a, int i, BlockAccess b) {
        if (!a.has(i)) return b.side();
        Direction d = Direction.byName(a.getString(i));
        if (d == null) throw new LuaApiException(tr("Diese Seite gibt es nicht: ") + a.getString(i));
        return d;
    }

    /** setFilter(item, anzahl, seite); ohne Item wird der Filter leer. Filterkarten bleiben unangetastet, sie gehören jemandem. */
    private static Object filter(SmartBlockEntity be, LuaArguments a, BlockAccess b) {
        FilteringBehaviour f = be.getBehaviour(FilteringBehaviour.TYPE);
        Direction side = side(a, 2, b);
        ItemStack want = a.has(0) ? new ItemStack(item(a.getString(0))) : ItemStack.EMPTY;
        if (want.getItem() instanceof FilterItem) throw new LuaApiException(tr("Filterkarten kann ein Computer nicht einsetzen"));
        if (f.getFilter(side).getItem() instanceof FilterItem) throw new LuaApiException(tr("Hier steckt eine Filterkarte, nimm sie erst heraus"));
        if (!f.setFilter(side, want) || !f.getFilter(side).is(want.getItem())) return false;
        if (a.has(1) && f.isCountVisible()) {
            f.upTo = true;
            f.count = Mth.clamp(a.getInt(1), 1, f.getMaxStackSize());
            be.notifyUpdate();
        }
        return true;
    }

    /** Bestand als Liste {name, count}; mit Namen nur die Anzahl dieses Gegenstands. */
    private static Object stock(InventorySummary all, String only) {
        List<Object> list = new ArrayList<>();
        double sum = 0;
        for (BigItemStack s : all.getStacks()) {
            String name = name(s.stack);
            if (name == null) continue;
            if (name.equals(only)) sum += s.count;
            list.add(Map.of("name", name, "count", s.count));
        }
        return only.isEmpty() ? list : (Object) sum;
    }

    /** Bestellt höchstens so viel, wie da ist, und gibt die bestellte Anzahl zurück. */
    private static Object request(StockCheckingBlockEntity be, Item item, int amount, String address) {
        List<BigItemStack> order = new ArrayList<>();
        int left = amount;
        for (BigItemStack s : be.getAccurateSummary().getStacks()) {
            if (left <= 0 || !s.stack.is(item)) continue;
            int n = Math.min(left, s.count);
            order.add(new BigItemStack(s.stack.copy(), n));
            left -= n;
        }
        if (order.isEmpty()) return 0;
        return be.broadcastPackageRequest(RequestType.PLAYER, new PackageOrder(order), null, address) ? amount - left : 0;
    }
}
