package de.marcel1853.crazypc.client.plan;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.client.FlatButton;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.plan.PlanInfo;
import de.marcel1853.crazypc.plan.PlanMaterials;
import de.marcel1853.crazypc.plan.PlanView;
import net.minecraft.client.Minecraft;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import de.marcel1853.crazypc.port.KeyEvent;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Fenster des Bauplans: Was braucht das Bauwerk noch, was hat der Spieler dabei, was fehlt? */
public class PlanScreen extends de.marcel1853.crazypc.port.PortScreen {
    private static final int W = 290, H = 208, TOP = 62, ROW = 18, FOOT = 28, HAVE = 150, REST = 100, LACK = 54;

    /** need = noch zu bauen, have = im Inventar. */
    private record Row(ItemStack item, int need, int have) {
        int lack() {
            return Math.max(0, need - have);
        }
    }

    private final InteractionHand hand;
    private final FlatButton rotate = new FlatButton(tr("Drehen"), Theme.ACCENT, false, () -> PlanHologram.rotate(player(), hand()));
    private final FlatButton release = new FlatButton(tr("Lösen"), Theme.WARN, false, () -> PlanHologram.release(player(), hand()));
    private List<Row> rows = List.of();
    private int[] last = {};
    private int scroll, blocks, left, creative, ticks;

    private PlanScreen(InteractionHand hand) {
        super(Component.translatable("item.crazypc.building_plan"));
        this.hand = hand;
    }

    static void open(InteractionHand hand) {
        Minecraft.getInstance().setScreen(new PlanScreen(hand));
    }

    private LocalPlayer player() {
        return minecraft.player;
    }

    private InteractionHand hand() {
        return hand;
    }

    @Override
    public void tick() {
        if (ticks++ % 5 == 0) count();
    }

    /** Solange noch gezählt wird, bleibt die letzte Zählung stehen; ohne Platz in der Welt zählt das ganze Bauwerk. */
    private void count() {
        PlanView v = PlanHologram.view();
        if (v == null || player() == null) return;
        int[] open = PlanHologram.open();
        boolean placed = player().getItemInHand(hand).has(ModComponents.PLAN_PLACE.get());
        if (placed && open == null && last.length == v.kinds()) open = last;
        last = open == null ? new int[0] : open;
        Map<Item, Integer> need = new LinkedHashMap<>(), all = new HashMap<>(), have = new HashMap<>();
        left = creative = 0;
        for (var e : PlanMaterials.of(v.plan).entrySet()) all.put(e.getKey(), e.getValue());
        if (open == null) {
            need.putAll(all);
            left = v.plan.blocks();
        } else {
            for (Item i : all.keySet()) need.put(i, 0);
            for (int k = 1; k < open.length; k++) {
                int n = open[k];
                left += n;
                if (n > 0) PlanMaterials.of(v.state(k)).forEach((i, per) -> need.merge(i, per * n, Integer::sum));
            }
        }
        for (var e : v.plan.count().entrySet()) if (PlanMaterials.creativeOnly(e.getKey())) creative += e.getValue();
        blocks = v.plan.blocks();
        var inv = player().getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) have.merge(inv.getItem(i).getItem(), inv.getItem(i).getCount(), Integer::sum);
        List<Row> out = new ArrayList<>();
        need.forEach((i, n) -> out.add(new Row(new ItemStack(i), n, have.getOrDefault(i, 0))));
        out.sort(Comparator.comparingInt(Row::lack).thenComparingInt(Row::need).reversed().thenComparing(r -> r.item.getHoverName().getString()));
        rows = out;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        super.extractRenderState(g, mx, my, a);
        ItemStack s = player() == null ? ItemStack.EMPTY : player().getItemInHand(hand);
        PlanInfo info = s.get(ModComponents.PLAN.get());
        if (info == null) {
            onClose();
            return;
        }
        if (rows.isEmpty()) count();
        boolean placed = s.has(ModComponents.PLAN_PLACE.get());
        int x = left(), y = top();
        Theme.window(g, x, y, W, H);
        g.text(font, font.plainSubstrByWidth(s.getHoverName().getString(), W - 20), x + 10, y + 9, Theme.TEXT, false);
        int done = Math.max(0, blocks - left);
        g.text(font, info.size() + "   " + (placed ? number(done) + tr(" von ") + number(blocks) + tr(" Blöcken fertig") : number(blocks) + tr(" Blöcke")), x + 10, y + 22, Theme.MUTED, false);
        if (placed) Theme.bar(g, x + 10, y + 34, W - 20, 3, blocks == 0 ? 0 : done / (double) blocks, done == blocks ? Theme.OK : Theme.ACCENT);
        g.text(font, tr("Material"), x + 10, y + 46, Theme.MUTED, false);
        right(g, tr("Gebraucht"), x + W - HAVE + 32, y + 46, Theme.MUTED);
        right(g, tr("Da"), x + W - REST + 32, y + 46, Theme.MUTED);
        right(g, tr("Fehlt"), x + W - 14, y + 46, Theme.MUTED);
        g.fill(x + 8, y + TOP - 4, x + W - 8, y + TOP - 3, Theme.BORDER);
        ItemStack hover = drawRows(g, x, y, mx, my);
        g.fill(x + 8, y + H - FOOT, x + W - 8, y + H - FOOT + 1, Theme.BORDER);
        int bw = FlatButton.widthFor(font, rotate.label), lw = FlatButton.widthFor(font, release.label);
        release.visible = placed;
        rotate.at(x + W - 10 - bw, y + H - 21, bw, 15).draw(g, font, mx, my);
        release.at(rotate.x - lw - 4, y + H - 21, lw, 15);
        if (placed) release.draw(g, font, mx, my);
        String note = !placed ? tr("Noch nicht festgesetzt") : PlanHologram.unloaded() > 0 ? tr("Ein Teil ist zu weit weg")
                : creative > 0 ? number(creative) + tr(" nur im Kreativmodus") : left == 0 && blocks > 0 ? tr("Fertig gebaut!") : "";
        g.text(font, font.plainSubstrByWidth(note, W - 34 - bw - lw), x + 10, y + H - 17, left == 0 ? Theme.OK : Theme.WARN, false);
        if (!hover.isEmpty()) g.setTooltipForNextFrame(font, hover.getHoverName(), mx, my);
    }

    private ItemStack drawRows(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        int top = y + TOP, bottom = y + H - FOOT - 1;
        ItemStack hover = ItemStack.EMPTY;
        scroll = Math.clamp(scroll, 0, Math.max(0, rows.size() * ROW - (bottom - top)));
        g.enableScissor(x + 4, top, x + W - 4, bottom);
        for (int i = 0; i < rows.size(); i++) {
            int ry = top + i * ROW - scroll;
            if (ry + ROW < top || ry > bottom) continue;
            Row r = rows.get(i);
            boolean over = my >= top && my < bottom && mx >= x + 6 && mx < x + W - 6 && my >= ry && my < ry + ROW;
            if (over) {
                Theme.round(g, x + 6, ry, W - 12, ROW, 3, Theme.PANEL_LIGHT);
                hover = r.item;
            }
            g.item(r.item, x + 10, ry + 1);
            int color = r.need == 0 ? Theme.MUTED : Theme.TEXT;
            g.text(font, font.plainSubstrByWidth(r.item.getHoverName().getString(), W - HAVE - 46), x + 30, ry + 5, color, false);
            right(g, number(r.need), x + W - HAVE + 32, ry + 5, color);
            right(g, number(r.have), x + W - REST + 32, ry + 5, color);
            right(g, r.lack() == 0 ? "✔" : number(r.lack()), x + W - 14, ry + 5, r.lack() == 0 ? Theme.OK : Theme.BAD);
        }
        g.disableScissor();
        return hover;
    }

    private void right(GuiGraphicsExtractor g, String text, int x, int y, int color) {
        g.text(font, text, x - font.width(text), y, color, false);
    }

    private static String number(int n) {
        return String.format(Lang.locale(), "%,d", n);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        return rotate.click(e.x(), e.y()) || release.click(e.x(), e.y()) || super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll -= (int) (dy * ROW);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (minecraft.options.keyInventory.matches(e.key(), 0)) {
            onClose();
            return true;
        }
        return super.keyPressed(e);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
