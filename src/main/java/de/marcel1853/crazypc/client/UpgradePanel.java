package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.machine.MachineMenu;
import de.marcel1853.crazypc.machine.MachineUpgrade;
import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Rect2i;

import java.util.List;
import java.util.function.ToIntFunction;

import static de.marcel1853.crazypc.Lang.tr;

/** Das Feld mit den Upgrades rechts am Fenster der Maschinen und des Schmelzofens: Lasche oder aufgeklappt. */
public final class UpgradePanel {
    private static final int TAB_Y = 6, TAB_W = 16, TAB_H = 32;
    static final int WIDTH = 108;
    /** Bleibt für das nächste Fenster gemerkt, bis das Spiel beendet wird. */
    private static boolean open;
    private final List<MachineUpgrade> upgrades;
    private final ToIntFunction<MachineUpgrade> count, max;
    private int left, top, width;

    /** count = eingesetzt, max = höchstens so viele. */
    UpgradePanel(List<MachineUpgrade> upgrades, ToIntFunction<MachineUpgrade> count, ToIntFunction<MachineUpgrade> max) {
        this.upgrades = upgrades;
        this.count = count;
        this.max = max;
    }

    static boolean open() {
        return open;
    }

    static void toggle() {
        open = !open;
    }

    /** Linker Rand des Fensters; aufgeklappt rückt es nach links, falls rechts der Platz fehlt. */
    int place(int screen, int window, int top) {
        this.top = top;
        width = window;
        left = (screen - window) / 2;
        if (open) left = Math.max(2, Math.min(left, screen - window - WIDTH - 2));
        return left;
    }

    /** Die belegte Fläche auf dem Bildschirm; auch JEI hält sie frei. */
    Rect2i area() {
        return new Rect2i(left + width, top + TAB_Y, open ? WIDTH : TAB_W, height());
    }

    private int height() {
        return open ? 28 + upgrades.size() * MachineMenu.UPGRADE_H : TAB_H;
    }

    /** Lasche oder, aufgeklappt, die Kopfzeile des Feldes: ein Klick klappt um. */
    boolean over(double mx, double my) {
        int x = left + width, y = top + TAB_Y;
        return mx >= x && mx < x + (open ? WIDTH : TAB_W) && my >= y && my < y + (open ? 20 : TAB_H);
    }

    private static int color(MachineUpgrade u) {
        return switch (u) {
            case SPEED -> 0xFFFF9130;
            case FACTORY -> Theme.ACCENT;
            case ECO -> Theme.OK;
            case FUEL -> 0xFFFFC247;
            case INSULATION -> 0xFFE0876A;
        };
    }

    private static String name(MachineUpgrade u) {
        return switch (u) {
            case SPEED -> tr("Tempo");
            case FACTORY -> tr("Fabrik");
            case ECO -> tr("Stromsparen");
            case FUEL -> tr("Brennstoff");
            case INSULATION -> tr("Dämmung");
        };
    }

    private static String times(double v) {
        return tr("%s-fach").formatted(String.format(Lang.locale(), v == Math.rint(v) ? "%.0f" : "%.1f", v));
    }

    /** Was die eingesetzten Upgrades gerade bringen. */
    private String effect(MachineUpgrade u) {
        int n = count.applyAsInt(u);
        if (n == 0) return tr("leer");
        return switch (u) {
            case SPEED -> times(MachineUpgrade.speed(n));
            case FACTORY -> tr("%s Reihen").formatted(n + 1);
            case ECO, FUEL -> tr("%s %% weniger").formatted(n * MachineUpgrade.SAVING);
            case INSULATION -> tr("hält %s").formatted(times(1 + n));
        };
    }

    String help(MachineUpgrade u) {
        boolean fuel = upgrades.contains(MachineUpgrade.FUEL);
        return switch (u) {
            case SPEED -> fuel ? tr("Tempo-Upgrade: je Stück 50 % schneller, der Brennstoff reicht für gleich viel") : tr("Tempo-Upgrade: je Stück 50 % schneller, braucht entsprechend mehr Strom");
            case FACTORY -> tr("Fabrik-Upgrade: je Stück eine weitere Reihe, die gleichzeitig arbeitet");
            case ECO -> tr("Stromspar-Upgrade: je Stück 15 % weniger Strom");
            case FUEL -> tr("Brennstoff-Upgrade: je Stück 15 % weniger Brennstoff");
            case INSULATION -> tr("Dämm-Upgrade: heizt je Stück 50 % schneller auf und bleibt länger heiß");
        } + " (" + tr("höchstens ") + max.applyAsInt(u) + ")";
    }

    void draw(GuiGraphicsExtractor g, Font font, int mouseX, int mouseY) {
        int x = left + width, y = top + TAB_Y;
        boolean hover = over(mouseX, mouseY);
        if (!open) {
            Theme.card(g, x - 4, y, TAB_W + 4, TAB_H, 4, hover ? Theme.PANEL_LIGHT : Theme.PANEL, hover ? Theme.ACCENT : Theme.BORDER);
            for (int i = 0; i < 4; i++) g.fill(x + 7 - i, y + 6 + i, x + 9 + i, y + 7 + i, Theme.ACCENT);
            g.fill(x + 6, y + 10, x + 10, y + 14, Theme.ACCENT);
            for (MachineUpgrade u : upgrades) {
                int dx = x + 8 - upgrades.size() * 2 + upgrades.indexOf(u) * 4;
                g.fill(dx, y + 21, dx + 3, y + 24, count.applyAsInt(u) > 0 ? color(u) : Theme.BORDER);
            }
            return;
        }
        Theme.window(g, x - 4, y, WIDTH + 4, height());
        g.text(font, tr("Upgrades"), x + 8, y + 8, Theme.TEXT, false);
        g.text(font, "x", x + WIDTH - 12, y + 7, hover ? Theme.TEXT : Theme.MUTED, false);
        for (MachineUpgrade u : upgrades) {
            int sx = left + MachineMenu.UPGRADE_X - 1, sy = top + MachineMenu.UPGRADE_Y - 1 + upgrades.indexOf(u) * MachineMenu.UPGRADE_H;
            boolean used = count.applyAsInt(u) > 0;
            Theme.card(g, sx, sy, 18, 18, 3, Theme.SLOT, used ? color(u) : Theme.BORDER);
            if (!used) Theme.round(g, sx + 7, sy + 7, 4, 4, 1, Theme.alpha(color(u), 0x88));
            g.text(font, name(u), x + 30, sy, Theme.TEXT, false);
            g.text(font, effect(u), x + 30, sy + 10, Theme.MUTED, false);
        }
    }

    /** Knopf „Verteilen“: ein Strich, der sich in drei teilt. */
    static void split(GuiGraphicsExtractor g, int x, int y, int size, boolean on, boolean hover) {
        int c = button(g, x, y, size, on, hover);
        g.fill(x + 7, y + 3, x + 9, y + 7, c);
        g.fill(x + 3, y + 7, x + 13, y + 8, c);
        for (int i = 3; i <= 11; i += 4) g.fill(x + i, y + 8, x + i + 2, y + 12, c);
    }

    /** Knopf mit Zustand; liefert die Farbe für das Zeichen darauf. */
    static int button(GuiGraphicsExtractor g, int x, int y, int size, boolean on, boolean hover) {
        Theme.card(g, x, y, size, size, 3, on ? Theme.ACCENT_DARK : Theme.PANEL_LIGHT, on || hover ? Theme.ACCENT : Theme.BORDER);
        return on ? 0xFFFFFFFF : Theme.MUTED;
    }
}
