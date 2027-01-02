package de.marcel1853.crazypc.web;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.api.CrazyPcApi;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.FileAuthors;
import de.marcel1853.crazypc.computer.FileSystem;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.security.PlayerRef;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;

/**
 * Ins Internet geht ein Computer immer mit der Erlaubnis dessen, der ihn gesetzt hat, egal wer gerade tippt. Damit ihm
 * niemand etwas unterschiebt, zählt für jeden geladenen Programmtext, von wem er stammt: Läuft Code von jemandem ohne
 * Erlaubnis, ist das Internet bis zum Neustart weg. Nutzt der Computer es schon, startet solcher Code gar nicht erst, und
 * die Programme darauf sind für Gäste schreibgeschützt. So kann ein Gast weder etwas stehlen noch etwas kaputt machen.
 */
public final class WebTrust {
    private record Source(WeakReference<String> text, @Nullable PlayerRef author, boolean program) {
    }

    private final Computer computer;
    private volatile @Nullable PlayerRef operator, foreign;
    private volatile boolean used;
    private @Nullable FileSystem fs;
    /** Zuletzt gelesene Dateien; geladen wird ein Programm gleich nach dem Lesen. Nur der Lua-Thread. */
    private final Source[] sources = new Source[8];
    private int next;

    public WebTrust(Computer c) {
        computer = c;
    }

    /** Der Computer startet: Alles Fremde im Arbeitsspeicher ist weg. */
    public void start(FileSystem files) {
        operator = foreign = null;
        used = false;
        java.util.Arrays.fill(sources, null);
        fs = files;
        files.trust = this;
    }

    public PlayerRef owner() {
        return computer.host.placedBy();
    }

    /** Ein Spieler tippt, klickt oder ändert Dateien. */
    public void operated(Player p) {
        operator = PlayerRef.of(p);
    }

    /** from schickt einen Befehl an to: Dahinter steht, wer from bedient. */
    public static void pass(Computer from, Computer to) {
        if (from != to) to.trust.operator = from.trust.writer();
    }

    /** Der Spieler ohne Erlaubnis, der gerade dran ist, oder null. */
    @Nullable PlayerRef guest() {
        PlayerRef p = operator;
        return p == null || trusted(p) ? null : p;
    }

    /** Dessen Programm die Erlaubnis bis zum Neustart aufhebt, oder null. */
    @Nullable PlayerRef foreign() {
        PlayerRef p = foreign;
        return p == null || trusted(p) ? null : p;
    }

    private boolean trusted(@Nullable PlayerRef author) {
        return author == null || author.is(owner().id()) || WebRules.allowed(computer, author);
    }

    /** Ein Programm war im Internet; ab jetzt ist dieser Computer vor Gästen geschützt. */
    void used() {
        used = true;
        FileAuthors a = fs == null ? null : fs.mainAuthors();
        if (a != null) a.setWeb();
    }

    private boolean guarded() {
        FileAuthors a = fs == null ? null : fs.mainAuthors();
        return (used || a != null && a.web()) && WebRules.allowed(computer, owner());
    }

    // ------------------------------------------------------------------ Dateien

    /** Wer hinter dem steht, was jetzt geschrieben wird. */
    public PlayerRef writer() {
        PlayerRef f = foreign, o = operator;
        return f != null ? f : o != null ? o : owner();
    }

    /** Vor dem Ändern, Löschen oder Umbenennen; path gilt auf dem Datenträger, main = eigene Festplatte. */
    public void change(FileSystem.Mount m, String path, boolean main) {
        if (trusted(writer()) || !guarded()) return;
        if (m.isDir(path)) {
            for (String name : m.list(path)) change(m, path.isEmpty() ? name : path + "/" + name, main);
            return;
        }
        boolean start = main && FileAuthors.key(path).startsWith("startup");
        if (start || m.exists(path) && program(path) && trusted(m.author(path))) {
            throw new LuaError("/" + path + tr(": gesperrt, hier laufen Programme mit Internet. Ändern darf sie nur ") + owner().name());
        }
    }

    /** Schreibt den Verfasser auf. Hängt jemand mit Erlaubnis nur etwas an, bleibt der bisherige stehen. */
    public void write(FileSystem.Mount m, String path, boolean append, Runnable action) {
        PlayerRef w = writer();
        boolean own = trusted(w), keep = own && append && m.exists(path) && m.size(path) > 0;
        if (!own) m.setAuthor(path, w);
        action.run();
        if (own && !keep) m.setAuthor(path, w);
    }

    /** Eine Kopie bleibt von dem, der das Original geschrieben hat. */
    public void copied(FileSystem.@Nullable Mount from, String path, FileSystem.Mount to, String target) {
        PlayerRef was = from == null ? null : from.author(path);
        if (was != null && trusted(writer())) to.setAuthor(target, was);
    }

    /** Was ein Gast umbenennt, zählt als seins: Sonst würde aus einer Textdatei ein Programm. */
    public void renamed(FileSystem.Mount m, String path) {
        PlayerRef w = writer();
        if (trusted(w)) return;
        if (m.isDir(path)) for (String name : m.list(path)) renamed(m, path + "/" + name);
        else m.setAuthor(path, w);
    }

    private static boolean program(String path) {
        return CrazyPcApi.isProgram(path) || path.endsWith(".bp") || !FileSystem.getName(path).contains(".");
    }

    // ------------------------------------------------------------------ Programme laden (Lua-Thread)

    public void read(String path, String text, @Nullable PlayerRef author) {
        sources[next++ % sources.length] = new Source(new WeakReference<>(text), author, CrazyPcApi.isProgram(path));
    }

    private static boolean empty(LuaTable t) {
        Object[] first = t.next(null);
        return first == null || first.length == 0 || first[0] == null;
    }

    /** Vor dem Laden eines Programmtexts: Stammt er von jemandem ohne Erlaubnis? */
    public void load(String text, @Nullable LuaTable env) {
        if (foreign != null || env != null && env.metatable == null && empty(env)) return;   // reine Daten
        PlayerRef guest = guest(), from = guest;
        for (Source s : sources) {
            if (s == null || s.text.get() != text) continue;
            if (!trusted(s.author)) from = s.author;
            else if (s.program) from = null;
            break;
        }
        if (from == null) return;
        String name = from.isNone() ? "?" : from.name();
        if (guarded()) {
            throw new LuaError(from == guest ? tr("Hier laufen Programme mit Internet. Eigene Programme starten darf nur ") + owner().name()
                    : tr("Dieses Programm darf hier nicht laufen, es ist von ") + name + tr(". Vertraust du ihm, speichere es selbst noch einmal"));
        }
        foreign = from;
        WebSession.revoked(computer);
    }
}
