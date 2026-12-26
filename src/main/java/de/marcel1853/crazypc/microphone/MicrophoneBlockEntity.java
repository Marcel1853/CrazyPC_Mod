package de.marcel1853.crazypc.microphone;

import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.block.SpeakerBlockEntity;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.music.VoiceBridge;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Mikrofon: Wer davor steht und in Simple Voice Chat spricht, ist über die Boxen des angeschlossenen Computers zu hören.
 * Ohne die Voice-Mod ist es Dekoration. Die Stimme selbst leitet {@code music.voice.VoiceMic} weiter.
 */
public class MicrophoneBlockEntity extends StationBlockEntity implements DevicePanel {
    public static final int MAX_RANGE = 8, MAX_VOLUME = 200;
    private static final int ON = 1, RANGE = 2, VOLUME = 3, DUCK = 4, SELF = 5, STEP = 10;
    /** So viele Ticks nach dem letzten Ton gilt noch als „spricht“, und so oft höchstens der Hinweis an den Sprecher. */
    private static final int HOLD = 12, HINT = 600;

    private boolean on = true, duck = true, self;
    private int range = 3, volume = 100;
    private final UUID channel = UUID.randomUUID();
    private String state = "kein Computer";
    /** Vom Sprach-Thread gesetzt. */
    private volatile String heardName = "";
    private String talker = "", hinted = "";
    private long silentAt, hintAgain;

    public MicrophoneBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MICROPHONE.get(), "microphone", pos, state);
    }

    /** Sprach-Thread: Dieser Spieler spricht gerade hinein. */
    public void heard(String player) {
        heardName = player;
    }

    // ---------------- Betrieb ----------------

    @Override
    protected void tick() {
        long time = server().getGameTime();
        if (time % 10 == 0) refresh();
        String now = heardName;
        if (!now.isEmpty()) {
            heardName = "";
            silentAt = time + HOLD;
        } else if (time < silentAt) now = talker;
        if (now.equals(talker)) return;
        String before = talker;
        talker = now;
        boolean talking = !now.isEmpty();
        if (duck || !talking) quieter(talking);
        event("microphone", talking ? now : before, talking);
        if (talking) hint(now, time);
    }

    /** Wer hineinspricht, soll es wissen: Hinweis über der Schnellleiste. */
    private void hint(String name, long time) {
        ServerPlayer p = name.equals(hinted) && time < hintAgain ? null : server().getServer().getPlayerList().getPlayerByName(name);
        if (p == null) return;
        hinted = name;
        hintAgain = time + HINT;
        p.sendOverlayMessage(Component.translatable("message.crazypc.microphone_live"));
    }

    private void quieter(boolean yes) {
        computers.keySet().forEach(c -> c.music.quieter(this, yes));
    }

    /** Prüft Computer, Soundkarte und Boxen und legt die Momentaufnahme für den Sprach-Thread ab. */
    public void refresh() {
        Map<BlockPos, MicSound.Box> boxes = new LinkedHashMap<>();
        boolean running = false, card = false;
        for (Computer c : computers.keySet()) {
            if (!c.isOn()) continue;
            running = true;
            if (c.hardware() == null || c.hardware().sound() == null) continue;
            card = true;
            for (SpeakerBlockEntity s : c.music.speakers()) {
                List<BlockPos> all = s.members();
                BlockPos p = all.get(all.size() / 2);
                float gain = volume / 100f * s.own().gain();
                if (gain > 0) boxes.put(p, new MicSound.Box(Vec3.atCenterOf(p), CrazyConfig.hearing(s.kind().range(all.size())), gain));
            }
        }
        state = !on ? "aus" : computers.isEmpty() ? "kein Computer" : !running ? "Computer ist aus" : !card ? "keine Soundkarte" : boxes.isEmpty() ? "keine Box" : "bereit";
        boolean ready = state.equals("bereit");
        if (ready) MicSound.put(new MicSound.Live(this, channel, server(), Vec3.atCenterOf(worldPosition), range, self, List.copyOf(boxes.values()), List.copyOf(server().players())));
        else MicSound.remove(this);
        setLamp(ready);
    }

    private void end() {
        MicSound.remove(this);
        if (level != null && !level.isClientSide()) quieter(false);
    }

    @Override
    public void detach(Computer c, String name) {
        super.detach(c, name);
        if (!computers.containsKey(c)) c.music.quieter(this, false);
    }

    @Override
    public void setRemoved() {
        end();
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        end();
        super.onChunkUnloaded();
    }

    @Override
    public double busPower() {
        return 1;
    }

    // ---------------- Fenster ----------------

    @Override
    protected void use(ServerPlayer p) {
        DeviceMenu.open(p, this);
    }

    @Override
    public String wikiPage() {
        return "mikrofon";
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        boolean voice = VoiceBridge.installed() && CrazyConfig.voiceEnabled();
        r.text(voice ? "Stell dich davor und sprich: Deine Stimme kommt aus den Boxen des Computers."
                : "Ohne Simple Voice Chat ist das Mikrofon nur Dekoration.");
        r.toggle(ON, "Eingeschaltet", on);
        r.step(RANGE, "Hört im Umkreis von", range + " m");
        r.step(VOLUME, "Lautstärke", volume + " %");
        r.toggle(DUCK, "Musik beim Sprechen leiser", duck);
        r.toggle(SELF, "Sprecher hört sich selbst", self);
        r.word("Zustand", state);
        if (!talker.isEmpty()) r.info("Es spricht", talker);
        computerRow(r);
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        switch (id) {
            case ON -> on = !on;
            case RANGE -> setRange(range + Integer.signum(stepOf(value)));
            case VOLUME -> setVolume(volume + stepOf(value) * STEP);
            case DUCK -> duck = !duck;
            case SELF -> self = !self;
            default -> {
            }
        }
        changed();
    }

    private void setRange(int v) {
        range = Math.clamp(v, 1, MAX_RANGE);
    }

    private void setVolume(int v) {
        volume = Math.clamp(v, 0, MAX_VOLUME);
    }

    private void changed() {
        if (!duck) quieter(false);
        refresh();
        setChanged();
    }

    // ---------------- Lua ----------------

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "setOn", a -> {
            on = a.length == 0 || a[0] != null && !Boolean.FALSE.equals(a[0]);
            changed();
            return ret();
        });
        BlockMethods.main(m, c, "isOn", a -> ret(on));
        BlockMethods.main(m, c, "setVolume", a -> {
            setVolume((int) checkNumber(a, 0, "setVolume"));
            changed();
            return ret();
        });
        BlockMethods.main(m, c, "getVolume", a -> ret((double) volume));
        BlockMethods.main(m, c, "setRange", a -> {
            setRange((int) checkNumber(a, 0, "setRange"));
            changed();
            return ret();
        });
        BlockMethods.main(m, c, "getRange", a -> ret((double) range));
        BlockMethods.main(m, c, "getTalker", a -> ret(talker.isEmpty() ? null : talker));
        return m;
    }

    // ---------------- Speichern ----------------

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Range", range);
        out.putInt("Volume", volume);
        out.putInt("Switches", (on ? 1 : 0) | (duck ? 2 : 0) | (self ? 4 : 0));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        setRange(in.getIntOr("Range", 3));
        setVolume(in.getIntOr("Volume", 100));
        int s = in.getIntOr("Switches", 3);
        on = (s & 1) != 0;
        duck = (s & 2) != 0;
        self = (s & 4) != 0;
    }
}
