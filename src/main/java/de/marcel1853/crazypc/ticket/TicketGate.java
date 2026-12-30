package de.marcel1853.crazypc.ticket;

import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.StationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Ticketschranke: Der Computer legt fest, welche Bereiche gelten. Vorn (Seite mit dem Kartenleser) kommt man nur mit
 * Fahrschein oder Bezahlung durch, von hinten geht sie von selbst auf, auch ohne Computer.
 */
public class TicketGate extends TicketDevice {
    private static final int WAIT = 100, LEAVE = 5, COLLECT = 1, RESET = 2;

    /** Leer = jeder Fahrschein des Besitzers. */
    private List<String> areas = List.of();
    private Item price = Items.AIR;
    private int count = 1;
    /** Vom Programm gesperrt oder dauerhaft geöffnet. */
    private boolean locked, held;
    private int in, out;

    // Laufende Öffnung: für wen, von welcher Seite, ist er schon drüben?
    private long until, seen = -1000;
    private @Nullable UUID guest;
    private boolean fromFront, passed;

    public TicketGate(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TICKET_GATE.get(), "ticket_gate", pos, state);
    }

    // ------------------------------------------------------------------ Durchgehen

    /** Steht er auf der Seite mit dem Kartenleser? */
    private boolean front(ServerPlayer p) {
        Direction d = getBlockState().getValue(StationBlock.FACING);
        return (p.getX() - worldPosition.getX() - 0.5) * d.getStepX() + (p.getZ() - worldPosition.getZ() - 0.5) * d.getStepZ() > 0;
    }

    /** Ein Spieler steht zwischen den Säulen. */
    void inside(ServerPlayer p) {
        long now = server().getGameTime();
        boolean front = front(p);
        if (isOn()) {
            seen = now;
            if (p.getUUID().equals(guest) && front != fromFront) passed = true;
        } else if (!front) {
            out++;
            open(p.getUUID(), false, WAIT);
            seen = now;
            event("ticket_gate", true, p.getScoreboardName(), "", "", "exit");
        }
    }

    private void open(@Nullable UUID who, boolean front, int ticks) {
        guest = who;
        fromFront = front;
        passed = false;
        until = server().getGameTime() + ticks;
        if (!isOn()) server().playSound(null, worldPosition, SoundEvents.FENCE_GATE_OPEN, net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 1.5f);
        setLamp(true);
        setChanged();
    }

    @Override
    protected void tick() {
        boolean hold = held && !locked && online();
        if (!isOn()) {
            if (hold) open(null, true, 0);
            return;
        }
        long now = server().getGameTime();
        if (hold || now - seen <= LEAVE || !passed && now < until) return;
        guest = null;
        setLamp(false);
        server().playSound(null, worldPosition, SoundEvents.FENCE_GATE_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 1.5f);
    }

    /** Darf jetzt jemand hinein? Bei offener Schranke wird kein Fahrschein verbraucht. */
    private boolean ready(ServerPlayer p) {
        if (isOn()) say(p, "open");
        else if (!online()) refuse(p, "offline");
        else if (locked) refuse(p, "locked");
        else return true;
        return false;
    }

    private void enter(ServerPlayer p, String name, String area, String how) {
        in++;
        open(p.getUUID(), true, WAIT);
        sound(SoundEvents.NOTE_BLOCK_PLING, 1.6f);
        say(p, "ok");
        event("ticket_gate", true, p.getScoreboardName(), name, area, how);
    }

    /** Ein Fahrschein wird vorgehalten; ein Einzelfahrschein verschwindet beim Einlösen. */
    public void ticket(ServerPlayer p, ItemStack stack) {
        if (!ready(p)) return;
        Ticket t = stack.get(ModComponents.TICKET.get());
        String no = t == null || !t.seller().id().equals(owner().id()) ? "foreign" : t.day() && t.until() <= level.getGameTime() ? "expired" : t.covers(areas) ? null : "area";
        if (no != null) {
            refuse(p, no, String.join(", ", areas));
            event("ticket_gate", false, p.getScoreboardName(), t == null ? "" : t.name(), t == null ? "" : t.area(), no);
            return;
        }
        if (!t.day()) stack.shrink(1);
        enter(p, t.name(), t.area(), t.day() ? "day" : "single");
    }

    boolean isPrice(ItemStack s) {
        return price != Items.AIR && s.is(price);
    }

    /** Direkt an der Schranke bezahlen. */
    public void pay(ServerPlayer p) {
        if (!ready(p)) return;
        Till.Result r = till.pay(p, price, count);
        if (r == Till.Result.PAID) enter(p, "", "", "paid");
        else refuse(p, r == Till.Result.POOR ? "poor" : "till_full");
    }

    // ------------------------------------------------------------------ Fenster

    /** Der Besitzer sieht den Stand, alle anderen nur, was sie brauchen, um hineinzukommen. */
    @Override
    protected void use(ServerPlayer p) {
        if (mayEdit(p)) DeviceMenu.open(p, this);
        else if (!ready(p)) return;
        else if (price != Items.AIR) say(p, "needed_or", count, new ItemStack(price).getHoverName());
        else say(p, "needed");
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        if (!menu.mayEdit(this)) return;
        if (!online()) r.text("Außer Betrieb: Es ist kein laufender Computer von dir angeschlossen.");
        r.word("Schranke", locked ? "gesperrt" : isOn() ? "offen" : "geschlossen");
        r.word("Gültig für", areas.isEmpty() ? "alle deine Fahrscheine" : String.join(", ", areas));
        r.word("Preis ohne Fahrschein", price == Items.AIR ? "geht nicht" : priceText(price, count));
        computerRow(r);
        r.info("Hineingegangen", "" + in);
        r.info("Hinausgegangen", "" + out);
        r.button(RESET, "Zähler auf 0 setzen", false);
        if (till.box.isEmpty()) return;
        r.word("Einnahmen", till.text());
        r.button(COLLECT, "Einnahmen herausnehmen", false);
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        if (id == COLLECT) collect(p);
        else if (id == RESET && mayEdit(p)) resetCount();
    }

    private void resetCount() {
        in = out = 0;
        setChanged();
    }

    // ------------------------------------------------------------------ Lua

    /** Bereiche als Tabelle oder als einzelne Texte; nichts = alle Fahrscheine. */
    private static List<String> areas(Object[] a) {
        List<String> raw = new ArrayList<>();
        if (arg(a, 0) instanceof LuaTable t) {
            for (int i = 1; t.get((double) i) != null && i <= 32; i++) raw.add(checkString(new Object[]{t.get((double) i)}, 0, "setAreas"));
        } else for (int i = 0; i < a.length && i < 32; i++) raw.add(optString(a, i, "setAreas", ""));
        return raw.stream().flatMap(s -> Ticket.areas(text(s, MAX_AREA)).stream()).distinct().toList();
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        command(m, c, "setAreas", a -> {
            areas = areas(a);
            setChanged();
            return ret();
        });
        command(m, c, "getAreas", a -> {
            LuaTable t = new LuaTable();
            for (int i = 0; i < areas.size(); i++) t.set(i + 1, areas.get(i));
            return ret(t);
        });
        command(m, c, "setPrice", a -> {
            Item item = priceItem(a, 0, "setPrice");
            count = priceCount(a, 1, "setPrice");
            price = item;
            setChanged();
            return ret();
        });
        command(m, c, "getPrice", a -> price == Items.AIR ? ret((Object) null) : ret(BuiltInRegistries.ITEM.getKey(price).toString(), (double) count));
        command(m, c, "open", a -> {
            open(null, true, Math.clamp(optInt(a, 0, "open", 5), 1, 60) * 20);
            return ret();
        });
        command(m, c, "setOpen", a -> {
            held = checkBoolean(a, 0, "setOpen");
            setChanged();
            return ret();
        });
        command(m, c, "setLocked", a -> {
            locked = checkBoolean(a, 0, "setLocked");
            setChanged();
            return ret();
        });
        command(m, c, "isOpen", a -> ret(isOn()));
        command(m, c, "isLocked", a -> ret(locked));
        command(m, c, "getCount", a -> ret((double) in, (double) out));
        command(m, c, "resetCount", a -> {
            resetCount();
            return ret();
        });
        command(m, c, "getEarnings", a -> ret(till.lua()));
        return m;
    }

    // ------------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        o.putString("Areas", String.join(",", areas));
        o.putString("Price", price == Items.AIR ? "" : BuiltInRegistries.ITEM.getKey(price).toString());
        o.putInt("Count", count);
        o.putBoolean("Locked", locked);
        o.putBoolean("Held", held);
        o.putInt("In", in);
        o.putInt("Out", out);
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        areas = Ticket.areas(i.getStringOr("Areas", ""));
        price = TicketMachine.item(i.getStringOr("Price", ""));
        count = i.getIntOr("Count", 1);
        locked = i.getBooleanOr("Locked", false);
        held = i.getBooleanOr("Held", false);
        in = i.getIntOr("In", 0);
        out = i.getIntOr("Out", 0);
    }
}
