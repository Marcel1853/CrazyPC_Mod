package de.marcel1853.crazypc.enet;

import de.marcel1853.crazypc.conduit.PowerUser;
import de.marcel1853.crazypc.security.Security;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetName;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import de.marcel1853.crazypc.port.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Funkgerät des Ender-Netzes (Funkmodul, Funkantenne, Sockel des Sendemasts, Ender-Sender). Braucht Strom, meldet
 * sich im {@link EnetNetwork} an und ist Peripherie für angeschlossene Computer (Methoden in {@link RadioPeripheral}).
 */
public class RadioBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity implements PeripheralProvider, Peripheral, PowerUser, DevicePanel, Radio {
    /** Briefkasten: so lange (Ticks) und so viele Nachrichten hebt ein Mast auf. */
    public static final int MAIL_TICKS = 5 * 60 * 20, MAIL_MAX = 64;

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
    private volatile String net = "";
    /** Vor der Netz-ID gespeichert: kommt beim Laden in das Netz des Besitzers. */
    private boolean old;

    /** Ender-Sender: Zielwelt und Treibstoff. */
    final EnderTank tank = new EnderTank();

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

    @Override
    public RadioKind kind() {
        return kind;
    }

    @Override
    public ResourceKey<Level> dimension() {
        return level != null ? level.dimension() : Level.OVERWORLD;
    }

    @Override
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

    @Override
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
    @Override
    public void markOnAir() {
        if (level != null) onAirUntil = level.getGameTime() + 25;
    }

    @Override
    public Set<Computer> computers() {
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

    /** Netz-ID; leer = offenes Netz, siehe {@link NetId}. */
    @Override
    public String net() {
        return net;
    }

    public void setNet(String id) {
        net = NetId.clean(id);
        setChanged();
    }

    /** Leitet dieses Gerät die Nachricht weiter? (Relais an, Protokoll erlaubt, Passwort stimmt) */
    @Override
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

    @Override
    public void storeMail(EnetNetwork.Message m) {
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

    /** Treibstoff einfüllen, andere Sorten kommen in {@code back} zurück; liefert, wie viele Items genommen wurden. */
    public int addFuel(ItemStack stack, java.util.List<ItemStack> back) {
        int take = kind == RadioKind.ENDER ? tank.add(stack, back) : 0;
        if (take > 0) setChanged();
        return take;
    }

    /** Allen Treibstoff herausnehmen (z. B. beim Abbauen). */
    public java.util.List<ItemStack> takeAllFuel() {
        java.util.List<ItemStack> out = tank.takeAll();
        setChanged();
        return out;
    }

    /** Welt, in die dieser Ender-Sender sendet; null ohne Treibstoff-Item. */
    @Override
    public @Nullable ResourceKey<Level> target() {
        return tank.target();
    }

    /** Einmal Treibstoff für eine Nachricht in die Zielwelt bezahlen. */
    @Override
    public boolean payFuel() {
        if (!tank.pay()) return false;
        setChanged();
        return true;
    }

    // ------------------------------------------------------------------ Laden, Entfernen

    @Override
    public void onLoad() {
        super.onLoad();
        if (!(level instanceof ServerLevel sl)) return;
        if (old && owner != null) setNet(NetId.own(sl.getServer(), owner));
        old = false;
        EnetNetwork.add(this);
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

    // ------------------------------------------------------------------ Fenster „Funknetz“

    @Override
    public String wikiPage() {
        return "funk";
    }

    @Override
    public boolean mayEdit(ServerPlayer p) {
        return owner == null || owner.equals(p.getUUID()) || Security.bypass(p);
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        r.text("Nur Funkgeräte mit derselben Netz-ID verbinden sich. Für ein gemeinsames Netz tragt ihr überall dieselbe ID ein.");
        NetId.rows(r, 1, net, menu.mayEdit(this));
        r.button(4, "Zurück", true);
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        String n = NetId.action(p, 1, id, value);
        if (n != null) setNet(n);
        else if (kind == RadioKind.ENDER) EnderMenu.open(p, this);
        else RadioStatusMenu.open(p, this);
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
        out.putString("Net", net);
        if (owner != null) out.putString("Owner", owner.toString());
        String fuel = tank.save();
        if (!fuel.isEmpty()) out.putString("Fuel", fuel);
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
        String n = in.getStringOr("Net", "?");
        old = n.equals("?");
        net = old ? "" : n;
        String o = in.getStringOr("Owner", "");
        try {
            owner = o.isEmpty() ? null : UUID.fromString(o);
        } catch (IllegalArgumentException e) {
            owner = null;
        }
        tank.load(in.getStringOr("Fuel", ""));
    }
}
