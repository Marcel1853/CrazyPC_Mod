package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.client.FlatButton;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.client.plan.PlanFolder;
import de.marcel1853.crazypc.client.plan.PlanSender;
import de.marcel1853.crazypc.computer.Interfaces;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.network.FsRequestPayload;
import de.marcel1853.crazypc.plan.BuildPlan;
import de.marcel1853.crazypc.plan.PlanException;
import de.marcel1853.crazypc.plan.PlanMaterials;
import de.marcel1853.crazypc.plan.PlanReader;
import de.marcel1853.crazypc.plan.PlanUploads;
import de.marcel1853.crazypc.plan.PlanWriter;
import net.minecraft.client.Minecraft;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

/** CrazyOS-App „Baupläne“: Bauwerke vom eigenen PC ansehen und mit einem angeschlossenen Drucker ausdrucken. */
final class PlansApp extends OsApp {
    private static final int BAR = 24, ROW = 14, ITEM = 18;

    /** Ein gelesenes Bauwerk, fertig zum Drucken – oder der Grund, warum es nicht geht. */
    private record Loaded(@Nullable BuildPlan plan, List<ItemStack> items, int impossible, int creative, byte @Nullable [] data, @Nullable String error) {
        static Loaded read(PlanFolder.Entry e) {
            try {
                if (e.size() > PlanReader.MAX_FILE) throw new PlanException("Die Datei ist zu groß");
                BuildPlan plan = PlanReader.read(Files.readAllBytes(e.path()));
                byte[] data = PlanWriter.write(plan);
                if (data.length > PlanUploads.MAX_BYTES) throw new PlanException("Das Bauwerk ist zu groß");
                List<ItemStack> items = PlanMaterials.of(plan).entrySet().stream().map(m -> new ItemStack(m.getKey(), m.getValue())).toList();
                return new Loaded(plan, items, sum(plan, s -> !PlanMaterials.possible(s)), sum(plan, PlanMaterials::creativeOnly), data, null);
            } catch (PlanException x) {
                return new Loaded(null, List.of(), 0, 0, null, x.getMessage());
            } catch (IOException | RuntimeException x) {
                CrazyPC.LOGGER.warn("Bauwerk {} ist nicht lesbar", e.file(), x);
                return new Loaded(null, List.of(), 0, 0, null, "Die Datei ist beschädigt");
            }
        }

        private static int sum(BuildPlan plan, Predicate<BlockState> which) {
            return plan.count().entrySet().stream().filter(e -> which.test(e.getKey())).mapToInt(Map.Entry::getValue).sum();
        }
    }

    private final FlatButton folder = new FlatButton(tr("Ordner öffnen"), Theme.ACCENT, false, this::openFolder);
    private final FlatButton reload = new FlatButton(tr("Neu laden"), Theme.ACCENT, false, this::reload);
    private final FlatButton print = new FlatButton(tr("Drucken"), Theme.ACCENT, true, this::print);
    private final FlatButton choose = new FlatButton("", Theme.ACCENT, false, this::nextPrinter);
    private final PlanSender sender = new PlanSender();
    private List<PlanFolder.Entry> files = List.of();
    private PlanFolder.@Nullable Entry selected;
    private @Nullable Loaded loaded;
    private List<String> printers = List.of();
    private int scroll, itemScroll, printer, wait;
    private boolean seen, waiting;

    PlansApp(DesktopScreen os) {
        super(os);
    }

    @Override
    public String title() {
        return tr("Baupläne");
    }

    @Override
    int color() {
        return 0xFF5B9BFF;
    }

    @Override
    int minW() {
        return 380;
    }

    @Override
    int minH() {
        return 200;
    }

    /** Grundriss eines Hauses mit Tür. */
    @Override
    public void drawIcon(GuiGraphicsExtractor g, int cx, int cy, int c) {
        g.fill(cx + 1, cy + 1, cx + 13, cy + 2, c);
        g.fill(cx + 1, cy + 1, cx + 2, cy + 13, c);
        g.fill(cx + 12, cy + 1, cx + 13, cy + 13, c);
        g.fill(cx + 1, cy + 12, cx + 5, cy + 13, c);
        g.fill(cx + 9, cy + 12, cx + 13, cy + 13, c);
        g.fill(cx + 7, cy + 2, cx + 8, cy + 7, c);
        g.fill(cx + 4, cy + 7, cx + 8, cy + 8, c);
    }

    @Override
    public void onShow() {
        reload();
        wait = 0;
    }

    private void reload() {
        files = PlanFolder.list();
        if (selected != null && !files.contains(selected)) select(null);
    }

    private void nextPrinter() {
        printer++;
    }

    private void openFolder() {
        try {
            net.minecraft.Util.getPlatform().openPath(PlanFolder.dir());
        } catch (IOException e) {
            os.toast(tr("Der Ordner lässt sich nicht öffnen"), Theme.BAD);
        }
    }

    /** Liest im Hintergrund, große Bauwerke hielten sonst das Bild an. */
    private void select(PlanFolder.@Nullable Entry e) {
        selected = e;
        loaded = null;
        itemScroll = 0;
        if (e == null) return;
        CompletableFuture.supplyAsync(() -> Loaded.read(e), Util.backgroundExecutor()).thenAcceptAsync(l -> {
            if (selected == e) loaded = l;
        }, Minecraft.getInstance());
    }

    private void print() {
        PlanFolder.Entry e = selected;
        if (e == null || loaded == null || loaded.data == null || printers.isEmpty() || waiting) return;
        String to = printers.get(printer % printers.size());
        waiting = true;
        sender.start(loaded.data, () -> os.request(FsRequestPayload.PRINT_PLAN, to, e.title(), r -> {
            waiting = false;
            if (!r.ok()) os.toast(r.text(), Theme.BAD);
            else if (r.text().equals("no_paper")) os.toast(tr("Wartet im Drucker: Blaupausenpapier fehlt"), Theme.WARN);
            else if (r.text().equals("no_white")) os.toast(tr("Im Drucker wartet zuerst eine Seite auf weißes Papier"), Theme.WARN);
            else if (r.text().equals("no_ink")) os.toast(tr("Wartet im Drucker: Baupläne brauchen alle Farben"), Theme.WARN);
            else if (r.text().equals("full")) os.toast(tr("Wartet im Drucker: Ausgabe voll"), Theme.WARN);
            else os.toast(tr("Der Bauplan wird gedruckt"), Theme.OK);
        }));
    }

    @Override
    public void tick() {
        sender.tick();
        if (wait > 0) wait--;
        if (!seen || wait > 0 || locked()) return;   // nur fragen, solange die App zu sehen ist
        seen = false;
        wait = 40;
        os.request(FsRequestPayload.DEVICES, "", "", r -> printers = r.entries().stream().filter(s -> s.endsWith("|printer")).map(s -> s.substring(0, s.lastIndexOf('|'))).toList());
    }

    // ---------------- Zeichnen ----------------

    private int listW() {
        return Math.max(130, w * 2 / 5);
    }

    @Override
    public void render(GuiGraphicsExtractor g, int mx, int my) {
        seen = true;
        g.fill(x, y, x + w - 1, y + h - 1, CodeView.BG);
        g.fill(x, y, x + w - 1, y + BAR, Theme.PANEL);
        g.fill(x, y + BAR - 1, x + w - 1, y + BAR, Theme.BORDER);
        g.text(font(), tr("Baupläne"), x + 10, y + 8, Theme.TEXT, false);
        int fw = FlatButton.widthFor(font(), folder.label), rw = FlatButton.widthFor(font(), reload.label);
        folder.visible = reload.visible = !locked();
        folder.at(x + w - fw - 8, y + 5, fw, 14).draw(g, font(), mx, my);
        reload.at(folder.x - rw - 4, y + 5, rw, 14).draw(g, font(), mx, my);
        print.visible = choose.visible = false;
        if (locked()) {
            drawLocked(g);
            return;
        }
        if (files.isEmpty()) {
            g.centeredText(font(), tr("Noch keine Bauwerke"), x + w / 2, y + h / 2 - 16, Theme.TEXT);
            g.centeredText(font(), tr("Leg .litematic, .schem oder .nbt in den Ordner"), x + w / 2, y + h / 2 - 2, Theme.MUTED);
            g.centeredText(font(), PlanFolder.NAME, x + w / 2, y + h / 2 + 10, Theme.ACCENT);
            return;
        }
        drawList(g, mx, my);
        g.fill(x + listW(), y + BAR, x + listW() + 1, y + h - 1, Theme.BORDER);
        drawPlan(g, x + listW() + 10, w - listW() - 20, mx, my);
    }

    /** Ohne den Stick zeigt die App nur, wie man sie bekommt. */
    private boolean locked() {
        return (os.computer.interfaces & Interfaces.PLANS) == 0;
    }

    private void drawLocked(GuiGraphicsExtractor g) {
        ItemStack stick = new ItemStack(ModItems.PLAN_STICK.get());
        int cx = x + w / 2, cy = y + BAR + (h - BAR) / 2;
        g.item(stick, cx - 8, cy - 34);
        g.centeredText(font(), tr("Die App ist hier nicht installiert"), cx, cy - 10, Theme.TEXT);
        g.centeredText(font(), tr("Rechtsklick mit diesem Stick auf den Computer:"), cx, cy + 6, Theme.MUTED);
        g.centeredText(font(), stick.getHoverName().getString(), cx, cy + 18, Theme.ACCENT);
    }

    private void drawList(GuiGraphicsExtractor g, int mx, int my) {
        int top = y + BAR + 2, bottom = y + h - 3, lw = listW();
        scroll = Math.clamp(scroll, 0, Math.max(0, files.size() * ROW - (bottom - top)));
        g.enableScissor(x, top, x + lw, bottom);
        for (int i = 0; i < files.size(); i++) {
            int ry = top + i * ROW - scroll;
            if (ry + ROW < top || ry > bottom) continue;
            PlanFolder.Entry e = files.get(i);
            if (e == selected) Theme.round(g, x + 3, ry, lw - 6, ROW, 3, Theme.alpha(Theme.ACCENT, 0x33));
            else if (in(mx, my, x, Math.max(ry, top), lw, ROW)) Theme.round(g, x + 3, ry, lw - 6, ROW, 3, Theme.PANEL_LIGHT);
            Icons.file(g, x + 8, ry + 2, color());
            g.text(font(), font().plainSubstrByWidth(e.title(), lw - 28), x + 21, ry + 3, Theme.TEXT, false);
        }
        g.disableScissor();
    }

    private void drawPlan(GuiGraphicsExtractor g, int px, int pw, int mx, int my) {
        int top = y + BAR + 8;
        if (selected == null) {
            g.centeredText(font(), tr("Wähl links ein Bauwerk aus"), px + pw / 2, y + h / 2, Theme.MUTED);
            return;
        }
        g.text(font(), font().plainSubstrByWidth(selected.title(), pw), px, top, Theme.TEXT, false);
        if (loaded == null) {
            g.text(font(), tr("Lädt …"), px, top + 14, Theme.MUTED, false);
            return;
        }
        if (loaded.error != null) {
            g.text(font(), tr(loaded.error), px, top + 14, Theme.BAD, false);
            return;
        }
        BuildPlan p = loaded.plan;
        g.text(font(), p.width + " × " + p.height + " × " + p.length + "   " + number(p.blocks()) + tr(" Blöcke"), px, top + 12, Theme.MUTED, false);
        int line = top + 24, unknown = p.unknown.values().stream().mapToInt(i -> i).sum();
        if (unknown > 0) line = note(g, px, line, number(unknown) + tr(" Blöcke gibt es hier nicht"), String.join("\n", p.unknown.keySet().stream().limit(12).toList()), mx, my);
        if (loaded.impossible > 0) line = note(g, px, line, number(loaded.impossible) + tr(" Blöcke kann man nicht bauen"), tr("Zum Beispiel Feuer oder Portale"), mx, my);
        if (loaded.creative > 0) line = note(g, px, line, number(loaded.creative) + tr(" Blöcke gibt es nur im Kreativmodus"), tr("Zum Beispiel Lichtblöcke oder Barrieren"), mx, my);
        drawItems(g, px, line + 4, pw, y + h - 30, mx, my);
        drawPrint(g, px, y + h - 22, pw, mx, my);
    }

    private int note(GuiGraphicsExtractor g, int px, int line, String text, String tip, int mx, int my) {
        g.text(font(), text, px, line, Theme.WARN, false);
        if (in(mx, my, px, line - 1, font().width(text), 11)) os.tooltip(tip, mx, my);
        return line + 12;
    }

    /** Materialliste in Spalten: Bild und Anzahl, der Name steht im Tooltip. */
    private void drawItems(GuiGraphicsExtractor g, int px, int top, int pw, int bottom, int mx, int my) {
        int cell = 58, cols = Math.max(1, pw / cell), rows = (loaded.items.size() + cols - 1) / cols;
        itemScroll = Math.clamp(itemScroll, 0, Math.max(0, rows * ITEM - (bottom - top)));
        g.enableScissor(px, top, px + pw, bottom);
        for (int i = 0; i < loaded.items.size(); i++) {
            int ix = px + i % cols * cell, iy = top + i / cols * ITEM - itemScroll;
            if (iy + ITEM < top || iy > bottom) continue;
            ItemStack s = loaded.items.get(i);
            g.item(s, ix, iy);
            g.text(font(), number(s.getCount()), ix + 19, iy + 5, Theme.TEXT, false);
            if (my >= top && my < bottom && in(mx, my, ix, iy, cell, ITEM)) os.tooltip(s.getHoverName().getString() + "\n" + stacks(s), mx, my);
        }
        g.disableScissor();
    }

    /** „3 Stapel + 12“ ist beim Sammeln handlicher als 204. */
    private static String stacks(ItemStack s) {
        int max = s.getMaxStackSize(), n = s.getCount();
        if (max == 1 || n < max) return number(n);
        return n / max + tr(" Stapel") + (n % max == 0 ? "" : " + " + n % max);
    }

    private static String number(int n) {
        return String.format(Lang.locale(), "%,d", n);
    }

    private void drawPrint(GuiGraphicsExtractor g, int px, int py, int pw, int mx, int my) {
        if (sender.busy() || waiting) {
            g.text(font(), tr("Wird zum Drucker geschickt …"), px, py, Theme.MUTED, false);
            Theme.bar(g, px, py + 11, pw, 3, sender.busy() ? sender.progress() : 1, Theme.ACCENT);
            return;
        }
        if (printers.isEmpty()) {
            g.text(font(), font().plainSubstrByWidth(tr("Kein Drucker angeschlossen"), pw), px, py + 4, Theme.WARN, false);
            return;
        }
        int bw = FlatButton.widthFor(font(), print.label);
        print.visible = true;
        print.at(px + pw - bw, py, bw, 15).draw(g, font(), mx, my);
        if (printers.size() < 2) return;
        choose.label = font().plainSubstrByWidth(tr("Drucker: ") + printers.get(printer % printers.size()), pw - bw - 20);
        choose.visible = true;
        choose.at(px, py, FlatButton.widthFor(font(), choose.label), 15).draw(g, font(), mx, my);
    }

    // ---------------- Eingabe ----------------

    @Override
    public boolean mouseClicked(double mx, double my, int button, boolean doubleClick) {
        if (locked()) return false;
        for (FlatButton b : new FlatButton[]{folder, reload, print, choose}) if (b.click(mx, my)) return true;
        int top = y + BAR + 2, i = (int) ((my - top + scroll) / ROW);
        if (mx < x || mx >= x + listW() || my < top || i >= files.size()) return false;
        if (files.get(i) != selected) select(files.get(i));
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (mx < x + listW()) scroll -= (int) (amount * ROW * 2);
        else itemScroll -= (int) (amount * ITEM);
        return true;
    }
}
