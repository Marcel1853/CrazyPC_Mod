package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.block.GeneratorBlockEntity;
import de.marcel1853.crazypc.menu.GeneratorMenu;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;

/** Fenster des Kohlegenerators im CrazyOS-Stil: Brennstoffplatz mit Flamme, Ladebalken und Leistung. */
public class GeneratorScreen extends de.marcel1853.crazypc.port.PortContainerScreen<GeneratorMenu> {
    private static final int FIRE = 0xFFFF8A2A, FIRE_HOT = 0xFFFFD25A;

    public GeneratorScreen(GeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = leftPos, y = topPos;
        Theme.window(g, x, y, imageWidth, imageHeight);
        // Brennstoffplatz
        int sx = x + GeneratorMenu.FUEL_X - 1, sy = y + GeneratorMenu.FUEL_Y - 1;
        boolean empty = menu.getSlot(0).getItem().isEmpty();
        Theme.card(g, sx, sy, 18, 18, 3, Theme.SLOT, empty ? Theme.alpha(FIRE, 0x66) : FIRE);
        // Flamme darüber: füllt sich von unten nach der Restbrenndauer
        flame(g, x + GeneratorMenu.FUEL_X + 1, y + 22, menu.burning() ? menu.flame() : 0);
        // Spielerinventar
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) slot(g, x + 7 + col * 18, y + 83 + row * 18);
        }
        for (int col = 0; col < 9; col++) slot(g, x + 7 + col * 18, y + 141);
        g.fill(x + 8, y + 79, x + imageWidth - 8, y + 80, Theme.BORDER);
    }

    /** Stilisierte Flamme aus Streifen (14 × 16), Anteil fill leuchtet. */
    private static void flame(GuiGraphicsExtractor g, int x, int y, double fill) {
        int[] widths = {2, 4, 6, 8, 10, 10, 12, 12, 14, 14, 14, 12, 12, 10, 8, 6};
        int lit = (int) Math.ceil(fill * widths.length);
        for (int i = 0; i < widths.length; i++) {
            int w = widths[i], row = y + i;
            boolean on = widths.length - i <= lit;
            int color = on ? Theme.mix(FIRE_HOT, FIRE, i / (double) widths.length) : Theme.BORDER;
            g.fill(x + 7 - w / 2, row, x + 7 + (w + 1) / 2, row + 1, color);
        }
    }

    private static void slot(GuiGraphicsExtractor g, int x, int y) {
        Theme.card(g, x, y, 18, 18, 3, Theme.SLOT, Theme.BORDER);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 7, Theme.TEXT, false);
        int energy = menu.energy(), cap = menu.capacity();
        boolean full = energy + GeneratorBlockEntity.RATE > cap;
        String state = menu.burning() && !full ? tr("brennt") : full ? tr("voll") : tr("aus");
        int color = menu.burning() && !full ? Theme.OK : full ? Theme.WARN : Theme.MUTED;
        int sw = font.width(state);
        Theme.dot(g, imageWidth - 14 - sw, 10, color);
        g.text(font, state, imageWidth - 8 - sw, 7, Theme.MUTED, false);

        double fill = energy / (double) cap;
        Theme.gauge(g, font, 76, 26, 92, tr("Strom"), String.format(de.marcel1853.crazypc.Lang.locale(), "%,d FE", energy), fill,
                fill > 0.95 ? Theme.WARN : Theme.ACCENT);
        String rate = menu.burning() && !full ? "+" + GeneratorBlockEntity.RATE + " FE/t" : "0 FE/t";
        g.text(font, rate, 76, 50, menu.burning() && !full ? Theme.OK : Theme.MUTED, false);
        // rechtsbündig und kurz, damit es nicht in „Brennstoff“ unter dem Steckplatz läuft
        String store = tr("von ") + String.format(de.marcel1853.crazypc.Lang.locale(), "%,d", cap) + " FE";
        g.text(font, store, imageWidth - 8 - font.width(store), 62, Theme.MUTED, false);
        g.centeredText(font, tr("Brennstoff"), GeneratorMenu.FUEL_X + 8, 62, Theme.MUTED);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        if (hoveredSlot != null && hoveredSlot.index == 0 && !hoveredSlot.hasItem()) {
            g.setTooltipForNextFrame(font, Component.literal(tr("Kohle, Holzkohle, Holz – alles, was im Ofen brennt")), mouseX, mouseY);
        }
    }
}
