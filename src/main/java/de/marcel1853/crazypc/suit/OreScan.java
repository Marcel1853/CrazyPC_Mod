package de.marcel1853.crazypc.suit;

import de.marcel1853.crazypc.gps.GpsTablet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Erz-Sensor: zeigt Erze in der Nähe durch die Wände. Braucht GPS-Empfang, damit er weiß, wo er misst. */
public final class OreScan {
    public static final int RANGE = 12, MAX = 160;
    static final int ENERGY = 10_000, COOLDOWN = 60;
    /** Teil des Blocknamens → Farbe; das erste Passende gilt. */
    private static final Map<String, Integer> COLORS = new LinkedHashMap<>();

    static {
        Object[] all = {"diamond", 0x4FE8E0, "emerald", 0x2FE06A, "redstone", 0xFF3B30, "lapis", 0x3B6BFF, "gold", 0xFFD23F, "copper", 0xFF8A4C, "coal", 0x6B7280,
                "debris", 0xB0705A, "quartz", 0xF4EDE4, "titanium", 0xB79BFF, "iron", 0xE6B99A};
        for (int i = 0; i < all.length; i += 2) COLORS.put((String) all[i], (Integer) all[i + 1]);
    }

    private OreScan() {
    }

    /** Sucht einmal und schickt dem Spieler die Umrandungen; sonst der Schlüssel des Grundes. */
    public static @Nullable String start(ServerPlayer p) {
        SuitSession s = SuitSession.of(p);
        if (s == null || !SuitModule.SCANNER.active(p)) return "message.crazypc.suit_no_power";
        if (Suit.open(p.getItemBySlot(SuitModule.SCANNER.slot))) return "message.crazypc.suit_visor_open";
        if (GpsTablet.fix(p) == null) return "message.crazypc.suit_no_gps";
        if (p.tickCount < s.nextScan) return "message.crazypc.suit_scan_wait";
        if (!Suit.use(p, ENERGY)) return "message.crazypc.suit_no_power";
        s.nextScan = p.tickCount + COOLDOWN;
        SuitSession.send(p, new SuitPayloads.Ores(find(p)));
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.6f);
        return null;
    }

    /** Die nächsten Erze im Würfel um den Spieler. */
    public static List<SuitPayloads.Ore> find(ServerPlayer p) {
        BlockPos at = p.blockPosition();
        List<SuitPayloads.Ore> found = new ArrayList<>();
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-RANGE, -RANGE, -RANGE), at.offset(RANGE, RANGE, RANGE))) {
            if (!p.level().isLoaded(b)) continue;
            BlockState state = p.level().getBlockState(b);
            if (state.is(Tags.Blocks.ORES)) found.add(new SuitPayloads.Ore(b.immutable(), color(state)));
        }
        found.sort(Comparator.comparingDouble(o -> o.pos().distSqr(at)));
        return found.size() > MAX ? List.copyOf(found.subList(0, MAX)) : found;
    }

    private static int color(BlockState s) {
        String name = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        for (var e : COLORS.entrySet()) if (name.contains(e.getKey())) return 0xFF000000 | e.getValue();
        return 0xFFEAF2FF;
    }
}
