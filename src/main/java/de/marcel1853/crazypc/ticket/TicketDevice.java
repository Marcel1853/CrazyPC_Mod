package de.marcel1853.crazypc.ticket;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.block.ComputerUnit;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.security.Security;
import de.marcel1853.crazypc.station.DevicePanel;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Gemeinsames von Automat und Schranke: Einstellen kann sie nur ein angeschlossener, laufender Computer des Besitzers.
 * Ohne ihn sind sie außer Betrieb. Im Fenster sieht der Besitzer nur den Stand und holt die Einnahmen ab.
 */
abstract class TicketDevice extends StationBlockEntity implements DevicePanel {
    static final int MAX_NAME = 32, MAX_AREA = 100;

    final Till till = new Till(this::setChanged);

    TicketDevice(BlockEntityType<?> be, String type, BlockPos pos, BlockState state) {
        super(be, type, pos, state);
    }

    /** Ein fremder Computer, der einfach danebengestellt wird, hat hier nichts zu sagen. */
    private boolean trusted(Computer c) {
        if (owner().isNone() || !(c.host instanceof ComputerUnit unit)) return true;
        PlayerRef o = Security.ownerOf(level, unit.getBlockPos());
        return o.isNone() || o.is(owner().id());
    }

    boolean online() {
        return computers.keySet().stream().anyMatch(c -> c.isOn() && trusted(c));
    }

    boolean isOn() {
        return getBlockState().getValue(StationBlock.ON);
    }

    /** Wer womit bezahlt oder durchgeht, erfahren nur die Computer des Besitzers. */
    @Override
    protected void event(Object... ev) {
        computers.forEach((c, name) -> {
            if (!trusted(c)) return;
            Object[] all = java.util.Arrays.copyOf(ev, ev.length + 1);
            all[ev.length] = name;
            c.queueEvent(all);
        });
    }

    void command(LuaTable m, Computer c, String name, Command f) {
        BlockMethods.main(m, c, name, a -> {
            if (!trusted(c)) throw new LuaError(tr("Dieses Gerät gehört einem anderen Spieler"));
            return f.call(a);
        });
    }

    @FunctionalInterface
    interface Command {
        Object[] call(Object[] a);
    }

    static void say(ServerPlayer p, String key, Object... args) {
        p.displayClientMessage(Component.translatable("message.crazypc.ticket_" + key, args), true);
    }

    void sound(Holder<SoundEvent> s, float pitch) {
        server().playSound(null, worldPosition, s.value(), SoundSource.BLOCKS, 0.5f, pitch);
    }

    void refuse(ServerPlayer p, String key, Object... args) {
        sound(SoundEvents.NOTE_BLOCK_BASS, 0.6f);
        say(p, key, args);
    }

    /** Schützt die Einnahmen vor diesem Spieler? */
    boolean guards(net.minecraft.world.entity.player.Player p) {
        return !till.box.isEmpty() && p instanceof ServerPlayer sp && !mayEdit(sp);
    }

    /** Kasse öffnen: nur der Besitzer. */
    void collect(ServerPlayer p) {
        if (!mayEdit(p)) return;
        if (!till.collect(p)) say(p, "bag_full");
    }

    /** Preis aus einem Lua-Aufruf: Item ab Stelle {@code i}, danach die Anzahl; nil = kostenlos. */
    static Item priceItem(Object[] a, int i, String fn) {
        String name = optString(a, i, fn, "");
        if (name.isEmpty()) return Items.AIR;
        ResourceLocation id = ResourceLocation.tryParse(name);
        Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null || item == Items.AIR) throw new LuaError(tr("Unbekanntes Item: ") + name);
        return item;
    }

    static int priceCount(Object[] a, int i, String fn) {
        int n = optInt(a, i, fn, 1);
        if (n < 1 || n > Till.MAX_PRICE) throw new LuaError(tr("Der Preis geht von 1 bis 64"));
        return n;
    }

    static String text(String s, int max) {
        String t = s.replace('\u0001', ' ').strip();
        return t.substring(0, Math.min(max, t.length()));
    }

    /** Preis als Text für das Fenster. */
    static String priceText(@Nullable Item item, int count) {
        return item == null || item == Items.AIR ? "kostenlos" : DevicePanel.parts(count + " × ", Till.itemName(item));
    }

    @Override
    public String wikiPage() {
        return "fahrscheine";
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) Containers.dropContents(level, pos, till.box);
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        till.save(out);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        till.load(in);
    }
}
