package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.LuaCompiler;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.network.FsRequestPayload;

import java.util.ArrayList;
import java.util.List;

/** Dateien des Blueprint-Editors: neu, öffnen, speichern (.bp + erzeugtes .lua), ausführen. */
final class BlueprintFiles {
    private final BlueprintApp app;
    private final DesktopScreen os;

    BlueprintFiles(BlueprintApp app) {
        this.app = app;
        this.os = app.os;
    }

    void newGraph() {
        app.graph = new Graph();
        Node start = app.graph.add(app.lib.get("ev_start"), 0, 0);
        Node print = app.graph.add(app.lib.get("ac_print"), 176, 0);
        BlueprintEdits.translateDefaults(print);
        app.graph.connect(start, "then", print, "in");
        app.path = null;
        app.modified = false;
        app.undo.clear();
        app.redo.clear();
        app.canvas.selected = null;
        app.canvas.offX = 60;
        app.canvas.offY = 60;
        app.canvas.zoomIndex = BlueprintCanvas.DEFAULT_ZOOM;
        app.dirty = true;
    }

    void newBlueprint() {
        if (app.modified) os.confirm(tr("Ungespeicherte Änderungen"), tr("Verwerfen und neu anfangen?"), tr("Verwerfen"), this::newGraph);
        else newGraph();
    }

    void openMenu() {
        os.request(FsRequestPayload.LIST, "", "", r -> {
            if (!r.ok()) {
                os.toast(r.text(), Theme.BAD);
                return;
            }
            List<PopupList.Item> items = new ArrayList<>();
            for (String e : r.entries()) {
                String t = e.startsWith("r") ? e.substring(1) : e;
                if (!t.startsWith("f:")) continue;
                String name = t.substring(2, t.lastIndexOf(':'));
                if (name.endsWith(".bp")) items.add(PopupList.Item.of(name, Icons.fileColor(name), () -> askOpen(name)));
            }
            if (items.isEmpty()) os.toast(tr("Noch keine Blueprints gespeichert"), Theme.MUTED);
            else app.popup = new PopupList(tr("Blueprint öffnen"), items, false).place(app.font(), app.open.x, app.open.y + 16, app.x, app.y, app.w, app.h);
        });
    }

    private void askOpen(String p) {
        if (app.modified) os.confirm(tr("Ungespeicherte Änderungen"), tr("Verwerfen und ") + p + tr(" öffnen?"), tr("Öffnen"), () -> open(p));
        else open(p);
    }

    /** Öffnet eine .bp-Datei (auch aus Dateien/Explorer). */
    void open(String p) {
        os.request(FsRequestPayload.READ, p, "", r -> {
            if (!r.ok()) {
                os.toast(tr("Konnte ") + p + tr(" nicht öffnen"), Theme.BAD);
                return;
            }
            app.graph = Graph.load(r.text(), app.lib);
            app.path = p;
            app.modified = false;
            app.undo.clear();
            app.redo.clear();
            app.canvas.selected = null;
            app.dirty = true;
            refreshNodes();
            app.fitPending = true;
        });
    }

    /** Eigene Bausteine (--@node in Lua-Dateien) vom Computer holen. */
    void refreshNodes() {
        os.request(FsRequestPayload.NODES, "", "", r -> {
            if (!r.ok()) return;
            app.lib.setCustom(r.entries(), app.module());
            if (app.graph != null) app.lib.resolve(app.graph);
            app.dirty = true;
        });
    }

    void save(Runnable then) {
        if (app.path == null) {
            askName(tr("Blueprint speichern als"), tr("programm"), then);
            return;
        }
        String bpPath = app.path, luaFile = app.luaPath();
        LuaCompiler.Result res = LuaCompiler.compile(app.graph, app.module());
        os.request(FsRequestPayload.WRITE, bpPath, app.graph.save(), r1 -> {
            if (!r1.ok()) {
                os.toast(tr("Speichern fehlgeschlagen: ") + r1.text(), Theme.BAD);
                return;
            }
            os.request(FsRequestPayload.WRITE, luaFile, res.lua(), r2 -> {
                if (!r2.ok()) {
                    os.toast(tr("Lua-Datei: ") + r2.text(), Theme.BAD);
                    return;
                }
                if (bpPath.equals(app.path)) app.modified = false;
                os.cache.refresh(FsCache.parent(bpPath));
                os.toast(tr("Gespeichert · ") + FsCache.name(luaFile) + tr(" erzeugt"), Theme.OK);
                refreshNodes();
                if (then != null) then.run();
            });
        });
    }

    void saveAs() {
        askName(tr("Blueprint speichern unter"), app.path == null ? tr("programm") : app.module(), null);
    }

    /** Fragt nach einem Namen; gibt es name.bp oder name.lua schon, wird vor dem Überschreiben nachgefragt. */
    private void askName(String title, String suggestion, Runnable then) {
        os.prompt(title, suggestion, n -> {
            String base = n.replaceFirst("\\.(bp|lua)$", "");
            String target = base + ".bp";
            if (target.equals(app.path)) {
                save(then);
                return;
            }
            os.request(FsRequestPayload.LIST, FsCache.parent(target), "", r -> {
                boolean exists = false;
                String bp = FsCache.name(target), lua = FsCache.name(base + ".lua");
                for (String e : r.entries()) {
                    String t = e.startsWith("r") ? e.substring(1) : e;
                    if (t.startsWith("f:" + bp + ":") || t.startsWith("f:" + lua + ":")) exists = true;
                }
                Runnable doSave = () -> {
                    app.path = target;
                    save(then);
                };
                if (exists) os.confirm(tr("Datei existiert schon"), base + tr(" überschreiben?"), tr("Überschreiben"), doSave);
                else doSave.run();
            });
        });
    }

    void runProgram() {
        save(() -> os.runFile(app.luaPath()));
    }

    void showLua() {
        save(() -> os.openFile(app.luaPath()));
    }
}
