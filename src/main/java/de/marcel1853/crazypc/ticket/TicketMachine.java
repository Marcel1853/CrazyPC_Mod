package de.marcel1853.crazypc.ticket;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel;
import de.marcel1853.crazypc.station.StationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Ticketautomat: Ein Computer legt die Sorten fest, jeder kann kaufen, Verkäufe und Einnahmen sieht nur der Besitzer. */
public class TicketMachine extends TicketDevice {
    public static final int MAX = 8, LOG = 6;
    private static final int COLLECT = 1, BUY = 10;

    /** Eine Sorte; ohne Item kostenlos. */
    record Kind(String name, String area, Item item, int count, boolean day) {
        String type() {
            return day ? "Tageskarte" : "Einzelfahrt";
        }
    }

    private record Sale(String player, String name, Item item, int count) {
    }

    private final List<Kind> kinds = new ArrayList<>();
    /** Die letzten Verkäufe, der neueste zuerst. */
    private final Deque<Sale> sales = new ArrayDeque<>();
    private int sold;

    public TicketMachine(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TICKET_MACHINE.get(), "ticket_machine", pos, state);
    }

    /** Der Bildschirm leuchtet nur, solange der Computer läuft; die obere Hälfte zieht mit. */
    @Override
    protected void tick() {
        if (server().getGameTime() % 10 != 0) return;
        boolean on = online();
        setLamp(on);
        BlockState up = level.getBlockState(worldPosition.above());
        if (up.is(getBlockState().getBlock()) && up.getValue(StationBlock.ON) != on)
            level.setBlock(worldPosition.above(), up.setValue(StationBlock.ON, on), Block.UPDATE_CLIENTS);
    }

    // ------------------------------------------------------------------ Kaufen

    /** So viele Fahrscheine hat das Programm eingestellt. */
    public int offers() {
        return kinds.size();
    }

    /** Kauft Sorte Nummer {@code i} (ab 0). */
    public boolean buy(ServerPlayer p, int i) {
        if (i < 0 || i >= kinds.size()) return false;
        if (!online()) {
            refuse(p, "offline");
            return false;
        }
        Kind k = kinds.get(i);
        Till.Result r = till.pay(p, k.item(), k.item() == Items.AIR ? 0 : k.count());
        if (r != Till.Result.PAID) {
            refuse(p, r == Till.Result.POOR ? "poor" : "till_full");
            return false;
        }
        ItemStack s = new ItemStack(k.day() ? ModItems.TICKET_DAY.get() : ModItems.TICKET_SINGLE.get());
        s.set(ModComponents.TICKET.get(), new Ticket(owner(), k.name(), k.area(), k.day() ? level.getGameTime() + Ticket.DAY : 0));
        p.getInventory().placeItemBackInInventory(s);
        p.inventoryMenu.broadcastChanges();   // sonst zeigt das offene Fenster noch das alte Inventar
        sold++;
        sales.addFirst(new Sale(p.getScoreboardName(), k.name(), k.item(), k.count()));
        while (sales.size() > LOG) sales.removeLast();
        setChanged();
        sound(SoundEvents.NOTE_BLOCK_PLING, 1.6f);
        say(p, "bought", k.name());
        event("ticket_sold", p.getScoreboardName(), k.name(), k.area(), id(k.item()), (double) (k.item() == Items.AIR ? 0 : k.count()));
        return true;
    }

    private static String id(Item i) {
        return i == Items.AIR ? "" : BuiltInRegistries.ITEM.getKey(i).toString();
    }

    // ------------------------------------------------------------------ Fenster

    @Override
    protected void use(ServerPlayer p) {
        DeviceMenu.open(p, this);
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        boolean on = online(), mine = menu.mayEdit(this);
        if (!on) r.text(mine ? "Außer Betrieb: Es ist kein laufender Computer von dir angeschlossen." : "Außer Betrieb");
        else if (kinds.isEmpty()) r.text(mine ? "Noch keine Fahrscheine. Lege sie mit einem Programm am Computer an, Hilfe über das Fragezeichen." : "Hier gibt es gerade keine Fahrscheine.");
        else for (int i = 0; i < kinds.size(); i++) {
            Kind k = kinds.get(i);
            r.offer(BUY + i, DevicePanel.parts(k.name(), " · ", k.type(), " · ", priceText(k.item(), k.count())), k.area());
        }
        if (!mine) return;
        computerRow(r);
        r.info("Verkauft", "" + sold);
        for (Sale s : sales) r.word(DevicePanel.parts(s.player(), ": ", s.name()), priceText(s.item(), s.count()));
        r.word("Einnahmen", till.text());
        r.button(COLLECT, "Einnahmen herausnehmen", false);
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        if (id == COLLECT) collect(p);
        else if (id >= BUY) buy(p, id - BUY);
    }

    // ------------------------------------------------------------------ Lua

    private void put(Kind k) {
        for (int i = 0; i < kinds.size(); i++) {
            if (!kinds.get(i).name().equals(k.name())) continue;
            kinds.set(i, k);
            setChanged();
            return;
        }
        if (kinds.size() >= MAX) throw new LuaError(tr("Mehr als 8 Sorten passen nicht auf den Bildschirm"));
        kinds.add(k);
        setChanged();
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        command(m, c, "setTicket", a -> {
            String name = text(checkString(a, 0, "setTicket"), MAX_NAME);
            if (name.isEmpty()) throw new LuaError(tr("Der Fahrschein braucht einen Namen"));
            put(new Kind(name, String.join(", ", Ticket.areas(text(optString(a, 1, "setTicket", ""), MAX_AREA))),
                    priceItem(a, 2, "setTicket"), priceCount(a, 3, "setTicket"), optBoolean(a, 4, false)));
            return ret();
        });
        command(m, c, "removeTicket", a -> {
            String name = checkString(a, 0, "removeTicket");
            boolean was = kinds.removeIf(k -> k.name().equals(name));
            setChanged();
            return ret(was);
        });
        command(m, c, "getTickets", a -> {
            LuaTable t = new LuaTable();
            int i = 1;
            for (Kind k : kinds) {
                LuaTable x = new LuaTable();
                x.put("name", k.name());
                x.put("area", k.area());
                if (k.item() != Items.AIR) {
                    x.put("item", id(k.item()));
                    x.put("count", (double) k.count());
                }
                x.put("day", k.day());
                t.set(i++, x);
            }
            return ret(t);
        });
        command(m, c, "getSold", a -> ret((double) sold));
        command(m, c, "getEarnings", a -> ret(till.lua()));
        return m;
    }

    // ------------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Sold", sold);
        ValueOutput.ValueOutputList list = out.childrenList("Kinds");
        for (Kind k : kinds) {
            ValueOutput o = list.addChild();
            o.putString("Name", k.name());
            o.putString("Area", k.area());
            o.putString("Item", id(k.item()));
            o.putInt("Count", k.count());
            o.putBoolean("Day", k.day());
        }
        ValueOutput.ValueOutputList log = out.childrenList("Sales");
        for (Sale s : sales) {
            ValueOutput o = log.addChild();
            o.putString("Player", s.player());
            o.putString("Name", s.name());
            o.putString("Item", id(s.item()));
            o.putInt("Count", s.count());
        }
    }

    static Item item(String id) {
        ResourceLocation i = id.isEmpty() ? null : ResourceLocation.tryParse(id);
        return i == null ? Items.AIR : BuiltInRegistries.ITEM.getOptional(i).orElse(Items.AIR);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        sold = in.getIntOr("Sold", 0);
        kinds.clear();
        for (ValueInput i : in.childrenListOrEmpty("Kinds")) {
            String id = i.getStringOr("Item", "");
            // Fehlt das Item, weil eine Mod entfernt wurde, fällt die Sorte weg, statt plötzlich kostenlos zu sein
            if (id.isEmpty() || item(id) != Items.AIR) kinds.add(new Kind(i.getStringOr("Name", ""), i.getStringOr("Area", ""), item(id), i.getIntOr("Count", 1), i.getBooleanOr("Day", false)));
        }
        sales.clear();
        for (ValueInput i : in.childrenListOrEmpty("Sales")) sales.addLast(new Sale(i.getStringOr("Player", ""), i.getStringOr("Name", ""), item(i.getStringOr("Item", "")), i.getIntOr("Count", 1)));
    }
}
