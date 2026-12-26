package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.client.music.RadioPlayer;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.config.SoundSettings;
import de.marcel1853.crazypc.music.Tone;
import de.marcel1853.crazypc.network.SoundPayloads.Set;
import de.marcel1853.crazypc.network.SoundPayloads.State;
import net.minecraft.client.Minecraft;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import de.marcel1853.crazypc.port.KeyEvent;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import de.marcel1853.crazypc.port.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.IntFunction;

/** Fenster „Ton“: Seite „Für mich“ (eigene Regler, bleiben beim Spieler) und Seite „Server“ (gilt für alle, nur für Betreiber). */
public class SoundScreen extends de.marcel1853.crazypc.port.PortScreen {
    private static final int W = 236, X = 10, INNER = W - 2 * X, SLIDER = 25, SWITCH = 20, TOP = 46;
    private static final int[] DISTANCES = {0, 8, 16, 24, 32, 48, 64, 96, 128};

    /** Ein Regler: erlaubte Werte in Schritten, Anzeige und Erklärung. */
    private record Slider(int id, String label, int[] steps, IntFunction<String> text, String tip) {
        int index(int value) {
            int best = 0;
            for (int i = 0; i < steps.length; i++) if (Math.abs(steps[i] - value) < Math.abs(steps[best] - value)) best = i;
            return best;
        }
    }

    private record Switch(int id, String label, int flag, String tip) {
    }

    private static final int VOLUME = 101, BASS = 102, TREBLE = 103, DISTANCE = 104;
    private static final List<Slider> OWN = List.of(
            new Slider(VOLUME, "Lautstärke", steps(0, SoundSettings.MAX_VOLUME, 5), v -> v + " %", "Musik aus Radios und Boxen. Über 100 % werden vor allem die leisen Stellen lauter, verzerrt wird nichts."),
            new Slider(BASS, "Bass", steps(0, 100, 5), SoundScreen::signed, "Kommt zum Bass dazu, der an Box und Computer eingestellt ist."),
            new Slider(TREBLE, "Höhen", steps(0, 100, 5), SoundScreen::signed, "Kommt zu den Höhen dazu, die an Box und Computer eingestellt sind."),
            new Slider(DISTANCE, "Membranen bewegen sich bis", DISTANCES, SoundScreen::blocks, "So weit weg siehst du die Boxen noch schwingen. Weniger spart Bilder pro Sekunde, wenn sehr viele Boxen spielen."));
    private static final List<Slider> SERVER = List.of(
            new Slider(Set.LOUDNESS, "Lautheit", steps(0, CrazyConfig.MAX_LOUDNESS, 1), v -> "+" + v + " dB", "Macht alle Musik lauter. Viele Boxen nebeneinander spielen von selbst noch etwas lauter."),
            new Slider(Set.HEARING, "Hörweite", steps(CrazyConfig.MIN_HEARING, CrazyConfig.MAX_HEARING, 10), v -> v + " %", "Wie weit man Radios und Boxen hört. Mehr heißt auch: Musik wird mit dem Abstand langsamer leise."),
            new Slider(Set.MOTION, "Membranen höchstens bis", DISTANCES, SoundScreen::blocks, "Obergrenze für alle Spieler. Jeder stellt für sich ein, wie viel davon er nutzt."));
    private static final List<Switch> SWITCHES = List.of(
            new Switch(Set.VOICE, "Musik über Simple Voice Chat", State.VOICE, "Aus: Musik läuft über Minecraft, Telefone nur als Text."),
            new Switch(Set.PLAYER_MUSIC, "Musik vom PC der Spieler", State.PLAYER_MUSIC, "Spieler dürfen Lieder aus dem Ordner crazypc_musik ihres Minecraft-Profils abspielen."),
            new Switch(Set.LISTED, "Nur Spieler auf der Liste", State.LISTED, "Nur sie hören über den Voice-Chat, alle anderen über Minecraft."));

    private static @Nullable State state;
    private static boolean server;
    private final HelpButton help = new HelpButton();
    private @Nullable EditBox name;
    private @Nullable Slider drag;
    private int dragValue, left, top, h;
    private @Nullable String tip;

    public SoundScreen() {
        super(Component.literal(tr("Ton")));
    }

    public static void open() {
        state = null;
        Minecraft.getInstance().setScreen(new SoundScreen());
        send(Set.ASK, 0, "");
    }

    public static void receive(State s) {
        state = s;
    }

    private static void send(int what, int value, String name) {
        if (Minecraft.getInstance().getConnection() != null) ClientPacketDistributor.sendToServer(new Set(what, value, name));
    }

    private static int[] steps(int from, int to, int by) {
        int[] s = new int[(to - from) / by + 1];
        for (int i = 0; i < s.length; i++) s[i] = from + i * by;
        return s;
    }

    private static String signed(int v) {
        return v == Tone.NEUTRAL ? "0" : v > Tone.NEUTRAL ? "+" + (v - Tone.NEUTRAL) : "−" + (Tone.NEUTRAL - v);
    }

    private static String blocks(int v) {
        return v == 0 ? tr("Aus") : v + " m";
    }

    private static boolean mayEdit() {
        return state != null && state.has(State.MAY_EDIT);
    }

    // ---------------- Aufbau ----------------

    @Override
    protected void init() {
        String old = name == null ? "" : name.getValue();
        name = new EditBox(font, 0, 0, 120, 12, Component.literal(tr("Spielername")));
        name.setMaxLength(16);
        name.setBordered(false);
        name.setValue(old);
        name.setHint(Component.literal(tr("Spielername")));
        addWidget(name);
    }

    private boolean listShown() {
        return server && mayEdit() && state != null && state.has(State.LISTED);
    }

    private List<Slider> sliders() {
        return server ? SERVER : OWN;
    }

    private int slidersY() {
        return TOP + (server ? SWITCHES.size() * SWITCH + 4 : 0);
    }

    private int endY() {
        return slidersY() + sliders().size() * SLIDER;
    }

    private void layout() {
        h = endY() + (server ? listShown() ? 50 : 18 : 26);
        left = (width - W) / 2;
        top = Math.max(0, (height - h) / 2);
        if (name != null) {
            name.visible = listShown();
            name.setX(left + X + 6);
            name.setY(top + endY() + 7);
        }
    }

    private int value(Slider s) {
        if (s == drag) return dragValue;
        return switch (s.id()) {
            case VOLUME -> SoundSettings.volume();
            case BASS -> SoundSettings.bass();
            case TREBLE -> SoundSettings.treble();
            case DISTANCE -> SoundSettings.distance();
            case Set.LOUDNESS -> state == null ? 0 : state.loudness();
            case Set.HEARING -> state == null ? 100 : state.hearing();
            default -> state == null ? 0 : state.motion();
        };
    }

    // ---------------- Zeichnen ----------------

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        super.extractRenderState(g, mx, my, a);
        layout();
        tip = null;
        Theme.window(g, left, top, W, h);
        g.text(font, title, left + X, top + 8, Theme.TEXT, false);
        help.draw(g, font, left + W - 21, top + 6, mx, my, "");
        tab(g, 0, tr("Für mich"), !server, mx, my);
        tab(g, 1, tr("Server"), server, mx, my);
        if (server && state == null) {
            g.centeredText(font, tr("Der Server antwortet nicht"), left + W / 2, top + TOP + 20, Theme.MUTED);
            return;
        }
        boolean locked = server && !mayEdit();
        if (server) for (int i = 0; i < SWITCHES.size(); i++) toggle(g, SWITCHES.get(i), TOP + i * SWITCH, locked, mx, my);
        for (int i = 0; i < sliders().size(); i++) slider(g, sliders().get(i), slidersY() + i * SLIDER, locked, mx, my);
        int y = top + endY();
        if (!server) button(g, y + 2, tr("Zurücksetzen"), mx, my);
        else if (locked) g.text(font, tr("Ändern dürfen nur Betreiber des Servers."), left + X, y + 4, Theme.MUTED, false);
        else if (!listShown()) g.text(font, state.has(State.VOICE_MOD) ? tr("Gilt für alle, sofort und dauerhaft.") : tr("Simple Voice Chat ist nicht installiert."), left + X, y + 4, Theme.MUTED, false);
        else players(g, y, mx, my, a);
        if (tip != null) g.setTooltipForNextFrame(font, font.split(Component.literal(tip), 200), mx, my);
    }

    private void tab(GuiGraphicsExtractor g, int i, String label, boolean on, int mx, int my) {
        int w = INNER / 2 - 2, x = left + X + i * (w + 4), y = top + 23;
        boolean over = hit(mx, my, x, y, w, 16);
        Theme.card(g, x, y, w, 16, 3, on || over ? Theme.PANEL_LIGHT : Theme.PANEL, on ? Theme.ACCENT : Theme.BORDER);
        g.centeredText(font, label, x + w / 2, y + 4, on ? Theme.TEXT : Theme.MUTED);
    }

    private void toggle(GuiGraphicsExtractor g, Switch s, int ry, boolean locked, int mx, int my) {
        int x = left + X, y = top + ry;
        boolean over = hit(mx, my, x, y, INNER, 17), on = state != null && state.has(s.flag());
        Theme.card(g, x, y, INNER, 17, 3, over && !locked ? Theme.PANEL_LIGHT : Theme.PANEL, over && !locked ? Theme.ACCENT : Theme.BORDER);
        g.text(font, tr(s.label()), x + 6, y + 5, locked ? Theme.MUTED : Theme.TEXT, false);
        Theme.round(g, x + INNER - 26, y + 4, 20, 10, 4, on ? Theme.OK : Theme.BORDER);
        Theme.round(g, on ? x + INNER - 15 : x + INNER - 25, y + 5, 8, 8, 3, on ? 0xFFFFFFFF : Theme.MUTED);
        if (over) tip = tr(s.tip());
    }

    private void slider(GuiGraphicsExtractor g, Slider s, int ry, boolean locked, int mx, int my) {
        int x = left + X, y = top + ry, v = value(s), knob = x + s.index(v) * INNER / (s.steps().length - 1);
        boolean over = drag == s || drag == null && hit(mx, my, x - 2, y, INNER + 4, SLIDER - 2);
        String text = s.text().apply(v);
        g.text(font, tr(s.label()), x, y + 2, Theme.TEXT, false);
        g.text(font, text, x + INNER - font.width(text), y + 2, locked ? Theme.MUTED : Theme.ACCENT, false);
        Theme.round(g, x, y + 15, INNER, 4, 2, Theme.BORDER);
        if (knob > x) Theme.round(g, x, y + 15, knob - x, 4, 2, locked ? Theme.MUTED : Theme.ACCENT);
        if (!locked) Theme.round(g, Math.clamp(knob - 3, x, x + INNER - 6), y + 12, 6, 10, 2, over ? 0xFFFFFFFF : Theme.TEXT);
        if (over && drag == null) tip = tr(s.tip());
    }

    private void button(GuiGraphicsExtractor g, int y, String label, int mx, int my) {
        boolean over = hit(mx, my, left + X, y, INNER, 17);
        Theme.card(g, left + X, y, INNER, 17, 3, over ? Theme.PANEL_LIGHT : Theme.PANEL, over ? Theme.ACCENT : Theme.BORDER);
        g.centeredText(font, label, left + W / 2, y + 5, Theme.TEXT);
    }

    /** Spielername und Knopf: wer schon auf der Liste steht, fliegt mit demselben Knopf wieder herunter. */
    private void players(GuiGraphicsExtractor g, int y, int mx, int my, float a) {
        if (name == null || state == null) return;
        int bx = left + X + 132, bw = INNER - 132;
        Theme.card(g, left + X, y + 3, 128, 16, 3, Theme.SLOT, name.isFocused() ? Theme.ACCENT : Theme.BORDER);
        name.render(g.real, mx, my, a);
        boolean over = hit(mx, my, bx, y + 3, bw, 16);
        Theme.card(g, bx, y + 3, bw, 16, 3, over ? Theme.PANEL_LIGHT : Theme.PANEL, over ? Theme.ACCENT : Theme.BORDER);
        g.centeredText(font, tr(listed() ? "Entfernen" : "Hinzufügen"), bx + bw / 2, y + 7, name.getValue().isBlank() ? Theme.MUTED : Theme.TEXT);
        String all = state.players().isEmpty() ? tr("Liste ist leer") : String.join(", ", state.players()), cut = font.plainSubstrByWidth(all, INNER);
        g.text(font, cut, left + X, y + 26, Theme.MUTED, false);
        if (cut.length() < all.length() && hit(mx, my, left + X, y + 24, INNER, 12)) tip = all;
    }

    private boolean listed() {
        return name != null && state != null && state.players().stream().anyMatch(n -> n.equalsIgnoreCase(name.getValue().strip()));
    }

    private void changePlayer() {
        if (name == null || name.getValue().isBlank()) return;
        send(Set.PLAYER, listed() ? 0 : 1, name.getValue().strip());
        name.setValue("");
    }

    private static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---------------- Bedienen ----------------

    private @Nullable Slider sliderAt(double mx, double my) {
        if (server && !mayEdit()) return null;
        for (int i = 0; i < sliders().size(); i++) if (hit(mx, my, left + X - 4, top + slidersY() + i * SLIDER, INNER + 8, SLIDER - 1)) return sliders().get(i);
        return null;
    }

    /** Eigene Regler wirken sofort, die des Servers erst beim Loslassen. */
    private void set(Slider s, int v, boolean done) {
        if (s.id() < VOLUME) {
            if (done) {
                send(s.id(), v, "");
                if (state != null) state = new State(state.flags(), s.id() == Set.LOUDNESS ? v : state.loudness(), s.id() == Set.HEARING ? v : state.hearing(),
                        s.id() == Set.MOTION ? v : state.motion(), state.players());
            }
            return;
        }
        SoundSettings.set(s.id() == VOLUME ? v : SoundSettings.volume(), s.id() == BASS ? v : SoundSettings.bass(),
                s.id() == TREBLE ? v : SoundSettings.treble(), s.id() == DISTANCE ? v : SoundSettings.distance());
        RadioPlayer.settingsChanged();
    }

    private void dragTo(double mx) {
        if (drag == null) return;
        int n = drag.steps().length - 1, v = drag.steps()[Math.clamp((int) Math.round((mx - left - X) * n / INNER), 0, n)];
        if (v == dragValue) return;
        dragValue = v;
        set(drag, v, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        double mx = e.x(), my = e.y();
        if (help.click(mx, my, "ton")) return true;
        if (name != null) {
            name.setFocused(false);
            setFocused(null);
        }
        for (int i = 0; i < 2; i++) {
            if (!hit(mx, my, left + X + i * (INNER / 2 + 2), top + 23, INNER / 2 - 2, 16)) continue;
            server = i == 1;
            return true;
        }
        if (server && mayEdit() && state != null) {
            for (int i = 0; i < SWITCHES.size(); i++) {
                Switch s = SWITCHES.get(i);
                if (!hit(mx, my, left + X, top + TOP + i * SWITCH, INNER, 17)) continue;
                send(s.id(), state.has(s.flag()) ? 0 : 1, "");
                return true;
            }
            int y = top + endY() + 3;
            if (listShown() && hit(mx, my, left + X + 132, y, INNER - 132, 16)) {
                changePlayer();
                return true;
            }
            if (listShown() && name != null && hit(mx, my, left + X, y, 128, 16)) {
                setFocused(name);
                name.setFocused(true);
                return true;
            }
        }
        Slider s = sliderAt(mx, my);
        if (s != null) {
            dragValue = value(s);
            drag = s;
            dragTo(mx);
            return true;
        }
        if (!server && hit(mx, my, left + X, top + endY() + 2, INNER, 17)) {
            SoundSettings.set(100, Tone.NEUTRAL, Tone.NEUTRAL, SoundSettings.DEFAULT_DISTANCE);
            SoundSettings.save();
            RadioPlayer.settingsChanged();
            return true;
        }
        return super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (drag == null) return super.mouseDragged(e, dx, dy);
        dragTo(e.x());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        Slider s = drag;
        drag = null;
        if (s != null) set(s, dragValue, true);
        return super.mouseReleased(e);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        Slider s = sliderAt(x, y);
        if (s == null || sy == 0 || drag != null) return super.mouseScrolled(x, y, sx, sy);
        int old = value(s), v = s.steps()[Math.clamp(s.index(old) + (sy > 0 ? 1 : -1), 0, s.steps().length - 1)];
        if (v != old) set(s, v, true);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (name != null && name.isFocused() && (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER)) {
            changePlayer();
            return true;
        }
        return super.keyPressed(e);
    }

    /** Gespeichert wird einmal beim Schließen. */
    @Override
    public void removed() {
        SoundSettings.save();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
