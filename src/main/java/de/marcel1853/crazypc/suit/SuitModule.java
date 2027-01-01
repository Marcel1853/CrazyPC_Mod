package de.marcel1853.crazypc.suit;

import de.marcel1853.crazypc.config.CrazyConfig;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** Module zum Einstecken in ein Rüstungsteil. Reihenfolge = Bit für „ausgeschaltet“, neue nur hinten anhängen. */
public enum SuitModule {
    NIGHT("night", EquipmentSlot.HEAD, 2), WARNER("warner", EquipmentSlot.HEAD, 1), SCANNER("scanner", EquipmentSlot.HEAD, 0),
    MAGNET("magnet", EquipmentSlot.CHEST, 2), SHIELD("shield", EquipmentSlot.CHEST, 1), SPEED("speed", EquipmentSlot.LEGS, 4), JUMP("jump", EquipmentSlot.FEET, 1),
    /** Die Elytra aus Minecraft; gleitet auch mit leerem Akku, damit niemand vom Himmel fällt. */
    GLIDER("glider", EquipmentSlot.CHEST, 0),
    LOCKER("locker", EquipmentSlot.LEGS, 0);

    public static final SuitModule[] ALL = values();

    public final String id;
    public final EquipmentSlot slot;
    /** Verbrauch je Tick, solange es an ist. */
    public final int use;

    SuitModule(String id, EquipmentSlot slot, int use) {
        this.id = id;
        this.slot = slot;
        this.use = use;
    }

    public static @Nullable SuitModule of(ItemStack s) {
        return of(s.getItem());
    }

    static @Nullable SuitModule of(Item item) {
        return item == Items.ELYTRA ? GLIDER : item instanceof SuitModuleItem i ? i.module : null;
    }

    public static @Nullable SuitModule byName(String id) {
        for (SuitModule m : ALL) if (m.id.equals(id)) return m;
        return null;
    }

    /** Eingesteckt, eingeschaltet, vom Server erlaubt und mit Strom? */
    public boolean active(LivingEntity e) {
        return Suit.wears(e, slot) && SuitModules.on(e.getItemBySlot(slot), this) && (this == GLIDER || Suit.powered(e)) && CrazyConfig.suitModule(id);
    }
}
