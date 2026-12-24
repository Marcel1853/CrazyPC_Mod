package de.marcel1853.crazypc.door;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.checkBoolean;
import static de.marcel1853.crazypc.lua.Args.checkInt;
import static de.marcel1853.crazypc.lua.Args.optInt;
import static de.marcel1853.crazypc.lua.Args.ret;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.security.Security;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.function.Function;

/**
 * Gemeinsames von Kartenleser und Nummernpad: Tür öffnen, wieder schließen, ablehnen.
 * Steuern dürfen nur Computer, die der Besitzer gekoppelt hat – sonst stellt jemand einfach seinen eigenen vor die Tür.
 */
public abstract class DoorLock extends StationBlockEntity {
    public static final int MAX_SECONDS = 60, MAX_LUA = 3600;
    private static final int DENY_TICKS = 20;

    /** So lange bleibt die Tür offen; 0 = bis zum nächsten Mal. */
    private int seconds = 3;
    /** Wer im Sicherheitsblock des Netzes erlaubt ist, kommt ohne Karte oder Code hinein. */
    private boolean guests;
    /** Nur melden, ein Programm entscheidet. */
    private boolean manual;
    private boolean held;
    /** Nummern der gekoppelten Computer. */
    private final Set<Integer> coupled = new ConcurrentSkipListSet<>();
    private long openUntil, denied;

    protected DoorLock(BlockEntityType<?> be, String type, BlockPos pos, BlockState state) {
        super(be, type, pos, state);
    }

    public int seconds() {
        return seconds;
    }

    public boolean guests() {
        return guests;
    }

    public boolean manual() {
        return manual;
    }

    public boolean isOpen() {
        return getBlockState().getValue(StationBlock.ON);
    }

    public boolean isDenied() {
        return getBlockState().getValue(DoorLockBlock.DENIED);
    }

    void setSeconds(int s) {
        seconds = Math.max(0, Math.min(MAX_SECONDS, s));
        setChanged();
    }

    void toggleGuests() {
        guests = !guests;
        setChanged();
    }

    /** Einstellen darf der Besitzer, dazu die Spielleitung. */
    boolean manages(ServerPlayer p) {
        return owner().is(p.getUUID()) || Security.bypass(p);
    }

    /** Hängt ein Sicherheitsblock desselben Besitzers im Netz? Ein fremder, außen angeklemmter zählt nicht. */
    boolean hasSecurity() {
        return Security.locks(server(), worldPosition).stream().anyMatch(s -> s.owner().is(owner().id()));
    }

    protected boolean isGuest(ServerPlayer p) {
        return guests && hasSecurity() && Security.allowed(server(), worldPosition, p.getUUID());
    }

    // ------------------------------------------------------------------ Öffnen und Ablehnen

    /** Karte, Code oder Gast war richtig. */
    protected void grant() {
        if (manual) return;
        if (seconds > 0) open(seconds);
        else if (held) close();
        else {
            held = true;
            show(true, false);
            sound(SoundEvents.NOTE_BLOCK_PLING, 1.6f);
        }
    }

    protected void refuse() {
        if (!manual) deny();
    }

    void open(int sec) {
        held = false;
        openUntil = server().getGameTime() + sec * 20L;
        show(true, false);
        sound(SoundEvents.NOTE_BLOCK_PLING, 1.6f);
    }

    void close() {
        held = false;
        show(false, false);
    }

    void deny() {
        denied = server().getGameTime() + DENY_TICKS;
        show(isOpen(), true);
        sound(SoundEvents.NOTE_BLOCK_BASS, 0.6f);
    }

    private void sound(Holder<SoundEvent> s, float pitch) {
        server().playSound(null, worldPosition, s.value(), SoundSource.BLOCKS, 0.5f, pitch);
    }

    private void show(boolean open, boolean no) {
        BlockState old = getBlockState(), now = old.setValue(StationBlock.ON, open).setValue(DoorLockBlock.DENIED, no);
        setChanged();
        if (old == now) return;
        server().setBlock(worldPosition, now, Block.UPDATE_ALL);
        if (old.getValue(StationBlock.ON) != open) DoorLockBlock.signalChanged(now, server(), worldPosition);
    }

    @Override
    protected void tick() {
        long now = server().getGameTime();
        boolean open = isOpen() && (held || now < openUntil), no = isDenied() && now < denied;
        if (open != isOpen() || no != isDenied()) show(open, no);
    }

    protected static void say(ServerPlayer p, String key, Object... args) {
        p.sendOverlayMessage(Component.translatable("message.crazypc." + key, args));
    }

    // ------------------------------------------------------------------ Gekoppelte Computer

    boolean isCoupled() {
        return !coupled.isEmpty();
    }

    /** Gekoppelte Computer, sonst die gerade angeschlossenen. */
    List<Integer> computerIds() {
        return isCoupled() ? List.copyOf(coupled) : computers.keySet().stream().map(Computer::getId).distinct().sorted().toList();
    }

    /** Koppelt alle Computer, die jetzt angeschlossen sind, oder löst alle Kopplungen. */
    void toggleCoupling() {
        if (isCoupled()) {
            coupled.clear();
            manual = false;   // sonst entscheidet niemand mehr
        } else coupled.addAll(computerIds());
        setChanged();
    }

    @Override
    protected void event(Object... ev) {
        computers.forEach((c, name) -> {
            if (!coupled.contains(c.getId())) return;
            Object[] all = java.util.Arrays.copyOf(ev, ev.length + 1);
            all[ev.length] = name;
            c.queueEvent(all);
        });
    }

    /** Befehl nur für gekoppelte Computer. */
    protected void command(LuaTable m, Computer c, String name, Function<Object[], Object[]> body) {
        BlockMethods.main(m, c, name, a -> {
            if (!coupled.contains(c.getId())) throw new LuaError(tr("Dieser Computer ist nicht gekoppelt. Der Besitzer schaltet ihn im Fenster des Schlosses frei"));
            return body.apply(a);
        });
    }

    // ------------------------------------------------------------------ Peripherie

    @Override
    public double busPower() {
        return 1;
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        command(m, c, "open", a -> {
            open(Math.max(1, Math.min(MAX_LUA, optInt(a, 0, "open", Math.max(1, seconds)))));
            return ret();
        });
        command(m, c, "close", a -> {
            close();
            return ret();
        });
        command(m, c, "deny", a -> {
            deny();
            return ret();
        });
        command(m, c, "isOpen", a -> ret(isOpen()));
        command(m, c, "setTime", a -> {
            setSeconds(checkInt(a, 0, "setTime"));
            return ret();
        });
        command(m, c, "getTime", a -> ret((double) seconds));
        command(m, c, "setManual", a -> {
            manual = checkBoolean(a, 0, "setManual");
            setChanged();
            return ret();
        });
        command(m, c, "isManual", a -> ret(manual));
        return m;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Seconds", seconds);
        out.putBoolean("Guests", guests);
        out.putBoolean("Manual", manual);
        out.putBoolean("Held", held);
        out.putLong("OpenUntil", openUntil);
        out.putIntArray("Computers", coupled.stream().mapToInt(Integer::intValue).toArray());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        seconds = Math.max(0, Math.min(MAX_SECONDS, in.getIntOr("Seconds", 3)));
        guests = in.getBooleanOr("Guests", false);
        manual = in.getBooleanOr("Manual", false);
        held = in.getBooleanOr("Held", false);
        openUntil = in.getLongOr("OpenUntil", 0);
        coupled.clear();
        in.getIntArray("Computers").ifPresent(a -> java.util.Arrays.stream(a).forEach(coupled::add));
    }
}
