package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.block.PumpBlockEntity;
import de.marcel1853.crazypc.conduit.CoolingLoops;
import de.marcel1853.crazypc.menu.CoolingMenu;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluids;

/** Fenster von Pumpe und Radiator: oben der Kreislauf als Schaubild (Wasser fließt, solange er läuft), darunter die Werte. */
public class CoolingScreen extends de.marcel1853.crazypc.port.PortContainerScreen<CoolingMenu> {
    private static final int WATER = 0xFF3A8DFF, COOLANT = 0xFF2FD3C0, CARD_Y = 22, CARD_W = 50, CARD_H = 34, STEP = 55;

    public CoolingScreen(CoolingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 130);
    }

    private int liquid() {
        return !menu.running() ? Theme.BORDER : menu.coolant() ? COOLANT : WATER;
    }

    private static String num(double v) {
        return String.format(de.marcel1853.crazypc.Lang.locale(), "%.1f", v);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = leftPos, y = topPos, mid = y + CARD_Y + CARD_H / 2;
        Theme.window(g, x, y, imageWidth, imageHeight);
        for (int i = 0; i < 2; i++) {   // Rohre zwischen den Karten: hin oben, zurück unten
            int px = x + 8 + CARD_W + i * STEP, w = STEP - CARD_W;
            g.fill(px, mid - 7, px + w, mid - 4, liquid());
            g.fill(px, mid + 4, px + w, mid + 7, liquid());
            if (!menu.running()) continue;
            int t = (int) (System.currentTimeMillis() / 90 % w);
            g.fill(px + t, mid - 6, px + Math.min(w, t + 2), mid - 5, 0xFFFFFFFF);
            g.fill(px + w - 1 - t, mid + 5, px + Math.min(w, w + 1 - t), mid + 6, 0xFFFFFFFF);
        }
        for (int i = 0; i < 3; i++) {
            boolean self = i == (menu.pump() ? 0 : 1);
            Theme.card(g, x + 8 + i * STEP, y + CARD_Y, CARD_W, CARD_H, 3, Theme.SLOT, self ? Theme.ACCENT : Theme.BORDER);
        }
        g.fill(x + 8, y + 62, x + imageWidth - 8, y + 63, Theme.BORDER);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 7, Theme.TEXT, false);
        String state;
        int color = Theme.BAD;
        boolean fluid = menu.water() || menu.fluid() != Fluids.EMPTY;
        if (menu.pumping()) { state = tr("pumpt"); color = Theme.OK; }
        else if (menu.running()) { state = menu.pump() ? tr("läuft") : tr("kühlt"); color = Theme.OK; }
        else if (menu.pump() && !fluid) state = tr("trocken");
        else if (menu.pump() && !menu.power()) state = tr("kein Strom");
        else if (!menu.pump() && menu.pumps() == 0) state = tr("keine Pumpe");
        else { state = tr("bereit"); color = Theme.MUTED; }
        int sw = font.width(state);
        Theme.dot(g, imageWidth - 14 - sw, 10, color);
        g.text(font, state, imageWidth - 8 - sw, 7, Theme.MUTED, false);

        String[] names = {tr("Pumpe"), "Radiator", tr("Kühler")};
        String[] values = {menu.runningPumps() + "/" + menu.pumps(), "" + menu.radiators(), "" + menu.waterBlocks()};
        for (int i = 0; i < 3; i++) {
            int cx = 8 + i * STEP + CARD_W / 2;
            g.centeredText(font, values[i], cx, CARD_Y + 7, Theme.TEXT);
            g.centeredText(font, names[i], cx, CARD_Y + 20, Theme.MUTED);
        }
        double need = menu.demand();
        Theme.gauge(g, font, 8, 68, 160, tr("Kühlleistung"), num(menu.capacity()) + (need > 0 ? tr(" von ") + num(need) : ""),
                need > 0 ? menu.capacity() / need : 0, menu.coolant() ? COOLANT : WATER);
        if (menu.pump()) {
            double fill = menu.energy() / (double) PumpBlockEntity.ENERGY_CAPACITY;
            Theme.gauge(g, font, 8, 86, 160, tr("Strom") + "  −" + (menu.running() || menu.pumping() ? PumpBlockEntity.FE_PER_TICK : 0) + " FE/t", String.format(de.marcel1853.crazypc.Lang.locale(), "%,d FE", menu.energy()), fill,
                    fill < 0.1 ? Theme.BAD : Theme.ACCENT);
            String name = menu.fluid().getFluidType().getDescription().getString();
            if (menu.pumping()) g.text(font, tr("Pumpt: ") + name, 8, 104, StorageScreen.liquid(menu.fluid()), false);
            else if (!menu.water() && fluid) g.text(font, tr("Daneben: ") + name, 8, 104, Theme.MUTED, false);
            else g.text(font, !menu.water() ? tr("Braucht Flüssigkeit daneben") : menu.coolant() ? tr("Kühlmittel: 50 % stärker") : tr("Wasser ist da"), 8, 104,
                    !menu.water() ? Theme.WARN : menu.coolant() ? COOLANT : Theme.MUTED, false);
        } else {
            Theme.gauge(g, font, 8, 86, 160, tr("Dieser Radiator") + (menu.length() > 1 ? " (" + menu.length() + tr(" Blöcke") + ")" : ""), num(menu.radiatorPower()), menu.radiatorPower() / (CoolingLoops.PER_RADIATOR * 2.2 * menu.length()), Theme.ACCENT);
            int t = menu.ambient();
            g.text(font, tr("Hier ") + t + " °C – " + (t < 15 ? tr("kühlt besser") : t <= 25 ? tr("normal") : tr("kühlt schlechter")), 8, 104,
                    t < 15 ? Theme.OK : t <= 25 ? Theme.MUTED : Theme.WARN, false);
        }
        String hint = menu.pump() && !menu.consumers() ? (menu.pumping() || !fluid ? "" : tr("Kein Ziel oder alles voll"))
                : !menu.consumers() ? tr("Es fehlt ein Wasserkühler")
                : menu.radiators() == 0 ? tr("Es fehlt ein Radiator")
                : menu.radiators() > menu.pumps() * CoolingLoops.RADIATORS_PER_PUMP ? tr("Eine Pumpe je 4 Radiatoren") : "";
        g.text(font, hint, 8, 116, Theme.WARN, false);
    }
}
