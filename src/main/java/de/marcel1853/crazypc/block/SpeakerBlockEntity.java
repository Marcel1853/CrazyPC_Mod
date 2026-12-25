package de.marcel1853.crazypc.block;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.Args;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.atomic.AtomicInteger;

/** Lautsprecher: spielt Noten (wie Notenblöcke) und beliebige Minecraft-Sounds. */
public class SpeakerBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity implements PeripheralProvider, Peripheral {
    private static final int MAX_PER_TICK = 8;
    private final AtomicInteger budget = new AtomicInteger(MAX_PER_TICK);
    private volatile long lastTick;

    public SpeakerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPEAKER.get(), pos, state);
    }

    @Override
    public @Nullable Peripheral getPeripheral(Direction side) {
        return this;
    }

    private final de.marcel1853.crazypc.computer.NetName netName = new de.marcel1853.crazypc.computer.NetName();

    @Override
    public String networkName() {
        return netName.get(this, "speaker");
    }

    @Override
    protected void saveAdditional(de.marcel1853.crazypc.port.ValueOutput out) {
        super.saveAdditional(out);
        netName.save(out);
    }

    @Override
    protected void loadAdditional(de.marcel1853.crazypc.port.ValueInput in) {
        super.loadAdditional(in);
        netName.load(in);
    }

    @Override
    public double busPower() {
        return 0.5;
    }

    @Override
    public String getPeripheralType() {
        return "speaker";
    }

    /** Begrenzung: höchstens 8 Töne pro Tick. */
    private boolean take(Computer c) {
        long now = c.getTicksRunning();
        if (now != lastTick) {
            lastTick = now;
            budget.set(MAX_PER_TICK);
        }
        return budget.getAndDecrement() > 0;
    }

    private void play(Computer c, Holder<SoundEvent> sound, float volume, float pitch, boolean note) {
        c.runMain(() -> {
            if (!(level instanceof ServerLevel sl)) return;
            BlockPos p = worldPosition;
            sl.playSeededSound(null, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, sound, SoundSource.RECORDS,
                    volume, pitch, sl.getRandom().nextLong());
            SubwooferBlockEntity.echo(sl, p, sound, volume, pitch);
            if (note) sl.sendParticles(ParticleTypes.NOTE, p.getX() + 0.5, p.getY() + 1.2, p.getZ() + 0.5, 1, 0, 0, 0, 0);
        });
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        m.put("playNote", LuaFunction.of("playNote", (s, a) -> {
            String name = Args.checkString(a, 0, "playNote");
            float volume = (float) Math.max(0, Math.min(3, Args.optNumber(a, 1, "playNote", 1)));
            int note = (int) Math.max(0, Math.min(24, Args.optNumber(a, 2, "playNote", 12)));
            NoteBlockInstrument inst = null;
            for (NoteBlockInstrument i : NoteBlockInstrument.values()) {
                if (i.getSerializedName().equalsIgnoreCase(name)) inst = i;
            }
            if (inst == null) throw new LuaError(tr("Unbekanntes Instrument: ") + name);
            if (!take(c)) return Args.ret(false);
            float pitch = (float) Math.pow(2.0, (note - 12) / 12.0);
            play(c, inst.getSoundEvent(), volume, pitch, true);
            return Args.ret(true);
        }));
        m.put("playSound", LuaFunction.of("playSound", (s, a) -> {
            ResourceLocation id = ResourceLocation.tryParse(Args.checkString(a, 0, "playSound"));
            if (id == null) throw new LuaError(tr("Ungültiger Sound-Name"));
            float volume = (float) Math.max(0, Math.min(3, Args.optNumber(a, 1, "playSound", 1)));
            float pitch = (float) Math.max(0.5, Math.min(2, Args.optNumber(a, 2, "playSound", 1)));
            if (!take(c)) return Args.ret(false);
            play(c, Holder.direct(SoundEvent.createVariableRangeEvent(id)), volume, pitch, false);
            return Args.ret(true);
        }));
        return m;
    }
}
