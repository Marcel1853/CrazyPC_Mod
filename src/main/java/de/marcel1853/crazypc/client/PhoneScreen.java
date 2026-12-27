package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.computer.Unicode;
import de.marcel1853.crazypc.phone.Phone;
import de.marcel1853.crazypc.phone.PhoneActionPayload;
import de.marcel1853.crazypc.phone.PhoneMenu;
import de.marcel1853.crazypc.phone.PhoneStatePayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Fenster des Telefons: wählen und Anrufliste, Klingeln, Gespräch mit Textzeile. */
public class PhoneScreen extends AbstractContainerScreen<PhoneMenu> {
    private static final int W = 200, H = 186, ROW = 15, LIST_Y = 66;

    private static @Nullable PhoneStatePayload data;
    /** Echtes Eingabefeld, damit Mods wie JEI beim Tippen nicht dazwischenfunken; gezeichnet wird es hier. */
    private EditBox input;
    private int shown = -1;
    /** Angezeigte Pegel (ich, der andere): springen hoch, fallen langsam. */
    private final float[] bars = new float[2];
    private long lastFrame;
    private final FlatButton dial = new FlatButton(tr("Anrufen"), Theme.OK, true, this::dial);
    private final FlatButton accept = new FlatButton(tr("Annehmen"), Theme.OK, true, () -> send(PhoneActionPayload.ACCEPT, 0, ""));
    private final FlatButton hangUp = new FlatButton(tr("Auflegen"), Theme.BAD, false, () -> send(PhoneActionPayload.HANG_UP, 0, ""));

    public PhoneScreen(PhoneMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, W, H);
    }

    public static void receive(PhoneStatePayload p) {
        data = p;
    }

    private @Nullable PhoneStatePayload state() {
        return data != null && data.menu() == menu.containerId ? data : null;
    }

    private static void send(int action, int number, String text) {
        ClientPacketDistributor.sendToServer(new PhoneActionPayload(action, number, text));
    }

    private void dial() {
        if (!input.getValue().isEmpty()) send(PhoneActionPayload.DIAL, Integer.parseInt(input.getValue()), "");
    }

    @Override
    protected void init() {
        super.init();
        String before = input == null ? "" : input.getValue();
        input = new EditBox(font, 0, 0, 0, 0, Component.empty());
        input.setMaxLength(PhoneActionPayload.MAX_TEXT);
        input.setValue(before);
        input.setCanLoseFocus(false);
        addWidget(input);
        setInitialFocus(input);
        minecraft.onTextInputFocusChange(this, true);
    }

    @Override
    public void removed() {
        minecraft.onTextInputFocusChange(this, false);
        super.removed();
    }

    // ------------------------------------------------------------------ Zeichnen

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        Theme.window(g, leftPos, topPos, imageWidth, imageHeight);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        PhoneStatePayload d = state();
        g.text(font, title, 8, 8, Theme.TEXT, false);
        dial.visible = accept.visible = hangUp.visible = false;
        if (d == null) return;
        if (d.state() != shown) {   // neue Ansicht: Eingabe leeren
            shown = d.state();
            input.setValue("");
        }
        String nr = tr("Deine Nr. ") + d.number();
        g.text(font, nr, W - 8 - font.width(nr), 8, Theme.ACCENT, false);
        int mx = mouseX - leftPos, my = mouseY - topPos;
        switch (d.state()) {
            case Phone.IDLE -> idle(g, d, mx, my);
            case Phone.TALKING -> talk(g, d, mx, my);
            default -> ring(g, d, mx, my);
        }
    }

    private void idle(GuiGraphicsExtractor g, PhoneStatePayload d, int mx, int my) {
        field(g, 8, 24, 100, tr("Nummer"));
        dial.visible = true;
        dial.accent = input.getValue().isEmpty() ? Theme.MUTED : Theme.OK;
        dial.at(114, 24, W - 122, 18).draw(g, font, mx, my);
        String m = message(d.message());
        g.text(font, m.isEmpty() ? tr("Letzte Anrufe") : m, 8, 52, m.isEmpty() ? Theme.MUTED : d.message() == Phone.ENDED ? Theme.TEXT : Theme.WARN, false);
        for (int i = 0; i < d.recent().size(); i++) {
            PhoneStatePayload.Entry e = d.recent().get(i);
            int y = LIST_Y + i * ROW;
            boolean hover = row(mx, my, i), missed = e.text().equals("!");
            Theme.card(g, 8, y, W - 16, ROW - 2, 2, hover ? Theme.PANEL_LIGHT : Theme.PANEL, hover ? Theme.ACCENT : Theme.BORDER);
            Theme.dot(g, 15, y + 6, missed ? Theme.BAD : Theme.MUTED);
            g.text(font, font.plainSubstrByWidth(e.name(), 120), 22, y + 3, Theme.TEXT, false);
            String n = String.valueOf(e.number());
            g.text(font, n, W - 14 - font.width(n), y + 3, Theme.MUTED, false);
        }
        if (d.recent().isEmpty()) g.text(font, tr("noch keine"), 8, LIST_Y + 2, Theme.alpha(Theme.MUTED, 0x99), false);
        boolean over = overQuiet(mx, my) && d.is(PhoneStatePayload.MINE);
        Theme.dot(g, 12, H - 13, d.is(PhoneStatePayload.QUIET) ? Theme.BAD : Theme.OK);
        g.text(font, d.is(PhoneStatePayload.QUIET) ? tr("Nicht stören: an") : tr("Nicht stören: aus"), 20, H - 17, over ? Theme.TEXT : Theme.MUTED, false);
    }

    private void ring(GuiGraphicsExtractor g, PhoneStatePayload d, int mx, int my) {
        boolean in = d.state() == Phone.RINGING;
        long t = System.currentTimeMillis() / 250 % 4;
        for (int i = 0; i < 3; i++) Theme.dot(g, W / 2 - 8 + i * 8, 50, i < t ? in ? Theme.OK : Theme.ACCENT : Theme.BORDER);
        g.centeredText(font, in ? tr("Anruf von") : tr("Es klingelt bei"), W / 2, 62, Theme.MUTED);
        g.centeredText(font, d.name(), W / 2, 76, Theme.TEXT);
        g.centeredText(font, String.valueOf(d.partner()), W / 2, 89, Theme.ACCENT);
        hangUp.visible = true;
        hangUp.label = in ? tr("Ablehnen") : tr("Auflegen");
        accept.visible = in;
        if (in) accept.at(16, 116, 80, 20).draw(g, font, mx, my);
        hangUp.at(in ? 104 : W / 2 - 40, 116, 80, 20).draw(g, font, mx, my);
    }

    private void talk(GuiGraphicsExtractor g, PhoneStatePayload d, int mx, int my) {
        hangUp.visible = d.is(PhoneStatePayload.HOLDING) || d.is(PhoneStatePayload.MINE);
        hangUp.label = tr("Auflegen");
        g.text(font, font.plainSubstrByWidth(d.name(), 110), 8, 25, Theme.TEXT, false);
        hangUp.at(W - 70, 19, 62, 15).draw(g, font, mx, my);
        if (!d.is(PhoneStatePayload.HOLDING)) {
            g.centeredText(font, tr("Hier spricht gerade jemand anderes"), W / 2, 90, Theme.MUTED);
            return;
        }
        boolean voice = d.is(PhoneStatePayload.VOICE);
        Theme.dot(g, 12, 41, voice ? Theme.OK : Theme.WARN);
        g.text(font, voice ? tr("Sprache verbunden") : tr("nur Text"), 20, 37, Theme.MUTED, false);
        int top = voice ? 64 : 50;
        if (voice) levels(g, d);
        Theme.card(g, 8, top, W - 16, H - top - 30, 3, Theme.SLOT, Theme.BORDER);
        record Row(FormattedCharSequence text, int color) {
        }
        List<Row> rows = new ArrayList<>();
        for (PhoneStatePayload.Entry e : d.lines()) {
            boolean me = e.number() == d.number();
            for (FormattedCharSequence s : font.split(Component.literal((me ? tr("Du") : e.name()) + ": " + e.text()), W - 28)) rows.add(new Row(s, me ? Theme.ACCENT : Theme.TEXT));
        }
        int fit = voice ? 8 : 10, from = Math.max(0, rows.size() - fit);
        for (int i = from; i < rows.size(); i++) g.text(font, rows.get(i).text(), 14, top + 4 + (i - from) * 10, rows.get(i).color(), false);
        field(g, 8, H - 26, W - 16, tr("Nachricht schreiben …"));
    }

    /** Zwei Pegel nebeneinander: links ich, rechts der andere. Gemessen am Server, also zeigt er, was dort ankommt. */
    private void levels(GuiGraphicsExtractor g, PhoneStatePayload d) {
        long now = System.nanoTime();
        float fall = lastFrame == 0 ? 0 : (now - lastFrame) / 1e9f * 30;
        lastFrame = now;
        for (int i = 0; i < 2; i++) {
            bars[i] = Math.max(menu.level(i == 0), bars[i] - fall);
            int x = i == 0 ? 8 : W / 2 + 6;
            g.text(font, font.plainSubstrByWidth(i == 0 ? tr("Du") : d.name(), 36), x, 52, bars[i] > 0 ? Theme.TEXT : Theme.MUTED, false);
            for (int k = 0; k < 12; k++) {
                int color = k >= 11 ? Theme.BAD : k >= 9 ? Theme.WARN : Theme.OK;
                g.fill(x + 38 + k * 4, 52, x + 41 + k * 4, 59, bars[i] * 12 > k * 15 ? color : Theme.BORDER);
            }
        }
    }

    private void field(GuiGraphicsExtractor g, int x, int y, int w, String hint) {
        String text = input.getValue();
        Theme.card(g, x, y, w, 18, 3, Theme.SLOT, text.isEmpty() ? Theme.BORDER : Theme.ACCENT);
        int from = 0, cursor = input.getCursorPosition();
        while (font.width(text.substring(from, cursor)) > w - 14) from = text.offsetByCodePoints(from, 1);
        g.text(font, text.isEmpty() ? hint : font.plainSubstrByWidth(text.substring(from), w - 12), x + 6, y + 5, text.isEmpty() ? Theme.MUTED : Theme.TEXT, false);
        int cx = x + 6 + font.width(text.substring(from, cursor));
        if (System.currentTimeMillis() / 500 % 2 == 0) g.fill(cx, y + 4, cx + 1, y + 14, Theme.TEXT);
    }

    private static String message(int m) {
        return switch (m) {
            case Phone.UNREACHABLE -> tr("Nicht erreichbar");
            case Phone.REFUSED -> tr("Abgelehnt");
            case Phone.BUSY -> tr("Besetzt");
            case Phone.SELF -> tr("Eigene Nummer");
            case Phone.ENDED -> tr("Gespräch beendet");
            case Phone.NO_ANSWER -> tr("Keiner geht ran");
            case Phone.LOST -> tr("Verbindung verloren");
            default -> "";
        };
    }

    // ------------------------------------------------------------------ Eingabe

    private static boolean row(int mx, int my, int i) {
        return mx >= 8 && mx < W - 8 && my >= LIST_Y + i * ROW && my < LIST_Y + i * ROW + ROW - 2;
    }

    private static boolean overQuiet(int mx, int my) {
        return mx >= 8 && mx < 130 && my >= H - 20 && my < H - 6;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        PhoneStatePayload d = state();
        if (d == null) return super.mouseClicked(e, doubleClick);
        int mx = (int) e.x() - leftPos, my = (int) e.y() - topPos;
        if (dial.click(mx, my) || accept.click(mx, my) || hangUp.click(mx, my)) return true;
        if (d.state() == Phone.IDLE) {
            for (int i = 0; i < d.recent().size(); i++) if (row(mx, my, i)) input.setValue(String.valueOf(d.recent().get(i).number()));
            if (overQuiet(mx, my) && d.is(PhoneStatePayload.MINE)) send(PhoneActionPayload.QUIET, 0, "");
        }
        return super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.isEscape()) return super.keyPressed(e);
        PhoneStatePayload d = state();
        boolean enter = e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER;
        if (enter && d != null && d.state() == Phone.IDLE) dial();
        else if (enter && d != null && d.state() == Phone.RINGING) send(PhoneActionPayload.ACCEPT, 0, "");
        else if (enter && d != null && d.state() == Phone.TALKING && !input.getValue().isBlank()) {
            send(PhoneActionPayload.SAY, 0, input.getValue());
            input.setValue("");
        } else if (d != null && (d.state() == Phone.TALKING || !e.isPaste())) input.keyPressed(e);
        return true;   // sonst schließt die Inventartaste das Fenster beim Tippen
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        PhoneStatePayload d = state();
        int cp = e.codepoint();
        if (d == null) return false;
        if (d.state() == Phone.IDLE && cp >= '0' && cp <= '9' && input.getValue().length() < 6 || d.state() == Phone.TALKING && Unicode.typeable(cp)) input.charTyped(e);
        return true;
    }
}
