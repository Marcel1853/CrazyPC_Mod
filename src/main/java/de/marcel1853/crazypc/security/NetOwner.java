package de.marcel1853.crazypc.security;

import de.marcel1853.crazypc.conduit.WiredNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

/**
 * Wem gehört ein Computer oder Rack? Wer ihn setzt. Blöcke ohne Besitzer (ältere Welten, Befehle), die gleich nach dem
 * Laden schon an einem geschützten Netz hängen, gehören dem Besitzer des Sicherheitsblocks – später Angeschlossenes nicht.
 */
public final class NetOwner {
    private static final int WAIT = 40;

    private final Runnable changed;
    private PlayerRef ref = PlayerRef.NONE;
    private boolean settled;
    private int age;

    /** changed: der Block muss gespeichert werden. */
    public NetOwner(Runnable changed) {
        this.changed = changed;
    }

    public PlayerRef get() {
        return ref;
    }

    public void set(PlayerRef p) {
        ref = p;
        settled = true;
        changed.run();
        WiredNetworks.invalidate();
    }

    /** Der Roboter ist umgezogen; das Netz ändert sich dadurch nicht. */
    public void takeOver(NetOwner old) {
        ref = old.ref;
        settled = old.settled;
    }

    public void tick(ServerLevel level, BlockPos pos) {
        if (settled) return;
        if (age++ % 10 == 0) {
            List<SecurityBlockEntity> locks = NetGuard.governing(level, pos);
            if (!locks.isEmpty()) set(locks.get(0).owner());
        }
        if (age <= WAIT || settled) return;
        settled = true;
        changed.run();
    }

    public void save(ValueOutput out) {
        if (!ref.isNone()) out.store("NetOwner", PlayerRef.CODEC, ref);
        out.putBoolean("NetOwnerSettled", settled);
    }

    public void load(ValueInput in) {
        ref = in.read("NetOwner", PlayerRef.CODEC).orElse(PlayerRef.NONE);
        settled = in.getBooleanOr("NetOwnerSettled", false);
    }
}
