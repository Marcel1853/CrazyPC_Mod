package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.machine.MachineUpgrade;
import de.marcel1853.crazypc.smelter.RedstoneMode;
import de.marcel1853.crazypc.smelter.SmelterMenu;
import de.marcel1853.crazypc.smelter.SmelterStatus;
import de.marcel1853.crazypc.smelter.SmelterTier;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static de.marcel1853.crazypc.Lang.tr;

/** Fenster des Schmelzofens: links Strom oder Feuer und Thermometer, in der Mitte die Reihen, rechts die Knöpfe. */
public class SmelterScreen extends de.marcel1853.crazypc.port.PortContainerScreen<SmelterMenu> {
    private static final int BAR_Y = 21, BAR_H = 52, BAR_W = 8, POWER_X = 9, FIRE_Y = 37;
    private static final int BUTTON_X = 152, BUTTON_Y = 20, BUTTON_STEP = 18, SIZE = 16, ARROW_Y = 41;
    private static final int COLD = 0xFF4C78C8, WARM = 0xFFFF8A2A, HOT = 0xFFFFE08A;
    private final UpgradePanel upgrades = new UpgradePanel(menu.tier.upgrades, menu::count, u -> MachineUpgrade.MAX);

    public SmelterScreen(SmelterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    protected void init() {
        super.init();
        place();
    }

    private void place() {
        menu.open = UpgradePanel.open();
        leftPos = upgrades.place(width, imageWidth, topPos);
    }

    /** Fläche der Upgrades, JEI rückt dafür zur Seite. */
    public Rect2i panelArea() {
        return upgrades.area();
    }

    /** Alle Pfeile, im Fenster gemessen. */
    public Rect2i arrowArea() {
        return new Rect2i(SmelterMenu.rowX(menu.tier, 0), ARROW_Y, menu.tier.rows * SmelterMenu.ROW_W, 12);
    }

    private int heatX() {
        return menu.tier.burns() ? 31 : 21;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = leftPos, y = topPos;
        upgrades.draw(g, font, mouseX, mouseY);
        Theme.window(g, x, y, imageWidth, imageHeight);
        for (int i = 0; i < menu.tier.rows; i++) row(g, x + SmelterMenu.rowX(menu.tier, i), y, i);
        if (menu.tier.burns()) {
            boolean empty = !menu.getSlot(menu.tier.fuelSlot()).hasItem();
            MachineScreen.slot(g, x + SmelterMenu.FUEL_X - 1, y + SmelterMenu.FUEL_Y - 1, empty ? Theme.alpha(WARM, 0x66) : WARM);
            GeneratorScreen.flame(g, x + SmelterMenu.FUEL_X + 1, y + FIRE_Y, menu.burning());
        } else {
            bar(g, x + POWER_X, y, menu.energy() / (double) SmelterTier.CAPACITY, menu.status() == SmelterStatus.NO_POWER ? Theme.BAD : Theme.WARN);
        }
        thermometer(g, x + heatX(), y + BAR_Y);
        UpgradePanel.split(g, x + BUTTON_X, y + BUTTON_Y, SIZE, menu.split(), button(mouseX, mouseY) == SmelterMenu.SPLIT);
        power(g, x + BUTTON_X, y + BUTTON_Y + BUTTON_STEP, button(mouseX, mouseY) == SmelterMenu.POWER);
        torch(g, x + BUTTON_X, y + BUTTON_Y + 2 * BUTTON_STEP, button(mouseX, mouseY) == SmelterMenu.REDSTONE);
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 9; col++) MachineScreen.slot(g, x + 7 + col * 18, y + (row < 3 ? 83 + row * 18 : 141), Theme.BORDER);
        }
        g.fill(x + 8, y + 79, x + imageWidth - 8, y + 80, Theme.BORDER);
    }

    private void row(GuiGraphicsExtractor g, int x, int y, int row) {
        MachineScreen.slot(g, x - 1, y + SmelterMenu.ROW_IN - 1, Theme.BORDER);
        int out = menu.blocked(row) ? Theme.WARN : menu.getSlot(row * 2 + 1).hasItem() ? Theme.OK : Theme.ACCENT_DARK;
        MachineScreen.slot(g, x - 1, y + SmelterMenu.ROW_OUT - 1, out);
        MachineScreen.down(g, x + 8, y + ARROW_Y, 1, Theme.BORDER);
        MachineScreen.down(g, x + 8, y + ARROW_Y, menu.progress(row), WARM);
    }

    private static void bar(GuiGraphicsExtractor g, int x, int y, double fill, int color) {
        Theme.card(g, x, y + BAR_Y, BAR_W, BAR_H, 2, Theme.SLOT, Theme.BORDER);
        int h = (int) Math.round((BAR_H - 2) * Math.clamp(fill, 0, 1));
        g.fill(x + 1, y + BAR_Y + BAR_H - 1 - h, x + BAR_W - 1, y + BAR_Y + BAR_H - 1, color);
    }

    /** Je höher, desto heller glüht es. */
    private void thermometer(GuiGraphicsExtractor g, int x, int y) {
        Theme.card(g, x, y, BAR_W, BAR_H, 2, Theme.SLOT, Theme.BORDER);
        int inner = BAR_H - 2, h = (int) Math.round(inner * Math.clamp(menu.heat(), 0, 1));
        for (int i = 0; i < h; i++) {
            double t = i / (double) inner;
            int c = t < 0.3 ? Theme.mix(COLD, WARM, t / 0.3) : Theme.mix(WARM, HOT, (t - 0.3) / 0.7);
            g.fill(x + 1, y + BAR_H - 2 - i, x + BAR_W - 1, y + BAR_H - 1 - i, c);
        }
    }

    /** Ein und aus: Kreis mit Strich. */
    private void power(GuiGraphicsExtractor g, int x, int y, boolean hover) {
        int c = UpgradePanel.button(g, x, y, SIZE, menu.enabled(), hover);
        g.fill(x + 5, y + 12, x + 11, y + 13, c);
        g.fill(x + 3, y + 6, x + 4, y + 11, c);
        g.fill(x + 12, y + 6, x + 13, y + 11, c);
        g.fill(x + 4, y + 11, x + 5, y + 12, c);
        g.fill(x + 11, y + 11, x + 12, y + 12, c);
        g.fill(x + 4, y + 5, x + 5, y + 6, c);
        g.fill(x + 11, y + 5, x + 12, y + 6, c);
        g.fill(x + 7, y + 3, x + 9, y + 8, c);
    }

    /** Redstone-Fackel: leuchtet, wenn ein Signal nötig ist, ist durchgestrichen, wenn es egal ist. */
    private void torch(GuiGraphicsExtractor g, int x, int y, boolean hover) {
        RedstoneMode mode = menu.mode();
        UpgradePanel.button(g, x, y, SIZE, false, hover);
        g.fill(x + 7, y + 7, x + 9, y + 13, 0xFF8A6A3C);
        g.fill(x + 6, y + 3, x + 10, y + 7, mode == RedstoneMode.START ? 0xFFFF4A3A : 0xFF6E2A24);
        if (mode == RedstoneMode.START) g.fill(x + 7, y + 4, x + 9, y + 6, 0xFFFFC0B0);
        if (mode == RedstoneMode.IGNORE) for (int i = 3; i < 13; i++) g.fill(x + i, y + i, x + i + 1, y + i + 1, Theme.MUTED);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 7, Theme.TEXT, false);
        SmelterStatus s = menu.status();
        int color = switch (s) {
            case WORKING -> Theme.OK;
            case HEATING -> WARM;
            case FULL -> Theme.WARN;
            case NO_POWER, NO_FUEL, INCOMPLETE -> Theme.BAD;
            default -> Theme.MUTED;
        };
        String state = tr(s.label);
        int sw = font.width(state);
        Theme.dot(g, imageWidth - 14 - sw, 10, color);
        g.text(font, state, imageWidth - 8 - sw, 7, Theme.MUTED, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        String tip = tip(mouseX, mouseY);
        if (tip != null) g.setTooltipForNextFrame(font, font.split(Component.literal(tip), 180), mouseX, mouseY);
    }

    private String tip(int mx, int my) {
        if (!menu.tier.burns() && isHovering(POWER_X, BAR_Y, BAR_W, BAR_H, mx, my)) {
            return tr("Strom") + ": " + String.format(Lang.locale(), "%,d / %,d FE, %,d FE/t", menu.energy(), SmelterTier.CAPACITY, menu.usage());
        }
        if (isHovering(heatX(), BAR_Y, BAR_W, BAR_H, mx, my)) {
            return tr("Hitze") + ": " + String.format(Lang.locale(), "%,d / %,d °C", menu.tier.temperature(menu.heat()), menu.tier.degrees);
        }
        switch (button(mx, my)) {
            case SmelterMenu.SPLIT -> {
                return menu.split() ? tr("Verteilen: an. Alles verteilt sich gleichmäßig auf die Reihen") : tr("Verteilen: aus. Alles bleibt in dem Platz, in den du es legst");
            }
            case SmelterMenu.POWER -> {
                return menu.enabled() ? tr("Ofen ist eingeschaltet") : tr("Ofen ist ausgeschaltet");
            }
            case SmelterMenu.REDSTONE -> {
                return tr(menu.mode().label);
            }
            default -> {
            }
        }
        if (!UpgradePanel.open() && upgrades.over(mx, my)) return tr("Upgrades");
        if (hoveredSlot == null || hoveredSlot.hasItem()) return null;
        if (menu.tier.burns() && hoveredSlot.index == menu.tier.fuelSlot()) return tr("Kohle, Holzkohle, Holz – alles, was im Ofen brennt");
        for (MachineUpgrade u : menu.tier.upgrades) if (hoveredSlot.index == menu.tier.upgradeSlot(u)) return upgrades.help(u);
        return null;
    }

    /** Knopf unter der Maus oder −1. */
    private int button(double mx, double my) {
        for (int i = 0; i < 3; i++) if (isHovering(BUTTON_X, BUTTON_Y + i * BUTTON_STEP, SIZE, SIZE, mx, my)) return i;
        return -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (menu.getCarried().isEmpty() && upgrades.over(e.x(), e.y())) {
            UpgradePanel.toggle();
            place();
            return true;
        }
        int b = button(e.x(), e.y());
        if (b >= 0 && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, b);
            return true;
        }
        return super.mouseClicked(e, doubleClick);
    }

    /** Klick auf das Feld neben dem Fenster gilt nicht als „außerhalb“. */
    @Override
    protected boolean hasClickedOutside(double mx, double my, int left, int top, int button) {
        return !panelArea().contains((int) mx, (int) my) && super.hasClickedOutside(mx, my, left, top, button);
    }
}
