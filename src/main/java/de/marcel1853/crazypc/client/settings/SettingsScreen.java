package de.marcel1853.crazypc.client.settings;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.client.HelpButton;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.config.SoundSettings;
import de.marcel1853.crazypc.network.SettingsPayloads.Set;
import de.marcel1853.crazypc.network.SettingsPayloads.State;
import net.minecraft.client.Minecraft;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import de.marcel1853.crazypc.port.KeyEvent;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import de.marcel1853.crazypc.port.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Einstellungen von CrazyPC: links die Seiten („Für mich“ und „Server“), rechts die Zeilen der gewählten Seite. */
public class SettingsScreen extends de.marcel1853.crazypc.port.PortScreen {
    private static final int NAV = 86, LINE = 17, HEAD = 26, FOOT = 18;

    private static @Nullable State state;
    private static final Map<String, String> VALUES = new HashMap<>();
    private static int page;

    private final @Nullable Screen parent;
    private final HelpButton help = new HelpButton();
    private List<SettingsPages.Page> pages = List.of();
    private @Nullable SettingsRow active;
    private int left, top, w, h, scroll;

    public SettingsScreen(@Nullable Screen parent) {
        super(Component.literal(tr("CrazyPC – Einstellungen")));
        this.parent = parent;
    }

    /** Aus dem Menü (parent) oder mitten im Spiel (null). */
    public static void open(@Nullable Screen parent) {
        Minecraft.getInstance().setScreen(new SettingsScreen(parent));
    }

    /** Knopf in Radio und Box: gleich zur Seite „Ton“. */
    public static void openSound() {
        page = 0;
        open(null);
    }

    public static void receive(State s) {
        state = s;
        VALUES.clear();
        VALUES.putAll(s.values());
    }

    static String value(String key) {
        return VALUES.getOrDefault(key, "");
    }

    /** Dem Server schicken und schon anzeigen; seine Antwort bringt den wirklichen Stand. */
    static void change(String key, String value) {
        VALUES.put(key, value);
        send(key, value);
    }

    private static void send(String key, String value) {
        if (Minecraft.getInstance().getConnection() != null) ClientPacketDistributor.sendToServer(new Set(key, value));
    }

    // ---------------- Aufbau ----------------

    @Override
    protected void init() {
        if (pages.isEmpty()) {
            state = null;
            VALUES.clear();
            pages = SettingsPages.all();
            send("", "");
        }
        page = Math.min(page, pages.size() - 1);
        w = Math.min(350, width - 8);
        h = Math.min(214, height - 8);
        left = (width - w) / 2;
        top = (height - h) / 2;
        for (SettingsPages.Page p : pages) for (SettingsRow r : p.rows()) if (r instanceof SettingsRow.Names n) addWidget(n.field(font));
        showFields();
    }

    /** Nur das Eingabefeld der offenen Seite nimmt Klicks und Tasten an. */
    private void showFields() {
        for (SettingsPages.Page p : pages) for (SettingsRow r : p.rows()) if (r instanceof SettingsRow.Names n && n.input != null) n.input.visible = p == current() && usable();
    }

    private SettingsPages.Page current() {
        return pages.get(page);
    }

    private boolean usable() {
        return !current().server() || state != null && state.mayEdit();
    }

    private List<SettingsRow> rows() {
        if (current().server() && state == null) return List.of();
        return usable() ? current().rows() : current().rows().stream().filter(r -> !(r instanceof SettingsRow.Names)).toList();
    }

    private int rowsX() {
        return left + NAV + 10;
    }

    private int rowsW() {
        return w - NAV - 22;
    }

    private int viewH() {
        return h - HEAD - FOOT;
    }

    private int maxScroll() {
        return Math.max(0, rows().stream().mapToInt(SettingsRow::height).sum() - viewH());
    }

    /** Oberkante des Menüpunkts; über Seite 0 und der ersten Serverseite steht eine Überschrift. */
    private int navY(int i) {
        return top + HEAD + 12 + i * LINE + (pages.get(i).server() ? 16 : 0);
    }

    // ---------------- Zeichnen ----------------

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        super.extractRenderState(g, mx, my, a);
        showFields();
        scroll = Math.clamp(scroll, 0, maxScroll());
        Theme.window(g, left, top, w, h);
        g.text(font, title, left + 10, top + 9, Theme.TEXT, false);
        if (minecraft.level != null) help.draw(g, font, left + w - 21, top + 7, mx, my, "");
        g.fill(left + NAV, top + HEAD - 4, left + NAV + 1, top + h - 8, Theme.BORDER);
        g.text(font, tr("Für mich"), left + 10, navY(0) - 11, Theme.MUTED, false);
        for (int i = 0; i < pages.size(); i++) {
            int y = navY(i);
            boolean over = in(mx, my, left + 6, y, NAV - 12, LINE - 2);
            if (pages.get(i).server() && !pages.get(i - 1).server()) g.text(font, tr("Server"), left + 10, y - 11, Theme.MUTED, false);
            if (i == page || over) Theme.card(g, left + 6, y, NAV - 12, LINE - 2, 3, Theme.PANEL_LIGHT, i == page ? Theme.ACCENT : Theme.BORDER);
            g.text(font, pages.get(i).title(), left + 11, y + 4, i == page ? Theme.TEXT : Theme.MUTED, false);
        }
        String tip = drawRows(g, mx, my);
        g.text(font, font.plainSubstrByWidth(note(), rowsW()), rowsX(), top + h - 13, Theme.MUTED, false);
        if (tip != null && !tip.isEmpty()) g.setTooltipForNextFrame(font, font.split(Component.literal(tip), 200), mx, my);
    }

    private @Nullable String drawRows(GuiGraphicsExtractor g, int mx, int my) {
        int x = rowsX(), y = top + HEAD - scroll, view = top + HEAD;
        boolean inside = my >= view && my < view + viewH();
        String tip = null;
        if (current().server() && state == null) {
            String s = minecraft.level == null ? tr("Diese Einstellungen gelten für eine Welt oder einen Server. Öffne das Fenster dort noch einmal, im Pausemenü.") : tr("Der Server antwortet nicht");
            int line = 0;
            for (var l : font.split(Component.literal(s), rowsW())) g.text(font, l, x, view + 6 + line++ * 11, Theme.MUTED, false);
            return null;
        }
        g.enableScissor(x - 2, view - 2, x + rowsW() + 2, view + viewH());
        for (SettingsRow r : rows()) {
            r.locked = !usable();
            boolean over = inside && active == null && in(mx, my, x, y, rowsW(), r.height() - 2);
            if (y + r.height() > view && y < view + viewH()) r.draw(g, font, x, y, rowsW(), mx, my, over);
            if (over && (!(r instanceof SettingsRow.Names) || my < y + 14)) tip = r.tip;   // sonst verdeckt der Text das Eingabefeld
            y += r.height();
        }
        g.disableScissor();
        if (maxScroll() > 0) {
            int bar = Math.max(12, viewH() * viewH() / (viewH() + maxScroll()));
            int by = view + (viewH() - bar) * scroll / maxScroll();
            g.fill(left + w - 7, by, left + w - 5, by + bar, Theme.MUTED);
        }
        return tip;
    }

    /** Hinweis in der Fußzeile. */
    private String note() {
        if (!current().server()) return tr("Gilt nur für dich, in jeder Welt.");
        if (state == null) return "";
        if (!state.mayEdit()) return tr("Ändern dürfen nur Betreiber des Servers.");
        return !state.voiceMod() && current().rows().stream().anyMatch(r -> r instanceof SettingsRow.Names) && current().title().equals(tr("Voice-Chat"))
                ? tr("Simple Voice Chat ist nicht installiert.") : tr("Gilt für alle, sofort und dauerhaft.");
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---------------- Bedienen ----------------

    /** Zeile unter der Maus und ihre Oberkante. */
    private record Hit(SettingsRow row, int y) {
    }

    private @Nullable Hit at(double mx, double my) {
        if (!usable() || !in(mx, my, rowsX(), top + HEAD, rowsW(), viewH())) return null;
        int y = top + HEAD - scroll;
        for (SettingsRow r : rows()) {
            if (in(mx, my, rowsX(), y, rowsW(), r.height() - 2)) return new Hit(r, y);
            y += r.height();
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        double mx = e.x(), my = e.y();
        if (minecraft.level != null && help.click(mx, my, "einstellungen")) return true;
        setFocused(null);
        for (int i = 0; i < pages.size(); i++) {
            if (!in(mx, my, left + 6, navY(i), NAV - 12, LINE - 2)) continue;
            page = i;
            scroll = 0;
            showFields();
            return true;
        }
        Hit hit = at(mx, my);
        if (hit == null) return true;
        if (hit.row() instanceof SettingsRow.Names n && n.onField(mx - rowsX(), my - hit.y(), rowsW())) {
            setFocused(n.input);
            return true;
        }
        active = hit.row();
        return active.click(mx - rowsX(), my - hit.y(), rowsW());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (active != null) active.drag(e.x() - rowsX(), rowsW());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (active != null) active.release();
        active = null;
        return super.mouseReleased(e);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (sy == 0 || active != null) return true;
        Hit hit = maxScroll() > 0 ? null : at(x, y);   // passt alles aufs Fenster, bewegt das Mausrad den Regler
        if (hit == null || !hit.row().wheel(sy > 0 ? 1 : -1)) scroll = Math.clamp(scroll - (int) Math.round(sy * 16), 0, maxScroll());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER) {
            for (SettingsRow r : rows()) if (r instanceof SettingsRow.Names n && n.input != null && n.input.isFocused()) n.add();
            return true;
        }
        return super.keyPressed(e);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    /** Gespeichert wird einmal beim Schließen. */
    @Override
    public void removed() {
        SoundSettings.save();
        super.removed();
    }

    /** Der Server der eigenen Welt muss weiterlaufen, sonst nimmt er keine Änderung an. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
