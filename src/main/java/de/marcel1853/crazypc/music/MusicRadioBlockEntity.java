package de.marcel1853.crazypc.music;

import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.item.MediaItem;
import de.marcel1853.crazypc.security.PlayerRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.JukeboxSongPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Radio: spielt eine Schallplatte, die Lieder eines USB-Sticks oder den Musikordner der Welt (crazypc/musik).
 * Auf Empfang gestellt, spielt es mit, was ein Computer auf der Frequenz (1–99) sendet ({@link MusicBroadcast}).
 * Eigene Lieder gehen über {@link SoundGroup} an die Spieler in Hörweite.
 */
public class MusicRadioBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity implements de.marcel1853.crazypc.computer.PeripheralProvider,
        de.marcel1853.crazypc.conduit.PowerUser {
    /** Strom, solange es spielt (FE/t), und Puffer. */
    public static final int USE = 2, CAPACITY = 4_000;
    public static final int MIN_FREQ = MusicBroadcast.MIN_FREQ, MAX_FREQ = MusicBroadcast.MAX_FREQ;
    public static final int SOURCE = 0, RECEIVE = 1, HEAR = 48;   // HEAR wie attenuation_distance von radio_stream

    public final SimpleContainer slot = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            onSlotChanged();
        }
    };
    public final de.marcel1853.crazypc.port.SimpleEnergyHandler energy = new de.marcel1853.crazypc.port.SimpleEnergyHandler(CAPACITY, CAPACITY / 10, 0) {
        @Override
        protected void onEnergyChanged(int previous) {
            setChanged();
        }
    };
    final JukeboxSongPlayer disc = new JukeboxSongPlayer(this::setChanged, getBlockPos());
    private final SoundGroup sound = new SoundGroup(new Tone());
    private final RadioPeripheral peripheral = new RadioPeripheral(this);
    int frequency = MIN_FREQ, mode = SOURCE, index;
    /** Ein frisch hingestelltes Radio bleibt still, bis jemand Play drückt, etwas einlegt oder auf Empfang stellt. */
    boolean wantPlay;
    MusicFiles.@Nullable Track current;
    long trackStart;
    private int tick;
    public String shownTitle = "";   // auf dem Client: laufendes Lied fürs Fenster
    private java.util.@Nullable UUID pc;   // spielt die Lieder vom PC dieses Spielers
    private String waiting = "";          // so heißt das Lied, das gerade von dort kommt
    private @Nullable List<MusicFiles.Track> cached;
    /** Wer das Radio hingestellt hat: Danach richtet sich, welche geschützten Sender es empfängt. */
    private PlayerRef owner = PlayerRef.NONE;
    private long cachedAt;

    public MusicRadioBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MUSIC_RADIO.get(), pos, state);
        sound.tone().small = true;
    }

    // ---------------- Quelle und Liste ----------------

    /** 0 = Musikordner, 1 = Schallplatte, 2 = USB-Stick, 3 = PC eines Spielers. */
    public int sourceKind() {
        ItemStack s = slot.getItem(0);
        if (s.isEmpty() && pc != null) return 3;
        if (s.has(DataComponents.JUKEBOX_PLAYABLE)) return 1;
        return s.getItem() instanceof MediaItem m && m.media.name().startsWith("USB") ? 2 : 0;
    }

    /** Liederliste der Quelle; höchstens einmal pro Sekunde neu eingelesen. */
    public List<MusicFiles.Track> playlist() {
        if (level == null) return List.of();
        if (cached == null || level.getGameTime() - cachedAt >= 20 || level.getGameTime() < cachedAt) {
            cached = readPlaylist();
            cachedAt = level.getGameTime();
        }
        return cached;
    }

    private List<MusicFiles.Track> readPlaylist() {
        if (!(level instanceof ServerLevel sl)) return List.of();
        int kind = sourceKind();
        if (kind == 1) return List.of();
        if (kind == 3) return PlayerMusic.songs(pc).stream().map(s -> new MusicFiles.Track(s.key(), s.title(), java.nio.file.Path.of(s.name()))).toList();
        if (kind == 2) {
            Integer id = slot.getItem(0).get(ModComponents.DRIVE_ID.get());
            return id == null ? List.of() : MusicFiles.list(Ids.driveDir(sl.getServer(), id));
        }
        return MusicFiles.list(Ids.baseDir(sl.getServer()).resolve("musik"));
    }

    public boolean isPlaying() {
        return disc.isPlaying() || current != null;
    }

    public String title() {
        if (current != null) return current.title();
        JukeboxSong s = disc.getSong();
        return s == null ? "" : s.description().getString();
    }

    // ---------------- Strom ----------------

    /** Reicht der Strom? Zum Anfangen braucht es Vorrat für eine Sekunde, sonst ginge die Musik ständig an und aus. */
    public boolean hasPower() {
        return !de.marcel1853.crazypc.config.CrazyConfig.energyEnabled() || energy.getAmountAsInt() >= (isPlaying() ? USE : USE * 20);
    }

    private void usePower() {
        if (!isPlaying() || !de.marcel1853.crazypc.config.CrazyConfig.energyEnabled()) return;
        if (hasPower()) energy.set(energy.getAmountAsInt() - USE);
        else silence();   // wantPlay bleibt: Mit Strom geht es von selbst weiter
    }

    @Override
    public boolean powerOn() { return isPlaying(); }

    @Override
    public double powerUse() { return USE; }

    // ---------------- Steuerung ----------------

    public void play() {
        wantPlay = true;
        if (mode == SOURCE) startSource(index);
        setChanged();
    }

    public void stop() {
        wantPlay = false;
        silence();
        setChanged();
    }

    public void skip(int delta) {
        List<MusicFiles.Track> list = playlist();
        if (list.isEmpty() || mode != SOURCE) return;
        index = Math.floorMod(index + delta, list.size());
        if (wantPlay) startSource(index);
        setChanged();
    }

    public void setFrequency(int f) {
        frequency = Math.max(MIN_FREQ, Math.min(MAX_FREQ, f));
        if (mode == RECEIVE) silence();
        setChanged();
    }

    public void setMode(int m) {
        if (m == mode) return;
        mode = m == RECEIVE ? RECEIVE : SOURCE;
        if (mode == RECEIVE) wantPlay = true;
        silence();
        if (mode == SOURCE && wantPlay) startSource(index);
        setChanged();
    }

    /** Lautstärke dieses Radios, 0–100; Schallplatten spielt Minecraft selbst, sie bleiben gleich laut. */
    public int volume() { return sound.tone().volume; }

    public void setVolume(int v) {
        sound.tone().volume = Math.clamp(v, 0, Tone.FULL);
        sound.toneChanged();
        setChanged();
    }

    /** Knopf „PC“: Lieder vom PC dieses Spielers, noch einmal: wieder der Musikordner der Welt. */
    public void togglePc(java.util.UUID player) {
        if (!PlayerMusic.available()) return;
        pc = player.equals(pc) ? null : player;
        cached = null;
        index = 0;
        waiting = "";
        if (mode == SOURCE && slot.getItem(0).isEmpty()) {
            silence();
            if (wantPlay) startSource(0);
        }
        setChanged();
    }

    /** Lied vom PC: ist es noch nicht da, holen – serverTick fragt jede Sekunde wieder nach. */
    private void startPc(ServerLevel sl, int i) {
        List<PlayerMusic.Song> songs = PlayerMusic.songs(pc);
        if (songs.isEmpty()) return;
        index = Math.floorMod(i, songs.size());
        PlayerMusic.Song song = songs.get(index);
        MusicFiles.Track t = PlayerMusic.ready(song);
        if (t != null) {
            waiting = "";
            startTrack(t, sl.getGameTime());
        } else if (waiting.equals(song.name()) && PlayerMusic.failed(song)) {
            waiting = "";
            index = (index + 1) % songs.size();
        } else {
            waiting = song.name();
            PlayerMusic.request(sl.getServer(), song);
        }
    }

    /** Kurz vor dem Ende schon das nächste Lied vom PC holen. */
    private void preload() {
        if (current == null || sourceKind() != 3 || !(level instanceof ServerLevel sl)) return;
        List<PlayerMusic.Song> songs = PlayerMusic.songs(pc);
        if (!songs.isEmpty() && level.getGameTime() - trackStart > current.durationMs() / 50 - 800) PlayerMusic.request(sl.getServer(), songs.get((index + 1) % songs.size()));
    }

    private void onSlotChanged() {
        if (level == null || level.isClientSide()) return;
        cached = null;
        index = 0;
        if (!slot.getItem(0).isEmpty()) wantPlay = true;
        if (mode == SOURCE) {
            silence();
            if (wantPlay) startSource(0);
        }
    }

    private void silence() {
        if (level == null) return;
        disc.stop(level, getBlockState());
        current = null;
        sound.stop();
        updateLit();
    }

    /** Eigene Quelle starten: Platte oder Lied Nummer i der Liste. */
    void startSource(int i) {
        if (level == null || level.isClientSide()) return;
        silence();
        if (!hasPower()) return;
        ItemStack s = slot.getItem(0);
        JukeboxPlayable p = s.get(DataComponents.JUKEBOX_PLAYABLE);
        if (p != null) {
            p.song().unwrap(level.registryAccess()).ifPresent(song -> disc.play(level, song));
        } else if (sourceKind() == 3) {
            startPc((ServerLevel) level, i);
        } else {
            List<MusicFiles.Track> list = playlist();
            if (list.isEmpty()) return;
            index = Math.floorMod(i, list.size());
            startTrack(list.get(index), level.getGameTime());
        }
        updateLit();
    }

    void startTrack(MusicFiles.Track t, long start) {
        current = t;
        trackStart = start;
        if (level instanceof ServerLevel sl) sound.play(sl, List.of(worldPosition), t, start);
        updateLit();
    }

    private void updateLit() {
        if (level == null) return;
        boolean on = isPlaying();
        String t = title();
        if (!t.equals(shownTitle)) {
            shownTitle = t;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        BlockState st = getBlockState();
        if (st.hasProperty(MusicRadioBlock.LIT) && st.getValue(MusicRadioBlock.LIT) != on) {
            level.setBlock(worldPosition, st.setValue(MusicRadioBlock.LIT, on), Block.UPDATE_CLIENTS);
        }
    }

    // ---------------- Tick ----------------

    public static void serverTick(Level level, BlockPos pos, BlockState state, MusicRadioBlockEntity be) {
        be.usePower();
        be.disc.tick(level, state);
        if (be.tick++ % 20 != 0) return;
        if (be.mode == RECEIVE) be.receive();
        else if (be.current != null && level.getGameTime() - be.trackStart > be.current.durationMs() / 50 + 20) be.skip(1);
        else if (be.wantPlay && !be.isPlaying() && be.tick > 21) be.startSource(be.index);   // nach dem Laden / Liedende der Platte
        if (be.mode == SOURCE) be.preload();
        be.sound.update();
        be.updateLit();
    }

    PlayerRef owner() {
        return owner;
    }

    public void setOwner(PlayerRef p) {
        owner = p;
        setChanged();
    }

    /** Empfang: dasselbe spielen wie die nächste Sendung eines Computers auf der Frequenz. */
    private void receive() {
        MusicBroadcast.Station s = wantPlay && hasPower() && level instanceof ServerLevel sl ? MusicBroadcast.at(sl, worldPosition, frequency) : null;
        if (s == null) {
            if (isPlaying()) silence();
        } else if (current == null || !current.key().equals(s.track().key()) || trackStart != s.start()) {
            startTrack(s.track(), s.start());
        }
    }

    // ---------------- Lebenszyklus ----------------

    @Override
    public de.marcel1853.crazypc.computer.Peripheral getPeripheral(net.minecraft.core.Direction side) {
        return peripheral;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide()) {
            current = null;
            sound.stop();
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            disc.stop(level, state);
            Containers.dropContents(level, pos, slot);
        }
        super.preRemoveSideEffects(pos, state);
    }

    /** Zahlen fürs Fenster: Frequenz, Modus, spielt?, Quelle, Liedindex, Liederzahl, Play gedrückt?, Strom (−1 = Strom ist ausgeschaltet), Lieder vom PC möglich?, Lautstärke */
    public net.minecraft.world.inventory.ContainerData menuData() {
        return new net.minecraft.world.inventory.ContainerData() {
            @Override
            public int get(int i) {
                return switch (i) {
                    case 0 -> frequency;
                    case 1 -> mode;
                    case 2 -> isPlaying() ? 1 : 0;
                    case 3 -> sourceKind();
                    case 4 -> index;
                    case 5 -> sourceKind() == 1 ? 1 : playlist().size();
                    case 6 -> wantPlay ? 1 : 0;
                    case 9 -> volume();
                    case 8 -> PlayerMusic.available() ? 1 : 0;
                    default -> de.marcel1853.crazypc.config.CrazyConfig.energyEnabled() ? energy.getAmountAsInt() : -1;
                };
            }

            @Override
            public void set(int i, int v) { }

            @Override
            public int getCount() { return de.marcel1853.crazypc.menu.RadioMenu.DATA_COUNT; }
        };
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Frequency", frequency);
        energy.serialize(out.child("Energy"));
        out.putInt("Mode", mode);
        if (!owner.isNone()) out.store("Owner", PlayerRef.CODEC, owner);
        out.putInt("Index", index);
        out.putInt("Volume", volume());
        out.putBoolean("Play", wantPlay);
        if (pc != null) out.putString("Pc", pc.toString());
        peripheral.netName.save(out);
        if (!slot.getItem(0).isEmpty()) out.store("Item", ItemStack.CODEC, slot.getItem(0));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        frequency = in.getIntOr("Frequency", MIN_FREQ);
        in.child("Energy").ifPresent(energy::deserialize);
        mode = in.getIntOr("Mode", SOURCE);
        owner = in.read("Owner", PlayerRef.CODEC).orElse(PlayerRef.NONE);
        index = in.getIntOr("Index", 0);
        sound.tone().volume = Math.clamp(in.getIntOr("Volume", Tone.FULL), 0, Tone.FULL);
        wantPlay = in.getBooleanOr("Play", true);
        String id = in.getStringOr("Pc", "");
        pc = id.isEmpty() ? null : java.util.UUID.fromString(id);
        peripheral.netName.load(in);
        slot.setItem(0, in.read("Item", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        shownTitle = in.getStringOr("Title", "");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Title", shownTitle);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
