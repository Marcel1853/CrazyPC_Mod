package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;

/** Was man am Anschluss einer Leitung außer Einfügen/Entnehmen einstellt: Redstone, Verteilung, Filter, Upgrade, Mini-PC. */
public final class ConnectorSettings {
    /** Filterplätze 0–8, danach die Plätze für Upgrade und Mini-PC. */
    public static final int FILTER = 9, UPGRADE = 9, COMPUTER = 10, SIZE = 11;

    public enum Redstone {ALWAYS, WITH_SIGNAL, WITHOUT_SIGNAL}

    /** Reihenfolge der Ziele beim Entnehmen. */
    public enum Spread {ROUND_ROBIN, NEAREST, FARTHEST, RANDOM}

    static final ConnectorSettings DEFAULT = new ConnectorSettings();

    public final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    public Redstone redstone = Redstone.ALWAYS;
    public Spread spread = Spread.ROUND_ROBIN;
    /** Filter kehrt sich um: Aufgelistetes bleibt draußen. */
    public boolean deny;
    /** Auch Verzauberung, Name und Schaden müssen stimmen. */
    public boolean exact;
    /** Redstone-Leitung mit Mini-PC: Signal, das der Computer ausgibt, Ende eines Impulses (Spielzeit, 0 = keiner) und zuletzt gelesenes Signal. */
    int power, input = -1;
    long until;

    boolean isDefault() {
        return redstone == Redstone.ALWAYS && spread == Spread.ROUND_ROBIN && !deny && !exact && items.stream().allMatch(ItemStack::isEmpty);
    }

    /** Arbeitet der Anschluss gerade (Redstone am Leitungsblock)? */
    boolean active(Level level, BlockPos conduit) {
        return redstone == Redstone.ALWAYS || ConduitBlockEntity.powered(level, conduit) == (redstone == Redstone.WITH_SIGNAL);
    }

    /** Vielfaches der Grundmenge bei Items und Wasser: 1, 4, 16 oder 64. */
    int factor() {
        return 1 << 2 * tier();
    }

    int tier() {
        return tier(items.get(UPGRADE));
    }

    /** Steckt ein Mini-PC im Anschluss? */
    public boolean controller() {
        return items.get(COMPUTER).is(ModItems.PIPE_COMPUTER.get());
    }

    /** Platz, in den das Item gehört: {@link #UPGRADE}, bei Items und Redstone auch {@link #COMPUTER}, sonst −1. */
    public static int partSlot(int type, ItemStack stack) {
        return tier(stack) > 0 ? UPGRADE : (type == ConduitTypes.ITEMS || type == ConduitTypes.REDSTONE) && stack.is(ModItems.PIPE_COMPUTER.get()) ? COMPUTER : -1;
    }

    /** Stufe des Upgrades 1–3, 0 = keines. */
    public static int tier(ItemStack stack) {
        for (int i = 0; i < ModItems.CONDUIT_UPGRADES.size(); i++) if (stack.is(ModItems.CONDUIT_UPGRADES.get(i).get())) return i + 1;
        return 0;
    }

    /** Darf das Item in den Filter dieser Leitung? Bei Wasser nur gefüllte Behälter und Kühlflüssigkeit. */
    public static boolean filterItem(int type, ItemStack stack) {
        return type == ConduitTypes.ITEMS || type == ConduitTypes.WATER
                && (stack.is(ModItems.COOLANT.get()) || !FluidUtil.getFirstStackContained(stack).isEmpty());
    }

    boolean allows(ItemResource item) {
        boolean any = false;
        for (int i = 0; i < FILTER; i++) {
            ItemStack f = items.get(i);
            if (f.isEmpty()) continue;
            any = true;
            if (exact ? item.matches(f) : item.is(f.getItem())) return !deny;
        }
        return !any || deny;
    }

    /** Flüssigkeiten: Im Filter liegen Eimer oder andere gefüllte Behälter, für Kühlflüssigkeit deren Item. */
    boolean allows(Fluid fluid, boolean coolant) {
        boolean any = false;
        for (int i = 0; i < FILTER; i++) {
            ItemStack f = items.get(i);
            if (f.isEmpty()) continue;
            any = true;
            boolean isCoolant = f.is(ModItems.COOLANT.get());
            if (coolant ? isCoolant : !isCoolant && fluid != Fluids.EMPTY && FluidUtil.getFirstStackContained(f).getFluid() == fluid) return !deny;
        }
        return !any || deny;
    }

    void save(ValueOutput out) {
        out.putInt("Redstone", redstone.ordinal());
        out.putInt("Spread", spread.ordinal());
        out.putBoolean("Deny", deny);
        out.putBoolean("Exact", exact);
        if (power > 0 && until == 0) out.putInt("Power", power);
        net.minecraft.world.ContainerHelper.saveAllItems(out, items);
    }

    static ConnectorSettings load(ValueInput in) {
        ConnectorSettings s = new ConnectorSettings();
        s.redstone = Redstone.values()[Math.floorMod(in.getIntOr("Redstone", 0), 3)];
        s.spread = Spread.values()[Math.floorMod(in.getIntOr("Spread", 0), 4)];
        s.deny = in.getBooleanOr("Deny", false);
        s.exact = in.getBooleanOr("Exact", false);
        s.power = Math.floorMod(in.getIntOr("Power", 0), 16);
        net.minecraft.world.ContainerHelper.loadAllItems(in, s.items);
        if (s.items.get(UPGRADE).is(ModItems.PIPE_COMPUTER.get())) s.items.set(COMPUTER, s.items.set(UPGRADE, ItemStack.EMPTY));   // bis 0.0.2 ein gemeinsamer Platz
        return s;
    }
}
