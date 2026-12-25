package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.machine.MachineBlockEntity;
import de.marcel1853.crazypc.machine.MachineMenu;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static de.marcel1853.crazypc.Lang.tr;

/** Fenster der Maschinen im CrazyOS-Stil. */
public class MachineScreen extends de.marcel1853.crazypc.port.PortContainerScreen<MachineMenu> {
    /** Pfeil zwischen Eingang und Ausgang; ein Klick darauf zeigt in JEI alle Rezepte. */
    public static final int ARROW_X = 98, ARROW_Y = 38, ARROW_W = 26, ARROW_H = 10;
    private static final int BAR_X = 9, BAR_Y = 24, BAR_H = 46;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = leftPos, y = topPos;
        Theme.window(g, x, y, imageWidth, imageHeight);
        for (int i = 0; i < menu.kind.inputs; i++) {
            Theme.card(g, x + MachineMenu.inputX(menu.kind, i) - 1, y + MachineMenu.inputY(menu.kind, i) - 1, 18, 18, 3, Theme.SLOT, Theme.BORDER);
        }
        boolean done = !menu.getSlot(menu.kind.inputs).getItem().isEmpty();
        Theme.card(g, x + MachineMenu.OUT_X - 4, y + MachineMenu.OUT_Y - 4, 24, 24, 4, Theme.SLOT, done ? Theme.OK : Theme.ACCENT_DARK);
        arrow(g, x + ARROW_X, y + ARROW_Y, 1, Theme.BORDER);
        arrow(g, x + ARROW_X, y + ARROW_Y, menu.progress(), Theme.ACCENT);
        // Strom: senkrechter Balken
        Theme.card(g, x + BAR_X, y + BAR_Y, 8, BAR_H, 2, Theme.SLOT, Theme.BORDER);
        int h = (int) Math.round((BAR_H - 2) * Math.min(1, menu.energy() / (double) MachineBlockEntity.CAPACITY));
        g.fill(x + BAR_X + 1, y + BAR_Y + BAR_H - 1 - h, x + BAR_X + 7, y + BAR_Y + BAR_H - 1, lowPower() ? Theme.BAD : Theme.WARN);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) slot(g, x + 7 + col * 18, y + 83 + row * 18);
        }
        for (int col = 0; col < 9; col++) slot(g, x + 7 + col * 18, y + 141);
        g.fill(x + 8, y + 79, x + imageWidth - 8, y + 80, Theme.BORDER);
    }

    private boolean lowPower() {
        return menu.energy() < menu.kind.usage;
    }

    /** Pfeil nach rechts, von links bis zum Anteil fill gefüllt. */
    private static void arrow(GuiGraphicsExtractor g, int x, int y, double fill, int color) {
        int w = (int) Math.round(ARROW_W * fill), head = ARROW_H / 2;
        for (int i = 0; i < w; i++) {
            int rest = ARROW_W - i;
            int half = rest <= head ? rest : i < ARROW_W - head ? 1 : head;
            g.fill(x + i, y + ARROW_H / 2 - half, x + i + 1, y + ARROW_H / 2 + half, color);
        }
    }

    private static void slot(GuiGraphicsExtractor g, int x, int y) {
        Theme.card(g, x, y, 18, 18, 3, Theme.SLOT, Theme.BORDER);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 7, Theme.TEXT, false);
        boolean full = menu.hasRecipe() && menu.progress() == 0 && !menu.getSlot(menu.kind.inputs).getItem().isEmpty() && !lowPower();
        String state = !menu.hasRecipe() ? tr("wartet") : lowPower() ? tr("kein Strom") : full ? tr("Ausgang voll") : tr("arbeitet");
        int color = !menu.hasRecipe() ? Theme.MUTED : lowPower() ? Theme.BAD : full ? Theme.WARN : Theme.OK;
        int sw = font.width(state);
        Theme.dot(g, imageWidth - 14 - sw, 10, color);
        g.text(font, state, imageWidth - 8 - sw, 7, Theme.MUTED, false);
        String use = menu.kind.usage + " FE/t";
        g.text(font, use, imageWidth - 8 - font.width(use), 66, Theme.MUTED, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        if (isHovering(BAR_X, BAR_Y, 8, BAR_H, mouseX, mouseY)) {
            g.setTooltipForNextFrame(font, Component.literal(tr("Strom") + ": " + String.format(Lang.locale(), "%,d / %,d FE",
                    menu.energy(), MachineBlockEntity.CAPACITY)), mouseX, mouseY);
        }
    }
}
