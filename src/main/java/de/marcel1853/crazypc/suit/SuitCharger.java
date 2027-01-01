package de.marcel1853.crazypc.suit;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

import static de.marcel1853.crazypc.lua.Args.ret;

/** Ladestation: Wer mit der Rüstung darauf steht, bekommt den Akku geladen. Rüstungsständer gehen auch. */
public class SuitCharger extends StationBlockEntity implements DevicePanel {
    public static final int CAPACITY = 200_000, INPUT = 20_000;
    /** Leer bis voll in 10 Sekunden; geladen wird nur alle paar Ticks, damit nicht ständig Pakete unterwegs sind. */
    public static final int CHARGE = 5_000;
    private static final int EVERY = 5;

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, INPUT, 0) {
        @Override
        protected void onEnergyChanged(int previous) {
            setChanged();
        }
    };
    private String user = "";
    private int percent;

    public SuitCharger(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SUIT_CHARGER.get(), "suit_charger", pos, state);
    }

    @Override
    protected void tick() {
        if ((server().getGameTime() + worldPosition.asLong()) % EVERY != 0) return;
        LivingEntity on = null;
        for (LivingEntity e : server().getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition).deflate(0.1, 0, 0.1)))
            if (Suit.isChest(e.getItemBySlot(EquipmentSlot.CHEST))) {
                on = e;
                break;
            }
        user = on == null ? "" : on.getName().getString();
        percent = 0;
        boolean loading = false;
        if (on != null) {
            ItemStack chest = on.getItemBySlot(EquipmentSlot.CHEST);
            int n = Math.min(CHARGE * EVERY, Math.min(Suit.CAPACITY - Suit.get(chest), energy.getAmountAsInt()));
            if (n > 0) {
                energy.set(energy.getAmountAsInt() - n);
                Suit.set(chest, Suit.get(chest) + n);
                loading = true;
            }
            percent = Suit.percent(chest);
        }
        setCalmLamp(loading);
    }

    @Override
    protected void use(ServerPlayer p) {
        DeviceMenu.open(p, this);
    }

    @Override
    public String wikiPage() {
        return "ruestung";
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        r.info("Strom", String.format(java.util.Locale.GERMAN, "%,d / %,d FE", energy.getAmountAsInt(), CAPACITY));
        if (user.isEmpty()) r.word("Auf der Platte", "niemand");
        else {
            r.info("Auf der Platte", user);
            r.info("Akku der Rüstung", percent + " %");
        }
        computerRow(r);
        r.text("Stell dich mit der Technik-Brustplatte auf die Platte. Auch ein Rüstungsständer lädt hier.");
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "getEnergy", a -> ret((double) energy.getAmountAsInt()));
        BlockMethods.main(m, c, "getUser", a -> ret(user.isEmpty() ? null : user));
        BlockMethods.main(m, c, "getCharge", a -> ret(user.isEmpty() ? null : (Object) (double) percent));
        return m;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        energy.serialize(out.child("Energy"));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        in.child("Energy").ifPresent(energy::deserialize);
    }
}
