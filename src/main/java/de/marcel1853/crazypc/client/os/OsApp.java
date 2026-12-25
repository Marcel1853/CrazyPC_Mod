package de.marcel1853.crazypc.client.os;

import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import de.marcel1853.crazypc.port.CharacterEvent;
import de.marcel1853.crazypc.port.KeyEvent;

/**
 * Eine App in CrazyOS. Koordinaten sind Design-Pixel des Desktops; x, y, w, h ist die Fläche der App.
 * Alle Eingabe-Methoden liefern true, wenn die App das Ereignis verbraucht hat.
 */
public abstract class OsApp {
    protected final DesktopScreen os;
    protected int x, y, w, h;

    protected OsApp(DesktopScreen os) {
        this.os = os;
    }

    public abstract String title();

    /** Symbol in der App-Leiste (in einem 14×14-Feld ab cx, cy). */
    public abstract void drawIcon(GuiGraphicsExtractor g, int cx, int cy, int color);

    /** Farbe des Symbols auf Schreibtisch und Startseite. */
    int color() {
        return 0xFF98A2B8;
    }

    /** Kleinste sinnvolle Größe als Fenster. */
    int minW() {
        return 440;
    }

    int minH() {
        return 252;
    }

    public void layout(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    public abstract void render(GuiGraphicsExtractor g, int mx, int my);

    /** Wird aufgerufen, wenn die App in den Vordergrund kommt. */
    public void onShow() {
    }

    public void tick() {
    }

    public boolean mouseClicked(double mx, double my, int button, boolean doubleClick) {
        return false;
    }

    public boolean mouseReleased(double mx, double my, int button) {
        return false;
    }

    public boolean mouseDragged(double mx, double my, int button) {
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double amount) {
        return false;
    }

    public boolean keyPressed(KeyEvent e) {
        return false;
    }

    public boolean keyReleased(KeyEvent e) {
        return false;
    }

    public boolean charTyped(CharacterEvent e) {
        return false;
    }

    protected Font font() {
        return os.font();
    }

    protected boolean inside(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    protected static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
