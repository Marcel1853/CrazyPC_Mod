package de.marcel1853.crazypc.enet;

import de.marcel1853.crazypc.conduit.PowerUser;
import de.marcel1853.crazypc.security.Security;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetName;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import de.marcel1853.crazypc.port.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Funkgerät des Ender-Netzes (Funkmodul, Funkantenne, Sockel des Sendemasts, Ender-Sender). Braucht Strom, meldet
 * sich im {@link EnetNetwork} an und ist Peripherie für angeschlossene Computer (Methoden in {@link RadioPeripheral}).
 */
public class RadioBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity implements PeripheralProvider, Peripheral, PowerUser {
    /** Briefkasten: so lange (Ticks) und so viele Nachrichten hebt ein Mast auf. */
    public static final int MAIL_TICKS = 5 * 60 * 20, MAIL_MAX = 64;
    /** Höchstens so viele Treibstoff-Items je Sorte. */
    public static final int FUEL_MAX = 256;

    private final RadioKind kind;
    public final SimpleEnergyHandler energy;
    private final NetName netName = new NetName();
    private final Set<Computer> computers = ConcurrentHashMap.newKeySet();

    private volatile boolean active;
    private volatile int segments;
    private volatile boolean complete;
    private int ticks;
    private long onAirUntil;

    // Einstellungen (Relais), per Lua änderbar
    volatile boolean relay = true;
    volatile @Nullable Set<String> protocols;
    volatile @Nullable String password;

    // Ender-Sender: Treibstoff (Item → Anzahl) und angebrochene Ladungen (Item → übrige Nachrichten)
    final Map<Item, Integer> fuel = new LinkedHashMap<>();
    private final Map<Item, Integer> charges = new LinkedHashMap<>();

    private @Nullable UUID owner;
    private volatile boolean chunkLoaded;

    private record Mail(EnetNetwork.Message message, long expires) {
    }

    private final ArrayDeque<Mail> mailbox = new ArrayDeque<>();

    public RadioBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RADIO.get(), pos, state);
        kind = state.getBlock() instanceof RadioBlock rb ? rb.kind : RadioKind.MODEM;
        energy = new SimpleEnergyHandler(kind.capacity(), kind.capacity() / 20, 0) {
            @Override
            protected void onEnergyChanged(int previous) {
                setChanged();
            }
        };
    }

    public RadioKind kind() {
        return kind;
    }

    public ResourceKey<Level> dimension() {
        return level != null ? level.dimension() : Level.OVERWORLD;
    }

    public boolean isActive() {
        return active && !isRemoved();
    }

    public int segments() {
        return segments;
    }

    public boolean isComplete() {
        return kind != RadioKind.MAST || complete;
    }

    public boolean isChunkLoaded() {
        return chunkLoaded;
    }

    public int range() {
        return kind == RadioKind.MAST ? RadioKind.mastRange(segments) : kind.range;
    }

    /** Strom je Tick. */
    public int drain() {
        int d = kind.drain + (kind == RadioKind.MAST ? segments * RadioKind.MAST_DRAIN_PER_SEGMENT : 0);
        return d + (chunkLoaded ? RadioKind.CHUNK_DRAIN : 0) + (onAir() ? Math.max(1, range() / RadioKind.AIR_BLOCKS_PER_FE) : 0);
    }

    @Override
    public boolean powerOn() {
        return active;
    }

    @Override
    public double powerUse() {
        return drain();
    }

    /** Strahlt gerade Musik ab? */
    public boolean onAir() {
        return level != null && level.getGameTime() < onAirUntil;
    }

    /** Jede Sekunde aufgerufen, solange eine Sendung über dieses Gerät läuft. */
    public void markOnAir() {
        if (level != null) onAirUntil = level.getGameTime() + 25;
    }

    Set<Computer> computers() {
        return computers;
    }

    /** Ein Sicherheitsblock schützt das Netz dieses Geräts. */
    boolean secured() {
        return level != null && !Security.locks(level, worldPosition).isEmpty();
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        setChanged();
    }

    /** Leitet dieses Gerät die Nachricht weiter? (Relais an, Protokoll erlaubt, Passwort stimmt) */
    public boolean forwards(EnetNetwork.Message m) {
        if (!kind.relay || !relay) return false;
        Set<String> p = protocols;
        if (p != null && (m.protocol() == null || !p.contains(m.protocol()))) return false;
        String pw = password;
        return pw == null || pw.equals(m.key());
    }

    // ------------------------------------------------------------------ Tick

    public static void serverTick(Level level, BlockPos pos, BlockState state, RadioBlockEntity be) {
        if (level instanceof ServerLevel sl) be.tick(sl, state);
    }

    private void tick(ServerLevel sl, BlockState state) {
        ticks++;
        if (kind == RadioKind.MAST && (ticks % 20 == 1)) scanMast(sl);
        boolean powered = !CrazyConfig.energyEnabled() || take(drain());
        boolean now = powered && isComplete();
        if (kind.chunkLoader) {
            if (now && !chunkLoaded) chunkLoaded = EnetChunks.claim(sl, worldPosition, owner);
            else if (!now && chunkLoaded) {
                EnetChunks.release(sl, worldPosition, owner);
                chunkLoaded = false;
            }
        }
        if (now != active) {
            active = now;
            if (state.hasProperty(RadioBlock.ON) && state.getValue(RadioBlock.ON) != now) {
                sl.setBlock(worldPosition, state.setValue(RadioBlock.ON, now), Block.UPDATE_ALL);
            }
        }
        if (ticks % 40 == 0 && !mailbox.isEmpty()) deliverMail(sl);
    }

    private boolean take(int amount) {
        int have = energy.getAmountAsInt();
        if (have < amount) return false;
        energy.set(have - amount);
        return true;
    }

    /** Gitterteile über dem Sockel zählen; vollständig, wenn oben die Spitze sitzt. */
    private void scanMast(ServerLevel sl) {
        BlockPos.MutableBlockPos p = worldPosition.mutable().move(Direction.UP);
        int n = 0;
        while (n <= RadioKind.MAST_MAX_SEGMENTS && sl.getBlockState(p).getBlock() instanceof MastPartBlock part && !part.top) {
            n++;
            p.move(Direction.UP);
        }
        segments = Math.min(n, RadioKind.MAST_MAX_SEGMENTS);
        complete = n <= RadioKind.MAST_MAX_SEGMENTS && sl.getBlockState(p).getBlock() instanceof MastPartBlock part && part.top;
    }

    // ------------------------------------------------------------------ Briefkasten

    void storeMail(EnetNetwork.Message m) {
        if (level == null) return;
        if (mailbox.size() >= MAIL_MAX) mailbox.poll();
        mailbox.add(new Mail(m, level.getGameTime() + MAIL_TICKS));
    }

    public int mailCount() {
        return mailbox.size();
    }

    private void deliverMail(ServerLevel sl) {
        if (!isActive()) return;
        long now = sl.getGameTime();
        for (Iterator<Mail> it = mailbox.iterator(); it.hasNext(); ) {
            Mail mail = it.next();
            if (mail.expires < now) {
                it.remove();
                continue;
            }
            // Briefe gehen immer an einen bestimmten Computer: zugestellt, sobald ihn einer bekommen hat
            if (EnetNetwork.transmit(null, java.util.List.of(this), mail.message, false) > 0) it.remove();
        }
    }

    // ------------------------------------------------------------------ Treibstoff (Ender-Sender)

    /** Treibstoff einfüllen; liefert, wie viele Items genommen wurden. */
    public int addFuel(ItemStack stack) {
        if (kind != RadioKind.ENDER || stack.isEmpty() || !EnetFuel.isFuel(stack.getItem())) return 0;
        int have = fuel.getOrDefault(stack.getItem(), 0);
        int take = Math.min(stack.getCount(), FUEL_MAX - have);
        if (take <= 0) return 0;
        fuel.put(stack.getItem(), have + take);
        setChanged();
        return take;
    }

    /** Allen Treibstoff herausnehmen (z. B. beim Abbauen). */
    public java.util.List<ItemStack> takeAllFuel() {
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        for (Map.Entry<Item, Integer> e : fuel.entrySet()) {
            int n = e.getValue();
            while (n > 0) {
                int c = Math.min(n, e.getKey().getDefaultMaxStackSize());
                out.add(new ItemStack(e.getKey(), c));
                n -= c;
            }
        }
        fuel.clear();
        setChanged();
        return out;
    }

    /** So viele Nachrichten in die Dimension gehen noch mit dem Treibstoff; −1 = kostenlos. */
    int messagesLeft(ResourceKey<Level> dim) {
        EnetFuel.Rule rule = EnetFuel.rule(dim);
        return rule.free() ? -1 : charges.getOrDefault(rule.item(), 0) + fuel.getOrDefault(rule.item(), 0) / rule.count() * rule.messages();
    }

    /** Einmal Treibstoff für eine Nachricht in die Dimension {@code dim} bezahlen. */
    public boolean payFuel(ResourceKey<Level> dim) {
        EnetFuel.Rule rule = EnetFuel.rule(dim);
        if (rule.free()) return true;
        Item item = rule.item();
        int left = charges.getOrDefault(item, 0);
        if (left <= 0) {
            int have = fuel.getOrDefault(item, 0);
            if (have < rule.count()) return false;
            if (have == rule.count()) fuel.remove(item);
            else fuel.put(item, have - rule.count());
            left = rule.messages();
        }
        charges.put(item, left - 1);
        setChanged();
        return true;
    }

    // ------------------------------------------------------------------ Laden, Entfernen

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) EnetNetwork.add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide()) EnetNetwork.remove(this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel sl) {
            if (chunkLoaded) EnetChunks.release(sl, pos, owner);
            chunkLoaded = false;
            for (ItemStack s : takeAllFuel()) Block.popResource(sl, pos, s);
        }
        super.preRemoveSideEffects(pos, state);
    }

    // ------------------------------------------------------------------ Peripherie

    @Override
    public @Nullable Peripheral getPeripheral(Direction side) {
        return this;
    }

    @Override
    public String getPeripheralType() {
        return kind.type;
    }

    @Override
    public String networkName() {
        return netName.get(this, kind.type);
    }

    @Override
    public LuaTable createMethods(Computer computer, String side) {
        return RadioPeripheral.create(this, computer);
    }

    @Override
    public void attach(Computer computer, String side) {
        computers.add(computer);
    }

    @Override
    public void detach(Computer computer, String side) {
        computers.remove(computer);
    }

    // ------------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        netName.save(out);
        energy.serialize(out.child("Energy"));
        out.putBoolean("Relay", relay);
        Set<String> p = protocols;
        if (p != null) out.putString("Protocols", String.join("\n", p));
        if (password != null) out.putString("Password", password);
        if (owner != null) out.putString("Owner", owner.toString());
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Item, Integer> e : fuel.entrySet()) {
            sb.append(BuiltInRegistries.ITEM.getKey(e.getKey())).append('=').append(e.getValue())
                    .append('=').append(charges.getOrDefault(e.getKey(), 0)).append(';');
        }
        for (Map.Entry<Item, Integer> e : charges.entrySet()) {
            if (!fuel.containsKey(e.getKey()) && e.getValue() > 0) {
                sb.append(BuiltInRegistries.ITEM.getKey(e.getKey())).append("=0=").append(e.getValue()).append(';');
            }
        }
        if (!sb.isEmpty()) out.putString("Fuel", sb.toString());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        netName.load(in);
        in.child("Energy").ifPresent(energy::deserialize);
        relay = in.getBooleanOr("Relay", true);
        String p = in.getStringOr("Protocols", "");
        protocols = p.isEmpty() ? null : Set.copyOf(java.util.Arrays.asList(p.split("\n")));
        String pw = in.getStringOr("Password", "");
        password = pw.isEmpty() ? null : pw;
        String o = in.getStringOr("Owner", "");
        try {
            owner = o.isEmpty() ? null : UUID.fromString(o);
        } catch (IllegalArgumentException e) {
            owner = null;
        }
        fuel.clear();
        charges.clear();
        for (String part : in.getStringOr("Fuel", "").split(";")) {
            String[] f = part.split("=");
            if (f.length != 3) continue;
            ResourceLocation id = ResourceLocation.tryParse(f[0]);
            if (id == null) continue;
            Item item = BuiltInRegistries.ITEM.get(id);
            try {
                int n = Integer.parseInt(f[1]), c = Integer.parseInt(f[2]);
                if (n > 0) fuel.put(item, n);
                if (c > 0) charges.put(item, c);
            } catch (NumberFormatException ignored) {
            }
        }
    }
}
