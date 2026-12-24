package de.marcel1853.crazypc.door;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.checkInt;
import static de.marcel1853.crazypc.lua.Args.optString;
import static de.marcel1853.crazypc.lua.Args.ret;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.LinkedHashMap;
import java.util.Map;

/** Kartenleser: Hält der Besitzer eine unbekannte Karte davor, wird sie angelernt; bekannte Karten öffnen die Tür. */
public class CardReader extends DoorLock {
    public static final int MAX_CARDS = 100;

    /** Nummer → Name der Karte (vom Amboss), leer = ohne Namen. */
    private final Map<Integer, String> cards = new LinkedHashMap<>();

    public CardReader(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CARD_READER.get(), "card_reader", pos, state);
    }

    public Map<Integer, String> cards() {
        return cards;
    }

    boolean remove(int id) {
        boolean was = cards.remove(id) != null;
        setChanged();
        return was;
    }

    private boolean learn(int id, String name) {
        if (!cards.containsKey(id) && cards.size() >= MAX_CARDS) return false;
        cards.put(id, name.length() > 32 ? name.substring(0, 32) : name);
        setChanged();
        return true;
    }

    /** Eine Karte wird davorgehalten. */
    void card(ServerPlayer p, ItemStack stack) {
        var custom = stack.get(DataComponents.CUSTOM_NAME);
        String name = custom == null ? "" : custom.getString();
        int id = KeycardItem.id(p, stack);
        if (owner().is(p.getUUID()) && !cards.containsKey(id)) {
            say(p, learn(id, name) ? "card_learned" : "card_full", id);
            return;
        }
        boolean known = cards.containsKey(id);
        if (known && !name.isEmpty() && !name.equals(cards.get(id))) learn(id, name);   // inzwischen umbenannt
        event("keycard", id, name, p.getScoreboardName(), known);
        if (known) grant();
        else {
            refuse();
            say(p, "card_unknown");
        }
    }

    @Override
    protected void use(ServerPlayer p) {
        if (manages(p)) DoorMenu.open(p, this);
        else if (isGuest(p)) grant();
        else say(p, "card_needed");
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = super.createMethods(c, side);
        command(m, c, "getCards", a -> {
            LuaTable t = new LuaTable();
            int i = 1;
            for (Map.Entry<Integer, String> e : cards.entrySet()) {
                LuaTable x = new LuaTable();
                x.put("id", (double) e.getKey());
                x.put("name", e.getValue());
                t.set(i++, x);
            }
            return ret(t);
        });
        command(m, c, "addCard", a -> {
            int id = checkInt(a, 0, "addCard");
            if (id < 0) throw new LuaError(tr("Ungültige Kartennummer"));
            return ret(learn(id, optString(a, 1, "addCard", "")));
        });
        command(m, c, "removeCard", a -> ret(remove(checkInt(a, 0, "removeCard"))));
        return m;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ValueOutput.ValueOutputList list = out.childrenList("Cards");
        cards.forEach((id, name) -> {
            ValueOutput o = list.addChild();
            o.putInt("Id", id);
            o.putString("Name", name);
        });
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        cards.clear();
        for (ValueInput i : in.childrenListOrEmpty("Cards")) cards.put(i.getIntOr("Id", 0), i.getStringOr("Name", ""));
    }
}
