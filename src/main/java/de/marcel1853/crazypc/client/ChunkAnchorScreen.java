package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.block.ChunkAnchorBlockEntity;
import de.marcel1853.crazypc.block.ChunkAnchorBlockEntity.Status;
import de.marcel1853.crazypc.menu.ChunkAnchorMenu;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;

/** Fenster des Chunk-Ankers im CrazyOS-Stil: Karte 7 × 7 (oben = Norden), Zustand, Strom. Zeigt nur an, eingestellt wird per Programm. */
public class ChunkAnchorScreen extends de.marcel1853.crazypc.port.PortContainerScreen<ChunkAnchorMenu> {
    private static final int SIZE = ChunkAnchorBlockEntity.SIZE, CELL = 14, MAP_X = 8, MAP_Y = 32, SIDE_X = 114, SIDE_W = 74;

    public ChunkAnchorScreen(ChunkAnchorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 196, 176);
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
        int x = leftPos, y = topPos;
        Theme.window(g, x, y, imageWidth, imageHeight);
        long mask = menu.selected();
        int center = ChunkAnchorBlockEntity.index(0, 0), lit = running() ? Theme.OK : menu.hasComputer() ? Theme.ACCENT : Theme.MUTED;
        for (int i = 0; i < SIZE * SIZE; i++) {
            int cx = x + MAP_X + i % SIZE * CELL, cy = y + MAP_Y + i / SIZE * CELL;
            boolean on = (mask & 1L << i) != 0;
            int fill = on ? Theme.mix(Theme.SLOT, lit, 0.4) : Theme.SLOT;
            Theme.card(g, cx, cy, CELL - 1, CELL - 1, 2, fill, on ? lit : Theme.BORDER);
            if (i == center) g.fill(cx + 4, cy + 4, cx + 9, cy + 9, Theme.TEXT);   // hier steht der Anker
        }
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
        int n = Long.bitCount(menu.selected()), row = 0;
        g.text(font, n == 1 ? "1 Chunk" : n + " Chunks", SIDE_X, MAP_Y, Theme.TEXT, false);
        g.text(font, number(drain()) + " FE/t", SIDE_X, MAP_Y + 11, running() ? Theme.WARN : Theme.MUTED, false);
        for (var line : font.split(Component.literal(tr(menu.hasComputer() ? "Einstellen per Programm:" : "Braucht einen laufenden Computer daneben oder im selben Netz.")), SIDE_W))
            g.text(font, line, SIDE_X, MAP_Y + 28 + 10 * row++, Theme.MUTED, false);
        if (menu.hasComputer()) for (String f : new String[]{"setRadius(1)", "setEnabled(true)"})
            g.text(font, f, SIDE_X, MAP_Y + 32 + 10 * row++, Theme.ACCENT, false);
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
}
