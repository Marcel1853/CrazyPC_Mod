package de.marcel1853.crazypc.station;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

/**
 * Stromzähler: Strom geht hinten hinein und vorn hinaus, nie zurück. Der Eingangspuffer füllt jeden Tick den Ausgang bis
 * zur Grenze auf – mehr kann also nicht hindurch, und was am Ausgang fehlt, ist der Durchfluss.
 */
public class PowerMeter extends StationBlockEntity implements DevicePanel {
    /** Mehr schafft auch die schnellste Stromleitung nicht. */
    public static final int MAX = 60_000;
    private static final int PERIOD = 20;

    private final SimpleEnergyHandler in = new SimpleEnergyHandler(MAX, MAX, 0) {
        @Override
        protected void onEnergyChanged(int previous) {
            setChanged();
        }
    };
    private final SimpleEnergyHandler out = new SimpleEnergyHandler(MAX, 0, MAX) {
        @Override
        protected void onEnergyChanged(int previous) {
            setChanged();
        }
    };
    private int limit = MAX;
    private boolean enabled = true;
    /** Stand des Ausgangs nach dem letzten Auffüllen. */
    private int filled;
    private long total, period;
    private double flow;
    /** Durchfluss der letzten Minute, je Sekunde ein Wert. */
    private final java.util.ArrayDeque<Integer> history = new java.util.ArrayDeque<>();

    public PowerMeter(BlockPos pos, BlockState state) {
        super(ModBlockEntities.POWER_METER.get(), "power_meter", pos, state);
    }

    /** Hinten der Eingang, vorn der Ausgang, sonst nichts. */
    public @Nullable EnergyHandler energy(@Nullable Direction side) {
        Direction front = getBlockState().getValue(StationBlock.FACING);
        return side == front ? out : side == front.getOpposite() ? in : null;
    }

    @Override
    protected void tick() {
        push();
        int used = Math.max(0, filled - out.getAmountAsInt());
        total += used;
        period += used;
        // Beide Puffer zusammen betrachten: Nach einer kleineren Grenze wandert der Rest wieder in den Eingang
        int all = in.getAmountAsInt() + out.getAmountAsInt(), want = Math.max(all - MAX, Math.min(all, enabled ? limit : 0));
        if (want != out.getAmountAsInt()) {
            out.set(want);
            in.set(all - want);
        }
        filled = want;
        if (server().getGameTime() % PERIOD != 0) return;
        flow = period / (double) PERIOD;
        period = 0;
        history.addLast((int) Math.round(flow));
        if (history.size() > 60) history.removeFirst();
        setLamp(flow > 0);
    }

    /** Steht vorn direkt ein Gerät, bekommt es den Strom ohne Leitung. */
    private void push() {
        Direction front = getBlockState().getValue(StationBlock.FACING);
        BlockPos p = worldPosition.relative(front);
        if (out.getAmountAsInt() <= 0 || !server().isLoaded(p)) return;
        EnergyHandler to = server().getCapability(Capabilities.Energy.BLOCK, p, front.getOpposite());
        if (to != null) EnergyHandlerUtil.move(out, to, out.getAmountAsInt(), null);
    }

    @Override
    protected void use(ServerPlayer p) {
        DeviceMenu.open(p, this);
    }

    private static String number(long n) {
        return String.format(java.util.Locale.GERMAN, "%,d", n);
    }

    @Override
    public String wikiPage() {
        return "stromzaehler";
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        r.graph("Letzte Minute", java.util.List.copyOf(history), history.stream().mapToInt(Integer::intValue).max().orElse(0));
        r.info("Durchfluss", number(Math.round(flow)) + " FE/t");
        r.info("Gezählt", number(total) + " FE");
        r.toggle(1, "Strom durchlassen", enabled);
        r.input(2, "Grenze in FE/t", limit >= MAX ? "" : String.valueOf(limit));
        r.button(3, "Zähler auf 0", false);
        computerRow(r);
        r.text("Verbinde ihn mit einer Netzwerkleitung, dann liest ihn dein Computer aus. Leere Grenze heißt: alles darf durch.");
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        if (id == 1) enabled = !enabled;
        else if (id == 2 && value.isBlank()) limit = MAX;
        else if (id == 2 && value.strip().matches("\\d{1,9}")) limit = Math.min(MAX, Integer.parseInt(value.strip()));
        else if (id == 3) total = 0;
        setChanged();
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "getFlow", a -> ret(flow));
        BlockMethods.main(m, c, "getTotal", a -> ret((double) total));
        BlockMethods.main(m, c, "resetTotal", a -> {
            total = 0;
            setChanged();
            return ret();
        });
        // ohne Grenze: nil
        BlockMethods.main(m, c, "getLimit", a -> ret(limit >= MAX ? null : (Object) (double) limit));
        BlockMethods.main(m, c, "setLimit", a -> {
            int v = arg(a, 0) == null ? MAX : checkInt(a, 0, "setLimit");
            if (v < 0) throw new LuaError(tr("Die Grenze darf nicht negativ sein"));
            limit = Math.min(MAX, v);
            setChanged();
            return ret();
        });
        BlockMethods.main(m, c, "setEnabled", a -> {
            enabled = checkBoolean(a, 0, "setEnabled");
            setChanged();
            return ret();
        });
        BlockMethods.main(m, c, "isEnabled", a -> ret(enabled));
        return m;
    }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        o.putInt("Stored", in.getAmountAsInt() + out.getAmountAsInt());
        o.putInt("Limit", limit);
        o.putBoolean("Enabled", enabled);
        o.putLong("Total", total);
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        int stored = Math.max(0, Math.min(2 * MAX, i.getIntOr("Stored", 0)));
        in.set(Math.min(MAX, stored));
        out.set(filled = stored - Math.min(MAX, stored));
        limit = Math.max(0, Math.min(MAX, i.getIntOr("Limit", MAX)));
        enabled = i.getBooleanOr("Enabled", true);
        total = i.getLongOr("Total", 0);
    }
}
