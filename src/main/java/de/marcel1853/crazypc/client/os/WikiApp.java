package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.client.wiki.WikiView;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import de.marcel1853.crazypc.port.CharacterEvent;
import de.marcel1853.crazypc.port.KeyEvent;

/** CrazyOS-App „Wiki“: dieselben Seiten wie das Handbuch-Item. */
public class WikiApp extends OsApp {
    private final WikiView view = new WikiView(this::openWeb);

    public WikiApp(DesktopScreen os) {
        super(os);
    }

    /** Eigener Dialog: Minecrafts Rückfrage würde CrazyOS schließen, und Ungespeichertes ginge verloren. */
    private void openWeb(java.net.URI uri) {
        os.confirm(tr("Im Browser öffnen?"), uri.toString(), tr("Öffnen"), () -> net.minecraft.Util.getPlatform().openUri(uri));
    }

    @Override
    public String title() {
        return "Wiki";
    }

    @Override
    int color() {
        return 0xFF56C2E6;
    }

    @Override
    int minW() {
        return 380;
    }

    @Override
    int minH() {
        return 200;
    }

    @Override
    public void drawIcon(GuiGraphicsExtractor g, int cx, int cy, int c) {
        // aufgeschlagenes Buch
        g.fill(cx + 1, cy + 3, cx + 6, cy + 12, c);
        g.fill(cx + 8, cy + 3, cx + 13, cy + 12, c);
        g.fill(cx + 6, cy + 4, cx + 8, cy + 13, c);
        g.fill(cx + 2, cy + 5, cx + 5, cy + 6, 0xFF151922);
        g.fill(cx + 2, cy + 8, cx + 5, cy + 9, 0xFF151922);
        g.fill(cx + 9, cy + 5, cx + 12, cy + 6, 0xFF151922);
        g.fill(cx + 9, cy + 8, cx + 12, cy + 9, 0xFF151922);
    }

    @Override
    public void onShow() {
        de.marcel1853.crazypc.client.wiki.WikiPages.reload();
    }

    @Override
    public void layout(int x, int y, int w, int h) {
        super.layout(x, y, w, h);
        view.layout(x, y, w - 1, h - 1);
    }

    @Override
    public void render(GuiGraphicsExtractor g, int mx, int my) {
        view.render(g, mx, my);
        if (view.hoverText() != null) os.tooltip(view.hoverText(), mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button, boolean doubleClick) {
        return view.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        return view.mouseScrolled(mx, my, amount);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        return view.keyPressed(e);
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        return view.charTyped(e);
    }
}
