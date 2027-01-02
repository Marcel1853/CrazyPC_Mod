package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.block.AmbientGeneratorBlockEntity;
import de.marcel1853.crazypc.menu.AmbientGeneratorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Fenster von Wärmegenerator und Leere-Generator: Messwert, Leistung und Speicher. */
public class AmbientGeneratorScreen extends AbstractContainerScreen<AmbientGeneratorMenu> {
    private static final int HOT = 0xFFFF8A2A, VOID = 0xFFB07CFF;

    public AmbientGeneratorScreen(AmbientGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 200, 126);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        Theme.window(g, leftPos, topPos, imageWidth, imageHeight);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 7, Theme.TEXT, false);
        int value = menu.value(), rate = menu.rate(), energy = menu.energy(), max = AmbientGeneratorBlockEntity.MAX_RATE;
        boolean full = energy >= AmbientGeneratorBlockEntity.CAPACITY - 10;
        String state = full ? tr("voll") : rate > 0 ? tr("läuft") : tr("aus");
        int sw = font.width(state), w = imageWidth - 16;
        Theme.dot(g, imageWidth - 14 - sw, 10, full ? Theme.WARN : rate > 0 ? Theme.OK : Theme.MUTED);
        g.text(font, state, imageWidth - 8 - sw, 7, Theme.MUTED, false);
        if (menu.heat) Theme.gauge(g, font, 8, 24, w, tr("Umgebung"), value + " °C", Math.clamp(value / (double) AmbientGeneratorBlockEntity.MAX_TEMP, 0, 1), HOT);
        else Theme.gauge(g, font, 8, 24, w, tr("Offene Leere"), value + " %", Math.min(1, value / 100.0), VOID);
        Theme.gauge(g, font, 8, 50, w, tr("Leistung"), rate + " / " + max + " FE/t", rate / (double) max, rate >= max ? Theme.OK : Theme.ACCENT);
        Theme.gauge(g, font, 8, 76, w, tr("Strom"), String.format(Lang.locale(), "%,d FE", energy), energy / (double) AmbientGeneratorBlockEntity.CAPACITY,
                full ? Theme.WARN : Theme.ACCENT);
        String tip = rate >= max ? tr("Mehr geht nicht: Grenze erreicht") : menu.waste() > 0 ? tr("Vom Schmelzofen: ") + menu.waste() + " FE/t" : menu.heat ? tr("Mehr Lava rundherum = mehr Strom") : tr("Mehr Abgrund darunter = mehr Strom");
        g.text(font, tip, 8, 106, Theme.MUTED, false);
    }
}
