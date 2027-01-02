package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.music.MusicFiles;
import de.marcel1853.crazypc.music.PlayerMusic;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** /spieler/&lt;Name&gt;/&lt;Lied&gt;: Lieder vom PC der Spieler. Nur abspielen, der Inhalt lässt sich nicht lesen oder kopieren. */
public final class PlayerMusicMount implements FileSystem.Mount {
    static PlayerMusic.@Nullable Song song(String path) {
        int i = path.indexOf('/');
        return i < 0 ? null : PlayerMusic.find(path.substring(0, i), path.substring(i + 1));
    }

    /** Dateien von Spielern: kein Programm, dem man trauen könnte. */
    @Override
    public de.marcel1853.crazypc.security.PlayerRef author(String path) {
        return de.marcel1853.crazypc.security.PlayerRef.NONE;
    }

    @Override
    public boolean exists(String path) {
        return isDir(path) || song(path) != null;
    }

    @Override
    public boolean isDir(String path) {
        return path.isEmpty() || PlayerMusic.players().contains(path);
    }

    @Override
    public List<String> list(String path) {
        if (path.isEmpty()) return new ArrayList<>(PlayerMusic.players());
        return new ArrayList<>(PlayerMusic.songs(path).stream().map(PlayerMusic.Song::name).toList());
    }

    @Override
    public String read(String path) {
        throw new LuaError(tr("Lieder vom PC eines Spielers kann man nur abspielen"));
    }

    @Override
    public long size(String path) {
        PlayerMusic.Song s = song(path);
        return s == null ? 0 : s.size();
    }

    @Override
    public boolean isReadOnly() {
        return true;
    }

    /** Erst da, wenn das Lied übertragen ist. */
    @Override
    public @Nullable Path realPath(String path) {
        PlayerMusic.Song s = song(path);
        MusicFiles.Track t = s == null ? null : PlayerMusic.ready(s);
        return t == null ? null : t.path();
    }
}
