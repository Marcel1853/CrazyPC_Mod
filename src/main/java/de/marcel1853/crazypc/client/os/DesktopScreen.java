package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.client.ClientComputer;
import de.marcel1853.crazypc.client.ClientSetup;
import de.marcel1853.crazypc.client.FlatButton;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.computer.Interfaces;
import de.marcel1853.crazypc.config.OsSettings;
import de.marcel1853.crazypc.network.ComputerActionPayload;
import de.marcel1853.crazypc.network.FsRequestPayload;
import de.marcel1853.crazypc.network.FsResponsePayload;
import de.marcel1853.crazypc.network.ModNetwork;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * CrazyOS: der Bildschirm eines Computers. Hält die Apps, Dialoge und Meldungen; wie alles angeordnet ist,
 * bestimmt die gewählte Oberfläche (Shell), umschaltbar in der App „Einstellungen“.
 */
public class DesktopScreen extends Screen implements ClientSetup.FileReceiver {
    private static final int MIN_W = 480, MIN_H = 286, MARGIN = 6;
    /** Fenstergröße in Design-Pixeln: füllt den Bildschirm bis auf einen schmalen Rand (mindestens MIN_W × MIN_H). */
    private int W = MIN_W, H = MIN_H;

    public final ClientComputer computer;
    final FsCache cache = new FsCache(this);
    final TerminalApp terminal = new TerminalApp(this);
    final EditorApp editor = new EditorApp(this);
    final FilesApp files = new FilesApp(this);
    final SystemApp system = new SystemApp(this);
    final BlueprintApp blueprint = new BlueprintApp(this);
    final PaintApp paint = new PaintApp(this);
    final WikiApp wiki = new WikiApp(this);
    final PlansApp plans = new PlansApp(this);
    final SettingsApp settings = new SettingsApp(this);
    final List<OsApp> apps = List.of(editor, files, terminal, system, blueprint, paint, plans, wiki, settings);
    final DeviceList devices = new DeviceList(this);
    private Shell shell;
    private OsSettings.Style shown;

    private final Map<Integer, Consumer<FsResponsePayload>> pending = new HashMap<>();
    private int nextReq = 1;
    private Dialog dialog;
    private final Toast toast = new Toast();
    private boolean wasRunning;

    final FlatButton restart, power;
    private final FlatButton turnOn;
    private final PowerScreen powerScreen;
    private float scale = 1;
    private List<net.minecraft.util.FormattedCharSequence> tooltipLines;
    private int tooltipX, tooltipY;
    private int left, top;
    private int dragButton = -1;

    public DesktopScreen(ClientComputer computer) {
        super(Component.translatable("container.crazypc.computer"));
        this.computer = computer;
        powerScreen = new PowerScreen(computer);
        restart = new FlatButton(tr("Neustart"), Theme.ACCENT, false, () -> send(ComputerActionPayload.REBOOT));
        power = new FlatButton(tr("Aus"), Theme.BAD, false, () -> send(ComputerActionPayload.SHUTDOWN));
        turnOn = new FlatButton(tr("Einschalten"), Theme.OK, true, () -> send(ComputerActionPayload.TURN_ON));
    }

    // ------------------------------------------------------------------ Schnittstelle für die Apps

    Font font() {
        return font;
    }

    void send(int action) {
        ClientPacketDistributor.sendToServer(ComputerActionPayload.simple(computer.pos, computer.slot, action));
    }

    void send(int action, int a, int b, int c, String text) {
        ClientPacketDistributor.sendToServer(new ComputerActionPayload(computer.pos, computer.slot, action, a, b, c, text));
    }

    void request(int op, String path, String arg, Consumer<FsResponsePayload> callback) {
        // Was nicht ins Paket passt, würde die Verbindung zum Server trennen
        String problem = path.length() > 256 ? tr("Der Name ist zu lang") : arg.length() > ModNetwork.MAX_FILE ? tr("Datei ist zu groß für den Editor") : null;
        if (problem != null) {
            callback.accept(new FsResponsePayload(computer.pos, computer.slot, 0, op, path, false, problem, List.of()));
            return;
        }
        int req = nextReq++;
        pending.put(req, callback);
        ClientPacketDistributor.sendToServer(new FsRequestPayload(computer.pos, computer.slot, req, op, path, arg));
    }

    @Override
    public void receiveFile(FsResponsePayload p) {
        if (!computer.is(p.pos(), p.slot())) return;
        Consumer<FsResponsePayload> cb = pending.remove(p.req());
        if (cb != null) cb.accept(p);
    }

    void show(OsApp app) {
        shell.show(app);
    }

    void openFile(String path) {
        Recent.add(computer, path);
        boolean bp = path.endsWith(".bp"), img = path.endsWith(".img");
        show(bp ? blueprint : img ? paint : editor);
        if (bp) blueprint.open(path);
        else if (img) paint.open(path);
        else editor.open(path);
    }

    /** Startet eine Datei als Programm; die Anführungszeichen erlauben Leerzeichen im Namen. */
    void runFile(String path) {
        if (path.endsWith(".bp")) path = path.substring(0, path.length() - 3) + ".lua";
        run("\"/" + path + "\"");
    }

    /** Gibt eine Befehlszeile in die Shell ein und zeigt das Terminal. */
    void run(String command) {
        send(ComputerActionPayload.RUN, 0, 0, 0, command);
        show(terminal);
    }

    /** Tooltip an einer Position in Design-Pixeln (wird auf Bildschirmpixel umgerechnet). */
    void tooltip(String text, int mx, int my) {
        List<net.minecraft.util.FormattedCharSequence> lines = new java.util.ArrayList<>();
        for (String l : text.split("\n")) lines.add(Component.literal(l).getVisualOrderText());
        tooltipLines = lines;
        tooltipX = (int) (mx * scale);
        tooltipY = (int) (my * scale);
    }

    void toast(String text, int color) {
        toast.show(text, color);
    }

    void prompt(String title, String initial, Consumer<String> onOk) {
        dialog = Dialog.prompt(title, initial, onOk);
    }

    /** Eingabe ohne Dateinamen-Beschränkung (Werte, Code). */
    void promptText(String title, String initial, Consumer<String> onOk) {
        dialog = Dialog.text(title, initial, onOk);
    }

    /** Nachfrage ohne Gefahr. */
    void ask(String title, String message, String okLabel, Runnable onOk) {
        dialog = Dialog.ask(title, message, okLabel, onOk);
    }

    void confirm(String title, String message, String okLabel, Runnable onOk) {
        dialog = Dialog.confirm(title, message, okLabel, onOk);
    }

    String clipboard() {
        String s = minecraft.keyboardHandler.getClipboard();
        return s == null ? "" : s;
    }

    void setClipboard(String s) {
        minecraft.keyboardHandler.setClipboard(s);
    }

    // ------------------------------------------------------------------ Aufbau

    @Override
    protected void init() {
        if (shell == null) shell = create();
        OsSettings.Style style = shown = style();
        if (style == OsSettings.Style.KLASSISCH) {
            W = Math.max(MIN_W, width - 2 * MARGIN);
            H = Math.max(MIN_H, height - 2 * MARGIN);
            scale = Math.min(1f, Math.min((width - 8) / (float) W, (height - 8) / (float) H));
            left = (int) ((width / scale - W) / 2);
            top = (int) ((height / scale - H) / 2);
        } else {
            scale = style == OsSettings.Style.STARTSEITE ? 1 : fineScale();
            scale = Math.min(scale, Math.min(width / (float) MIN_W, height / (float) MIN_H));
            W = (int) Math.ceil(width / scale);
            H = (int) Math.ceil(height / scale);
            left = top = 0;
        }
        shell.layout(left, top, W, H);
        minecraft.onTextInputFocusChange(this, true);
    }

    /** Feinere Zeichenstufe für mehrere Fenster: mindestens 480 Pixel Höhe, immer ganze Bildschirmpixel (bleibt scharf). */
    private float fineScale() {
        int gui = minecraft.getWindow().getGuiScale(), n = gui;
        while (n > 1 && height * gui / n < 480) n--;
        return n / (float) gui;
    }

    /** Gewünschte Oberfläche – oder die höchste, die auf diesem Computer installiert ist. */
    OsSettings.Style style() {
        return Interfaces.best(computer.interfaces, OsSettings.style());
    }

    private Shell create() {
        return switch (style()) {
            case SCHREIBTISCH -> new DeskShell(this);
            case STARTSEITE -> new HomeShell(this);
            case KOMMANDOZENTRALE -> new CommandShell(this);
            case KLASSISCH -> new ClassicShell(this);
        };
    }

    /** Nach einer Änderung in den Einstellungen: Oberfläche neu aufbauen, Einstellungen bleiben offen. */
    void restyle() {
        rebuild();
        shell.show(settings);
    }

    private void rebuild() {
        shell.close();
        shell = null;
        init();
    }

    @Override
    public void tick() {
        if (shell != null && shown != style()) rebuild();   // Oberfläche wurde gerade installiert
        boolean running = computer.isRunning();
        if (running && !wasRunning) cache.refreshAll();
        wasRunning = running;
        for (OsApp app : apps) app.tick();
        devices.tick(running && shell.showsDevices());
    }

    // ------------------------------------------------------------------ Zeichnen

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        int mx = (int) (mouseX / scale), my = (int) (mouseY / scale);
        if (dialog != null) mx = my = -1000;
        boolean mono = shown == OsSettings.Style.KOMMANDOZENTRALE;
        if (mono) Palette.mono(OsSettings.glow().color);
        try {
            draw(g, mouseX, mouseY, mx, my);
        } finally {
            if (mono) Palette.reset();
        }
        if (tooltipLines != null) {
            g.setTooltipForNextFrame(font, tooltipLines, tooltipX, tooltipY);
            tooltipLines = null;
        }
    }

    private void draw(GuiGraphicsExtractor g, int mouseX, int mouseY, int mx, int my) {
        g.pose().pushMatrix();
        g.pose().scale(scale, scale);
        if (booting()) powerScreen.boot(g, font, left, top, W, H);
        else shell.render(g, mx, my);
        g.nextStratum();
        if (computer.viewOnly) {
            String s = tr("Nur ansehen");
            int w = font.width(s) + 12, x = left + (W - w) / 2;
            Theme.card(g, x, top + 2, w, 13, 3, Theme.PANEL_LIGHT, Theme.WARN);
            g.text(font, s, x + 6, top + 5, Theme.WARN, false);
        }
        toast.draw(g, font, left + W - 8, top + H - 26);
        if (dialog != null) {
            if (dialog.closed) dialog = null;
            else dialog.render(g, font, (int) (width / scale), (int) (height / scale), (int) (mouseX / scale), (int) (mouseY / scale));
        }
        g.pose().popMatrix();
    }

    /** Name des Computers, ohne Label seine Bauform. */
    String computerName() {
        return !computer.label.isEmpty() ? computer.label : minecraft.level == null ? "Computer" : minecraft.level.getBlockState(computer.pos).getBlock().getName().getString();
    }

    int stateColor() {
        return switch (computer.state) {
            case ClientComputer.RUNNING -> Theme.OK;
            case ClientComputer.CRASHED -> Theme.BAD;
            default -> Theme.MUTED;
        };
    }

    /** Uhrzeit der Welt, z. B. „14:32“. */
    String clock() {
        long t = minecraft.level == null ? 0 : Math.floorMod(minecraft.level.getOverworldClockTime() + 6000, 24000L);
        return String.format("%02d:%02d", t / 1000, t % 1000 * 60 / 1000);
    }

    long day() {
        return minecraft.level == null ? 0 : minecraft.level.getOverworldClockTime() / 24000;
    }

    String playerName() {
        return minecraft.getUser().getName();
    }

    void drawPowerOff(GuiGraphicsExtractor g, int cx, int cy, int mx, int my) {
        powerScreen.off(g, font, turnOn, cx, cy, mx, my);
    }

    /** Mit eigenem Startbildschirm; nur „Klassisch“ fährt im Terminal hoch. */
    private boolean booting() {
        return computer.isBooting() && shown != OsSettings.Style.KLASSISCH;
    }

    private boolean noDesktop() {
        return computer.state == ClientComputer.OFF || booting();
    }

    // ------------------------------------------------------------------ Eingabe

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        double mx = e.x() / scale, my = e.y() / scale;
        if (dialog != null) return dialog.mouseClicked(mx, my);
        if (computer.state == ClientComputer.OFF) {
            turnOn.click(mx, my);
            return true;
        }
        if (booting()) return true;
        dragButton = e.button();
        shell.mouseClicked(mx, my, e.button(), doubleClick);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragButton = -1;
        if (dialog == null && !noDesktop()) shell.mouseReleased(e.x() / scale, e.y() / scale, e.button());
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dialog == null && dragButton >= 0 && !noDesktop()) shell.mouseDragged(e.x() / scale, e.y() / scale, e.button());
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (dialog == null && !noDesktop()) shell.mouseScrolled(x / scale, y / scale, sy);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (dialog != null) return dialog.keyPressed(e);
        if (e.isEscape()) {
            if (shell.focused() == wiki && wiki.keyPressed(e)) return true; // Esc leert zuerst die Wiki-Suche
            if (shell.focused() == editor && editor.escape()) return true;   // … und schließt zuerst die Vorschläge
            return super.keyPressed(e);
        }
        if (computer.state == ClientComputer.OFF) return true;
        if (booting()) return terminal.keyPressed(e);
        if (!shell.keyPressed(e) && shell.focused() != null) shell.focused().keyPressed(e);
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent e) {
        if (dialog == null && shell.focused() != null) shell.focused().keyReleased(e);
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        if (dialog != null) return dialog.charTyped(e);
        if (booting()) return terminal.charTyped(e);
        if (computer.state != ClientComputer.OFF && !shell.charTyped(e.codepointAsString()) && shell.focused() != null) shell.focused().charTyped(e);
        return true;
    }

    @Override
    public void onClose() {
        if (editor.hasUnsaved() || blueprint.hasUnsaved() || paint.hasUnsaved()) {
            confirm(tr("Ungespeicherte Änderungen"), tr("Ohne Speichern schließen?"), tr("Schließen"), super::onClose);
            return;
        }
        super.onClose();
    }

    @Override
    public void removed() {
        if (shell != null) shell.close();
        minecraft.onTextInputFocusChange(this, false);
        send(ComputerActionPayload.CLOSE);
        if (ClientComputer.current() == computer) ClientComputer.clear();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
