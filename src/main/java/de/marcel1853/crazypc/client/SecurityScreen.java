package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.security.SecurityActionPayload;
import de.marcel1853.crazypc.security.SecurityListPayload;
import de.marcel1853.crazypc.security.SecurityListPayload.Row;
import de.marcel1853.crazypc.security.SecurityMenu;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import de.marcel1853.crazypc.port.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Fenster des Sicherheitsblocks: oben Zustand und Regel, darunter alle Spieler mit Erlauben, Sperren, Entfernen. */
public class SecurityScreen extends de.marcel1853.crazypc.port.PortContainerScreen<SecurityMenu> {
    private static final int TOP = 68, ROW = 16, ROWS = 7, MODE_Y = 36;
    private static final int X_NAME = 20, X_ALLOW = 116, X_BLOCK = 162, X_REMOVE = 208, W = 42;

    private static @Nullable SecurityListPayload data;
    private int scroll;
    private @Nullable String tip;

    public SecurityScreen(SecurityMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 232, 200);
    }

    public static void receive(SecurityListPayload p) {
        data = p;
    }

    private @Nullable SecurityListPayload state() {
        return data != null && data.pos().equals(menu.pos) ? data : null;
    }

    private List<Row> rows() {
        SecurityListPayload d = state();
        return d == null ? List.of() : d.rows();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        Theme.window(g, leftPos, topPos, imageWidth, imageHeight);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        tip = null;
        g.text(font, title, 8, 7, Theme.TEXT, false);
        SecurityListPayload d = state();
        if (d == null) return;
        int rx = mx - leftPos, ry = my - topPos;
        String status = switch (d.status()) {
            case SecurityListPayload.NO_POWER -> tr("kein Strom");
            case SecurityListPayload.ACTIVE -> tr("schützt");
            case SecurityListPayload.OVERRULED -> tr("überstimmt");
            default -> tr("kein Netz");
        };
        int color = d.status() == SecurityListPayload.ACTIVE ? Theme.OK : d.status() == SecurityListPayload.ALONE ? Theme.MUTED : Theme.BAD;
        int sw = font.width(status);
        Theme.dot(g, imageWidth - 14 - sw, 10, color);
        g.text(font, status, imageWidth - 8 - sw, 7, Theme.MUTED, false);
        if (ry < 18 && rx >= imageWidth - 20 - sw) {
            tip = switch (d.status()) {
                case SecurityListPayload.NO_POWER -> tr("Ohne Strom kommt nur noch der Besitzer hinein. Schließe eine Stromleitung an.");
                case SecurityListPayload.ACTIVE -> tr("Geschützte Geräte: ") + d.devices();
                case SecurityListPayload.OVERRULED -> tr("Ein älterer Sicherheitsblock im Netz kennt dich nicht. Nur er gilt.");
                default -> tr("Schließe eine Netzwerkleitung an.");
            };
        }
        g.text(font, font.plainSubstrByWidth(tr("Besitzer: ") + d.owner().name(), imageWidth - 16), 8, 22, Theme.MUTED, false);
        boolean onMode = rx >= 8 && rx < imageWidth - 8 && ry >= MODE_Y && ry < MODE_Y + 16;
        Theme.card(g, 8, MODE_Y, imageWidth - 16, 16, 3, onMode ? Theme.PANEL_LIGHT : Theme.SLOT, d.open() ? Theme.WARN : Theme.OK);
        g.centeredText(font, d.open() ? tr("Alle dürfen, außer Gesperrte") : tr("Nur erlaubte Spieler"), imageWidth / 2, MODE_Y + 4, Theme.TEXT);
        if (onMode) tip = tr("Klick wechselt die Regel für Spieler, die nicht auf der Liste stehen.");
        g.fill(8, TOP - 8, imageWidth - 8, TOP - 7, Theme.BORDER);
        List<Row> rows = d.rows();
        scroll = Math.max(0, Math.min(scroll, rows.size() - ROWS));
        if (rows.isEmpty()) g.centeredText(font, tr("Noch keine anderen Spieler"), imageWidth / 2, TOP + 30, Theme.MUTED);
        for (int i = 0; i < ROWS && scroll + i < rows.size(); i++) row(g, rows.get(scroll + i), TOP + i * ROW, rx, ry);
        if (rows.size() > ROWS) {
            int h = ROWS * ROW, bh = Math.max(12, h * ROWS / rows.size()), by = TOP - 2 + (h - bh) * scroll / (rows.size() - ROWS);
            g.fill(imageWidth - 6, by, imageWidth - 4, by + bh, Theme.MUTED);
        }
        g.text(font, tr("Neu hinzufügen: Spieler muss online sein"), 8, imageHeight - 14, Theme.MUTED, false);
    }

    private void row(GuiGraphicsExtractor g, Row r, int y, int rx, int ry) {
        Theme.dot(g, 11, y + 4, r.online() ? Theme.OK : Theme.MUTED);
        g.text(font, font.plainSubstrByWidth(r.player().name(), X_ALLOW - X_NAME - 4), X_NAME, y,
                r.state() == SecurityListPayload.UNLISTED ? Theme.MUTED : Theme.TEXT, false);
        button(g, X_ALLOW, y, W, tr("Erlauben"), Theme.OK, r.state() == SecurityListPayload.ALLOWED, rx, ry);
        button(g, X_BLOCK, y, W, tr("Sperren"), Theme.BAD, r.state() == SecurityListPayload.BLOCKED, rx, ry);
        if (r.state() != SecurityListPayload.UNLISTED) {
            button(g, X_REMOVE, y, 14, "×", Theme.MUTED, false, rx, ry);
            if (hit(X_REMOVE, y, 14, rx, ry)) tip = tr("Von der Liste nehmen");
        }
    }

    private static boolean hit(int x, int y, int w, int rx, int ry) {
        return rx >= x && rx < x + w && ry >= y - 2 && ry < y + 10;
    }

    private void button(GuiGraphicsExtractor g, int x, int y, int w, String label, int color, boolean on, int rx, int ry) {
        boolean hover = hit(x, y, w, rx, ry);
        Theme.card(g, x, y - 2, w, 12, 3, on ? Theme.alpha(color, 0x66) : hover ? Theme.alpha(color, 0x33) : Theme.PANEL_LIGHT, on || hover ? color : Theme.BORDER);
        g.centeredText(font, label, x + w / 2, y, on ? Theme.TEXT : hover ? color : Theme.MUTED);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        if (tip != null) g.setTooltipForNextFrame(font, font.split(Component.literal(tip), 180), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        int rx = (int) e.x() - leftPos, ry = (int) e.y() - topPos;
        if (rx >= 8 && rx < imageWidth - 8 && ry >= MODE_Y && ry < MODE_Y + 16) return send(SecurityActionPayload.MODE, PlayerRef.NONE);
        int i = Math.floorDiv(ry - TOP + 2, ROW);
        if (i >= 0 && i < ROWS && scroll + i < rows().size()) {
            Row r = rows().get(scroll + i);
            int y = TOP + i * ROW;
            if (hit(X_ALLOW, y, W, rx, ry)) return send(SecurityActionPayload.ALLOW, r.player());
            if (hit(X_BLOCK, y, W, rx, ry)) return send(SecurityActionPayload.BLOCK, r.player());
            if (r.state() != SecurityListPayload.UNLISTED && hit(X_REMOVE, y, 14, rx, ry)) return send(SecurityActionPayload.REMOVE, r.player());
        }
        return super.mouseClicked(e, doubleClick);
    }

    private static boolean send(int action, PlayerRef p) {
        ClientPacketDistributor.sendToServer(new SecurityActionPayload(action, p.id()));
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(sy), rows().size() - ROWS));
        return true;
    }
}
