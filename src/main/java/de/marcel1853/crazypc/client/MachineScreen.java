package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.machine.MachineBlockEntity;
import de.marcel1853.crazypc.machine.MachineMenu;
import de.marcel1853.crazypc.machine.MachineUpgrade;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static de.marcel1853.crazypc.Lang.tr;

/** Fenster der Maschinen im CrazyOS-Stil; rechts klappt ein Feld mit den Upgrades auf. */
public class MachineScreen extends de.marcel1853.crazypc.port.PortContainerScreen<MachineMenu> {
    private static final int ARROW_X = 98, ARROW_Y = 38, ARROW_W = 26, ARROW_H = 10, DOWN_Y = 40, DOWN_H = 12;
    private static final int BAR_X = 9, SPLIT_X = 6, SPLIT_Y = 58, SPLIT_SIZE = 16;
    private final UpgradePanel upgrades = new UpgradePanel(menu.kind.upgrades, menu::count, u -> u.max(menu.kind));

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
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

    /** Lasche oder aufgeklapptes Feld auf dem Bildschirm; auch JEI hält diese Fläche frei. */
    public Rect2i panelArea() {
        return upgrades.area();
    }

    /** Der Pfeil oder alle Pfeile, im Fenster gemessen: Ein Klick zeigt in JEI alle Rezepte. */
    public Rect2i arrowArea() {
        int n = menu.lanes();
        return n == 1 ? new Rect2i(ARROW_X, ARROW_Y, ARROW_W, ARROW_H) : new Rect2i(MachineMenu.laneX(0, n), DOWN_Y, n * MachineMenu.LANE_W, DOWN_H);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        menu.arrange();
        int x = leftPos, y = topPos, lanes = menu.lanes();
        upgrades.draw(g, font, mouseX, mouseY);
        Theme.window(g, x, y, imageWidth, imageHeight);
        if (lanes == 1) row(g, x, y);
        else for (int i = 0; i < lanes; i++) lane(g, x + MachineMenu.laneX(i, lanes), y, i);
        power(g, x + BAR_X, y + (lanes == 1 ? 24 : 20), lanes == 1 ? 46 : 34);
        if (lanes > 1) UpgradePanel.split(g, x + SPLIT_X, y + SPLIT_Y, SPLIT_SIZE, menu.split(), overSplit(mouseX, mouseY));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) slot(g, x + 7 + col * 18, y + 83 + row * 18, Theme.BORDER);
        }
        for (int col = 0; col < 9; col++) slot(g, x + 7 + col * 18, y + 141, Theme.BORDER);
        g.fill(x + 8, y + 79, x + imageWidth - 8, y + 80, Theme.BORDER);
    }

    /** Nur eine Reihe: quer wie am Ofen, beim Montageautomaten mit sechs Eingängen. */
    private void row(GuiGraphicsExtractor g, int x, int y) {
        for (int i = 0; i < menu.kind.inputs; i++) slot(g, x + MachineMenu.inputX(menu.kind, i) - 1, y + MachineMenu.inputY(menu.kind, i) - 1, Theme.BORDER);
        Theme.card(g, x + MachineMenu.OUT_X - 4, y + MachineMenu.OUT_Y - 4, 24, 24, 4, Theme.SLOT, outColor(0));
        arrow(g, x + ARROW_X, y + ARROW_Y, 1, Theme.BORDER);
        arrow(g, x + ARROW_X, y + ARROW_Y, menu.progress(0), Theme.ACCENT);
    }

    private void lane(GuiGraphicsExtractor g, int x, int y, int lane) {
        slot(g, x - 1, y + MachineMenu.LANE_IN - 1, Theme.BORDER);
        slot(g, x - 1, y + MachineMenu.LANE_OUT - 1, outColor(lane));
        down(g, x + 8, y + DOWN_Y, 1, Theme.BORDER);
        down(g, x + 8, y + DOWN_Y, menu.progress(lane), Theme.ACCENT);
    }

    private int outColor(int lane) {
        return menu.blocked(lane) ? Theme.WARN : menu.getSlot(menu.kind.out(lane)).hasItem() ? Theme.OK : Theme.ACCENT_DARK;
    }

    private void power(GuiGraphicsExtractor g, int x, int y, int height) {
        Theme.card(g, x, y, 8, height, 2, Theme.SLOT, Theme.BORDER);
        int h = (int) Math.round((height - 2) * Math.min(1, menu.energy() / (double) MachineBlockEntity.CAPACITY));
        g.fill(x + 1, y + height - 1 - h, x + 7, y + height - 1, menu.starved() ? Theme.BAD : Theme.WARN);
    }

    /** Pfeil nach rechts, von links bis zum Anteil fill gefüllt. */
    static void arrow(GuiGraphicsExtractor g, int x, int y, double fill, int color) {
        int w = (int) Math.round(ARROW_W * fill), head = ARROW_H / 2;
        for (int i = 0; i < w; i++) {
            int rest = ARROW_W - i;
            int half = rest <= head ? rest : i < ARROW_W - head ? 1 : head;
            g.fill(x + i, y + ARROW_H / 2 - half, x + i + 1, y + ARROW_H / 2 + half, color);
        }
    }

    /** Pfeil nach unten, x = Mitte. */
    static void down(GuiGraphicsExtractor g, int x, int y, double fill, int color) {
        int h = (int) Math.round(DOWN_H * fill);
        for (int i = 0; i < h; i++) {
            int half = DOWN_H - i <= 4 ? DOWN_H - i : 1;
            g.fill(x - half, y + i, x + half, y + i + 1, color);
        }
    }

    static void slot(GuiGraphicsExtractor g, int x, int y, int border) {
        Theme.card(g, x, y, 18, 18, 3, Theme.SLOT, border);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 7, Theme.TEXT, false);
        int lanes = menu.lanes();
        boolean works = false, full = false;
        for (int i = 0; i < lanes; i++) {
            works |= menu.works(i);
            full |= menu.blocked(i);
        }
        String state = menu.starved() ? tr("kein Strom") : works ? tr("arbeitet") : full ? tr("Ausgang voll") : tr("wartet");
        int color = menu.starved() ? Theme.BAD : works ? Theme.OK : full ? Theme.WARN : Theme.MUTED;
        int sw = font.width(state);
        Theme.dot(g, imageWidth - 14 - sw, 10, color);
        g.text(font, state, imageWidth - 8 - sw, 7, Theme.MUTED, false);
        String use = menu.usage() + " FE/t";
        g.text(font, use, imageWidth - 8 - font.width(use), lanes == 1 ? 66 : 43, Theme.MUTED, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        String tip = null;
        if (isHovering(BAR_X, 20, 8, menu.lanes() == 1 ? 50 : 34, mouseX, mouseY)) {
            tip = tr("Strom") + ": " + String.format(Lang.locale(), "%,d / %,d FE", menu.energy(), MachineBlockEntity.CAPACITY);
        } else if (overSplit(mouseX, mouseY)) {
            tip = menu.split() ? tr("Verteilen: an. Alles verteilt sich gleichmäßig auf die Reihen") : tr("Verteilen: aus. Alles bleibt in dem Platz, in den du es legst");
        } else if (!UpgradePanel.open() && upgrades.over(mouseX, mouseY)) {
            tip = tr("Upgrades");
        } else if (hoveredSlot != null && !hoveredSlot.hasItem()) {
            for (MachineUpgrade u : menu.kind.upgrades) if (hoveredSlot.index == menu.kind.upgradeSlot(u)) tip = upgrades.help(u);
        }
        if (tip != null) g.setTooltipForNextFrame(font, font.split(Component.literal(tip), 180), mouseX, mouseY);
    }

    private boolean overSplit(double mx, double my) {
        return menu.lanes() > 1 && isHovering(SPLIT_X, SPLIT_Y, SPLIT_SIZE, SPLIT_SIZE, mx, my);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (menu.getCarried().isEmpty() && upgrades.over(e.x(), e.y())) {
            UpgradePanel.toggle();
            place();
            return true;
        }
        if (overSplit(e.x(), e.y()) && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, MachineMenu.SPLIT);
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
