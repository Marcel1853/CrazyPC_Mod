package de.marcel1853.crazypc.accel;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.music.MusicFiles;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel;
import de.marcel1853.crazypc.station.StationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Rechen-Beschleuniger: Prüfsummen, Verschlüsseln, Packen und Ton umwandeln – Aufgaben, die in Lua viel zu lange dauern.
 * Gerechnet wird auf dem Thread des Computers, der Server wartet nie darauf.
 */
public class Accelerator extends StationBlockEntity implements DevicePanel {
    /** Längster Text je Aufruf (Zeichen). */
    static final int MAX_TEXT = 2 << 20;

    private final AtomicInteger working = new AtomicInteger();
    private final AtomicLong jobs = new AtomicLong();
    private volatile boolean flash;
    private volatile String last = "";
    private int lampLeft;

    public Accelerator(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ACCELERATOR.get(), "accelerator", pos, state);
    }

    @Override
    protected void tick() {
        if (flash || working.get() > 0) {
            flash = false;
            lampLeft = 10;
        } else if (lampLeft > 0) lampLeft--;
        setLamp(lampLeft > 0);
    }

    @Override
    protected void use(ServerPlayer p) {
        DeviceMenu.open(p, this);
    }

    private static final int TEXT = 1, KEY = 2, ENCRYPT = 3, DECRYPT = 4, OUT = 5;

    @Override
    public String wikiPage() {
        return "beschleuniger";
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        r.text("Rechnet für deinen Computer, was in Lua zu lange dauert: Verschlüsseln, Prüfsummen, Packen und Musik verkleinern. Hier kannst du es ausprobieren.");
        r.info("Aufgaben erledigt", String.valueOf(jobs.get()));
        r.info("Zuletzt", last.isEmpty() ? "–" : last);
        computerRow(r);
        r.openInput(TEXT, "Text", menu.memory.getOrDefault(TEXT, "")).openInput(KEY, "Schlüssel", menu.memory.getOrDefault(KEY, ""));
        r.button(ENCRYPT, "Verschlüsseln", true).button(DECRYPT, "Entschlüsseln", true);
        r.result("Ergebnis", menu.memory.getOrDefault(OUT, ""));
    }

    /** Ausprobieren im Fenster: höchstens zweimal je Sekunde, damit niemand den Server damit bremst. */
    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        if (id == TEXT || id == KEY) {
            menu.memory.put(id, value);
            return;
        }
        long now = server().getGameTime();
        if (now < nextTry) return;
        nextTry = now + 10;
        String text = menu.memory.getOrDefault(TEXT, ""), key = menu.memory.getOrDefault(KEY, "");
        try {
            menu.memory.put(OUT, id == ENCRYPT ? Crunch.encrypt(text, key) : Crunch.decrypt(text, key));
            jobs.incrementAndGet();
            flash = true;
            last = id == ENCRYPT ? "encrypt" : "decrypt";
        } catch (Exception e) {
            menu.memory.put(OUT, id == DECRYPT && !key.isEmpty() ? "Falscher Schlüssel oder veränderte Daten" : "Schlüssel fehlt");
        }
    }

    private long nextTry;

    @Override
    public double busPower() {
        return working.get() > 0 ? 40 : 2;
    }

    private interface Job {
        Object[] run(Object[] a) throws Exception;
    }

    /** Fehler wie „falscher Schlüssel“ kommen als nil, Meldung zurück; falsche Angaben brechen das Programm ab. */
    private void job(LuaTable m, String name, Job body) {
        m.put(name, LuaFunction.of(name, (s, a) -> {
            if (isRemoved()) throw new LuaError(tr("Gerät nicht mehr da"));
            for (Object o : a) if (o instanceof String t && t.length() > MAX_TEXT) throw new LuaError(name + tr(": Text zu lang"));
            working.incrementAndGet();
            flash = true;
            last = name;
            try {
                Object[] out = body.run(a);
                for (Object o : out) if (o instanceof String t) s.checkStringLength(t.length());
                jobs.incrementAndGet();
                return out;
            } catch (LuaError e) {
                throw e;
            } catch (Exception e) {
                return ret(null, e.getMessage() == null ? tr("Ungültige Daten") : e.getMessage());
            } finally {
                working.decrementAndGet();
            }
        }));
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        job(m, "hash", a -> ret(Crunch.hash(checkString(a, 0, "hash"), optString(a, 1, "hash", "sha256"))));
        job(m, "hashFile", a -> ret(Crunch.hashFile(file(c, checkString(a, 0, "hashFile")), optString(a, 1, "hashFile", "sha256"))));
        job(m, "hmac", a -> ret(Crunch.hmac(checkString(a, 0, "hmac"), checkString(a, 1, "hmac"))));
        job(m, "encrypt", a -> ret(Crunch.encrypt(checkString(a, 0, "encrypt"), checkString(a, 1, "encrypt"))));
        job(m, "decrypt", a -> ret(Crunch.decrypt(checkString(a, 0, "decrypt"), checkString(a, 1, "decrypt"))));
        job(m, "encode", a -> ret(Crunch.encode(checkString(a, 0, "encode"))));
        job(m, "decode", a -> ret(Crunch.decode(checkString(a, 0, "decode"))));
        job(m, "compress", a -> ret(Crunch.compress(checkString(a, 0, "compress"))));
        job(m, "decompress", a -> ret(Crunch.decompress(checkString(a, 0, "decompress"))));
        job(m, "random", a -> {
            int lo = checkInt(a, 0, "random"), hi = checkInt(a, 1, "random");
            if (hi < lo) throw new LuaError(tr("random: Ende ist kleiner als Anfang"));
            return ret((double) Crunch.RANDOM.nextLong(lo, hi + 1L));
        });
        job(m, "token", a -> ret(Crunch.token(Math.max(1, Math.min(128, optInt(a, 0, "token", 16))))));
        job(m, "convertAudio", a -> convert(c, a));
        return m;
    }

    private static Path file(Computer c, String path) {
        if (!c.fileSystem().exists(path) || c.fileSystem().isDir(path)) throw new LuaError(tr("Datei nicht gefunden: ") + path);
        Path p = c.fileSystem().realPath(path);
        if (p == null || !Files.isRegularFile(p)) throw new LuaError(tr("Datei nicht gefunden: ") + path);
        return p;
    }

    /** convertAudio(von, nach, abtastrate, bits): kleine Mono-WAV, z. B. damit ein Lied auf eine Diskette passt. */
    private static Object[] convert(Computer c, Object[] a) throws Exception {
        String from = checkString(a, 0, "convertAudio"), to = checkString(a, 1, "convertAudio");
        int rate = optInt(a, 2, "convertAudio", 11_025), bits = optInt(a, 3, "convertAudio", 8);
        if (rate < 4000 || rate > 48_000) throw new LuaError(tr("Abtastrate muss zwischen 4000 und 48000 liegen"));
        if (bits != 8 && bits != 16) throw new LuaError(tr("Nur 8 oder 16 Bit"));
        if (!MusicFiles.isAudio(from)) return ret(null, tr("Nur mp3, ogg und wav"));
        if (!to.toLowerCase(java.util.Locale.ROOT).endsWith(".wav")) return ret(null, tr("Das Ziel muss auf .wav enden"));
        if (c.fileSystem().exists(to)) return ret(null, tr("Ziel gibt es schon: ") + to);
        Path source = file(c, from);
        byte[] wav = AudioShrink.toWav(source, rate, bits, c.fileSystem().freeSpace(to));
        c.fileSystem().writeBytes(to, wav);
        return ret((double) wav.length);
    }
}
