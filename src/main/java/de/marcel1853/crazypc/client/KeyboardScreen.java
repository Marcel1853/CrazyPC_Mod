package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.network.ComputerActionPayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.HashSet;
import java.util.Set;

/**
 * Tippmodus der Tastatur: kein Fenster, die Welt bleibt sichtbar. Alle Tasten gehen an den Computer,
 * das Ergebnis sieht man auf dem Monitor. Unten steht nur eine schmale Leiste; Esc beendet den Modus.
 * Über „Vorschau“ lässt sich ein kleines Bild des Computerbildschirms einblenden (falls kein Monitor dran ist).
 */
public class KeyboardScreen extends Screen {
    private final ClientComputer computer;
    private final Set<Integer> heldKeys = new HashSet<>();
    private boolean preview;
    private int previewX, previewY, previewW, previewH;

    public KeyboardScreen(ClientComputer computer) {
        super(Component.literal(tr("Tippmodus")));
        this.computer = computer;
    }

    @Override
    protected void init() {
        minecraft.onTextInputFocusChange(this, true);   // sonst kommen keine Buchstaben an
    }

    private void send(int action, int a, int b, String text) {
        ClientPacketDistributor.sendToServer(new ComputerActionPayload(computer.pos, computer.slot, action, a, b, 0, text));
    }

    // ---------------- Zeichnen ----------------

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        // absichtlich leer: kein Abdunkeln, kein Weichzeichner – man soll den Monitor sehen
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        boolean on = computer.isRunning();
        String name = computer.label.isEmpty() ? "Computer" : computer.label;
        String text = tr("Tippmodus · ") + name + (on ? "" : tr(" (aus)")) + tr("   Esc beendet · Strg+T bricht ab");
        String button = preview ? tr("Vorschau aus") : tr("Vorschau");
        int bw = font.width(button) + 10;
        int w = font.width(text) + 26 + bw, h = 16;
        int x = (width - w) / 2, y = height - h - 26;
        Theme.card(g, x, y, w, h, 4, Theme.WINDOW, Theme.BORDER);
        Theme.dot(g, x + 9, y + 8, on ? Theme.OK : Theme.MUTED);
        g.text(font, text, x + 16, y + 4, Theme.TEXT, false);
        previewX = x + w - bw - 3;
        previewY = y + 2;
        boolean hover = mouseX >= previewX && mouseX < previewX + bw && mouseY >= previewY && mouseY < previewY + h - 4;
        Theme.card(g, previewX, previewY, bw, h - 4, 3, hover ? Theme.PANEL_LIGHT : Theme.PANEL, Theme.ACCENT);
        g.text(font, button, previewX + 5, previewY + 2, Theme.TEXT, false);
        previewW = bw;
        previewH = h - 4;
        if (preview) drawPreview(g);
    }

    /** Kleines Bild des Computerbildschirms oben rechts (halbe Größe). */
    private void drawPreview(GuiGraphicsExtractor g) {
        var t = computer.terminal;
        int tw = t.getWidth() * TerminalView.CELL_W, th = t.getHeight() * TerminalView.CELL_H;
        float s = Math.min(0.5f, (width * 0.4f) / tw);
        int pw = (int) (tw * s), ph = (int) (th * s), px = width - pw - 8, py = 8;
        Theme.card(g, px - 3, py - 3, pw + 6, ph + 6, 4, Theme.SCREEN, Theme.BORDER);
        g.pose().pushMatrix();
        g.pose().translate(px, py);
        g.pose().scale(s, s);
        TerminalView.draw(g, font, t, 0, 0, true);
        g.pose().popMatrix();
    }

    // ---------------- Eingabe ----------------

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (e.x() >= previewX && e.x() < previewX + previewW && e.y() >= previewY && e.y() < previewY + previewH) {
            preview = !preview;
            return true;
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.isEscape()) return super.keyPressed(e);
        if (!computer.isRunning()) return true;
        if (e.hasControlDown() && e.key() == InputConstants.KEY_T) {
            send(ComputerActionPayload.TERMINATE, 0, 0, "");
            return true;
        }
        if (e.isPaste()) {
            String clip = minecraft.keyboardHandler.getClipboard();
            if (!clip.isEmpty()) send(ComputerActionPayload.PASTE, 0, 0, clip.length() > 4096 ? clip.substring(0, 4096) : clip);
            return true;
        }
        int key = KeyCodes.toComputer(e.key());
        if (key < 0) return true;
        boolean repeat = !heldKeys.add(key);
        send(ComputerActionPayload.KEY, key, repeat ? 1 : 0, "");
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent e) {
        int key = KeyCodes.toComputer(e.key());
        if (heldKeys.remove(key) && computer.isRunning()) send(ComputerActionPayload.KEY_UP, key, 0, "");
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        int cp = e.codepoint();
        if (computer.isRunning() && de.marcel1853.crazypc.computer.Unicode.typeable(cp)) send(ComputerActionPayload.CHAR, 0, 0, e.codepointAsString());
        return true;
    }

    @Override
    public void removed() {
        minecraft.onTextInputFocusChange(this, false);
        // gedrückte Tasten loslassen, damit im Programm nichts „hängen“ bleibt
        for (int key : heldKeys) send(ComputerActionPayload.KEY_UP, key, 0, "");
        heldKeys.clear();
        send(ComputerActionPayload.CLOSE, 0, 0, "");
        if (ClientComputer.current() == computer) ClientComputer.clear();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
