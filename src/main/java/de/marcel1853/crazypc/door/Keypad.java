package de.marcel1853.crazypc.door;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.checkString;
import static de.marcel1853.crazypc.lua.Args.ret;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Nummernpad: meldet den Code dem Computer. Lehnt der dreimal ab, sperrt es sich, jedes Mal doppelt so lange. */
public class Keypad extends DoorLock {
    public static final int MIN = 3, MAX = 8;
    private static final int TRIES = 3, LOCK = 15 * 20, MAX_LOCK = 240 * 20;

    private String code = "";
    private int wrong;
    private long lockedUntil, nextTry;

    public Keypad(BlockPos pos, BlockState state) {
        super(ModBlockEntities.KEYPAD.get(), "keypad", pos, state);
    }

    public boolean hasCode() {
        return !code.isEmpty();
    }

    /** Sekunden, bis wieder getippt werden darf. */
    public int waiting() {
        return (int) Math.max(0, Math.ceilDiv(lockedUntil - server().getGameTime(), 20L));
    }

    private static boolean valid(String s) {
        return s.matches("[0-9]{" + MIN + "," + MAX + "}");
    }

    boolean setCode(String s) {
        if (!valid(s)) return false;
        code = s;
        wrong = 0;
        lockedUntil = 0;
        setChanged();
        return true;
    }

    /** Ein Spieler hat einen Code eingegeben; ob er mit dem eingestellten übereinstimmt, steht im Ereignis. */
    void enter(ServerPlayer p, String typed) {
        long now = server().getGameTime();
        if (!valid(typed) || waiting() > 0 || now < nextTry) return;
        nextTry = now + 10;   // das Programm soll erst antworten, sonst ließe sich schnell durchprobieren
        visit(p, "");
        report(p, "keypad", typed, p.getScoreboardName(), typed.equals(code), DEVICE);
    }

    @Override
    void deny() {
        if (online() && ++wrong % TRIES == 0) lockedUntil = server().getGameTime() + Math.min(MAX_LOCK, (long) LOCK << Math.min(8, wrong / TRIES - 1));
        super.deny();
    }

    @Override
    void open(int sec) {
        wrong = 0;
        super.open(sec);
    }

    @Override
    protected void use(ServerPlayer p) {
        if (!manages(p) && isGuest(p)) {
            visit(p, "");
            report(p, "keypad", "", p.getScoreboardName(), true, DEVICE);
        } else DoorMenu.open(p, this);
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = super.createMethods(c, side);
        command(m, c, "setCode", a -> {
            if (!setCode(checkString(a, 0, "setCode"))) throw new LuaError(tr("Der Code braucht 3 bis 8 Ziffern"));
            return ret();
        });
        command(m, c, "hasCode", a -> ret(hasCode()));
        return m;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putString("Code", code);
        out.putInt("Wrong", wrong);
        out.putLong("LockedUntil", lockedUntil);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        code = in.getStringOr("Code", "");
        wrong = in.getIntOr("Wrong", 0);
        lockedUntil = in.getLongOr("LockedUntil", 0);
    }
}
