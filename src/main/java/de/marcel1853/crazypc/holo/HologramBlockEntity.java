package de.marcel1853.crazypc.holo;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.HoloBudget;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel;
import de.marcel1853.crazypc.station.StationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.Base64;
import java.util.List;
import java.util.Locale;

/**
 * Hologramm-Tisch und Hologramm-Beamer. Der Inhalt kommt von Programmen und bleibt wie bei einem Monitor stehen, solange der
 * Computer läuft; ohne Inhalt dreht sich ein Würfel. Strom kommt vom angeschlossenen Computer.
 */
public class HologramBlockEntity extends StationBlockEntity implements DevicePanel {
    private static final int ON = 1, SIZE = 2, HEIGHT = 3, SPIN = 4, CLEAR = 5;
    /** So viele Ticks ohne Computer, dann ist der Inhalt weg. Kurze Aussetzer beim Umstecken zählen nicht. */
    private static final int FORGET = 40;
    /** Ein Bild darf höchstens so viele Bytes je Tick kosten; größere kommen entsprechend seltener. */
    private static final int BYTES = 1024;

    public final HoloScene scene = new HoloScene();
    private volatile boolean on = true;
    private volatile float size, height, spin = 20;
    private boolean shown;
    /** Der Computer, dessen Grafikkarte dieses Hologramm zeichnet: der mit den stärksten Karten. */
    private volatile @Nullable Computer host;
    private boolean granted;
    private int alone;
    private long sendAt;
    private HoloView sent = HoloView.OFF;
    /** Nur auf dem Client. */
    private HoloView view = HoloView.OFF;
    /** Was der Client aus {@link #view} berechnet hat; weg, sobald ein neues Bild kommt. */
    public @Nullable Object drawn;

    public HologramBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HOLOGRAM.get(), "hologram", pos, state);
        size = kind().size;
    }

    public HoloKind kind() {
        return getBlockState().is(ModBlocks.HOLO_TABLE.get()) ? HoloKind.TABLE : HoloKind.PROJECTOR;
    }

    @Override
    protected void tick() {
        alone = computers.isEmpty() ? alone + 1 : 0;
        if (alone == FORGET) {
            scene.hold(false);
            scene.clear();
        }
        if (alone == 0) granted = askCard();
        else if (alone == FORGET) leaveHost();
        boolean show = on && granted && alone < FORGET && (shown || alone == 0);
        if (show != shown) {
            shown = show;
            setLamp(show);
            scene.touch();
        }
        long now = server().getGameTime();
        if (now < sendAt) return;
        List<HoloShape> shapes = scene.poll();
        if (shapes == null) return;
        sent = show ? new HoloView(true, size, height, spin, shapes) : HoloView.OFF;
        setChanged();
        byte[] data = sent.pack();
        sendAt = now + 1 + data.length / BYTES;
        HoloPayload picture = new HoloPayload(worldPosition, data);
        for (ServerPlayer p : server().getChunkSource().chunkMap.getPlayers(ChunkPos.containing(worldPosition), false)) {
            if (p.connection.hasChannel(HoloPayload.TYPE)) PacketDistributor.sendToPlayer(p, picture);   // sonst stürzt der Server beim Senden ab
        }
    }

    private boolean askCard() {
        Computer best = host != null && computers.containsKey(host) ? host : null;
        for (Computer c : computers.keySet()) if (best == null || c.gpu.holo.max() > best.gpu.holo.max()) best = c;
        if (best != host) leaveHost();
        host = best;
        return best != null && best.gpu.holo.use(this, () -> on ? load(scene.size(), size) : 0);
    }

    private void leaveHost() {
        Computer h = host;
        if (h != null) h.gpu.holo.remove(this);
        host = null;
    }

    /** So viele Teile der Grafikkarte kostet ein Hologramm: mindestens 10, über Größe 8 doppelt. */
    static int load(int parts, float size) {
        return Math.max(10, parts) * (size > 8 ? 2 : 1);
    }

    HoloBudget card(Computer c) {
        Computer h = host;
        return (h == null ? c : h).gpu.holo;
    }

    /** Für Programme: klare Meldung, statt dass das Hologramm wortlos dunkel bleibt. */
    void require(Computer c, int parts, float newSize) {
        HoloBudget card = card(c);
        if (card.max() == 0) throw new LuaError(tr("Hologramme brauchen eine Grafikkarte im Computer"));
        if (on && !card.fits(this, load(parts, newSize))) throw new LuaError(tr("Die Grafikkarte schafft nicht mehr Hologramm-Teile, höchstens: ") + card.max());
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        leaveHost();
    }

    /** Was die Spieler gerade sehen. */
    public HoloView sent() {
        return sent;
    }

    public HoloView view() {
        return view;
    }

    public void receive(byte[] data) {
        view = HoloView.unpack(data);
        drawn = null;
    }

    // ---------------- Einstellungen, auch aus dem Thread eines Programms ----------------

    public boolean isOn() {
        return on;
    }

    public float size() {
        return size;
    }

    public float height() {
        return height;
    }

    public float spin() {
        return spin;
    }

    void setOn(boolean v) {
        on = v;
    }

    void setSize(float v) {
        size = Math.clamp(v, kind().minSize, kind().maxSize);
        scene.touch();
    }

    void setHeight(float v) {
        height = Math.clamp(v, 0, kind().maxHeight);
        scene.touch();
    }

    void setSpin(float v) {
        spin = Math.clamp(v, -360, 360);
        scene.touch();
    }

    @Override
    public double busPower() {
        return on ? kind().power(size) : 0;
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        return HoloApi.create(this, c);
    }

    // ---------------- Fenster ----------------

    @Override
    protected void use(ServerPlayer p) {
        DeviceMenu.open(p, this);
    }

    @Override
    public String wikiPage() {
        return "hologramm";
    }

    private static String blocks(float v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        r.toggle(ON, "Hologramm an", on);
        r.step(SIZE, "Größe in Blöcken", blocks(size));
        if (kind().maxHeight > 0) r.step(HEIGHT, "Abstand zum Gerät", blocks(height));
        r.step(SPIN, "Drehung (Grad/s)", String.valueOf(Math.round(spin)));
        r.info("Teile", scene.size() + " / " + HoloScene.MAX);
        r.button(CLEAR, "Leeren", false);
        computerRow(r);
        Computer h = host;
        int max = h == null ? 0 : h.gpu.holo.max();
        if (h == null || max == 0) r.word("Grafikkarte", h == null ? "keine" : "fehlt");
        else r.info("Grafikkarte", h.gpu.holo.used() + " / " + max);
        if (h != null && max == 0) r.text("Ohne Grafikkarte im Computer bleibt das Hologramm dunkel.");
        else if (h != null && on && !granted) r.text("Zu viel für die Grafikkarte. Nimm eine bessere, steck eine zweite in den Erweiterungsblock oder zeig weniger Teile.");
        else r.text("Was zu sehen ist, bestimmt ein Programm auf dem angeschlossenen Computer. Beispiele stehen im Handbuch.");
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        int step = stepOf(value);
        if (id == ON) setOn(!on);
        else if (id == SIZE) setSize(size + step * (kind() == HoloKind.TABLE ? 0.1f : 0.5f));
        else if (id == HEIGHT) setHeight(height + step * 0.5f);
        else if (id == SPIN) setSpin(spin + step * 5);
        else if (id == CLEAR) scene.clear();
        setChanged();
    }

    // ---------------- Speichern ----------------

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("On", on);
        out.putDouble("Size", size);
        out.putDouble("Height", height);
        out.putDouble("Spin", spin);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        on = in.getBooleanOr("On", true);
        setSize((float) in.getDoubleOr("Size", kind().size));
        setHeight((float) in.getDoubleOr("Height", 0));
        setSpin((float) in.getDoubleOr("Spin", 20));
        String data = in.getStringOr("View", "");   // nur vom Server zum Client, nie in der Welt
        if (!data.isEmpty()) receive(Base64.getDecoder().decode(data));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("View", Base64.getEncoder().encodeToString(sent.pack()));
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
