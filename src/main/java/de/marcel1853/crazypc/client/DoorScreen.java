package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.door.DoorActionPayload;
import de.marcel1853.crazypc.door.DoorLock;
import de.marcel1853.crazypc.door.DoorMenu;
import de.marcel1853.crazypc.door.DoorStatePayload;
import de.marcel1853.crazypc.door.Keypad;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.KeyEvent;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import de.marcel1853.crazypc.port.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Fenster von Kartenleser und Nummernpad: Tastenfeld für alle, Einstellungen für den Besitzer. */
public class DoorScreen extends de.marcel1853.crazypc.port.PortContainerScreen<DoorMenu> {
    private static final int W = 176, H = 202, KEY = 30, KEY_H = 22, KX = (W - 3 * KEY - 8) / 2, KY = 56;
    private static final int LIST_Y = 121, ROW = 13, ROWS = 4;
    private static final String KEYS = "123456789<0>";
    /** Zifferntasten 0–9, dann der Nummernblock. */
    private static final List<Integer> DIGITS = List.of(InputConstants.KEY_0, InputConstants.KEY_1, InputConstants.KEY_2, InputConstants.KEY_3, InputConstants.KEY_4,
            InputConstants.KEY_5, InputConstants.KEY_6, InputConstants.KEY_7, InputConstants.KEY_8, InputConstants.KEY_9, InputConstants.KEY_NUMPAD0, InputConstants.KEY_NUMPAD1,
            InputConstants.KEY_NUMPAD2, InputConstants.KEY_NUMPAD3, InputConstants.KEY_NUMPAD4, InputConstants.KEY_NUMPAD5, InputConstants.KEY_NUMPAD6,
            InputConstants.KEY_NUMPAD7, InputConstants.KEY_NUMPAD8, InputConstants.KEY_NUMPAD9);

    private static @Nullable DoorStatePayload data;
    private String typed = "";
    /** Einstellungen statt Tastenfeld; neuer Code statt Eingabe. */
    private boolean settings, renew;
    private int scroll;
    private @Nullable String tip;

    public DoorScreen(DoorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, W, H);
    }

    public static void receive(DoorStatePayload p) {
        data = p;
    }

    private @Nullable DoorStatePayload state() {
        return data != null && data.menu() == menu.containerId ? data : null;
    }

    private static void send(int action, int value, String text) {
        ClientPacketDistributor.sendToServer(new DoorActionPayload(action, value, text));
    }

    /** Legt gerade der Besitzer einen Code fest? */
    private boolean choosing(DoorStatePayload d) {
        return d.is(DoorStatePayload.MINE) && renew;
    }

    private boolean pad(DoorStatePayload d) {
        return d.is(DoorStatePayload.KEYPAD) && !settings;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        Theme.window(g, leftPos, topPos, imageWidth, imageHeight);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        tip = null;
        g.text(font, title, 8, 8, Theme.TEXT, false);
        DoorStatePayload d = state();
        if (d == null) return;
        int rx = mx - leftPos, ry = my - topPos;
        boolean open = d.is(DoorStatePayload.OPEN);
        String s = open ? tr("offen") : tr("zu");
        int w = font.width(s);
        Theme.dot(g, W - 14 - w, 11, open ? Theme.OK : Theme.MUTED);
        g.text(font, s, W - 8 - w, 8, Theme.MUTED, false);
        if (pad(d)) keypad(g, d, rx, ry);
        else settings(g, d, rx, ry);
    }

    // ------------------------------------------------------------------ Tastenfeld

    private void keypad(GuiGraphicsExtractor g, DoorStatePayload d, int rx, int ry) {
        boolean choose = choosing(d), denied = d.is(DoorStatePayload.DENIED) && !choose;
        boolean useless = !d.is(DoorStatePayload.ONLINE) && !choose;
        Theme.card(g, KX, 26, W - 2 * KX, 22, 3, Theme.SLOT, useless || denied || d.waiting() > 0 ? Theme.BAD : choose ? Theme.WARN : Theme.BORDER);
        String text = useless ? tr("kein Computer") : d.waiting() > 0 && !choose ? tr("gesperrt: ") + d.waiting() + " s" : !typed.isEmpty() ? choose ? typed : "● ".repeat(typed.length()).strip()
                : choose ? tr("Neuer Code") : denied ? tr("falsch") : tr("Code eingeben");
        g.centeredText(font, text, W / 2, 33, typed.isEmpty() || useless ? denied ? Theme.BAD : Theme.MUTED : Theme.TEXT);
        for (int i = 0; i < KEYS.length(); i++) {
            int x = KX + i % 3 * (KEY + 4), y = KY + i / 3 * (KEY_H + 4);
            char c = KEYS.charAt(i);
            boolean hover = hit(x, y, KEY, KEY_H, rx, ry), go = c == '>', ready = go && typed.length() >= Keypad.MIN;
            int line = ready ? Theme.OK : hover ? Theme.ACCENT : Theme.BORDER;
            Theme.card(g, x, y, KEY, KEY_H, 3, ready ? Theme.alpha(Theme.OK, 0x55) : hover ? Theme.PANEL_LIGHT : Theme.PANEL, line);
            g.centeredText(font, go ? "OK" : c == '<' ? "←" : String.valueOf(c), x + KEY / 2, y + 7, go && !ready ? Theme.MUTED : Theme.TEXT);
        }
        if (choose) g.centeredText(font, tr("3 bis 8 Ziffern"), W / 2, H - 24, Theme.MUTED);
        else if (d.is(DoorStatePayload.MINE)) button(g, 8, H - 26, W - 16, tr("Einstellungen"), rx, ry);
    }

    private void type(char c) {
        DoorStatePayload d = state();
        if (d == null || !pad(d) || d.waiting() > 0 && !choosing(d)) return;
        if (c == '<') typed = typed.isEmpty() ? "" : typed.substring(0, typed.length() - 1);
        else if (c != '>') typed = typed.length() < Keypad.MAX ? typed + c : typed;
        else if (typed.length() >= Keypad.MIN) {
            send(choosing(d) ? DoorActionPayload.NEW_CODE : DoorActionPayload.CODE, 0, typed);
            typed = "";
            renew = false;
        }
    }

    // ------------------------------------------------------------------ Einstellungen

    private void settings(GuiGraphicsExtractor g, DoorStatePayload d, int rx, int ry) {
        g.text(font, tr("Tür bleibt offen"), 8, 29, Theme.TEXT, false);
        button(g, W - 78, 26, 14, "−", rx, ry);
        g.centeredText(font, d.seconds() == 0 ? "∞" : d.seconds() + " s", W - 43, 29, Theme.TEXT);
        button(g, W - 22, 26, 14, "+", rx, ry);
        if (hit(W - 78, 26, 70, 14, rx, ry)) tip = tr("0 bis 60 Sekunden. ∞ heißt: offen, bis dein Programm sie schließt.");
        if (toggle(g, 44, tr("Sicherheitsblock gilt"), d.is(DoorStatePayload.GUESTS), d.is(DoorStatePayload.SECURITY), rx, ry)) tip = d.is(DoorStatePayload.SECURITY) ? tr("Wer im Sicherheitsblock erlaubt ist, meldet sich mit einem Klick, ohne Karte oder Code.")
                : tr("Dafür fehlt ein Sicherheitsblock: Verbinde ihn mit einer Netzwerkleitung.");
        String ids = d.computers().stream().map(i -> "#" + i).collect(java.util.stream.Collectors.joining(", "));
        boolean online = d.is(DoorStatePayload.ONLINE), over = hit(8, 63, W - 16, 16, rx, ry);
        Theme.card(g, 8, 63, W - 16, 16, 3, over ? Theme.PANEL_LIGHT : Theme.PANEL, over ? Theme.ACCENT : Theme.BORDER);
        g.text(font, font.plainSubstrByWidth("Computer: " + (ids.isEmpty() ? tr("keiner") : ids), W - 44), 14, 67, Theme.TEXT, false);
        Theme.dot(g, W - 18, 71, online ? Theme.OK : Theme.BAD);
        if (over) tip = ids.isEmpty() ? tr("Schließ einen Computer an, direkt daneben oder mit einer Netzwerkleitung. Ein Programm öffnet die Tür, zum Beispiel 'tuer'.")
                : (online ? "" : tr("Der Computer ist aus oder nicht verbunden. ")) + tr("Nur dieser Computer darf die Tür steuern. Klick: mit dem Computer verbinden, der jetzt angeschlossen ist.");
        button(g, 8, 82, W - 16, tr("Tür jetzt öffnen"), rx, ry);
        if (d.is(DoorStatePayload.KEYPAD)) {
            button(g, 8, 100, W - 16, d.is(DoorStatePayload.HAS_CODE) ? tr("Code ändern") : tr("Code festlegen"), rx, ry);
            last(g, d, 122);
            button(g, 8, H - 26, W - 16, tr("Zurück"), rx, ry);
            return;
        }
        g.fill(8, 102, W - 8, 103, Theme.BORDER);
        g.text(font, tr("Karten: ") + d.cards().size(), 8, 108, Theme.MUTED, false);
        List<DoorStatePayload.Card> cards = d.cards();
        scroll = Math.max(0, Math.min(scroll, cards.size() - ROWS));
        for (int i = 0; i < ROWS && scroll + i < cards.size(); i++) {
            DoorStatePayload.Card c = cards.get(scroll + i);
            int y = LIST_Y + i * ROW;
            g.text(font, "#" + c.id(), 10, y, Theme.ACCENT, false);
            String who = c.owner().isEmpty() ? c.name() : c.name().isEmpty() ? c.owner() : c.owner() + " · " + c.name();
            g.text(font, font.plainSubstrByWidth(who.isEmpty() ? tr("ohne Namen") : who, 110), 42, y, who.isEmpty() ? Theme.MUTED : Theme.TEXT, false);
            if (hit(8, y - 2, W - 32, 12, rx, ry)) tip = "#" + c.id() + (c.name().isEmpty() ? "" : " · " + c.name()) + "\n" + (c.owner().isEmpty() ? tr("An niemanden gebunden, passt jedem") : tr("Gebunden an ") + c.owner());
            boolean del = hit(W - 22, y - 2, 14, 12, rx, ry);
            g.centeredText(font, "×", W - 15, y, del ? Theme.BAD : Theme.MUTED);
            if (del) tip = tr("Karte sperren");
        }
        last(g, d, H - 26);
        g.text(font, tr("Neue Karte: einmal davorhalten"), 8, H - 13, Theme.MUTED, false);
    }

    /** Wer war zuletzt da? */
    private void last(GuiGraphicsExtractor g, DoorStatePayload d, int y) {
        g.text(font, font.plainSubstrByWidth(tr("Zuletzt: ") + (d.last().isEmpty() ? tr("niemand") : d.last()), W - 16), 8, y, Theme.TEXT, false);
    }

    /** Zeile mit Schalter; true = Maus darüber. */
    private boolean toggle(GuiGraphicsExtractor g, int y, String label, boolean on, boolean works, int rx, int ry) {
        boolean over = hit(8, y, W - 16, 16, rx, ry);
        Theme.card(g, 8, y, W - 16, 16, 3, over ? Theme.PANEL_LIGHT : Theme.PANEL, over ? Theme.ACCENT : Theme.BORDER);
        g.text(font, label, 14, y + 4, Theme.TEXT, false);
        Theme.round(g, W - 34, y + 3, 20, 10, 4, on ? works ? Theme.OK : Theme.WARN : Theme.BORDER);
        Theme.round(g, on ? W - 23 : W - 33, y + 4, 8, 8, 3, on ? 0xFFFFFFFF : Theme.MUTED);
        return over;
    }

    private static boolean hit(int x, int y, int w, int h, int rx, int ry) {
        return rx >= x && rx < x + w && ry >= y && ry < y + h;
    }

    private void button(GuiGraphicsExtractor g, int x, int y, int w, String label, int rx, int ry) {
        boolean hover = hit(x, y, w, 14, rx, ry);
        Theme.card(g, x, y, w, 14, 3, hover ? Theme.PANEL_LIGHT : Theme.PANEL, hover ? Theme.ACCENT : Theme.BORDER);
        g.centeredText(font, label, x + w / 2, y + 3, Theme.TEXT);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        if (tip != null) g.setTooltipForNextFrame(font, font.split(Component.literal(tip), 180), mouseX, mouseY);
    }

    // ------------------------------------------------------------------ Eingabe

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        DoorStatePayload d = state();
        int rx = (int) e.x() - leftPos, ry = (int) e.y() - topPos;
        if (d == null || !hit(0, 0, W, H, rx, ry)) return super.mouseClicked(e, doubleClick);
        if (pad(d)) {
            for (int i = 0; i < KEYS.length(); i++) if (hit(KX + i % 3 * (KEY + 4), KY + i / 3 * (KEY_H + 4), KEY, KEY_H, rx, ry)) type(KEYS.charAt(i));
            if (d.is(DoorStatePayload.MINE) && !choosing(d) && hit(8, H - 26, W - 16, 14, rx, ry)) settings = true;
            return true;
        }
        if (!d.is(DoorStatePayload.MINE)) return true;
        if (hit(W - 78, 26, 14, 14, rx, ry)) send(DoorActionPayload.TIME, Math.max(0, d.seconds() - 1), "");
        else if (hit(W - 22, 26, 14, 14, rx, ry)) send(DoorActionPayload.TIME, Math.min(DoorLock.MAX_SECONDS, d.seconds() + 1), "");
        else if (hit(8, 44, W - 16, 16, rx, ry)) send(DoorActionPayload.GUESTS, 0, "");
        else if (hit(8, 63, W - 16, 16, rx, ry)) send(DoorActionPayload.COUPLE, 0, "");
        else if (hit(8, 82, W - 16, 14, rx, ry)) send(DoorActionPayload.OPEN, 0, "");
        else if (d.is(DoorStatePayload.KEYPAD)) {
            if (hit(8, 100, W - 16, 14, rx, ry)) renew = true;
            if (renew || hit(8, H - 26, W - 16, 14, rx, ry)) {
                settings = false;
                typed = "";
            }
        } else {
            int i = Math.floorDiv(ry - LIST_Y + 2, ROW);
            if (i >= 0 && i < ROWS && scroll + i < d.cards().size() && rx >= W - 22) send(DoorActionPayload.REMOVE, d.cards().get(scroll + i).id(), "");
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scroll = Math.max(0, scroll - (int) Math.signum(sy));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int digit = DIGITS.indexOf(e.key());
        if (digit >= 0) type((char) ('0' + digit % 10));
        else if (e.key() == InputConstants.KEY_BACKSPACE) type('<');
        else if (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER) type('>');
        else return super.keyPressed(e);
        return true;
    }
}
