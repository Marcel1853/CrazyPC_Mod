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

/** Fenster des Sicherheitsblocks: oben Zustand und Regel, darunter alle Spieler mit ihrer Stufe, unten das Fach für Sicherheitskarten. */
public class SecurityScreen extends de.marcel1853.crazypc.port.PortContainerScreen<SecurityMenu> {
    private static final int TOP = 68, ROW = 16, ROWS = 5, MODE_Y = 36;
    private static final int X_NAME = 20, X_LEVEL = 88, X_REMOVE = 296, W = 50, STEP = 52;

    private static @Nullable SecurityListPayload data;
    private int scroll;
    private @Nullable String tip;

    public SecurityScreen(SecurityMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 318, 236);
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
        int x = leftPos + SecurityMenu.INV_X - 1, y = topPos + SecurityMenu.INV_Y - 1;
        for (int i = 0; i < 36; i++) Theme.card(g, x + i % 9 * 18, y + (i < 27 ? i / 9 * 18 : 58), 18, 18, 3, Theme.SLOT, Theme.BORDER);
        Theme.card(g, leftPos + SecurityMenu.CARD_X - 1, topPos + SecurityMenu.CARD_Y - 1, 18, 18, 3, Theme.SLOT, Theme.ACCENT);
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
        g.text(font, font.plainSubstrByWidth(tr("Alle anderen"), X_LEVEL - 12), 8, MODE_Y + 4, Theme.TEXT, false);
        levels(g, MODE_Y + 4, d.others(), rx, ry);
        g.fill(8, TOP - 8, imageWidth - 8, TOP - 7, Theme.BORDER);
        List<Row> rows = d.rows();
        scroll = Math.max(0, Math.min(scroll, rows.size() - ROWS));
        if (rows.isEmpty()) g.centeredText(font, tr("Noch keine anderen Spieler"), imageWidth / 2, TOP + 30, Theme.MUTED);
        for (int i = 0; i < ROWS && scroll + i < rows.size(); i++) row(g, rows.get(scroll + i), TOP + i * ROW, rx, ry);
        if (rows.size() > ROWS) {
            int h = ROWS * ROW, bh = Math.max(12, h * ROWS / rows.size()), by = TOP - 2 + (h - bh) * scroll / (rows.size() - ROWS);
            g.fill(imageWidth - 6, by, imageWidth - 4, by + bh, Theme.MUTED);
        }
        int cx = SecurityMenu.CARD_X, cy = SecurityMenu.CARD_Y;
        g.text(font, tr("Sicherheitskarte einlegen"), cx, cy - 13, Theme.TEXT, false);
        int line = 0;
        for (var l : font.split(Component.literal(tr("Der andere bindet sie mit Schleichen + Rechtsklick an sich.")), imageWidth - cx - 8)) g.text(font, l, cx, cy + 22 + line++ * 10, Theme.MUTED, false);
    }

    private void row(GuiGraphicsExtractor g, Row r, int y, int rx, int ry) {
        Theme.dot(g, 11, y + 4, r.online() ? Theme.OK : Theme.MUTED);
        g.text(font, font.plainSubstrByWidth(r.player().name(), X_LEVEL - X_NAME - 4), X_NAME, y,
                r.state() == SecurityListPayload.UNLISTED ? Theme.MUTED : Theme.TEXT, false);
        if (hit(X_NAME, y, X_LEVEL - X_NAME - 4, rx, ry) && font.width(r.player().name()) > X_LEVEL - X_NAME - 4) tip = r.player().name();
        levels(g, y, r.state() - 1, rx, ry);
        if (r.state() != SecurityListPayload.UNLISTED) {
            button(g, X_REMOVE, y, 14, r.card() ? "" : "×", r.card() ? Theme.ACCENT : Theme.MUTED, false, rx, ry);
            if (r.card()) {
                g.fill(X_REMOVE + 3, y + 1, X_REMOVE + 11, y + 7, Theme.ACCENT);   // kleine Karte
                g.fill(X_REMOVE + 3, y + 2, X_REMOVE + 11, y + 3, Theme.SLOT);
            }
            if (hit(X_REMOVE, y, 14, rx, ry)) tip = r.card() ? tr("Karte herausnehmen: Der Spieler steht dann nicht mehr auf der Liste.") : tr("Von der Liste nehmen");
        }
    }

    /** Die vier Stufen nebeneinander; on = gewählte, −1 = keine. */
    private void levels(GuiGraphicsExtractor g, int y, int on, int rx, int ry) {
        String[] names = {tr("Gesperrt"), tr("Hören"), tr("Ansehen"), tr("Bedienen")};
        String[] tips = {tr("Darf nichts."), tr("Empfängt öffentliche Sendungen auf einer Frequenz mit dem eigenen Radio oder Computer, sonst nichts."),
                tr("Sieht Bildschirme und Dateien, kann aber nichts eintippen oder ändern. Eigene Computer lesen Geräte nur aus."), tr("Darf alles benutzen und ändern, nur nicht diese Liste.")};
        int[] colors = {Theme.BAD, Theme.ACCENT, Theme.WARN, Theme.OK};
        for (int i = 0; i < names.length; i++) {
            button(g, X_LEVEL + i * STEP, y, W, names[i], colors[i], i == on, rx, ry);
            if (hit(X_LEVEL + i * STEP, y, W, rx, ry)) tip = tips[i];
        }
    }

    /** Stufe unter der Maus oder −1. */
    private static int levelAt(int y, int rx, int ry) {
        for (int i = 0; i < 4; i++) if (hit(X_LEVEL + i * STEP, y, W, rx, ry)) return i;
        return -1;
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
        int all = levelAt(MODE_Y + 4, rx, ry);
        if (all >= 0) return send(SecurityActionPayload.OTHERS, PlayerRef.NONE, all);
        int i = Math.floorDiv(ry - TOP + 2, ROW);
        if (i >= 0 && i < ROWS && scroll + i < rows().size()) {
            Row r = rows().get(scroll + i);
            int y = TOP + i * ROW;
            int l = levelAt(y, rx, ry);
            if (l >= 0) return send(SecurityActionPayload.SET, r.player(), l);
            if (r.state() != SecurityListPayload.UNLISTED && hit(X_REMOVE, y, 14, rx, ry)) return send(SecurityActionPayload.REMOVE, r.player(), 0);
        }
        return super.mouseClicked(e, doubleClick);
    }

    private static boolean send(int action, PlayerRef p, int level) {
        ClientPacketDistributor.sendToServer(new SecurityActionPayload(action, p.id(), level));
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(sy), rows().size() - ROWS));
        return true;
    }
}
