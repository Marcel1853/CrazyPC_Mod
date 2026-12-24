package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.block.ChunkAnchorBlockEntity;
import de.marcel1853.crazypc.block.ChunkAnchorBlockEntity.Status;
import de.marcel1853.crazypc.menu.ChunkAnchorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Fenster des Chunk-Ankers im CrazyOS-Stil: Karte 7 × 7 zum Anklicken (oben = Norden), Größen, an/aus, Strom. */
public class ChunkAnchorScreen extends AbstractContainerScreen<ChunkAnchorMenu> {
    private static final int SIZE = ChunkAnchorBlockEntity.SIZE, CELL = 14, MAP_X = 8, MAP_Y = 32, SIDE_X = 114, SIDE_W = 74;

    private final List<FlatButton> buttons = new ArrayList<>();
    private final FlatButton toggle = new FlatButton("", Theme.ACCENT, false, () -> press(ChunkAnchorMenu.TOGGLE));

    public ChunkAnchorScreen(ChunkAnchorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 196, 176);
        for (int r = 0; r <= ChunkAnchorBlockEntity.RADIUS; r++) {
            int id = ChunkAnchorMenu.SQUARE + r, n = 2 * r + 1;
            buttons.add(new FlatButton(n + " × " + n, Theme.ACCENT, false, () -> press(id)));
        }
        buttons.add(toggle);
    }

    @Override
    protected void init() {
        super.init();
        for (int r = 0; r < 4; r++) buttons.get(r).at(leftPos + SIDE_X + r % 2 * 38, topPos + MAP_Y + r / 2 * 18, 36, 15);
        toggle.at(leftPos + SIDE_X, topPos + MAP_Y + 40, SIDE_W, 16);
    }

    private void press(int id) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    /** Chunk unter der Maus oder −1. */
    private int cellAt(double mx, double my) {
        double x = mx - leftPos - MAP_X, y = my - topPos - MAP_Y;
        if (x < 0 || y < 0 || x >= SIZE * CELL || y >= SIZE * CELL) return -1;
        return (int) y / CELL * SIZE + (int) x / CELL;
    }

    private static String number(int n) {
        return String.format(de.marcel1853.crazypc.Lang.locale(), "%,d", n);
    }

    private int drain() {
        return Long.bitCount(menu.selected()) * ChunkAnchorBlockEntity.PER_CHUNK;
    }

    private boolean running() {
        return menu.status() == Status.RUNNING || menu.status() == Status.PC_OUTSIDE;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = leftPos, y = topPos, hover = menu.hasComputer() ? cellAt(mouseX, mouseY) : -1;
        Theme.window(g, x, y, imageWidth, imageHeight);
        long mask = menu.selected();
        int center = ChunkAnchorBlockEntity.index(0, 0), lit = running() ? Theme.OK : menu.hasComputer() ? Theme.ACCENT : Theme.MUTED;
        for (int i = 0; i < SIZE * SIZE; i++) {
            int cx = x + MAP_X + i % SIZE * CELL, cy = y + MAP_Y + i / SIZE * CELL;
            boolean on = (mask & 1L << i) != 0;
            int fill = on ? Theme.mix(Theme.SLOT, lit, i == hover ? 0.6 : 0.4) : i == hover ? Theme.PANEL_LIGHT : Theme.SLOT;
            Theme.card(g, cx, cy, CELL - 1, CELL - 1, 2, fill, on ? lit : Theme.BORDER);
            if (i == center) g.fill(cx + 4, cy + 4, cx + 9, cy + 9, Theme.TEXT);   // hier steht der Anker
        }
        toggle.label = menu.enabled() ? tr("Ausschalten") : tr("Einschalten");
        toggle.primary = !menu.enabled();
        if (menu.hasComputer()) for (FlatButton b : buttons) b.draw(g, font, mouseX, mouseY);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 7, Theme.TEXT, false);
        Status s = menu.status();
        String state = tr(s == Status.PC_OUTSIDE ? Status.RUNNING.text : s.text);
        int sw = font.width(state), color = switch (s) {
            case RUNNING -> Theme.OK;
            case PC_OUTSIDE -> Theme.WARN;
            case OFF -> Theme.MUTED;
            default -> Theme.BAD;
        };
        Theme.dot(g, imageWidth - 14 - sw, 10, color);
        g.text(font, state, imageWidth - 8 - sw, 7, Theme.MUTED, false);
        g.text(font, tr("Chunks (oben: Norden)"), MAP_X, 21, Theme.MUTED, false);
        if (menu.hasComputer()) {
            int n = Long.bitCount(menu.selected());
            g.text(font, n == 1 ? "1 Chunk" : n + " Chunks", SIDE_X, MAP_Y + 64, Theme.TEXT, false);
            g.text(font, number(drain()) + " FE/t", SIDE_X, MAP_Y + 76, running() ? Theme.WARN : Theme.MUTED, false);
        } else {
            int row = 0;
            for (var line : font.split(Component.literal(tr("Zum Einstellen einen laufenden Computer daneben oder ans selbe Netz stellen.")), SIDE_W)) {
                g.text(font, line, SIDE_X, MAP_Y + 10 * row++, Theme.MUTED, false);
            }
        }
        double fill = menu.energy() / (double) ChunkAnchorBlockEntity.CAPACITY;
        Theme.gauge(g, font, 8, 136, imageWidth - 16, tr("Strom"), number(menu.energy()) + " FE", fill, fill < 0.1 ? Theme.BAD : Theme.ACCENT);
        String hint = switch (s) {
            case PC_OUTSIDE -> tr("Computer steht in keinem Feld!");
            case NO_POWER -> tr("Zu wenig Strom für die Auswahl");
            default -> tr("Je Chunk ") + ChunkAnchorBlockEntity.PER_CHUNK + " FE/t";
        };
        g.text(font, hint, 8, 158, s == Status.PC_OUTSIDE || s == Status.NO_POWER ? Theme.WARN : Theme.MUTED, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        int i = cellAt(mouseX, mouseY);
        String tip = null;
        if (i >= 0) {
            tip = i == ChunkAnchorBlockEntity.index(0, 0) ? tr("Chunk des Ankers (immer geladen)")
                    : (menu.selected() & 1L << i) != 0 ? tr("gewählt") : tr("nicht gewählt");
        } else if (menu.status() == Status.PC_OUTSIDE && mouseY >= topPos + 154 && mouseY < topPos + 170 && mouseX >= leftPos && mouseX < leftPos + imageWidth) {
            tip = tr("Ist kein Spieler in der Nähe, wird der Computer nicht mehr geladen und der Anker geht aus. Wähle den Chunk des Computers mit aus.");
        }
        if (tip != null) g.setTooltipForNextFrame(font, font.split(Component.literal(tip), 180), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (menu.hasComputer()) {
            int i = cellAt(e.x(), e.y());
            if (i >= 0) {
                if (i != ChunkAnchorBlockEntity.index(0, 0)) press(i);
                return true;
            }
            for (FlatButton b : buttons) if (b.click(e.x(), e.y())) return true;
        }
        return super.mouseClicked(e, doubleClick);
    }
}
