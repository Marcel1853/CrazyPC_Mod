package de.marcel1853.crazypc.client.wiki;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

import java.net.URI;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

/**
 * Das Wiki als Bedienfläche im Stil von CrazyOS: links {@link WikiSidebar}, rechts Kopfzeile und Seite mit Links,
 * Karten und Item-Bildern, weicher Bildlauf. Wird vom Handbuch ({@link WikiScreen}) und von der CrazyOS-App genutzt.
 */
public class WikiView {
    private static final int PAD = 12, HEADER = 20, MAX_TEXT = 420;
    /** Zuletzt gelesene Seite – Handbuch und App öffnen wieder dort. */
    private static String lastPage = "start";

    private final Font font = Minecraft.getInstance().font;
    private final WikiSidebar sidebar = new WikiSidebar(font);
    private final Deque<String> history = new ArrayDeque<>();
    private String current = lastPage;
    private int x, y, w, h;
    private int scroll;
    private float shownScroll;
    private WikiLayout.Result layout;
    private String layoutKey = "";
    private int originX, originY;
    private String hoverText;
    /** Zuletzt kopierter Codeblock und bis wann der Knopf „Kopiert“ zeigt. */
    private WikiLayout.Copy copied;
    private long copiedUntil;

    private final Consumer<URI> openWeb;

    /** openWeb fragt nach und öffnet dann eine Internetseite. */
    public WikiView(Consumer<URI> openWeb) {
        this.openWeb = openWeb;
    }

    public void layout(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    /** Text für einen Tooltip (Item unter der Maus) oder null. */
    public String hoverText() {
        return hoverText;
    }

    public void open(String id) {
        if (id != null && id.startsWith(WikiParts.HOLOGRAM)) {
            de.marcel1853.crazypc.client.Hologram.command(id.substring(WikiParts.HOLOGRAM.length()));
            return;
        }
        if (id != null && id.startsWith("https://")) {
            openWeb.accept(URI.create(id));
            return;
        }
        if (id == null || id.isEmpty() || !WikiPages.all().containsKey(id) || id.equals(current)) return;
        history.push(current);
        show(id);
    }

    private void back() {
        if (!history.isEmpty()) show(history.pop());
    }

    private void show(String id) {
        current = lastPage = id;
        scroll = 0;
        shownScroll = 0;
    }

    private WikiPages.Page page() {
        var all = WikiPages.all();
        WikiPages.Page p = all.get(current);
        if (p == null && !all.isEmpty()) p = all.values().iterator().next();
        return p;
    }

    private int pageLeft() {
        return x + WikiSidebar.WIDTH;
    }

    private int textWidth() {
        return Math.min(MAX_TEXT, w - WikiSidebar.WIDTH - PAD * 2 - 4);
    }

    // ---------------- Zeichnen ----------------

    public void render(GuiGraphicsExtractor g, int mx, int my) {
        hoverText = null;
        g.fill(x, y, x + w, y + h, Theme.SCREEN);
        sidebar.render(g, x, y, h, current, mx, my);
        hoverText = sidebar.hoverText;
        WikiPages.Page page = page();
        if (page == null) {
            g.text(font, WikiPages.tr("wiki.crazypc.no_pages"), pageLeft() + PAD, y + PAD, Theme.MUTED, false);
            return;
        }
        renderHeader(g, page, mx, my);
        renderPage(g, page, mx, my);
    }

    /** Kopfzeile: Zurück-Knopf und Pfad „Kategorie › Seite“. */
    private void renderHeader(GuiGraphicsExtractor g, WikiPages.Page page, int mx, int my) {
        int left = pageLeft();
        g.fill(left, y, x + w, y + HEADER, Theme.PANEL);
        g.fill(left, y + HEADER - 1, x + w, y + HEADER, Theme.BORDER);
        int hx = left + 6;
        if (!history.isEmpty()) {
            boolean hov = inBack(mx, my);
            Theme.card(g, hx, y + 4, 48, 12, 3, hov ? Theme.PANEL_LIGHT : Theme.SLOT, hov ? Theme.ACCENT : Theme.BORDER);
            g.text(font, WikiPages.tr("wiki.crazypc.back"), hx + 6, y + 6, Theme.TEXT, false);
            hx += 56;
        }
        int color = WikiPages.categoryColor(page.category());
        Theme.round(g, hx, y + 8, 4, 4, 2, color);
        hx += 8;
        g.text(font, page.category(), hx, y + 6, Theme.MUTED, false);
        hx += font.width(page.category()) + 5;
        g.text(font, "›", hx, y + 6, Theme.alpha(Theme.MUTED, 0x99), false);
        hx += 9;
        g.text(font, font.plainSubstrByWidth(page.title(), x + w - hx - 6), hx, y + 6, Theme.TEXT, false);
    }

    private boolean inBack(double mx, double my) {
        int hx = pageLeft() + 6;
        return !history.isEmpty() && mx >= hx && mx < hx + 48 && my >= y + 4 && my < y + 16;
    }

    private void renderPage(GuiGraphicsExtractor g, WikiPages.Page page, int mx, int my) {
        int tw = textWidth();
        String key = page.id() + "@" + tw + "@" + System.identityHashCode(page); // neu nach WikiPages.reload()
        if (layout == null || !key.equals(layoutKey)) {
            layout = WikiLayout.layout(font, page, tw);
            layoutKey = key;
        }
        int top = y + HEADER, bottom = y + h, view = bottom - top, total = layout.height() + PAD * 2;
        scroll = Math.max(0, Math.min(scroll, total - view));
        shownScroll += (scroll - shownScroll) * 0.35f;
        if (Math.abs(scroll - shownScroll) < 0.5f) shownScroll = scroll;
        // Inhalt mittig, wenn die Fläche breiter als die Lesebreite ist
        originX = pageLeft() + Math.max(PAD, (x + w - pageLeft() - tw) / 2);
        originY = top + PAD - Math.round(shownScroll);
        boolean inPage = mx >= pageLeft() && mx < x + w && my >= top && my < bottom;
        g.enableScissor(pageLeft(), top, x + w, bottom);
        for (WikiLayout.Op op : layout.ops()) draw(g, op, inPage, mx, my);
        g.disableScissor();
        if (total > view) {
            int bh = Math.max(18, view * view / total);
            int by = top + (int) ((view - bh) * shownScroll / Math.max(1, total - view));
            Theme.round(g, x + w - 5, by + 2, 3, bh - 4, 1, Theme.alpha(Theme.MUTED, 0x66));
        }
    }

    private void draw(GuiGraphicsExtractor g, WikiLayout.Op op, boolean inPage, int mx, int my) {
        int ox = originX, oy = originY;
        switch (op) {
            case WikiLayout.Fill f -> g.fill(ox + f.x0(), oy + f.y0(), ox + f.x1(), oy + f.y1(), f.color());
            case WikiLayout.Card c -> Theme.card(g, ox + c.x(), oy + c.y(), c.w(), c.h(), c.r(), c.fill(), c.border());
            case WikiLayout.Area a -> {
                if (inPage && mx >= ox + a.x0() && mx < ox + a.x1() && my >= oy + a.y0() && my < oy + a.y1()) {
                    Theme.round(g, ox + a.x0() + 1, oy + a.y0() + 1, a.x1() - a.x0() - 2, a.y1() - a.y0() - 2, 4, 0x12FFFFFF);
                }
            }
            case WikiLayout.Copy c -> {
                boolean done = c == copied && System.currentTimeMillis() < copiedUntil, hov = inPage && overCopy(c, mx, my);
                String label = copyLabel(c);
                int bw = font.width(label) + 8, bx = ox + c.right() - bw;
                Theme.card(g, bx, oy + c.y(), bw, 11, 3, hov ? Theme.PANEL_LIGHT : Theme.SLOT, done ? Theme.OK : hov ? Theme.ACCENT : Theme.BORDER);
                g.text(font, label, bx + 4, oy + c.y() + 2, done ? Theme.OK : hov ? Theme.TEXT : Theme.MUTED, false);
            }
            case WikiLayout.Text t -> {
                boolean hov = t.link() != null && inPage && overText(t, mx, my);
                if (hov && t.link().startsWith("https://")) hoverText = t.link();
                int color = hov ? Theme.TEXT : t.color();
                if (t.scale() == 1f) {
                    g.text(font, t.text(), ox + t.x(), oy + t.y(), color, false);
                } else {
                    g.pose().pushMatrix();
                    g.pose().translate(ox + t.x(), oy + t.y());
                    g.pose().scale(t.scale(), t.scale());
                    g.text(font, t.text(), 0, 0, color, false);
                    g.pose().popMatrix();
                }
            }
            case WikiLayout.Item it -> {
                g.item(it.stack(), ox + it.x(), oy + it.y());
                if (it.tip() && inPage && mx >= ox + it.x() && mx < ox + it.x() + 16 && my >= oy + it.y() && my < oy + it.y() + 16) {
                    hoverText = it.stack().getHoverName().getString();
                }
            }
        }
    }

    private String copyLabel(WikiLayout.Copy c) {
        return WikiPages.tr(c == copied && System.currentTimeMillis() < copiedUntil ? "wiki.crazypc.copied" : "wiki.crazypc.copy");
    }

    private boolean overCopy(WikiLayout.Copy c, double mx, double my) {
        int right = originX + c.right();
        return mx >= right - font.width(copyLabel(c)) - 8 && mx < right && my >= originY + c.y() && my < originY + c.y() + 11;
    }

    private boolean overText(WikiLayout.Text t, double mx, double my) {
        return mx >= originX + t.x() && mx < originX + t.x() + t.w() && my >= originY + t.y() - 1 && my < originY + t.y() + 9;
    }

    // ---------------- Eingabe ----------------

    public boolean mouseClicked(double mx, double my, int button) {
        String side = sidebar.click(mx, my);
        if (mx < x || mx >= x + w || my < y || my >= y + h) return false;
        if (button == InputConstants.MOUSE_BUTTON_4 || button == 3) {
            back();
            return true;
        }
        if (side != null) {
            open(side);
            return true;
        }
        if (inBack(mx, my)) {
            back();
            return true;
        }
        if (layout == null || my < y + HEADER) return true;
        for (WikiLayout.Op op : layout.ops()) {
            if (op instanceof WikiLayout.Copy c && overCopy(c, mx, my)) {
                Minecraft.getInstance().keyboardHandler.setClipboard(c.code());
                copied = c;
                copiedUntil = System.currentTimeMillis() + 1500;
                return true;
            }
            if (op instanceof WikiLayout.Text t && t.link() != null && overText(t, mx, my)) {
                open(t.link());
                return true;
            }
            if (op instanceof WikiLayout.Area a && mx >= originX + a.x0() && mx < originX + a.x1()
                    && my >= originY + a.y0() && my < originY + a.y1()) {
                open(a.link());
                return true;
            }
        }
        return true;
    }

    public boolean mouseScrolled(double mx, double my, double amount) {
        if (mx < x || mx >= x + w || my < y || my >= y + h) return false;
        if (!sidebar.scroll(mx, amount)) scroll = Math.max(0, scroll - (int) (amount * 30));
        return true;
    }

    /** Tasten; liefert false für Esc, wenn nichts mehr zurückzunehmen ist (der Gastgeber darf dann schließen). */
    public boolean keyPressed(KeyEvent e) {
        int key = e.key();
        if (key == InputConstants.KEY_ESCAPE) return sidebar.escape();
        if (e.hasControlDown() && key == InputConstants.KEY_F) {
            sidebar.focus();
            return true;
        }
        if (sidebar.focused()) {
            String hit = sidebar.key(e);
            if (hit != null) open(hit);
            return true;
        }
        int page = h - HEADER - 30;
        switch (key) {
            case InputConstants.KEY_BACKSPACE, InputConstants.KEY_LEFT -> back();
            case InputConstants.KEY_UP -> scroll = Math.max(0, scroll - 22);
            case InputConstants.KEY_DOWN -> scroll += 22;
            case InputConstants.KEY_PAGEUP -> scroll = Math.max(0, scroll - page);
            case InputConstants.KEY_PAGEDOWN, InputConstants.KEY_SPACE -> scroll += page;
            case InputConstants.KEY_HOME -> scroll = 0;
            case InputConstants.KEY_END -> scroll = Integer.MAX_VALUE / 2;
            case InputConstants.KEY_RIGHT -> {
                WikiPages.Page next = WikiPages.neighbour(current, 1);
                if (next != null) open(next.id());
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    public boolean charTyped(CharacterEvent e) {
        return sidebar.type(e);
    }
}
