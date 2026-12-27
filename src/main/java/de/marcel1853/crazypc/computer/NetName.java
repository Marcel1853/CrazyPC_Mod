package de.marcel1853.crazypc.computer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fester Name eines Geräts im Netzwerk, z. B. "monitor_3" oder "drive_0". Die Nummer wird beim ersten Bedarf
 * vergeben (fortlaufend je Geräteart) und mit dem Block gespeichert. Kopierte Blöcke (/clone, Strukturen) bekommen eine
 * neue Nummer, sonst verdeckt im Netzwerk ein Gerät das andere.
 */
public final class NetName {
    /** Welcher Block einen Namen gerade trägt. */
    private static final Map<String, WeakReference<BlockEntity>> USED = new ConcurrentHashMap<>();
    private static final long NO_POS = Long.MIN_VALUE;

    private int id = -1;
    /** Stelle, für die die Nummer vergeben wurde; bei einer Kopie passt sie nicht mehr. */
    private long at = NO_POS;
    private String type = "";

    public String get(BlockEntity be, String type) {
        if (be.getLevel() instanceof ServerLevel sl) {
            this.type = type;
            long here = be.getBlockPos().asLong();
            if (id < 0 || at != NO_POS && at != here || taken(be, type + "_" + id)) {
                id = Ids.next(sl.getServer(), "net_" + type);
                taken(be, type + "_" + id);
                at = NO_POS;
            }
            if (at != here) {
                at = here;
                be.setChanged();
            }
        }
        return type + "_" + Math.max(0, id);
    }

    /** Trägt schon ein anderer geladener Block diesen Namen? Wenn nicht, gehört er ab jetzt diesem. */
    public static boolean taken(BlockEntity be, String name) {
        WeakReference<BlockEntity> ref = USED.get(name);
        BlockEntity o = ref == null ? null : ref.get();
        if (o == be) return false;
        if (o != null && !o.isRemoved() && o.getLevel() instanceof ServerLevel sl && (sl != be.getLevel() || !o.getBlockPos().equals(be.getBlockPos()))
                && sl.isLoaded(o.getBlockPos()) && sl.getBlockEntity(o.getBlockPos()) == o) return true;
        USED.put(name, new WeakReference<>(be));
        return false;
    }

    /** Nummern tauschen: ein Verbund behält so seinen Namen, auch wenn sein Ursprung wechselt. */
    public void swap(NetName other) {
        USED.remove(type + "_" + id);
        USED.remove(other.type + "_" + other.id);
        int i = id;
        id = other.id;
        other.id = i;
    }

    /** Vergebene Nummer oder −1. */
    public int id() {
        return id;
    }

    public void save(ValueOutput out) {
        if (id >= 0) out.putInt("NetId", id);
        if (id >= 0 && at != NO_POS) out.putLong("NetPos", at);
    }

    public void load(ValueInput in) {
        id = in.getIntOr("NetId", -1);
        at = in.getLongOr("NetPos", NO_POS);
    }
}
