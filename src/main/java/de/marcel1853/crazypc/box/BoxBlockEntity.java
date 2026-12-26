package de.marcel1853.crazypc.box;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetName;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.lua.Args;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.music.MusicPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Gemeinsames aller Boxen: Name, Netzwerkname und Verbund. Jeder Block eines Verbunds kennt dieselben Einstellungen,
 * so bleiben sie erhalten, wenn man ihn umbaut; nach außen (Kabel, Programme) tritt nur der Ursprung auf.
 */
public abstract class BoxBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity implements PeripheralProvider, Peripheral {
    public static final int MAX_LABEL = 24;

    private final String type;
    private final NetName netName = new NetName();
    protected volatile String label = "";

    protected BoxBlockEntity(BlockEntityType<?> be, String type, BlockPos pos, BlockState state) {
        super(be, pos, state);
        this.type = type;
    }

    public BoxKind kind() {
        return BoxKind.of(getBlockState());
    }

    /** Alle Blöcke des Verbunds, der Ursprung zuerst. */
    public List<BlockPos> members() {
        return level == null ? List.of(worldPosition) : StackBoxBlock.members(level, worldPosition, getBlockState());
    }

    public BoxBlockEntity origin() {
        BlockPos o = members().getFirst();
        return level != null && !o.equals(worldPosition) && level.getBlockEntity(o) instanceof BoxBlockEntity b ? b : this;
    }

    public int range() {
        return kind().range(members().size());
    }

    public String label() {
        return label;
    }

    /** Wurde an dieser Box schon etwas eingestellt? */
    protected boolean configured() {
        return !label.isEmpty();
    }

    protected void copyFrom(BoxBlockEntity other) {
        label = other.label;
    }

    /** Rechtsklick auf irgendeinen Block des Verbunds, immer am Ursprung aufgerufen. */
    public abstract void use(ServerPlayer player);

    /** Einstellung am ganzen Verbund ändern; läuft gerade Musik darüber, hört man es sofort. */
    protected void change(Consumer<BoxBlockEntity> edit) {
        if (!(level instanceof ServerLevel sl)) return;
        for (BlockPos p : members()) {
            if (!(level.getBlockEntity(p) instanceof BoxBlockEntity b)) continue;
            edit.accept(b);
            b.setChanged();
        }
        MusicPlayer.boxChanged(sl, worldPosition);
    }

    public void setLabel(String s) {
        String t = s.strip();
        change(b -> b.label = t.length() > MAX_LABEL ? t.substring(0, MAX_LABEL) : t);
    }

    /** Neuer Verbund: Einstellungen und Netzwerkname wandern mit, egal wo man angebaut hat. */
    static void share(Level level, List<BlockPos> part) {
        List<BoxBlockEntity> all = part.stream().map(level::getBlockEntity).filter(BoxBlockEntity.class::isInstance).map(BoxBlockEntity.class::cast).toList();
        if (all.size() < 2) return;
        BoxBlockEntity first = all.getFirst();
        all.stream().filter(b -> b.netName.id() >= 0).findFirst().ifPresent(b -> {
            if (first.netName.id() < 0) first.netName.swap(b.netName);
        });
        all.stream().filter(BoxBlockEntity::configured).findFirst().ifPresent(from -> all.forEach(b -> {
            if (b != from) b.copyFrom(from);
        }));
        all.forEach(BlockEntity::setChanged);
    }

    // ---------------- Peripherie ----------------

    @Override
    public @Nullable Peripheral getPeripheral(Direction side) {
        return origin();
    }

    @Override
    public String getPeripheralType() {
        return type;
    }

    @Override
    public String networkName() {
        return netName.get(this, type);
    }

    /** Regler als getX/setX. */
    protected static void knob(LuaTable m, Computer c, String name, int max, IntSupplier get, IntConsumer set) {
        m.put("get" + name, LuaFunction.of("get" + name, (s, a) -> Args.ret((double) get.getAsInt())));
        m.put("set" + name, LuaFunction.of("set" + name, (s, a) -> {
            int v = (int) Math.round(Math.max(0, Math.min(max, Args.checkNumber(a, 0, "set" + name))));
            c.runMain(() -> set.accept(v));
            return Args.ret();
        }));
    }

    protected LuaTable baseMethods(Computer c) {
        LuaTable m = new LuaTable();
        m.put("getLabel", LuaFunction.of("getLabel", (s, a) -> Args.ret(label)));
        m.put("setLabel", LuaFunction.of("setLabel", (s, a) -> {
            String t = Args.checkString(a, 0, "setLabel");
            c.runMain(() -> setLabel(t));
            return Args.ret();
        }));
        m.put("getRange", LuaFunction.of("getRange", (s, a) -> Args.ret((double) c.callMain(this::range))));
        return m;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        netName.save(out);
        if (!label.isEmpty()) out.putString("Label", label);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        netName.load(in);
        label = in.getStringOr("Label", "");
    }
}
