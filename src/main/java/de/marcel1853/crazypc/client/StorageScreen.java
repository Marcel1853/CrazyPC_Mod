package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.menu.StorageMenu;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import de.marcel1853.crazypc.tablet.TabletBattery;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.Locale;

/** Fenster für Powercell, Tank und Solarpanel im CrazyOS-Stil: großer Füllbalken, Inhalt, Fluss und Größe des Multiblocks. */
public class StorageScreen extends de.marcel1853.crazypc.port.PortContainerScreen<StorageMenu> {
    private static final int WATER = 0xFF3A8DFF, COOLANT = 0xFF2FD3C0, LAVA = 0xFFFF7A1A, OTHER = 0xFFA78BFA, POWER = 0xFF3DDC97, SUN = 0xFFFFC53D;
    private static final int BAR_X = 8, BAR_Y = 22, BAR_W = 160, BAR_H = 20;

    public StorageScreen(StorageMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, menu.charger() ? 198 : 104);
    }

    private double fill() {
        return Math.min(1, menu.amount() / (double) menu.capacity());
    }

    static int liquid(Fluid f) {
        return f == Fluids.WATER || f == Fluids.EMPTY ? WATER : f == Fluids.LAVA ? LAVA : OTHER;
    }

    private int color() {
        return menu.solar() ? SUN : !menu.tank() ? POWER : menu.coolant() ? COOLANT : liquid(menu.fluid());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = leftPos, y = topPos;
        Theme.window(g, x, y, imageWidth, imageHeight);
        Theme.card(g, x + BAR_X, y + BAR_Y, BAR_W, BAR_H, 3, Theme.SLOT, Theme.BORDER);
        int w = (int) Math.round((BAR_W - 4) * fill());
        if (w > 0) {
            Theme.round(g, x + BAR_X + 2, y + BAR_Y + 2, w, BAR_H - 4, 2, color());
            g.fill(x + BAR_X + 2, y + BAR_Y + 2, x + BAR_X + 2 + w, y + BAR_Y + 4, Theme.alpha(0xFFFFFFFF, 0x30));   // Glanz
        }
        for (int i = 1; i < 4; i++) {   // Viertel-Marken
            int mx = x + BAR_X + 2 + (BAR_W - 4) * i / 4;
            g.fill(mx, y + BAR_Y + BAR_H - 5, mx + 1, y + BAR_Y + BAR_H - 2, Theme.alpha(0xFFFFFFFF, 0x50));
        }
        g.fill(x + 8, y + 48, x + imageWidth - 8, y + 49, Theme.BORDER);
        if (!menu.charger()) return;
        int sx = x + StorageMenu.SLOT_X, sy = y + StorageMenu.SLOT_Y;
        ItemStack tablet = menu.getSlot(0).getItem();
        Theme.card(g, sx - 1, sy - 1, 18, 18, 3, Theme.SLOT, tablet.isEmpty() ? Theme.BORDER : POWER);
        g.fill(x + 8, y + 107, x + imageWidth - 8, y + 108, Theme.BORDER);
        for (int row = 0; row < 4; row++)
            for (int col = 0; col < 9; col++) Theme.card(g, x + 7 + col * 18, y + StorageMenu.INV_Y - 1 + (row == 3 ? 58 : row * 18), 18, 18, 3, Theme.SLOT, Theme.BORDER);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 7, Theme.TEXT, false);
        long amount = menu.amount(), cap = menu.capacity(), flow = menu.flow();
        String state;
        int stateColor;
        if (menu.solar()) { state = menu.production() > 0 ? tr("erzeugt Strom") : tr("keine Sonne"); stateColor = menu.production() > 0 ? SUN : Theme.MUTED; }
        else if (amount <= 0) { state = tr("leer"); stateColor = Theme.MUTED; }
        else if (amount >= cap) { state = tr("voll"); stateColor = Theme.ACCENT; }
        else if (menu.tank()) { state = menu.coolant() ? tr("Kühlflüssigkeit") : menu.fluid().getFluidType().getDescription().getString(); stateColor = color(); }
        else if (flow > 0) { state = tr("lädt"); stateColor = Theme.OK; }
        else if (flow < 0) { state = tr("entlädt"); stateColor = Theme.WARN; }
        else { state = tr("bereit"); stateColor = Theme.MUTED; }
        int sw = font.width(state);
        Theme.dot(g, imageWidth - 14 - sw, 10, stateColor);
        g.text(font, state, imageWidth - 8 - sw, 7, Theme.MUTED, false);

        String pct = Math.round(fill() * 100) + " %";
        g.centeredText(font, pct, BAR_X + BAR_W / 2, BAR_Y + 6, Theme.TEXT);

        String unit = menu.tank() ? tr(" Eimer") : " FE";
        String now = menu.tank() ? buckets(amount) + " / " + num(cap / 1000) : num(amount) + " / " + num(cap);
        g.text(font, now + unit, 8, 54, Theme.TEXT, false);

        String flowText = flow == 0 ? "±0" : (flow > 0 ? "+" : "−") + num(Math.abs(flow));
        String flowLabel = (flow < 0 ? tr("Entnahme ") : tr("Zufluss ")) + flowText + (menu.tank() ? " mB/t" : " FE/t");
        if (menu.solar()) {
            flow = menu.production();
            flowLabel = tr("Erzeugung ") + num(flow) + " FE/t";
        }
        g.text(font, flowLabel, 8, 66, flow > 0 ? Theme.OK : flow < 0 ? Theme.WARN : Theme.MUTED, false);

        String size = menu.blocks() == 1 ? "1 Block" : menu.blocks() + tr(" Blöcke · ") + menu.size();
        g.text(font, size, 8, 78, Theme.MUTED, false);
        String hint = menu.solar() ? menu.lit() + tr(" von ") + menu.blocks() + tr(" mit freiem Himmel") : !menu.tank() ? tr("Je Block bis 10.000 FE/t")
                : amount <= 0 ? tr("Füllen: Eimer anklicken") : menu.coolant() ? tr("Pumpe kühlt 50 % stärker") : tr("Leerer Eimer: abfüllen");
        g.text(font, hint, 8, 90, Theme.MUTED, false);
        if (!menu.charger()) return;
        ItemStack tablet = menu.getSlot(0).getItem();   // über dem Ladeplatz: Ladung, sonst wofür er da ist
        String label = tablet.isEmpty() ? tr("Tablet") : (int) (TabletBattery.get(tablet) * 100L / TabletBattery.CAPACITY) + " %";
        g.text(font, label, StorageMenu.SLOT_X + 8 - font.width(label) / 2, StorageMenu.SLOT_Y - 11, tablet.isEmpty() ? Theme.MUTED : POWER, false);
    }

    private static String num(long v) {
        return String.format(de.marcel1853.crazypc.Lang.locale(), "%,d", v);
    }

    private static String buckets(long millis) {
        return String.format(de.marcel1853.crazypc.Lang.locale(), "%,.1f", millis / 1000.0);
    }
}
