package de.marcel1853.crazypc.block;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.box.BoxBlockEntity;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.Args;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.music.Tone;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lautsprecher aller Bauarten: spielt Noten (wie Notenblöcke), beliebige Minecraft-Sounds und Musik vom Computer. Jede Box
 * hat eigene Regler für Lautstärke, Bass und Höhen; sie kommen zu denen des Computers dazu.
 */
public class SpeakerBlockEntity extends BoxBlockEntity implements DevicePanel {
    private static final int NAME = 1, VOLUME = 2, BASS = 3, TREBLE = 4, NEUTRAL = 5, STEP = 5;
    private static final int MAX_PER_TICK = 8;
    private final AtomicInteger budget = new AtomicInteger(MAX_PER_TICK);
    private volatile long lastTick;

    public SpeakerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPEAKER.get(), "speaker", pos, state);
    }

    /** Nur die Regler dieser Box. */
    private final Tone own = new Tone();

    public Tone own() {
        return own;
    }

    /** So klingt das Lied hier: Regler des Computers, dieser Box und die Klangfarbe der Bauart zusammen. */
    public Tone mix(Tone master) {
        Tone t = new Tone();
        t.volume = Math.round(master.volume * own.volume / 100f);
        t.bass = Math.clamp(master.bass + own.bass - Tone.NEUTRAL + kind().bass, 0, 100);
        t.treble = Math.clamp(master.treble + own.treble - Tone.NEUTRAL + kind().treble, 0, 100);
        t.sub = master.sub;
        return t;
    }

    public void setVolume(int v) {
        change(b -> ((SpeakerBlockEntity) b).own.volume = Math.clamp(v, 0, Tone.FULL));
    }

    public void setBass(int v) {
        change(b -> ((SpeakerBlockEntity) b).own.bass = Math.clamp(v, 0, 100));
    }

    public void setTreble(int v) {
        change(b -> ((SpeakerBlockEntity) b).own.treble = Math.clamp(v, 0, 100));
    }

    @Override
    protected boolean configured() {
        return super.configured() || own.pack() != new Tone().pack();
    }

    @Override
    protected void copyFrom(BoxBlockEntity other) {
        super.copyFrom(other);
        if (other instanceof SpeakerBlockEntity s) own.unpack(s.own.pack());
    }

    // ---------------- Fenster ----------------

    @Override
    public void use(ServerPlayer player) {
        DeviceMenu.open(player, this);
    }

    @Override
    public String wikiPage() {
        return "boxen";
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        r.input(NAME, "Name", label);
        r.step(VOLUME, "Lautstärke", own.volume + " %");
        r.step(BASS, "Bass", signed(own.bass));
        r.step(TREBLE, "Höhen", signed(own.treble));
        r.button(NEUTRAL, "Zurücksetzen", false);
        r.info("Name im Netzwerk", networkName());
        if (kind().stacks()) r.info("Blöcke im Verbund", String.valueOf(members().size()));
        r.info("Zu hören bis", CrazyConfig.hearing(range()) + " m");
        r.text("Gilt nur für diese Box und kommt zu den Reglern am Computer dazu.");
    }

    /** Regler um die Mitte: −50 bis +50. */
    private static String signed(int v) {
        return v == Tone.NEUTRAL ? "0" : v > Tone.NEUTRAL ? "+" + (v - Tone.NEUTRAL) : "−" + (Tone.NEUTRAL - v);
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        int by = stepOf(value) * STEP;
        switch (id) {
            case NAME -> setLabel(value);
            case VOLUME -> setVolume(own.volume + by);
            case BASS -> setBass(own.bass + by);
            case TREBLE -> setTreble(own.treble + by);
            case NEUTRAL -> change(b -> ((SpeakerBlockEntity) b).own.reset());
            default -> {
            }
        }
    }

    // ---------------- Speichern ----------------

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Tone", own.pack());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        own.unpack(in.getIntOr("Tone", new Tone().pack()));
    }

    // ---------------- Töne ----------------

    @Override
    public double busPower() {
        return 0.5;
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
            BlockPos p = members().get(members().size() / 2);
            float loud = volume * own.gain();
            sl.playSeededSound(null, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, sound, SoundSource.RECORDS,
                    loud, pitch, sl.getRandom().nextLong());
            SubwooferBlockEntity.echo(sl, p, sound, loud, pitch);
            if (note) sl.sendParticles(ParticleTypes.NOTE, p.getX() + 0.5, p.getY() + 1.2, p.getZ() + 0.5, 1, 0, 0, 0, 0);
        });
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = baseMethods(c);
        knob(m, c, "Volume", Tone.FULL, () -> own.volume, this::setVolume);
        knob(m, c, "Bass", 100, () -> own.bass, this::setBass);
        knob(m, c, "Treble", 100, () -> own.treble, this::setTreble);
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
