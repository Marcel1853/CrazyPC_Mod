package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.block.ServerList;
import de.marcel1853.crazypc.menu.ServerConsoleMenu;
import de.marcel1853.crazypc.network.ConsoleActionPayload;
import de.marcel1853.crazypc.network.ConsoleListPayload;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import de.marcel1853.crazypc.port.ClientPacketDistributor;

import java.util.List;

/**
 * Serverübersicht der Server-Konsole im CrazyOS-Stil: je Computer Status, Name, Last, Temperatur, Wasser und Knöpfe
 * (An/Aus, Neustart, Konsole). Die Liste kommt jede Sekunde vom Server.
 */
public class ServerConsoleScreen extends de.marcel1853.crazypc.port.PortContainerScreen<ServerConsoleMenu> {
    private static final int TOP = 36, ROW = 16, ROWS = 9;
    private static final int X_NAME = 18, X_LOAD = 100, X_TEMP = 170, X_WATER = 196, X_TOGGLE = 206, X_REBOOT = 230, X_OPEN = 252;
    private static final int WATER = 0xFF3A8DFF;

    private static BlockPos dataPos;
    private static List<ServerList.Entry> data = List.of();
    private static int total, usage;
    private static boolean powered;
    private int scroll;
    private String tip;   // Hinweis unter der Maus, gezeichnet in extractRenderState

    public ServerConsoleScreen(ServerConsoleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 280, menu.advanced ? 206 : 196);
    }

    public static void receive(ConsoleListPayload p) {
        dataPos = p.pos();
        data = p.entries();
        total = p.total();
        powered = p.powered();
        usage = p.usage();
    }

    private List<ServerList.Entry> entries() {
        return menu.pos.equals(dataPos) ? data : List.of();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        Theme.window(g, leftPos, topPos, imageWidth, imageHeight);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        List<ServerList.Entry> list = entries();
        tip = null;
        g.text(font, title, 8, 7, Theme.TEXT, false);
        int on = 0;
        double load = 0;
        for (ServerList.Entry e : list) if (e.state() == 1) { on++; load += e.cpu() / 1000.0; }
        String sum = list.isEmpty() ? "" : on + "/" + list.size() + tr(" an · Ø ") + Math.round(on == 0 ? 0 : load * 100 / on) + " %";
        g.text(font, sum, imageWidth - 8 - font.width(sum), 7, Theme.MUTED, false);
        if (menu.pos.equals(dataPos) && !powered) {   // dunkler Bildschirm
            g.fill(8, 20, imageWidth - 8, imageHeight - 8, 0xFF05070A);
            g.centeredText(font, tr("Kein Strom"), imageWidth / 2, imageHeight / 2 - 10, Theme.BAD);
            g.centeredText(font, tr("Braucht ") + usage + tr(" FE/t – Stromleitung anschließen"), imageWidth / 2, imageHeight / 2 + 4, Theme.MUTED);
            return;
        }
        if (!sum.isEmpty() && my - topPos < 18 && mx - leftPos >= imageWidth - 8 - font.width(sum)) tip = tr("Verbrauch: ") + usage + " FE/t";
        g.text(font, "Server", X_NAME, 22, Theme.MUTED, false);
        g.text(font, tr("Last"), X_LOAD, 22, Theme.MUTED, false);
        g.text(font, "Temp.", X_TEMP - 4, 22, Theme.MUTED, false);
        g.fill(8, 32, imageWidth - 8, 33, Theme.BORDER);
        int rx = mx - leftPos, ry = my - topPos;
        int bottom = TOP + ROWS * ROW + 4;
        g.fill(8, bottom - 3, imageWidth - 8, bottom - 2, Theme.BORDER);
        if (menu.advanced && !list.isEmpty()) {   // Holo: Sammelknöpfe unter der Liste
            button(g, 8, bottom + 2, 40, tr("Alle an"), Theme.OK, rx, ry);
            button(g, 52, bottom + 2, 44, tr("Alle aus"), Theme.WARN, rx, ry);
            if (ry >= bottom && ry < bottom + 12 && rx >= 8 && rx < 48) tip = tr("Alle Server starten");
            if (ry >= bottom && ry < bottom + 12 && rx >= 52 && rx < 96) tip = tr("Alle Server herunterfahren");
        } else if (total > list.size() && !list.isEmpty()) {
            g.text(font, list.size() + tr(" von ") + total + tr(" – Holo-Steuertisch zeigt alle"), 8, bottom, Theme.WARN, false);
        }
        if (list.isEmpty()) {
            g.centeredText(font, tr("Keine Server im Netz"), imageWidth / 2, 80, Theme.MUTED);
            g.centeredText(font, tr("Rack direkt daneben stellen oder Netzwerkleitung anschließen"), imageWidth / 2, 94, Theme.MUTED);
            return;
        }
        scroll = Math.max(0, Math.min(scroll, list.size() - ROWS));
        for (int i = 0; i < ROWS && scroll + i < list.size(); i++) {
            ServerList.Entry e = list.get(scroll + i);
            int y = TOP + i * ROW;
            if (ry >= y - 2 && ry < y + ROW - 2 && rx >= 8 && rx < imageWidth - 8) g.fill(8, y - 2, imageWidth - 8, y + ROW - 2, 0x14FFFFFF);
            int color = e.state() == 1 ? Theme.OK : e.state() == 2 ? Theme.BAD : Theme.MUTED;
            Theme.dot(g, 11, y + 4, color);
            String name = !e.label().isEmpty() ? e.label() : (e.blade() ? "Server #" : "Computer #") + e.id();
            g.text(font, font.plainSubstrByWidth(name, X_LOAD - X_NAME - 6), X_NAME, y, e.state() == 0 ? Theme.MUTED : Theme.TEXT, false);
            double cpu = e.state() == 1 ? e.cpu() / 1000.0 : 0;
            Theme.bar(g, X_LOAD, y + 3, 40, 3, cpu, Theme.loadColor(cpu));
            g.text(font, e.state() == 1 ? Math.round(cpu * 100) + "%" : "–", X_LOAD + 44, y, Theme.MUTED, false);
            double t = e.temp() / 10.0;
            g.text(font, Math.round(t) + "°", X_TEMP, y, t < 60 ? Theme.TEXT : t < 80 ? Theme.WARN : Theme.BAD, false);
            if (e.water() > 0) Theme.round(g, X_WATER, y + 1, 5, 6, 2, e.water() == 2 ? WATER : Theme.WARN);
            button(g, X_TOGGLE, y, 22, e.state() == 1 ? tr("Aus") : tr("An"), e.state() == 1 ? Theme.WARN : Theme.OK, rx, ry);
            button(g, X_REBOOT, y, 20, de.marcel1853.crazypc.Lang.german() ? "Neu" : "Rst", Theme.ACCENT, rx, ry);
            button(g, X_OPEN, y, 20, ">_", Theme.VIOLET, rx, ry);
            if (ry >= y - 2 && ry < y + ROW - 2) {
                if (rx >= X_TOGGLE && rx < X_TOGGLE + 22) tip = e.state() == 1 ? tr("Herunterfahren") : tr("Starten");
                else if (rx >= X_REBOOT && rx < X_REBOOT + 20) tip = tr("Neu starten");
                else if (rx >= X_OPEN && rx < X_OPEN + 20) tip = tr("Konsole öffnen");
                else if (rx >= X_WATER - 2 && rx < X_WATER + 7 && e.water() > 0) tip = e.water() == 2 ? tr("Kühlwasser fließt") : tr("Wasserkühler ohne Wasser");
                else if (rx >= X_NAME && rx < X_LOAD) tip = name + " · ID " + e.id() + (e.blade() ? tr(" · Einschub") : "");
            }
        }
        if (list.size() > ROWS) {   // Bildlaufleiste
            int h = ROWS * ROW, bh = Math.max(12, h * ROWS / list.size()), by = TOP - 2 + (h - bh) * scroll / (list.size() - ROWS);
            g.fill(imageWidth - 6, TOP - 2, imageWidth - 4, TOP - 2 + h, Theme.BORDER);
            g.fill(imageWidth - 6, by, imageWidth - 4, by + bh, Theme.MUTED);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        if (tip != null) g.setTooltipForNextFrame(font, Component.literal(tip), mouseX, mouseY);
    }

    private void button(GuiGraphicsExtractor g, int x, int y, int w, String label, int color, int rx, int ry) {
        boolean hover = rx >= x && rx < x + w && ry >= y - 2 && ry < y + ROW - 4;
        Theme.card(g, x, y - 2, w, 12, 3, hover ? Theme.alpha(color, 0x55) : Theme.PANEL_LIGHT, hover ? color : Theme.BORDER);
        g.centeredText(font, label, x + w / 2, y, hover ? Theme.TEXT : color);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        List<ServerList.Entry> list = entries();
        int rx = (int) e.x() - leftPos, ry = (int) e.y() - topPos;
        int bottom = TOP + ROWS * ROW + 4;
        if (menu.advanced && !list.isEmpty() && ry >= bottom && ry < bottom + 12) {
            int action = rx >= 8 && rx < 48 ? ServerList.START : rx >= 52 && rx < 96 ? ServerList.STOP : -1;
            if (action >= 0) {
                ClientPacketDistributor.sendToServer(new ConsoleActionPayload(menu.pos, ConsoleActionPayload.ALL, action));
                return true;
            }
        }
        int i = Math.floorDiv(ry - TOP + 2, ROW);
        if (i >= 0 && i < ROWS && scroll + i < list.size() && ry - (TOP + i * ROW) < ROW - 4) {
            ServerList.Entry en = list.get(scroll + i);
            int action = rx >= X_TOGGLE && rx < X_TOGGLE + 22 ? (en.state() == 1 ? ServerList.STOP : ServerList.START)
                    : rx >= X_REBOOT && rx < X_REBOOT + 20 ? ServerList.REBOOT
                    : rx >= X_OPEN && rx < X_OPEN + 20 ? ServerList.OPEN : -1;
            if (action >= 0) {
                ClientPacketDistributor.sendToServer(new ConsoleActionPayload(menu.pos, en.id(), action));
                return true;
            }
        }
        return super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(sy), entries().size() - ROWS));
        return true;
    }
}
