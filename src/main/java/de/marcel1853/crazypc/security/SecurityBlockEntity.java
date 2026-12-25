package de.marcel1853.crazypc.security;

import de.marcel1853.crazypc.conduit.PowerUser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetName;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import de.marcel1853.crazypc.port.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static de.marcel1853.crazypc.lua.Args.checkString;
import static de.marcel1853.crazypc.lua.Args.ret;

/** Besitzer, Spielerliste und Strom eines Sicherheitsblocks. Ohne Strom darf nur noch der Besitzer hinein. */
public class SecurityBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity implements PeripheralProvider, Peripheral, PowerUser {
    public static final int USAGE = 5, CAPACITY = 10_000, MAX_PLAYERS = 100;

    /** Eintrag der Liste: erlaubt oder gesperrt. */
    public record Entry(PlayerRef player, boolean allow) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                PlayerRef.CODEC.fieldOf("player").forGetter(Entry::player),
                Codec.BOOL.fieldOf("allow").forGetter(Entry::allow)).apply(i, Entry::new));
    }

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, CAPACITY / 4, 0) {
        @Override
        protected void onEnergyChanged(int previous) {
            setChanged();
        }
    };
    private final NetName netName = new NetName();
    private final Map<UUID, Entry> players = new LinkedHashMap<>();
    private PlayerRef owner = PlayerRef.NONE;
    private boolean open;
    private boolean powered;
    private long since;

    public SecurityBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SECURITY.get(), pos, state);
    }

    public PlayerRef owner() {
        return owner;
    }

    public void setOwner(PlayerRef p) {
        owner = p;
        if (level != null) since = level.getGameTime();
        changed();
    }

    /** Spielzeit, seit der dieser Block das Netz schützt. */
    public long since() {
        return since;
    }

    /** true: jeder darf, außer gesperrte Spieler; false: nur Spieler auf der Liste. */
    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean o) {
        open = o;
        changed();
    }

    public boolean isPowered() {
        return powered;
    }

    @Override
    public boolean powerOn() {
        return powered;
    }

    @Override
    public double powerUse() {
        return USAGE;
    }

    public List<Entry> players() {
        return List.copyOf(players.values());
    }

    public boolean mayManage(ServerPlayer p) {
        return owner.isNone() || owner.is(p.getUUID()) || Security.bypass(p);
    }

    public boolean permits(UUID id) {
        if (owner.isNone() || owner.is(id)) return true;
        if (!powered) return false;
        Entry e = players.get(id);
        return e == null ? open : e.allow();
    }

    /** Spieler erlauben oder sperren; false, wenn die Liste voll ist oder es der Besitzer selbst ist. */
    public boolean put(PlayerRef p, boolean allow) {
        if (p.isNone() || owner.is(p.id()) || !players.containsKey(p.id()) && players.size() >= MAX_PLAYERS) return false;
        players.put(p.id(), new Entry(p, allow));
        changed();
        return true;
    }

    public @Nullable Entry entry(UUID id) {
        return players.get(id);
    }

    public void remove(UUID id) {
        if (players.remove(id) != null) changed();
    }

    /** Rechte haben sich geändert: Funkbrücken neu koppeln und Ausgesperrte aus offenen Fenstern werfen. */
    private void changed() {
        setChanged();
        if (!(level instanceof ServerLevel sl)) return;
        WiredNetworks.invalidate();
        Security.kick(sl, worldPosition);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SecurityBlockEntity be) {
        boolean now = true;
        if (CrazyConfig.energyEnabled()) {
            int have = be.energy.getAmountAsInt();
            now = have >= (be.powered ? USAGE : USAGE * 20);   // nach einem Ausfall erst mit Vorrat für eine Sekunde
            if (now) be.energy.set(have - USAGE);
        }
        if (now != be.powered) {
            be.powered = now;
            be.changed();
        }
        if (state.getValue(SecurityBlock.ON) != now) level.setBlock(pos, state.setValue(SecurityBlock.ON, now), Block.UPDATE_CLIENTS);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel) WiredNetworks.invalidate();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel) WiredNetworks.invalidate();
    }

    // ------------------------------------------------------------------ Peripherie (nur lesen, damit kein Programm Rechte vergibt)

    @Override
    public @Nullable Peripheral getPeripheral(Direction side) {
        return this;
    }

    @Override
    public String getPeripheralType() {
        return "security_block";
    }

    @Override
    public String networkName() {
        return netName.get(this, "security");
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        m.put("isPowered", LuaFunction.of("isPowered", (s, a) -> c.callMain(() -> ret(powered))));
        m.put("isOpen", LuaFunction.of("isOpen", (s, a) -> c.callMain(() -> ret(open))));
        m.put("getOwner", LuaFunction.of("getOwner", (s, a) -> c.callMain(() -> ret(owner.name()))));
        m.put("isAllowed", LuaFunction.of("isAllowed", (s, a) -> {
            String name = checkString(a, 0, "isAllowed");
            return c.callMain(() -> ret(allowsName(name)));
        }));
        m.put("getPlayers", LuaFunction.of("getPlayers", (s, a) -> c.callMain(() -> {
            LuaTable t = new LuaTable();
            for (Entry e : players.values()) t.put(e.player().name(), e.allow());
            return ret(t);
        })));
        return m;
    }

    private boolean allowsName(String name) {
        if (owner.isNone() || owner.name().equalsIgnoreCase(name)) return true;
        if (!powered) return false;
        for (Entry e : players.values()) if (e.player().name().equalsIgnoreCase(name)) return e.allow();
        return open;
    }

    // ------------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        netName.save(out);
        energy.serialize(out.child("Energy"));
        out.store("Owner", PlayerRef.CODEC, owner);
        out.store("Players", Entry.CODEC.listOf(), players());
        out.putBoolean("Open", open);
        out.putBoolean("Powered", powered);
        out.putLong("Since", since);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        netName.load(in);
        in.child("Energy").ifPresent(energy::deserialize);
        owner = in.read("Owner", PlayerRef.CODEC).orElse(PlayerRef.NONE);
        players.clear();
        for (Entry e : in.read("Players", Entry.CODEC.listOf()).orElse(List.of())) players.put(e.player().id(), e);
        open = in.getBooleanOr("Open", false);
        powered = in.getBooleanOr("Powered", false);
        since = in.getLongOr("Since", 0);
    }
}
