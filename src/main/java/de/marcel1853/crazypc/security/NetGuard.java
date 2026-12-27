package de.marcel1853.crazypc.security;

import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.conduit.WiredNetworks.ComputerContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Welche Computer gehören in ein geschütztes Netz? Entscheidend ist ihr Besitzer: Ein fremder Computer am Kabel sieht nichts
 * vom Netz und das Netz nichts von ihm, auch wenn sein Besitzer vorher ein Programm gestartet hat.
 * Nur auf dem Server-Thread benutzen.
 */
public final class NetGuard {
    private NetGuard() {
    }

    private static final Set<SecurityBlockEntity> LOADED = Collections.newSetFromMap(new WeakHashMap<>());
    private static long cacheVersion = -1;
    private static final Map<Level, Map<BlockPos, List<SecurityBlockEntity>>> CACHE = new WeakHashMap<>();

    static void add(SecurityBlockEntity s) {
        LOADED.add(s);
    }

    static void remove(SecurityBlockEntity s) {
        LOADED.remove(s);
    }

    /** Alle Sicherheitsblöcke, die über Leitungen an diesem Block hängen, älteste zuerst. */
    static List<SecurityBlockEntity> all(Level level, BlockPos pos) {
        if (LOADED.isEmpty()) return List.of();
        if (cacheVersion != WiredNetworks.version()) {
            CACHE.clear();
            cacheVersion = WiredNetworks.version();
        }
        Map<BlockPos, List<SecurityBlockEntity>> known = CACHE.get(level);
        if (known == null) CACHE.put(level, known = find(level));
        return known.getOrDefault(pos, List.of());
    }

    private static Map<BlockPos, List<SecurityBlockEntity>> find(Level level) {
        Map<BlockPos, List<SecurityBlockEntity>> out = new HashMap<>();
        List<SecurityBlockEntity> locks = new ArrayList<>(LOADED);
        locks.removeIf(s -> s.getLevel() != level || s.isRemoved() || s.owner().isNone() || !level.isLoaded(s.getBlockPos()));
        locks.sort(Comparator.comparingLong(SecurityBlockEntity::since));
        for (SecurityBlockEntity s : locks) {
            Set<BlockPos> reach = new java.util.HashSet<>();
            for (BlockPos p : Security.network(level, s.getBlockPos())) {
                reach.add(p);
                if (level.getBlockEntity(p) instanceof ComputerContainer cc) reach.addAll(cc.connectors(p));
            }
            for (BlockPos p : reach) out.computeIfAbsent(p, k -> new ArrayList<>()).add(s);
        }
        return out;
    }

    /**
     * Die geltenden Sicherheitsblöcke. Wurde einer erst in ein fremdes geschütztes Netz gesetzt (guest), zählt er nur, wenn
     * dessen Blöcke seinen Besitzer kennen. Treffen zwei fertige Netze aufeinander, gelten beide.
     */
    static List<SecurityBlockEntity> governing(Level level, BlockPos pos) {
        List<SecurityBlockEntity> all = all(level, pos);
        if (all.size() < 2) return all;
        List<SecurityBlockEntity> base = new ArrayList<>(all.stream().filter(s -> !s.guest()).toList());
        if (base.isEmpty()) base.add(all.get(0));
        List<SecurityBlockEntity> out = new ArrayList<>(base);
        for (SecurityBlockEntity s : all) if (!base.contains(s) && base.stream().allMatch(b -> b.permits(s.owner().id()))) out.add(s);
        return out;
    }

    private static PlayerRef owner(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ComputerContainer cc ? cc.netOwner() : PlayerRef.NONE;
    }

    /** Hängt hier ein Computer an einem geschützten Netz, in das sein Besitzer nicht darf? */
    static boolean outside(Level level, BlockPos pos) {
        return isComputer(level, pos) && denied(level, pos, pos, SecurityLevel.USE);
    }

    private static boolean isComputer(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ComputerContainer;
    }

    /** Verbietet das Netz bei {@code at} den Computer an {@code who}? Ohne Besitzer zählt nur, ob er selbst an einem geschützten Netz hängt. */
    private static boolean denied(Level level, BlockPos at, BlockPos who, SecurityLevel need) {
        return denied(level, governing(level, at), who, need);
    }

    private static boolean denied(Level level, List<SecurityBlockEntity> locks, BlockPos who, SecurityLevel need) {
        if (locks.isEmpty() || !isComputer(level, who)) return false;
        PlayerRef o = owner(level, who);
        if (o.isNone() && all(level, who).isEmpty()) return false;
        for (SecurityBlockEntity s : locks) if (!s.level(o.id()).atLeast(need)) return true;
        return false;
    }

    /** Dürfen die Blöcke a und b einander im Netzwerk sehen? */
    public static boolean visible(Level level, BlockPos a, BlockPos b) {
        return LOADED.isEmpty() || !denied(level, b, a, SecurityLevel.USE) && !denied(level, a, b, SecurityLevel.USE);
    }

    /** Geräte, die der Computer an {@code self} nur auslesen darf. */
    public static Set<BlockPos> readOnly(Level level, BlockPos self, Map<BlockPos, Integer> reach) {
        if (LOADED.isEmpty() || !isComputer(level, self)) return Set.of();
        Set<BlockPos> out = new java.util.HashSet<>();
        for (BlockPos p : reach.keySet()) if (!isComputer(level, p) && !visible(level, self, p) && !denied(level, p, self, SecurityLevel.VIEW)) out.add(p);
        return out;
    }

    /** Nimmt aus einer Netzsuche alles heraus, was der Block {@code self} nicht sehen darf. */
    public static void filter(Level level, BlockPos self, Map<BlockPos, Integer> reach) {
        if (LOADED.isEmpty()) return;
        reach.keySet().removeIf(p -> !visible(level, self, p) && !(level.getBlockEntity(p) instanceof ComputerContainer cc
                && cc.connectors(p).stream().anyMatch(q -> visible(level, self, q))));   // Serverwand: es reicht ein erlaubtes Rack
    }

    /** Was darf der Computer mit einem Gerät direkt neben sich? */
    public static SecurityLevel touch(Level level, BlockPos computer, BlockPos device) {
        if (LOADED.isEmpty() || !Security.guarded(level.getBlockState(device))) return SecurityLevel.USE;
        List<SecurityBlockEntity> locks = Security.locks(level, device);
        if (!denied(level, locks, computer, SecurityLevel.USE)) return SecurityLevel.USE;
        return denied(level, locks, computer, SecurityLevel.VIEW) ? SecurityLevel.BLOCKED : SecurityLevel.VIEW;
    }

    /** Führt eines der Netze mit diesen Geräten zu einem Sicherheitsblock, der den Computer an {@code pos} nicht hereinlässt? */
    public static boolean cuts(Level level, Set<BlockPos> devices, BlockPos pos) {
        if (LOADED.isEmpty() || !outside(level, pos)) return false;
        for (BlockPos p : devices) if (!p.equals(pos) && denied(level, p, pos, SecurityLevel.VIEW)) return true;
        return false;
    }
}
