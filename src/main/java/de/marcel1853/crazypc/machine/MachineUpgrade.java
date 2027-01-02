package de.marcel1853.crazypc.machine;

import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Upgrades der Maschinen: schneller, mehr gleichzeitig, weniger Strom; die letzten beiden gibt es nur für den Schmelzofen. */
public enum MachineUpgrade {
    SPEED("machine_upgrade_speed"), FACTORY("machine_upgrade_factory"), ECO("machine_upgrade_eco"),
    FUEL("smelter_upgrade_fuel"), INSULATION("smelter_upgrade_insulation");

    /** Höchstens so viele je Sorte. */
    public static final int MAX = 4;
    /** Ersparnis je Stromspar- oder Brennstoff-Upgrade in Prozent. */
    public static final int SAVING = 15;
    public final String id;

    MachineUpgrade(String id) {
        this.id = id;
    }

    /** Wievielfaches Tempo bringen so viele Tempo-Upgrades? */
    public static double speed(int count) {
        return 1 + count / 2.0;
    }

    public int max(MachineKind kind) {
        return this == FACTORY ? kind.maxFactory : MAX;
    }

    public boolean is(ItemStack stack) {
        return stack.is(ModItems.MACHINE_UPGRADES.get(this).get());
    }

    public static @Nullable MachineUpgrade of(ItemStack stack) {
        for (MachineUpgrade u : values()) if (u.is(stack)) return u;
        return null;
    }
}
