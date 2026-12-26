package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.music.MusicBroadcast;
import de.marcel1853.crazypc.music.MusicFiles;
import de.marcel1853.crazypc.music.MusicPlayer;
import de.marcel1853.crazypc.music.PlayerMusic;
import de.marcel1853.crazypc.music.Tone;

import java.nio.file.Path;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

import static de.marcel1853.crazypc.lua.Args.*;

/** Lua-API „music“: Musikdateien über die angeschlossenen Boxen spielen (braucht eine Soundkarte). */
final class MusicApi {
    private MusicApi() {
    }

    private static void reg(LuaTable t, String name, LuaFunction.Body body) {
        t.put(name, LuaFunction.of(name, body));
    }

    /** Klangregler 0–100 als setX/getX. */
    private static void knob(LuaTable api, Computer c, String name, IntSupplier get, IntConsumer set) {
        reg(api, "get" + name, (s, a) -> ret((double) get.getAsInt()));
        reg(api, "set" + name, (s, a) -> {
            int v = (int) Math.round(Math.max(0, Math.min(100, checkNumber(a, 0, "set" + name))));
            c.runMain(() -> {
                if (get.getAsInt() == v) return;
                set.accept(v);
                c.music.toneChanged();
            });
            return ret();
        });
    }

    /** Frequenz 1–99 einstellen, ohne Angabe ausschalten. */
    private static Object[] tuneOrSend(Computer c, Object[] a, String name, IntFunction<String> action) {
        int f = a.length == 0 || a[0] == null ? 0 : checkInt(a, 0, name);
        if (a.length > 0 && a[0] != null && (f < MusicBroadcast.MIN_FREQ || f > MusicBroadcast.MAX_FREQ)) {
            throw new LuaError(name + tr(": Frequenz muss zwischen 1 und 99 liegen"));
        }
        String err = c.callMain(() -> action.apply(f));
        return err == null ? ret(true) : ret(false, err);
    }

    static LuaTable create(Computer c) {
        LuaTable api = new LuaTable();
        reg(api, "getTier", (s, a) -> ret((double) c.hardware().soundTier()));
        reg(api, "getMaxSpeakers", (s, a) -> ret((double) (c.hardware().sound() == null ? 0 : c.hardware().sound().maxSpeakers)));
        reg(api, "isMusic", (s, a) -> ret(MusicFiles.isAudio(checkString(a, 0, "isMusic"))));
        reg(api, "play", (s, a) -> {
            String path = FileSystem.sanitize(checkString(a, 0, "play"));
            c.diskAccess(s);
            if (!c.fileSystem().exists(path) || c.fileSystem().isDir(path)) return ret(false, tr("Datei nicht gefunden: ") + path);
            if (!MusicFiles.isAudio(path)) return ret(false, tr("Nur mp3, ogg und wav"));
            Path real = c.fileSystem().realPath(path);
            PlayerMusic.Song song = real == null && path.startsWith("spieler/") ? PlayerMusicMount.song(path.substring(8)) : null;
            if (song != null) {   // liegt noch beim Spieler: holen, dann geht es von selbst los
                String err = c.callMain(() -> c.music.fetch(song, path));
                return err == null ? ret(true) : ret(false, err);
            }
            MusicFiles.Track t = real == null ? null : MusicFiles.track(real);
            // Länge hier bestimmen: liest die ganze Datei und soll den Server nicht aufhalten
            if (t == null || t.durationMs() <= 0) return ret(false, tr("Datei ist defekt oder zu groß"));
            String err = c.callMain(() -> c.music.play(t, path));
            return err == null ? ret(true) : ret(false, err);
        });
        reg(api, "stop", (s, a) -> c.callMain(() -> {
            c.music.stop();
            return ret();
        }));
        reg(api, "pause", (s, a) -> ret(c.callMain(c.music::pause)));
        reg(api, "resume", (s, a) -> ret(c.callMain(c.music::resume)));
        reg(api, "broadcast", (s, a) -> tuneOrSend(c, a, "broadcast", c.music::broadcast));
        reg(api, "tune", (s, a) -> tuneOrSend(c, a, "tune", c.music::tune));
        Tone tone = c.music.tone();
        knob(api, c, "Volume", () -> tone.volume, v -> tone.volume = v);
        knob(api, c, "Bass", () -> tone.bass, v -> tone.bass = v);
        knob(api, c, "Treble", () -> tone.treble, v -> tone.treble = v);
        reg(api, "getState", (s, a) -> {
            MusicPlayer.State st = c.callMain(c.music::state);
            LuaTable t = new LuaTable();
            t.put("playing", st.playing());
            t.put("paused", st.paused());
            t.put("loading", st.loading());
            t.put("file", st.file());
            t.put("title", st.title());
            t.put("position", st.position());
            t.put("length", st.length());
            t.put("speakers", (double) st.speakers());
            t.put("subwoofers", (double) st.subwoofers());
            if (st.broadcast() != 0) t.put("broadcast", (double) st.broadcast());
            if (st.tuned() != 0) t.put("tuned", (double) st.tuned());
            return ret(t);
        });
        return api;
    }
}
