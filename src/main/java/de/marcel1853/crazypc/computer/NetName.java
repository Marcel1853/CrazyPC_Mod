package de.marcel1853.crazypc.computer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Fester Name eines Geräts im Netzwerk, z. B. "monitor_3" oder "drive_0". Die Nummer wird beim ersten Bedarf
 * vergeben (fortlaufend je Geräteart) und mit dem Block gespeichert.
 */
public final class NetName {
    private int id = -1;

    public String get(BlockEntity be, String type) {
        if (id < 0 && be.getLevel() instanceof ServerLevel sl) {
            id = Ids.next(sl.getServer(), "net_" + type);
            be.setChanged();
        }
        return type + "_" + Math.max(0, id);
    }

    /** Nummern tauschen: ein Verbund behält so seinen Namen, auch wenn sein Ursprung wechselt. */
    public void swap(NetName other) {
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
    }

    public void load(ValueInput in) {
        id = in.getIntOr("NetId", -1);
    }
}
