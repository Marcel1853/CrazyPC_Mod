package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.block.PartSlots;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.item.PartItem;
import de.marcel1853.crazypc.menu.ComputerMenu;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Einbau der Teile (Sneak + Rechtsklick): flaches, dunkles Fenster mit farbigen Steckplätzen. */
public class ComputerPartsScreen extends de.marcel1853.crazypc.port.PortContainerScreen<ComputerMenu> {
    private static final int SOUND_COLOR = 0xFFFFB347;
    private static final int[] SLOT_COLORS = {Theme.ACCENT, Theme.VIOLET, Theme.VIOLET, Theme.OK, 0xFF4DD8E6, 0xFF4DD8E6, 0xFFFF7AB6,
            Theme.VIOLET, Theme.VIOLET};
    private static final String SOUND_HINT = "Soundkarte (optional) – Musik über Lautsprecher und Subwoofer";
    private static final String[] SLOT_HINTS = {
            "CPU – bestimmt die Geschwindigkeit",
            "RAM – Arbeitsspeicher",
            "RAM – zweiter Steckplatz (optional)",
            "Speicher – HDD, SSD oder NVMe",
            "Kühlung – Lüfter, Kühlkörper oder Wasserkühler",
            "Kühlung – Lüfter, Kühlkörper oder Wasserkühler",
            "Grafikkarte (optional) – Farben, Pixelgrafik, mehr Monitore",
            "RAM – dritter Steckplatz (optional)",
            "RAM – vierter Steckplatz (optional)"
    };
    private FlatButton eject;

    public ComputerPartsScreen(ComputerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = leftPos, y = topPos;
        Theme.window(g, x, y, imageWidth, imageHeight);
        // Steckplätze für Teile
        int[][] pos = menu.slotPositions();
        for (int i = 0; i < menu.partSlots; i++) {
            int sx = x + pos[i][0] - 1, sy = y + pos[i][1] - 1;
            int color = i == PartSlots.soundSlot(menu.partSlots) ? SOUND_COLOR : SLOT_COLORS[i];
            boolean empty = menu.getSlot(i).getItem().isEmpty();
            if (isWaterBlock(i)) color = menu.waterFlowing() ? 0xFF3A8DFF : Theme.WARN;   // blau = Wasser fließt
            Theme.card(g, sx, sy, 18, 18, 3, Theme.SLOT, empty ? Theme.alpha(color, 0x66) : color);
            if (empty) Theme.round(g, sx + 7, sy + 7, 4, 4, 2, Theme.alpha(color, 0x55));
        }
        // Spielerinventar
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) slot(g, x + 7 + col * 18, y + 83 + row * 18);
        }
        for (int col = 0; col < 9; col++) slot(g, x + 7 + col * 18, y + 141);
        g.fill(x + 8, y + 79, x + imageWidth - 8, y + 80, Theme.BORDER);
    }

    private boolean isWaterBlock(int i) {
        return (i == 4 || i == 5) && menu.getSlot(i).getItem().getItem() instanceof PartItem p && p.kind == PartKind.WATER_BLOCK;
    }

    private static void slot(GuiGraphicsExtractor g, int x, int y) {
        Theme.card(g, x, y, 18, 18, 3, Theme.SLOT, Theme.BORDER);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 7, Theme.TEXT, false);
        boolean on = menu.isOn();
        String state = on ? tr("läuft") : tr("aus");
        int sw = font.width(state);
        Theme.dot(g, imageWidth - 14 - sw, 10, on ? Theme.OK : Theme.MUTED);
        g.text(font, state, imageWidth - 8 - sw, 7, Theme.MUTED, false);

        if (!menu.isBlade()) {
            g.centeredText(font, "CPU", 20, 49, Theme.MUTED);
            g.centeredText(font, "RAM", 53, 49, Theme.MUTED);
            g.centeredText(font, "GPU", 86, 49, Theme.MUTED);
            g.centeredText(font, tr("Ton"), 108, 49, Theme.MUTED);
            g.centeredText(font, "Disk", 133, 49, Theme.MUTED);
        }

        // kleine Messwerte
        int n = 1 + (menu.heatEnabled() ? 1 : 0) + (menu.energyEnabled() ? 1 : 0);
        int gap = 8, w = (imageWidth - 16 - gap * (n - 1)) / n, x = 8, y = 61;
        double cpu = menu.cpuUsage() / 100.0;
        Theme.gauge(g, font, x, y, w, "CPU", Math.round(cpu * 100) + " %", cpu, Theme.loadColor(cpu));
        x += w + gap;
        if (menu.heatEnabled()) {
            double t = menu.temperature();
            int c = t < 60 ? Theme.OK : t < 90 ? Theme.WARN : Theme.BAD;
            Theme.gauge(g, font, x, y, w, "Temp", String.format("%.0f°", t), (t - 20) / 90.0, c);
            x += w + gap;
        }
        if (menu.energyEnabled()) {
            double fill = menu.energy() / (double) menu.energyCapacity();
            Theme.gauge(g, font, x, y, w, "FE", String.format(de.marcel1853.crazypc.Lang.locale(), "%.1f/t", menu.energyUsage()), fill, fill < 0.15 ? Theme.BAD : Theme.ACCENT);
        }
    }

    @Override
    protected void init() {
        super.init();
        if (menu.isBlade()) {
            String label = tr("Entnehmen");
            int w = FlatButton.widthFor(font, label);
            eject = new FlatButton(label, Theme.WARN, false, () -> {
                if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ComputerMenu.BUTTON_EJECT);
            }).at(leftPos + imageWidth - w, topPos + imageHeight + 4, w, 14);
        }
    }

    @Override
    public boolean mouseClicked(de.marcel1853.crazypc.port.MouseButtonEvent event, boolean doubleClick) {
        if (eject != null && eject.click(event.x(), event.y())) return true;
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        if (eject != null) eject.draw(g, font, mouseX, mouseY);
        if (hoveredSlot != null && hoveredSlot.index < menu.partSlots && !hoveredSlot.hasItem()
                && hoveredSlot.container != minecraft.player.getInventory()) {
            g.setTooltipForNextFrame(font, Component.literal(tr(hoveredSlot.index == PartSlots.soundSlot(menu.partSlots) ? SOUND_HINT : SLOT_HINTS[hoveredSlot.index])), mouseX, mouseY);
        } else if (hoveredSlot != null && isWaterBlock(hoveredSlot.index)) {
            g.setTooltipForNextFrame(font, Component.literal(menu.waterFlowing() ? tr("Kühlwasser fließt")
                    : tr("Kein Kühlwasser – Pumpe mit Wasser und Radiator über eine Wasserleitung anschließen")), mouseX, mouseY);
        }
    }
}
