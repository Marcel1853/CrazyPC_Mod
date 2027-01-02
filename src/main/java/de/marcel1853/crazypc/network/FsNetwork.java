package de.marcel1853.crazypc.network;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.ComputerUnit;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.Interfaces;
import de.marcel1853.crazypc.computer.FileSystem;
import de.marcel1853.crazypc.computer.NodeScanner;
import de.marcel1853.crazypc.computer.WebAccess;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.plan.PlanUploads;
import de.marcel1853.crazypc.print.Printer;
import de.marcel1853.crazypc.security.Security;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/** Führt Dateioperationen der CrazyOS-Apps auf dem Dateisystem des Computers aus. */
public final class FsNetwork {
    private FsNetwork() {
    }

    static void handle(FsRequestPayload p, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;
        de.marcel1853.crazypc.Lang.with(() -> player.clientInformation().language(), () -> handle(p, player));
    }

    /** Gehört das offene Fenster noch zu diesem Computer? Nein, wenn er abgebaut oder neu gesetzt wurde oder zu weit weg ist. */
    public static boolean connected(ServerPlayer player, ComputerUnit unit, net.minecraft.core.BlockPos pos) {
        return unit != null && unit.isViewer(player) && Security.maySee(player, pos);
    }

    private static void handle(FsRequestPayload p, ServerPlayer player) {
        ComputerUnit be = ModNetwork.find(player, p.pos(), p.slot());
        if (!connected(player, be, p.pos())) {   // nicht schweigen: sonst scheinen Öffnen und Speichern nichts zu tun
            reply(player, p, FileSystem.sanitize(p.path()), false, tr("Keine Verbindung zum Computer. Bitte das Fenster schließen und neu öffnen."), List.of());
            return;
        }
        Computer c = be.getComputer();
        FileSystem fs = c.fileSystem();
        String path = FileSystem.sanitize(p.path());
        boolean reads = p.op() == FsRequestPayload.LIST || p.op() == FsRequestPayload.READ || p.op() == FsRequestPayload.NODES || p.op() == FsRequestPayload.DEVICES;
        if (!reads && !Security.allowed(player, p.pos())) {
            reply(player, p, path, false, tr("Du darfst hier nur ansehen."), List.of());
            return;
        }
        if (!c.isOn() || fs == null) {
            reply(player, p, path, false, tr("Der Computer ist aus."), List.of());
            return;
        }
        if (!reads) c.trust.operated(player);
        try {
            switch (p.op()) {
                case FsRequestPayload.LIST -> reply(player, p, path, true, "", list(fs, path));
                case FsRequestPayload.READ -> {
                    if (!fs.exists(path) || fs.isDir(path)) throw new LuaError(tr("Datei nicht gefunden: ") + path);
                    String text = fs.read(path);
                    if (text.length() > ModNetwork.MAX_FILE) throw new LuaError(tr("Datei ist zu groß für den Editor"));
                    reply(player, p, path, true, text, List.of());
                }
                case FsRequestPayload.WRITE -> {
                    fs.write(path, p.arg(), false);
                    c.queueEvent("file_saved", path);
                    de.marcel1853.crazypc.core.init.ModTriggers.saved(player, path, p.arg());
                    reply(player, p, path, true, "", List.of());
                }
                case FsRequestPayload.CREATE -> {
                    create(fs, path);
                    reply(player, p, path, true, "", List.of());
                }
                case FsRequestPayload.MKDIR -> {
                    fs.makeDir(path);
                    reply(player, p, path, true, "", List.of());
                }
                case FsRequestPayload.DELETE -> {
                    if (path.isEmpty() || fs.isReadOnly(path)) throw new LuaError(tr("Kann nicht gelöscht werden"));
                    fs.delete(path);
                    reply(player, p, path, true, "", List.of());
                }
                case FsRequestPayload.MOVE, FsRequestPayload.COPY -> {
                    String to = FileSystem.sanitize(p.arg());
                    if (fs.exists(to)) throw new LuaError(tr("Ziel existiert schon: ") + to);
                    if (p.op() == FsRequestPayload.MOVE) fs.move(path, to);
                    else fs.copy(path, to);
                    reply(player, p, to, true, "", List.of());
                }
                case FsRequestPayload.TRANSFER -> {
                    FileSystem.Transfer t = fs.transfer(path, p.arg());
                    reply(player, p, path, true, t.copied() + "|" + t.skipped(), List.of());
                }
                case FsRequestPayload.NODES -> reply(player, p, path, true, "", NodeScanner.scan(fs));
                case FsRequestPayload.DEVICES -> reply(player, p, path, true, "", devices(c));
                case FsRequestPayload.IMPORT -> download(p, player, c, path);
                case FsRequestPayload.PRINT_PLAN -> {
                    if ((be.installed() & Interfaces.PLANS) == 0) throw new LuaError(tr("Die App ist hier nicht installiert"));
                    PlanUploads.print(player.level().getServer(), player.getUUID(),
                            () -> c.getPeripherals().get(p.path()) instanceof Printer printer ? printer : null, p.arg(), (ok, text) -> reply(player, p, path, ok, text, List.of()));
                }
                default -> reply(player, p, path, false, tr("Unbekannte Operation"), List.of());
            }
        } catch (LuaError e) {
            reply(player, p, path, false, e.getMessage(), List.of());
        } catch (RuntimeException e) {   // sonst flöge der Spieler vom Server
            CrazyPC.LOGGER.error("CrazyPC: Dateizugriff fehlgeschlagen: {}", path, e);
            reply(player, p, path, false, tr("Java-Fehler: ") + e, List.of());
        }
    }

    /** Neue leere Datei. Eine vorhandene bleibt, wie sie ist: Der vorgeschlagene Name ist immer derselbe. */
    public static void create(FileSystem fs, String path) {
        if (fs.exists(path)) throw new LuaError(tr("Gibt es schon: ") + "/" + path);
        fs.write(path, "", false);
    }

    /** Lädt im Hintergrund; gespeichert wird erst wieder auf dem Server-Thread. */
    private static void download(FsRequestPayload p, ServerPlayer player, Computer c, String dir) {
        WebAccess.Source src = WebAccess.resolve(p.arg());
        WebAccess.check(src.uri());
        String target = FileSystem.combine(dir, src.name());
        if (c.fileSystem().exists(target)) throw new LuaError(tr("Gibt es schon: ") + "/" + target);
        WebAccess.download(src, (text, error) -> {
            java.util.function.Supplier<String> lang = de.marcel1853.crazypc.Lang.current();
            player.level().getServer().execute(() -> de.marcel1853.crazypc.Lang.with(lang, () -> {
                String problem = error;
                try {
                    FileSystem fs = c.fileSystem();
                    if (problem == null && (!c.isOn() || fs == null)) problem = tr("Der Computer ist aus.");
                    if (problem == null && fs.exists(target)) problem = tr("Gibt es schon: ") + "/" + target;
                    if (problem == null) {
                        c.trust.operated(player);
                        fs.write(target, text, false);
                    }
                } catch (LuaError e) {
                    problem = e.getMessage();
                }
                reply(player, p, target, problem == null, problem == null ? "" : problem, List.of());
            }));
        });
    }

    /** Angeschlossene Geräte, nach Namen sortiert (höchstens 200). */
    public static List<String> devices(Computer c) {
        List<String> out = new ArrayList<>();
        c.getPeripherals().forEach((name, p) -> out.add(name + "|" + p.getPeripheralType()));
        out.sort(null);
        return out.size() > 200 ? List.copyOf(out.subList(0, 200)) : out;
    }

    private static List<String> list(FileSystem fs, String path) {
        if (!fs.isDir(path)) throw new LuaError(tr("Kein Ordner: ") + path);
        List<String> out = new ArrayList<>();
        for (String name : fs.list(path)) {
            String full = FileSystem.combine(path, name);
            String ro = fs.isReadOnly(full) ? "r" : "";
            if (fs.isDir(full)) out.add(ro + "d:" + name);
            else out.add(ro + "f:" + name + ":" + fs.size(full));
            if (out.size() >= 1000) break;
        }
        return out;
    }

    private static void reply(ServerPlayer player, FsRequestPayload p, String path, boolean ok, String text, List<String> entries) {
        // Zu lange Texte lassen sich nicht senden: Der Spieler würde vom Server getrennt
        List<String> all = entries.stream().limit(1024).map(e -> cut(e, 512)).toList();
        PacketDistributor.sendToPlayer(player, new FsResponsePayload(p.pos(), p.slot(), p.req(), p.op(), cut(path, 256), ok,
                cut(text == null ? "" : text, ModNetwork.MAX_FILE), all));
    }

    private static String cut(String s, int max) {
        return s.length() > max ? s.substring(0, max) : s;
    }
}
