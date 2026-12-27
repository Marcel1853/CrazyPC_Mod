package de.marcel1853.crazypc.world;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.block.StorageBlockEntity;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.function.Supplier;

import static de.marcel1853.crazypc.lua.Args.*;

/** Lua-Methoden von {@link BlockPeripheral}; Namen wie bei CC: Tweaked, damit bekannte Programme laufen. */
public final class BlockMethods {
    private BlockMethods() {
    }

    /** Registriert eine Methode, die ganz auf dem Server-Thread läuft. */
    public static void main(LuaTable t, Computer c, String name, java.util.function.Function<Object[], Object[]> body) {
        t.put(name, LuaFunction.of(name, (s, a) -> c.callMain((Supplier<Object[]>) () -> body.apply(a))));
    }

    static LuaTable create(BlockPeripheral b, Computer c) {
        LuaTable m = new LuaTable();
        main(m, c, "getBlock", a -> ret(describe(b.level(), b.pos())));
        main(m, c, "getComparator", a -> {
            Level l = b.level();
            BlockState st = l.getBlockState(b.pos());
            return ret(st.hasAnalogOutputSignal() ? (double) st.getAnalogOutputSignal(l, b.pos(), net.minecraft.core.Direction.NORTH) : 0.0);
        });
        if (b.has(BlockPeripheral.INVENTORY)) inventory(m, b, c);
        if (b.has("power_plant")) Powah.add(m, b, c);
        if (b.has(BlockPeripheral.FLUID)) tanks(m, b, c);
        if (b.has(BlockPeripheral.ENERGY)) {
            main(m, c, "getEnergy", a -> {
                StorageBlockEntity.Snapshot s = b.storage();
                return ret((double) (s != null ? s.amount() : b.energy().getAmountAsLong()));
            });
            main(m, c, "getEnergyCapacity", a -> {
                StorageBlockEntity.Snapshot s = b.storage();
                return ret((double) (s != null ? s.capacity() : b.energy().getCapacityAsLong()));
            });
        }
        if (b.has(BlockPeripheral.SIGN)) sign(m, b, c);
        return m;
    }

    /** {name = "minecraft:furnace", state = {lit = true, facing = "north"}} */
    public static LuaTable describe(Level level, net.minecraft.core.BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        LuaTable state = new LuaTable();
        for (Property<?> p : st.getProperties()) state.put(p.getName(), value(st, p));
        LuaTable t = new LuaTable();
        t.put("name", BuiltInRegistries.BLOCK.getKey(st.getBlock()).toString());
        t.put("state", state);
        return t;
    }

    private static <T extends Comparable<T>> Object value(BlockState st, Property<T> p) {
        T v = st.getValue(p);
        return v instanceof Boolean ? v : v instanceof Integer i ? (Object) i.doubleValue() : p.getName(v);
    }

    // ------------------------------------------------------------------ Inventar

    public static void inventory(LuaTable m, ItemPlace b, Computer c) {
        main(m, c, "size", a -> ret((double) b.items().size()));
        main(m, c, "list", a -> ret(list(b.items())));
        main(m, c, "getItemDetail", a -> {
            ResourceHandler<ItemResource> h = b.items();
            int slot = slot(h, checkInt(a, 0, "getItemDetail"));
            if (h.getAmountAsLong(slot) <= 0) return ret((Object) null);
            LuaTable t = entry(h, slot);
            ItemStack s = h.getResource(slot).toStack();
            t.put("displayName", s.getHoverName().getString());
            t.put("maxCount", (double) s.getMaxStackSize());
            if (s.isDamageableItem()) {
                t.put("damage", (double) s.getDamageValue());
                t.put("maxDamage", (double) s.getMaxDamage());
            }
            return ret(t);
        });
        // pushItems(ziel, vonPlatz, höchstens, nachPlatz) und pullItems(quelle, …) – geben die bewegte Anzahl zurück; nur zwischen Blöcken direkt am Computer
        main(m, c, "pushItems", a -> ret((double) move(c, b, place(c, a, "pushItems"), a, "pushItems")));
        main(m, c, "pullItems", a -> ret((double) move(c, place(c, a, "pullItems"), b, a, "pullItems")));
    }

    /** Inhalt je Platz: {name, count}. */
    public static LuaTable list(ResourceHandler<ItemResource> h) {
        LuaTable t = new LuaTable();
        for (int i = 0; i < h.size(); i++) if (h.getAmountAsLong(i) > 0) t.set(i + 1, entry(h, i));
        return t;
    }

    private static LuaTable entry(ResourceHandler<ItemResource> h, int slot) {
        LuaTable t = new LuaTable();
        t.put("name", BuiltInRegistries.ITEM.getKey(h.getResource(slot).getItem()).toString());
        t.put("count", (double) h.getAmountAsLong(slot));
        return t;
    }

    public static int slot(ResourceHandler<?> h, int lua) {
        if (lua < 1 || lua > h.size()) throw new LuaError(tr("Platz ") + lua + tr(" gibt es nicht (1 bis ") + h.size() + ")");
        return lua - 1;
    }

    private static ItemPlace place(Computer c, Object[] a, String fn) {
        return c.getPeripheral(checkString(a, 0, fn)) instanceof ItemPlace p ? p : other(c, a, fn);
    }

    private static BlockPeripheral other(Computer c, Object[] a, String fn) {
        String name = checkString(a, 0, fn);
        if (c.getPeripheral(name) instanceof BlockPeripheral p) return p;
        throw new LuaError(c.getPeripheral(name) == null ? tr("Kein Gerät „") + name + "“" : tr("„") + name + tr("“ ist kein Block mit Inventar oder Tank"));
    }

    /** Steht das Gerät direkt am Computer? Durchs Netzwerkkabel wandern weder Items noch Flüssigkeiten, dafür gibt es Item-Pipe und Wasserleitung. */
    private static boolean beside(Computer c, ItemPlace p) {
        net.minecraft.core.BlockPos pos = p instanceof BlockPeripheral b ? b.pos() : ((net.minecraft.world.level.block.entity.BlockEntity) p).getBlockPos();
        return c.host.hasSides() && c.host.getBlockPos().distManhattan(pos) == 1;
    }

    private static int move(Computer c, ItemPlace from, ItemPlace to, Object[] a, String fn) {
        if (!beside(c, from) || !beside(c, to)) throw new LuaError(tr("Items gehen nicht durchs Netzwerkkabel. Nimm eine Item-Pipe mit Mini-PC (Wiki: Automatisches Lager)"));
        ResourceHandler<ItemResource> src = from.items(), dst = to.items();
        int slot = slot(src, checkInt(a, 1, fn));
        int limit = optInt(a, 2, fn, Integer.MAX_VALUE);
        int target = a.length > 3 && a[3] != null ? slot(dst, checkInt(a, 3, fn)) : -1;
        return moveSlot(src, slot, dst, target, limit);
    }

    /** Bewegt einen Platz ganz oder teilweise; target = −1: wo gerade Platz ist. */
    public static int moveSlot(ResourceHandler<ItemResource> src, int slot, ResourceHandler<ItemResource> dst, int target, int limit) {
        ItemResource item = src.getResource(slot);
        int max = (int) Math.min(limit, src.getAmountAsLong(slot));
        if (item.isEmpty() || max <= 0) return 0;
        // Erst einlegen, dann genau so viel entnehmen; klappt das nicht, wird alles zurückgenommen
        try (Transaction tx = Transaction.openRoot()) {
            int in;
            try (Transaction probe = Transaction.open(tx)) {
                max = src.extract(slot, item, max, probe);
                in = target >= 0 ? dst.insert(target, item, max, probe) : dst.insert(item, max, probe);
            }
            if (in <= 0 || src.extract(slot, item, in, tx) != in) return 0;
            int done = target >= 0 ? dst.insert(target, item, in, tx) : dst.insert(item, in, tx);
            if (done != in) return 0;
            tx.commit();
            return in;
        }
    }

    // ------------------------------------------------------------------ Flüssigkeit

    private static void tanks(LuaTable m, BlockPeripheral b, Computer c) {
        main(m, c, "tanks", a -> {
            LuaTable t = new LuaTable();
            StorageBlockEntity.Snapshot s = b.storage();
            if (s != null) {
                if (s.amount() > 0) t.set(1, tank(s.coolant() ? "crazypc:coolant" : BuiltInRegistries.FLUID.getKey(BuiltInRegistries.FLUID.byId(s.fluid())).toString(), s.amount(), s.capacity()));
                return ret(t);
            }
            ResourceHandler<FluidResource> h = b.fluids();
            for (int i = 0; i < h.size(); i++) {
                if (h.getAmountAsLong(i) <= 0) continue;
                FluidResource f = h.getResource(i);
                t.set(i + 1, tank(BuiltInRegistries.FLUID.getKey(f.getFluid()).toString(), h.getAmountAsLong(i), h.getCapacityAsLong(i, f)));
            }
            return ret(t);
        });
        // pushFluid(ziel, höchstens mB, flüssigkeit) und pullFluid(quelle, …) – geben die bewegte Menge zurück; nur zwischen Blöcken direkt am Computer
        main(m, c, "pushFluid", a -> ret((double) pump(c, b, other(c, a, "pushFluid"), a, "pushFluid")));
        main(m, c, "pullFluid", a -> ret((double) pump(c, other(c, a, "pullFluid"), b, a, "pullFluid")));
    }

    private static LuaTable tank(String name, long amount, long capacity) {
        LuaTable t = new LuaTable();
        t.put("name", name);
        t.put("amount", (double) amount);
        t.put("capacity", (double) capacity);
        return t;
    }

    private static int pump(Computer c, BlockPeripheral from, BlockPeripheral to, Object[] a, String fn) {
        if (!beside(c, from) || !beside(c, to)) throw new LuaError(tr("Flüssigkeiten gehen nicht durchs Netzwerkkabel. Nimm eine Wasserleitung"));
        int limit = optInt(a, 1, fn, Integer.MAX_VALUE);
        String want = optString(a, 2, fn, null);
        ResourceHandler<FluidResource> src = from.fluids(), dst = to.fluids();
        for (int i = 0; i < src.size(); i++) {
            FluidResource f = src.getResource(i);
            if (f.isEmpty() || limit <= 0 || want != null && !BuiltInRegistries.FLUID.getKey(f.getFluid()).toString().equals(want)) continue;
            try (Transaction tx = Transaction.openRoot()) {
                int in;
                try (Transaction probe = Transaction.open(tx)) {
                    in = dst.insert(f, src.extract(f, limit, probe), probe);
                }
                if (in <= 0 || src.extract(f, in, tx) != in || dst.insert(f, in, tx) != in) continue;
                tx.commit();
                return in;
            }
        }
        return 0;
    }

    // ------------------------------------------------------------------ Schild

    private static void sign(LuaTable m, BlockPeripheral b, Computer c) {
        main(m, c, "getSignText", a -> {
            LuaTable t = new LuaTable();
            if (b.level().getBlockEntity(b.pos()) instanceof SignBlockEntity s) {
                int i = 1;
                for (Component line : s.getText(SignTextSlot.FRONT).getMessages(false)) t.set(i++, line.getString());
            }
            return ret(t);
        });
        main(m, c, "setSignText", a -> {
            if (!(b.level().getBlockEntity(b.pos()) instanceof SignBlockEntity s)) return ret(false);
            if (s.isWaxed()) throw new LuaError(tr("Das Schild ist gewachst"));
            SignText.Mutable text = s.getText(SignTextSlot.FRONT).asMutable();
            for (int i = 0; i < SignText.LINES; i++) {
                String line = optString(a, i, "setSignText", "");
                text.setLine(i, Component.literal(line.length() > 60 ? line.substring(0, 60) : line));
            }
            s.setText(text.asImmutable(), SignTextSlot.FRONT);
            return ret(true);
        });
    }
}
