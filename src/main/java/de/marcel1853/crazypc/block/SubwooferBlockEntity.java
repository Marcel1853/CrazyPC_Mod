package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetName;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.Args;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Subwoofer: spielt jeden Ton der Lautsprecher im Umkreis von {@link #RANGE} Blöcken eine Oktave tiefer mit. Die
 * Bassstufe (0–3) stellt man per Rechtsklick am Drehregler oder über Lua ein. Damit Lautsprecher nicht die Welt
 * absuchen müssen, meldet sich jeder Subwoofer beim Laden in einer kleinen Liste pro Dimension an.
 */
public class SubwooferBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity implements PeripheralProvider, Peripheral {
    public static final int RANGE = 8, MAX_BASS = 3;
    private static final Map<ResourceKey<Level>, Set<BlockPos>> LOADED = new ConcurrentHashMap<>();

    private int bass = 2;
    private final NetName netName = new NetName();

    public SubwooferBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SUBWOOFER.get(), pos, state);
    }

    public int bass() {
        return bass;
    }

    public void setBass(int value) {
        bass = Math.max(0, Math.min(MAX_BASS, value));
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) LOADED.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(worldPosition);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide()) {
            Set<BlockPos> set = LOADED.get(level.dimension());
            if (set != null) set.remove(worldPosition);
        }
    }

    /** Geladene Subwoofer in Reichweite einer der Boxen (für Musik), in fester Reihenfolge. */
    public static java.util.List<SubwooferBlockEntity> near(ServerLevel level, java.util.List<BlockPos> speakers) {
        return LOADED.getOrDefault(level.dimension(), Set.of()).stream().sorted()
                .filter(p -> speakers.stream().anyMatch(s -> p.closerThan(s, RANGE)))
                .map(level::getBlockEntity).filter(SubwooferBlockEntity.class::isInstance).map(SubwooferBlockEntity.class::cast).toList();
    }

    /** Vom Lautsprecher aufgerufen (Server-Thread): alle Subwoofer in Reichweite spielen den Ton tiefer mit. */
    public static void echo(ServerLevel level, BlockPos speaker, Holder<SoundEvent> sound, float volume, float pitch) {
        Set<BlockPos> set = LOADED.get(level.dimension());
        if (set == null || set.isEmpty()) return;
        for (BlockPos p : set) {
            if (p.distManhattan(speaker) > RANGE * 3 || !p.closerThan(speaker, RANGE)) continue;
            if (!(level.getBlockEntity(p) instanceof SubwooferBlockEntity sub) || sub.bass == 0) continue;
            float v = Math.min(3f, volume * (0.45f * sub.bass));
            level.playSeededSound(null, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, sound, SoundSource.RECORDS,
                    v, Math.max(0.5f, pitch * 0.5f), level.getRandom().nextLong());
        }
    }

    @Override
    public @Nullable Peripheral getPeripheral(Direction side) {
        return this;
    }

    @Override
    public double busPower() {
        return 1;
    }

    @Override
    public String getPeripheralType() {
        return "subwoofer";
    }

    @Override
    public String networkName() {
        return netName.get(this, "subwoofer");
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        m.put("getBass", LuaFunction.of("getBass", (s, a) -> Args.ret(bass)));
        m.put("setBass", LuaFunction.of("setBass", (s, a) -> {
            int v = (int) Args.checkNumber(a, 0, "setBass");
            c.runMain(() -> setBass(v));
            return Args.ret();
        }));
        return m;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        netName.save(out);
        out.putInt("Bass", bass);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        netName.load(in);
        bass = in.getIntOr("Bass", 2);
    }
}
