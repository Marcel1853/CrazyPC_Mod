package de.marcel1853.crazypc.smelter;

import de.marcel1853.crazypc.computer.Attachments;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetName;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.machine.MachineUpgrade;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

import static de.marcel1853.crazypc.lua.Args.checkBoolean;
import static de.marcel1853.crazypc.lua.Args.checkString;
import static de.marcel1853.crazypc.lua.Args.ret;
import static de.marcel1853.crazypc.world.BlockMethods.main;

/** Der Schmelzofen für Computer am Netzwerkkabel des Anschlusses. Ereignis bei jedem Wechsel: "smelter", Zustand, Name. */
public final class SmelterPeripheral implements Peripheral {
    private final SmelterBlockEntity be;
    private final NetName netName = new NetName();
    private final Attachments computers = new Attachments();

    SmelterPeripheral(SmelterBlockEntity be) {
        this.be = be;
    }

    void event(SmelterStatus s) {
        computers.forEach((c, name) -> c.queueEvent("smelter", s.id(), name));
    }

    void clear() {
        computers.clear();
    }

    void save(ValueOutput out) {
        netName.save(out);
    }

    void load(ValueInput in) {
        netName.load(in);
    }

    @Override
    public String getPeripheralType() {
        return "smelter";
    }

    @Override
    public String networkName() {
        return netName.get(be, "smelter");
    }

    @Override
    public void attach(Computer c, String name) {
        computers.add(c, name);
    }

    @Override
    public void detach(Computer c, String name) {
        computers.remove(c, name);
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        SmelterTier tier = be.tier();
        main(m, c, "getTier", a -> ret((double) tier.number()));
        main(m, c, "getStatus", a -> ret(be.status().id()));
        main(m, c, "isRunning", a -> ret(be.status() == SmelterStatus.WORKING || be.status() == SmelterStatus.HEATING));
        main(m, c, "getTemperature", a -> ret((double) be.temperature()));
        main(m, c, "getMaxTemperature", a -> ret((double) tier.degrees));
        main(m, c, "getRows", a -> ret(rows()));
        main(m, c, "getUpgrades", a -> ret(upgrades()));
        main(m, c, "getEnergy", a -> ret((double) be.energy.getAmountAsInt()));
        main(m, c, "getEnergyCapacity", a -> ret(tier.burns() ? 0.0 : (double) SmelterTier.CAPACITY));
        main(m, c, "getEnergyUsage", a -> ret((double) be.using()));
        main(m, c, "getFuel", a -> ret(tier.burns() ? item(be.getItem(tier.fuelSlot())) : null, be.burning() / 20.0));
        main(m, c, "isEnabled", a -> ret(be.enabled()));
        main(m, c, "setEnabled", a -> {
            be.setEnabled(checkBoolean(a, 0, "setEnabled"));
            return ret();
        });
        main(m, c, "getRedstoneMode", a -> ret(be.mode().id()));
        main(m, c, "setRedstoneMode", a -> {
            String s = checkString(a, 0, "setRedstoneMode");
            be.setMode(Arrays.stream(RedstoneMode.values()).filter(r -> r.id().equals(s)).findFirst().orElseThrow(() -> new LuaError(
                    Arrays.stream(RedstoneMode.values()).map(r -> '"' + r.id() + '"').collect(Collectors.joining(", ")) + "?")));
            return ret();
        });
        return m;
    }

    /** Je Reihe {input = {name, count}, output = …, progress = 0–1}; leere Plätze fehlen. */
    private LuaTable rows() {
        LuaTable all = new LuaTable();
        for (int i = 0; i < be.tier().rows; i++) {
            LuaTable t = new LuaTable();
            t.put("input", item(be.getItem(i * 2)));
            t.put("output", item(be.getItem(i * 2 + 1)));
            t.put("progress", be.progress(i));
            all.set((double) (i + 1), t);
        }
        return all;
    }

    private static @org.jspecify.annotations.Nullable LuaTable item(ItemStack s) {
        if (s.isEmpty()) return null;
        LuaTable t = new LuaTable();
        t.put("name", BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
        t.put("count", (double) s.getCount());
        return t;
    }

    private LuaTable upgrades() {
        LuaTable t = new LuaTable();
        for (MachineUpgrade u : be.tier().upgrades) t.put(u.name().toLowerCase(Locale.ROOT), (double) be.count(u));
        return t;
    }
}
