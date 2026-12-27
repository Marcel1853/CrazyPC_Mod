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
import de.marcel1853.crazypc.door.KeycardItem;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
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
import java.util.Optional;
import java.util.UUID;

import static de.marcel1853.crazypc.lua.Args.checkString;
import static de.marcel1853.crazypc.lua.Args.ret;

/** Besitzer, Spielerliste und Strom eines Sicherheitsblocks. Ohne Strom darf nur noch der Besitzer hinein. */
public class SecurityBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity implements PeripheralProvider, Peripheral, PowerUser {
    public static final int USAGE = 5, CAPACITY = 10_000, MAX_PLAYERS = 100;

    /** Eintrag der Liste: Spieler, seine Stufe und die Sicherheitskarte, mit der er hereingekommen ist (leer = von Hand eingetragen). */
    public record Entry(PlayerRef player, SecurityLevel level, Optional<ItemStack> card) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                PlayerRef.CODEC.fieldOf("player").forGetter(Entry::player),
                Codec.BOOL.optionalFieldOf("allow", false).forGetter(e -> e.level() == SecurityLevel.USE),   // Stand bis 0.0.3
                Codec.STRING.optionalFieldOf("level", "").forGetter(e -> e.level().name()),
                ItemStack.CODEC.optionalFieldOf("card").forGetter(Entry::card))
                .apply(i, (p, allow, level, card) -> new Entry(p, SecurityLevel.of(level, allow ? SecurityLevel.USE : SecurityLevel.BLOCKED), card)));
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
    /** Stufe aller Spieler, die nicht auf der Liste stehen. */
    private SecurityLevel others = SecurityLevel.BLOCKED;
    private boolean powered;
    private long since;
    /** In ein Netz gesetzt, dessen Sicherheitsblock den Besitzer nicht kennt. */
    private boolean guest;

    public SecurityBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SECURITY.get(), pos, state);
    }

    public PlayerRef owner() {
        return owner;
    }

    public void setOwner(PlayerRef p) {
        owner = p;
        if (level != null) since = level.getGameTime();
        if (level instanceof ServerLevel) {
            NetGuard.add(this);
            WiredNetworks.invalidate();
            guest = NetGuard.all(level, worldPosition).stream().anyMatch(s -> s != this && !s.permits(p.id()));
        }
        changed();
    }

    /** Spielzeit, seit der dieser Block das Netz schützt. */
    public long since() {
        return since;
    }

    boolean guest() {
        return guest;
    }

    /** Darf jeder alles, der nicht auf der Liste steht? */
    public boolean isOpen() {
        return others == SecurityLevel.USE;
    }

    public void setOpen(boolean o) {
        setOthers(o ? SecurityLevel.USE : SecurityLevel.BLOCKED);
    }

    public SecurityLevel others() {
        return others;
    }

    public void setOthers(SecurityLevel l) {
        others = l;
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

    /** Darf alles benutzen? */
    public boolean permits(UUID id) {
        return level(id) == SecurityLevel.USE;
    }

    public SecurityLevel level(UUID id) {
        if (owner.isNone() || owner.is(id)) return SecurityLevel.USE;
        if (!powered) return SecurityLevel.BLOCKED;
        Entry e = players.get(id);
        return e == null ? others : e.level();
    }

    public boolean put(PlayerRef p, boolean allow) {
        return put(p, allow ? SecurityLevel.USE : SecurityLevel.BLOCKED);
    }

    /** Stufe eines Spielers festlegen; false, wenn die Liste voll ist oder es der Besitzer selbst ist. */
    public boolean put(PlayerRef p, SecurityLevel level) {
        if (p.isNone() || owner.is(p.id()) || !players.containsKey(p.id()) && players.size() >= MAX_PLAYERS) return false;
        Entry old = players.get(p.id());
        players.put(p.id(), new Entry(p, level, old == null ? Optional.empty() : old.card()));
        changed();
        return true;
    }

    public @Nullable Entry entry(UUID id) {
        return players.get(id);
    }

    /** Von der Liste nehmen; liefert die Sicherheitskarte, falls eine steckte. */
    public ItemStack remove(UUID id) {
        Entry old = players.remove(id);
        if (old == null) return ItemStack.EMPTY;
        changed();
        return old.card().orElse(ItemStack.EMPTY);
    }

    /**
     * Gebundene Sicherheitskarte einstecken: Der Spieler darf ab jetzt alles bedienen; stand er schon auf der Liste, behält er seine
     * Stufe. Nimmt eine Karte vom Stapel. Liefert null oder den Grund, warum sie nicht passt (Schlüssel der Meldung).
     */
    public @Nullable String insert(ItemStack stack) {
        PlayerRef p = KeycardItem.owner(stack);
        if (p.isNone()) return "security_card_unbound";
        if (owner.is(p.id())) return "security_card_owner";
        Entry old = players.get(p.id());
        if (old != null && old.card().isPresent()) return "security_card_twice";
        if (old == null && players.size() >= MAX_PLAYERS) return "security_card_full";
        players.put(p.id(), new Entry(p, old == null ? SecurityLevel.USE : old.level(), Optional.of(stack.split(1))));
        changed();
        return null;
    }

    /** Beim Abbauen fallen die Karten heraus. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) for (Entry e : players.values()) e.card().ifPresent(c -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), c.copy()));
        players.clear();
        super.preRemoveSideEffects(pos, state);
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
        if (!(level instanceof ServerLevel)) return;
        NetGuard.add(this);
        WiredNetworks.invalidate();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        NetGuard.remove(this);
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
        m.put("isOpen", LuaFunction.of("isOpen", (s, a) -> c.callMain(() -> ret(isOpen()))));
        m.put("getOwner", LuaFunction.of("getOwner", (s, a) -> c.callMain(() -> ret(owner.name()))));
        m.put("isAllowed", LuaFunction.of("isAllowed", (s, a) -> {
            String name = checkString(a, 0, "isAllowed");
            return c.callMain(() -> ret(levelOf(name) == SecurityLevel.USE));
        }));
        m.put("getLevel", LuaFunction.of("getLevel", (s, a) -> {
            String name = checkString(a, 0, "getLevel");
            return c.callMain(() -> ret(levelOf(name).name().toLowerCase(java.util.Locale.ROOT)));
        }));
        m.put("getPlayers", LuaFunction.of("getPlayers", (s, a) -> c.callMain(() -> {
            LuaTable t = new LuaTable();
            for (Entry e : players.values()) t.put(e.player().name(), e.level() == SecurityLevel.USE);
            return ret(t);
        })));
        return m;
    }

    private SecurityLevel levelOf(String name) {
        if (owner.isNone() || owner.name().equalsIgnoreCase(name)) return SecurityLevel.USE;
        if (!powered) return SecurityLevel.BLOCKED;
        for (Entry e : players.values()) if (e.player().name().equalsIgnoreCase(name)) return e.level();
        return others;
    }

    // ------------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        netName.save(out);
        energy.serialize(out.child("Energy"));
        out.store("Owner", PlayerRef.CODEC, owner);
        out.store("Players", Entry.CODEC.listOf(), players());
        out.putBoolean("Open", isOpen());
        out.putString("Others", others.name());
        out.putBoolean("Powered", powered);
        out.putLong("Since", since);
        out.putBoolean("Guest", guest);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        netName.load(in);
        in.child("Energy").ifPresent(energy::deserialize);
        owner = in.read("Owner", PlayerRef.CODEC).orElse(PlayerRef.NONE);
        players.clear();
        for (Entry e : in.read("Players", Entry.CODEC.listOf()).orElse(List.of())) players.put(e.player().id(), e);
        // Bis 0.0.3 konnte jeder die Sendungen eines geschützten Netzes hören
        others = SecurityLevel.of(in.getStringOr("Others", ""), in.getBooleanOr("Open", false) ? SecurityLevel.USE : SecurityLevel.LISTEN);
        powered = in.getBooleanOr("Powered", false);
        since = in.getLongOr("Since", 0);
        guest = in.getBooleanOr("Guest", false);
    }
}
