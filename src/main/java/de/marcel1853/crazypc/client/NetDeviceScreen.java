package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.netdev.NetConfig;
import de.marcel1853.crazypc.netdev.NetDevice;
import de.marcel1853.crazypc.netdev.NetDeviceKind;
import de.marcel1853.crazypc.netdev.NetDeviceMenu;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/** Fenster für Switch, Router, Funkbrücke und Netzwerkspeicher im CrazyOS-Stil. */
public class NetDeviceScreen extends de.marcel1853.crazypc.port.PortContainerScreen<NetDeviceMenu> {
    private static final int GRID_X = 8, GRID_Y = 36, CELL = 20, RULES_Y = 94, CODE_Y = 40, LOCK_Y = 100;
    private static final int[] SIDE_COLOR = {Theme.MUTED, Theme.ACCENT, Theme.VIOLET};
    private static final String[] RULES = {"Nachrichten", "Geräte", "Speicher"};
    private static final int[] RULE_X = {8, 74, 118, 170}, RULE_W = {64, 42, 50};

    public NetDeviceScreen(NetDeviceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, switch (menu.kind) {
            case SWITCH -> 104;
            case ROUTER -> 128;
            case BRIDGE -> 124;
            case STORAGE -> 190;
        });
    }

    private boolean grid() {
        return menu.kind == NetDeviceKind.SWITCH || menu.kind == NetDeviceKind.ROUTER;
    }

    /** Knopf unter der Maus (Menü-Knopfnummer) oder −1. */
    private int buttonAt(double mx, double my) {
        int x = (int) mx - leftPos, y = (int) my - topPos;
        if (menu.bay >= 0 && x >= 156 && x < 169 && y >= 4 && y < 17) return NetDeviceMenu.EJECT;
        if (grid() && x >= GRID_X && x < GRID_X + 8 * CELL && y >= GRID_Y && y < GRID_Y + 2 * CELL) {
            return (x - GRID_X) / CELL + (y - GRID_Y) / CELL * 8;
        }
        if (menu.kind == NetDeviceKind.ROUTER && y >= RULES_Y && y < RULES_Y + 14) {
            for (int i = 0; i < 3; i++) if (x >= RULE_X[i] && x < RULE_X[i + 1]) return NetDeviceMenu.RULE + i;
        }
        if (menu.kind == NetDeviceKind.BRIDGE && x >= 48 && x < 128) {
            int digit = 3 - (x - 48) / 20;
            if (y >= CODE_Y - 12 && y < CODE_Y) return NetDeviceMenu.CODE + digit * 2;
            if (y >= CODE_Y + 20 && y < CODE_Y + 32) return NetDeviceMenu.CODE + digit * 2 + 1;
        }
        if (menu.kind == NetDeviceKind.BRIDGE && x >= 8 && x < 168 && y >= LOCK_Y && y < LOCK_Y + 16) return NetDeviceMenu.LOCK;
        return -1;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = leftPos, y = topPos, hover = buttonAt(mouseX, mouseY);
        NetConfig c = menu.config();
        Theme.window(g, x, y, imageWidth, imageHeight);
        if (menu.bay >= 0) {   // Einschub herausnehmen: Pfeil nach oben über einem Strich
            int col = hover == NetDeviceMenu.EJECT ? Theme.TEXT : Theme.MUTED;
            for (int i = 0; i < 4; i++) g.fill(x + 162 - i, y + 6 + i, x + 163 + i, y + 7 + i, col);
            g.fill(x + 159, y + 12, x + 166, y + 13, col);
        }
        if (grid()) for (int i = 0; i < 16; i++) port(g, x + GRID_X + i % 8 * CELL, y + GRID_Y + i / 8 * CELL, i, c, hover == i);
        switch (menu.kind) {
            case ROUTER -> {
                for (int i = 0; i < 3; i++) {
                    boolean on = (c.rules() & 1 << i) != 0;
                    Theme.card(g, x + RULE_X[i], y + RULES_Y, RULE_W[i], 14, 3, hover == NetDeviceMenu.RULE + i ? Theme.PANEL_LIGHT : Theme.SLOT, on ? Theme.OK : Theme.BORDER);
                }
            }
            case BRIDGE -> {
                boolean locked = menu.config().locked();
                Theme.card(g, x + 8, y + LOCK_Y, 160, 16, 3, hover == NetDeviceMenu.LOCK ? Theme.PANEL_LIGHT : Theme.SLOT, locked ? Theme.OK : Theme.BORDER);
                for (int i = 0; i < 4; i++) {
                    int dx = x + 48 + i * 20, up = NetDeviceMenu.CODE + (3 - i) * 2;
                    Theme.card(g, dx + 1, y + CODE_Y, 18, 18, 3, Theme.SLOT, menu.working() ? Theme.OK : Theme.BORDER);
                    for (int k = 0; k < 4; k++) {
                        g.fill(dx + 9 - k, y + CODE_Y - 8 + k, dx + 11 + k, y + CODE_Y - 7 + k, hover == up ? Theme.TEXT : Theme.MUTED);
                        g.fill(dx + 9 - k, y + CODE_Y + 26 - k, dx + 11 + k, y + CODE_Y + 27 - k, hover == up + 1 ? Theme.TEXT : Theme.MUTED);
                    }
                }
            }
            case STORAGE -> {
                Theme.card(g, x + 8, y + 22, 160, 12, 3, Theme.SLOT, Theme.BORDER);
                int w = menu.total() == 0 ? 0 : (int) Math.min(156, 156L * menu.used() / menu.total());
                if (menu.used() > 0) g.fill(x + 10, y + 24, x + 10 + Math.max(1, w), y + 32, w > 140 ? Theme.WARN : Theme.ACCENT);
                for (int i = 0; i < NetDevice.DISKS; i++) {
                    Theme.card(g, x + NetDeviceMenu.DISK_X - 1 + i * 36, y + NetDeviceMenu.DISK_Y - 1, 18, 18, 3, Theme.SLOT,
                            menu.getSlot(i).hasItem() ? Theme.ACCENT : Theme.BORDER);
                }
                for (int i = 0; i < 27; i++) Theme.card(g, x + 7 + i % 9 * 18, y + 107 + i / 9 * 18, 18, 18, 3, Theme.SLOT, Theme.BORDER);
                for (int i = 0; i < 9; i++) Theme.card(g, x + 7 + i * 18, y + 165, 18, 18, 3, Theme.SLOT, Theme.BORDER);
            }
            default -> {
            }
        }
    }

    /** Ein Anschluss: Farbfeld (blass ohne Kabel), darunter Balken für an/aus bzw. Buchstabe der Seite. */
    private void port(GuiGraphicsExtractor g, int px, int py, int color, NetConfig c, boolean hover) {
        boolean cable = menu.connected(color);
        int side = menu.kind == NetDeviceKind.ROUTER ? c.side(color) : c.on(color) ? 1 : 0;
        int mark = menu.kind == NetDeviceKind.ROUTER ? SIDE_COLOR[side] : side == 1 ? Theme.OK : Theme.MUTED;
        Theme.card(g, px + 1, py + 1, 18, 18, 3, hover ? Theme.PANEL_LIGHT : Theme.SLOT, cable && side > 0 ? mark : Theme.BORDER);
        g.fill(px + 5, py + 4, px + 15, py + 10, Theme.alpha(ConduitTypes.color(color), cable ? 0xFF : 0x40));
        if (menu.kind == NetDeviceKind.SWITCH) g.fill(px + 7, py + 13, px + 13, py + 15, cable ? mark : Theme.alpha(mark, 0x50));
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 7, Theme.TEXT, false);
        String state = !menu.powered() ? tr("kein Strom") : switch (menu.kind) {
            case SWITCH -> menu.working() ? tr("verbindet") : tr("wartet");
            case ROUTER -> menu.working() ? tr("leitet") : tr("wartet");
            case BRIDGE -> menu.working() ? tr("gekoppelt") : tr("getrennt");
            case STORAGE -> menu.working() ? tr("bereit") : tr("leer");
        };
        int right = menu.bay >= 0 ? 152 : 168, sw = font.width(state);
        Theme.dot(g, right - 6 - sw, 10, menu.working() ? Theme.OK : menu.powered() ? Theme.MUTED : Theme.BAD);
        g.text(font, state, right - sw, 7, Theme.MUTED, false);
        NetConfig c = menu.config();
        switch (menu.kind) {
            case SWITCH -> {
                g.text(font, tr("Diese Farben verbinden:"), 8, 24, Theme.MUTED, false);
                g.text(font, tr("Anklicken schaltet an und aus."), 8, 82, Theme.MUTED, false);
                g.text(font, tr("Blasse Farben: keine Leitung"), 8, 92, Theme.MUTED, false);
            }
            case ROUTER -> {
                g.text(font, tr("Farben auf Seite A oder B legen:"), 8, 24, Theme.MUTED, false);
                for (int i = 0; i < 16; i++) {
                    int s = c.side(i);
                    if (s > 0) g.centeredText(font, s == 1 ? "A" : "B", GRID_X + i % 8 * CELL + 10, GRID_Y + i / 8 * CELL + 10,
                            menu.connected(i) ? SIDE_COLOR[s] : Theme.MUTED);
                }
                g.text(font, tr("Zwischen A und B erlaubt:"), 8, 82, Theme.MUTED, false);
                for (int i = 0; i < 3; i++) {
                    boolean on = (c.rules() & 1 << i) != 0;
                    g.text(font, tr(RULES[i]), RULE_X[i] + (RULE_W[i] - font.width(tr(RULES[i]))) / 2, RULES_Y + 3, on ? Theme.TEXT : Theme.MUTED, false);
                }
                g.text(font, tr("Grüner Rahmen: darf durch"), 8, 114, Theme.MUTED, false);
            }
            case BRIDGE -> {
                String code = String.format("%04d", c.code());
                for (int i = 0; i < 4; i++) g.centeredText(font, code.substring(i, i + 1), 58 + i * 20, CODE_Y + 5, c.code() == 0 ? Theme.MUTED : Theme.TEXT);
                String info = c.code() == 0 ? tr("Beiden denselben Code geben") : switch (menu.distance()) {
                    case -1 -> tr("Kein Gegenstück bis ") + NetDevice.BRIDGE_RANGE + tr(" Blöcke");
                    case -2 -> tr("Code ist mehrfach vergeben");
                    case -3 -> tr("Gegenstück ist gesperrt");
                    case -4 -> tr("Gegenstück hat keinen Strom");
                    default -> tr("Gegenstück in ") + menu.distance() + tr(" Blöcken");
                };
                g.centeredText(font, info, 88, 84, menu.working() ? Theme.OK : menu.distance() <= -2 ? Theme.WARN : Theme.MUTED);
                g.centeredText(font, c.locked() ? tr("Privat – nur deine Brücken") : tr("Öffentlich – privat machen"), 88, LOCK_Y + 4, c.locked() ? Theme.OK : Theme.TEXT);
            }
            case STORAGE -> {
                String text = !menu.powered() ? tr("Ohne Strom keine Dateien") : menu.total() == 0 ? tr("Festplatten einsetzen") : size(menu.used()) + tr(" von ") + size(menu.total()) + tr(" belegt");
                g.text(font, text, 8, 38, Theme.TEXT, false);
                String use = NetDevice.usage(menu.kind, menu.getSlot(0).container) + " FE/t";
                g.text(font, use, 168 - font.width(use), 38, Theme.MUTED, false);
                g.text(font, tr("Gemeinsamer Ordner für alle"), 8, 74, Theme.MUTED, false);
                g.text(font, tr("Computer im Netz"), 8, 84, Theme.MUTED, false);
                g.text(font, playerInventoryTitle, 8, 97, Theme.MUTED, false);
            }
        }
    }

    private static String size(int kb) {
        return kb < 1024 ? kb + " KB" : String.format(de.marcel1853.crazypc.Lang.locale(), "%.1f MB", kb / 1024.0);
    }

    private @Nullable Component tip(int button) {
        if (button == NetDeviceMenu.EJECT) return Component.literal(tr("Einschub herausnehmen"));
        if (button == NetDeviceMenu.LOCK) {
            return Component.literal(menu.config().locked() ? tr("Wieder öffentlich machen: Der Diamant kommt zurück.")
                    : tr("Kostet einen Diamanten. Danach koppeln nur noch Brücken, die du selbst gesetzt hast."));
        }
        if (button >= 0 && button < 16) {
            NetConfig c = menu.config();
            String state = menu.kind == NetDeviceKind.SWITCH ? c.on(button) ? tr("an") : tr("aus") : new String[]{tr("aus"), tr("Seite A"), tr("Seite B")}[c.side(button)];
            return Component.translatable("item.crazypc." + ConduitTypes.itemName(button))
                    .append(": " + state + (menu.connected(button) ? "" : tr(" (keine Leitung)")));
        }
        if (button < NetDeviceMenu.RULE || button >= NetDeviceMenu.RULE + 3) return null;
        return Component.literal(switch (button - NetDeviceMenu.RULE) {
            case 0 -> tr("Computer dürfen sich Nachrichten schicken");
            case 1 -> tr("Computer dürfen Monitore, Laufwerke und andere Geräte der anderen Seite benutzen");
            default -> tr("Netzwerkspeicher der anderen Seite erscheint als Ordner");
        });
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        Component tip = tip(buttonAt(mouseX, mouseY));
        if (tip != null) g.setTooltipForNextFrame(font, font.split(tip, 180), mouseX, mouseY);
        extractTooltip(g, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        int b = buttonAt(e.x(), e.y());
        if (b >= 0 && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, b);
            return true;
        }
        return super.mouseClicked(e, doubleClick);
    }
}
