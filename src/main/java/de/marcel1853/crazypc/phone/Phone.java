package de.marcel1853.crazypc.phone;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.Numbers;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Telefon mit eigener Nummer. Den Hörer hält ein Spieler oder ein Programm (Anrufbeantworter). */
public class Phone extends StationBlockEntity {
    public static final int IDLE = 0, DIALING = 1, RINGING = 2, TALKING = 3;
    private static final String[] STATES = {"idle", "dialing", "ringing", "talking"};
    /** Meldungen im Fenster. */
    public static final int CALLING = 1, UNREACHABLE = 2, REFUSED = 3, BUSY = 4, SELF = 5, ENDED = 6, NO_ANSWER = 7, MISSED = 8, LOST = 9;
    private static final String[] REASONS = {"", "", "unreachable", "refused", "busy", "self"};
    private static final int RANGE = 8, MAX_RECENT = 6;
    static final int MAX_TEXT = 200;
    static final Numbers<Phone> PHONES = new Numbers<>("phone", 1000);

    /** Eintrag der Anrufliste. */
    public record Recent(int number, String name, boolean missed) {
        static final Codec<Recent> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("number").forGetter(Recent::number),
                Codec.STRING.fieldOf("name").forGetter(Recent::name), Codec.BOOL.fieldOf("missed").forGetter(Recent::missed)).apply(i, Recent::new));
    }

    private int number = -1;
    private boolean quiet;
    private final List<Recent> recent = new ArrayList<>();
    private @Nullable Call call;
    /** Wer den Hörer hält; ein Programm hat keinen Spieler. */
    private @Nullable UUID user;
    private boolean program;
    int message;

    public Phone(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PHONE.get(), "phone", pos, state);
    }

    // ------------------------------------------------------------------ Zustand

    public int number() {
        return number;
    }

    boolean quiet() {
        return quiet;
    }

    void toggleQuiet() {
        quiet = !quiet;
        setChanged();
    }

    List<Recent> recent() {
        return recent;
    }

    @Nullable Call call() {
        return call;
    }

    /** Bisher Geschriebenes im laufenden Gespräch. */
    public List<String> transcript() {
        return call == null ? List.of() : call.lines.stream().map(Call.Line::text).toList();
    }

    @Nullable UUID user() {
        return user;
    }

    public int state() {
        return call == null ? IDLE : call.talking ? TALKING : call.caller == this ? DIALING : RINGING;
    }

    /** Name in Liste und Gespräch: wer gerade spricht, sonst der Besitzer. */
    String displayName() {
        ServerPlayer p = holder();
        return p != null ? p.getScoreboardName() : owner().isNone() ? "?" : owner().name();
    }

    @Nullable ServerPlayer holder() {
        return user == null ? null : server().getServer().getPlayerList().getPlayer(user);
    }

    ServerLevel world() {
        return server();
    }

    void sound(SoundEvent s, float volume, float pitch) {
        if (level != null) level.playSound(null, worldPosition, s, SoundSource.BLOCKS, volume, pitch);
    }

    // ------------------------------------------------------------------ Anrufen und Auflegen

    /** Wählt; by = null, wenn ein Programm anruft. */
    int dial(int to, @Nullable ServerPlayer by) {
        if (call != null) return message = BUSY;
        if (to == number) return message = SELF;
        Phone p = PHONES.find(to, this);
        if (p == null || !Numbers.connected(this, p, "phone")) return message = UNREACHABLE;
        if (p.quiet) return message = REFUSED;
        if (p.call != null) return message = BUSY;
        take(by);
        call = p.call = new Call(this, p);
        remember(p, false);
        p.remember(this, false);
        p.event("phone_ring", (double) number, displayName());
        return message = CALLING;
    }

    boolean accept(@Nullable ServerPlayer by) {
        if (call == null || state() != RINGING) return false;
        take(by);
        message = 0;
        call.accept();
        return true;
    }

    private void take(@Nullable ServerPlayer by) {
        user = by == null ? null : by.getUUID();
        program = by == null;
    }

    void hangUp() {
        if (call != null) call.end(state() == RINGING ? REFUSED : ENDED);
    }

    void ended(Call c, int reason) {
        if (call != c) return;
        call = null;
        user = null;
        if (program) event("phone_end");
        program = false;
        message = reason;
        if (reason == MISSED && !recent.isEmpty()) recent.set(0, new Recent(recent.getFirst().number(), recent.getFirst().name(), true));
        setChanged();
    }

    private void remember(Phone p, boolean missed) {
        recent.removeIf(r -> r.number() == p.number);
        recent.addFirst(new Recent(p.number, p.displayName(), missed));
        if (recent.size() > MAX_RECENT) recent.removeLast();
        setChanged();
    }

    void say(String text, String name) {
        String t = text.strip();
        if (call != null && call.talking && !t.isEmpty()) call.say(this, name, t.length() > MAX_TEXT ? t.substring(0, MAX_TEXT) : t);
    }

    /** Nur wer selbst abgenommen hat, hört mit: Gespräche von Spielern bekommt kein Programm. */
    void heard(String text, String name) {
        if (program) event("phone_message", text, name);
    }

    @Override
    protected void tick() {
        long now = server().getGameTime();
        if (number < 0 || now % 20 == 0) number = PHONES.register(this, number);
        setLamp(call != null);
        if (call == null) return;
        if (now % 10 == 0 && user != null) {
            ServerPlayer p = holder();
            if (p == null || !p.isAlive() || p.level() != level || p.distanceToSqr(Vec3.atCenterOf(worldPosition)) > RANGE * RANGE) {
                hangUp();
                return;
            }
        }
        if (call.caller == this) call.tick();
    }

    @Override
    protected void use(ServerPlayer player) {
        if (call == null) message = 0;
        PhoneMenu.open(player, this);
    }

    @Override
    public void setRemoved() {
        if (call != null) call.end(LOST);
        super.setRemoved();
    }

    // ------------------------------------------------------------------ Lua

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "getNumber", a -> ret((double) number));
        BlockMethods.main(m, c, "getState", a -> ret(STATES[state()]));
        BlockMethods.main(m, c, "getCaller", a -> call == null ? ret((Object) null) : ret((double) call.other(this).number, call.other(this).displayName()));
        BlockMethods.main(m, c, "dial", a -> {
            int r = dial(checkInt(a, 0, "dial"), null);
            return r == CALLING ? ret(true) : ret(false, REASONS[r]);
        });
        BlockMethods.main(m, c, "answer", a -> ret(accept(null)));
        BlockMethods.main(m, c, "hangUp", a -> {
            if (call != null && user != null && call.talking) throw new LuaError(tr("Gerade spricht ein Spieler"));
            hangUp();
            return ret();
        });
        BlockMethods.main(m, c, "say", a -> {
            if (!program || call == null || !call.talking) return ret(false);
            say(checkString(a, 0, "say"), arg(a, 1) == null ? "Computer" : checkString(a, 1, "say"));
            return ret(true);
        });
        return m;
    }

    @Override
    public double busPower() {
        return call == null ? 1 : 4;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Number", number);
        out.putBoolean("Quiet", quiet);
        out.store("Recent", Recent.CODEC.listOf(), List.copyOf(recent));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        number = in.getIntOr("Number", -1);
        quiet = in.getBooleanOr("Quiet", false);
        recent.clear();
        in.read("Recent", Recent.CODEC.listOf()).ifPresent(recent::addAll);
    }
}
