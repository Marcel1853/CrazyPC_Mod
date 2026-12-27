package de.marcel1853.crazypc.client.wiki;

import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Fenster des CrazyPC-Handbuchs (Rechtsklick mit dem Handbuch-Item). */
public class WikiScreen extends Screen {
    private static final int BAR = 18;
    private final WikiView view = new WikiView(
            uri -> net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(this, uri, true));
    private final net.minecraft.world.item.ItemStack icon = new net.minecraft.world.item.ItemStack(
            de.marcel1853.crazypc.core.init.ModItems.MANUAL.get());
    private int left, top, winW, winH;

    public WikiScreen() {
        super(Component.translatable("item.crazypc.manual"));
    }

    public static void open() {
        WikiPages.reload(); // frisch einlesen: Ressourcenpakete und F3+T wirken sofort
        Minecraft.getInstance().gui.setScreen(new WikiScreen());
    }

    /** Öffnet gleich diese Seite. */
    public static void open(String page) {
        WikiPages.reload();
        WikiScreen s = new WikiScreen();
        Minecraft.getInstance().gui.setScreen(s);
        s.view.open(page);
    }

    @Override
    protected void init() {
        winW = Math.min(width - 16, 560);
        winH = Math.min(height - 16, 340);
        left = (width - winW) / 2;
        top = (height - winH) / 2;
        view.layout(left + 1, top + BAR, winW - 2, winH - BAR - 1);
        minecraft.onTextInputFocusChange(this, true);   // sonst kommt in der Suche kein Buchstabe an
    }

    @Override
    public void removed() {
        minecraft.onTextInputFocusChange(this, false);
        super.removed();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        super.extractRenderState(g, mx, my, a);
        Theme.window(g, left, top, winW, winH);
        g.pose().pushMatrix();
        g.pose().translate(left + 6, top + 4);
        g.pose().scale(0.625f, 0.625f);
        g.item(icon, 0, 0);
        g.pose().popMatrix();
        g.text(font, getTitle(), left + 20, top + 6, Theme.TEXT, false);
        String hint = WikiPages.tr("wiki.crazypc.hint");
        g.text(font, hint, left + winW - 8 - font.width(hint), top + 6, Theme.MUTED, false);
        view.render(g, mx, my);
        if (view.hoverText() != null) g.setTooltipForNextFrame(Component.literal(view.hoverText()), mx, my);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        return view.mouseClicked(e.x(), e.y(), e.button()) || super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        return view.mouseScrolled(mx, my, sy);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        return view.keyPressed(e) || super.keyPressed(e);
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        return view.charTyped(e);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
