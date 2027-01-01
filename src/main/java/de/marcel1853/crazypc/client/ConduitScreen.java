package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.conduit.ConduitGeometry;
import de.marcel1853.crazypc.conduit.ConduitMenu;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.conduit.ConnectorSettings;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Fenster eines Leitungsanschlusses: rechts ein Reiter je Leitung, darin Richtung, Redstone, Verteilung, Filter und Upgrade. */
public class ConduitScreen extends de.marcel1853.crazypc.port.PortContainerScreen<ConduitMenu> {
    private static final int TAB = 22;

    /** Anklickbare Fläche im Fenster; on = Schalterstellung oder null für einen Knopf, der weiterblättert. */
    private record Button(int action, int x, int y, int w, int h, @Nullable Item icon, String label, @Nullable Boolean on, String help) {
    }

    public ConduitScreen(ConduitMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 184, 226);
    }

    private static ItemStack icon(int type) {
        return new ItemStack(ModItems.CONDUITS.get(type).get());
    }

    private List<Button> buttons() {
        List<Button> out = new ArrayList<>();
        int now = menu.selected(), type = menu.type(now), off = menu.blocked(now);
        if (type < 0) return out;
        if (type == ConduitTypes.REDSTONE) {
            out.add(new Button(ConduitMenu.INSERT, 8, 36, 168, 18, null, tr("Signal ausgeben"), (off & ConduitGeometry.NO_INSERT) == 0, tr("Leitung → Gerät")));
            out.add(new Button(ConduitMenu.EXTRACT, 8, 56, 168, 18, null, tr("Signal aufnehmen"), (off & ConduitGeometry.NO_EXTRACT) == 0, tr("Gerät → Leitung")));
            return out;
        }
        if (menu.directional(now)) {
            out.add(new Button(ConduitMenu.INSERT, 8, 36, 168, 18, null, tr("Einfügen"), (off & ConduitGeometry.NO_INSERT) == 0, tr("Leitung → Gerät")));
            out.add(new Button(ConduitMenu.EXTRACT, 8, 56, 168, 18, null, tr("Entnehmen"), (off & ConduitGeometry.NO_EXTRACT) == 0, tr("Gerät → Leitung")));
        } else {
            out.add(new Button(ConduitMenu.CONNECT, 8, 36, 168, 18, null, tr("Verbunden"), off != ConduitGeometry.OFF,
                    type == ConduitTypes.WATER ? tr("Kühlkreislauf") : tr("Netzwerk, immer in beide Richtungen")));
        }
        String redstone = switch (menu.redstone()) {
            case ALWAYS -> tr("immer an");
            case WITH_SIGNAL -> tr("mit Signal");
            case WITHOUT_SIGNAL -> tr("ohne Signal");
        };
        out.add(new Button(ConduitMenu.REDSTONE, 8, 76, 83, 18, Items.REDSTONE, redstone, null, switch (menu.redstone()) {
            case ALWAYS -> tr("Redstone ist egal");
            case WITH_SIGNAL -> tr("Arbeitet nur, wenn der Leitungsblock ein Redstone-Signal bekommt");
            case WITHOUT_SIGNAL -> tr("Arbeitet nur ohne Redstone-Signal am Leitungsblock");
        }));
        if (!menu.hasFilter()) return out;
        out.add(new Button(ConduitMenu.SPREAD, 93, 76, 83, 18, Items.HOPPER, switch (menu.spread()) {
            case ROUND_ROBIN -> tr("reihum");
            case NEAREST -> tr("nächstes");
            case FARTHEST -> tr("fernstes");
            case RANDOM -> tr("zufällig");
        }, null, tr("Welches Ziel beim Entnehmen zuerst gefüllt wird")));
        out.add(new Button(ConduitMenu.DENY, 8, 98, 78, 18, null, menu.deny() ? tr("Alles außer") : tr("Nur diese"), null,
                menu.deny() ? tr("Alles darf durch, nur die Items im Filter nicht") : tr("Nur die Items im Filter dürfen durch (leer: alles)")));
        if (menu.type(now) == ConduitTypes.ITEMS) {
            out.add(new Button(ConduitMenu.EXACT, 88, 98, 46, 18, null, menu.exact() ? tr("genau") : tr("nur Art"), null,
                    menu.exact() ? tr("Auch Verzauberung, Name und Schaden müssen stimmen") : tr("Verzauberung, Name und Schaden sind egal")));
        }
        return out;
    }

    /** Platz des Reiters unter der Maus oder −1. */
    private int tabAt(double mx, double my) {
        int row = 0;
        for (int i = 0; i < 4; i++) {
            if (menu.type(i) < 0) continue;
            int x = leftPos + imageWidth - 2, y = topPos + 8 + row++ * (TAB + 2);
            if (mx >= x && mx < x + TAB && my >= y && my < y + TAB) return i;
        }
        return -1;
    }

    private @Nullable Button buttonAt(double mx, double my) {
        for (Button b : buttons()) {
            if (mx >= leftPos + b.x && mx < leftPos + b.x + b.w && my >= topPos + b.y && my < topPos + b.y + b.h) return b;
        }
        return null;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int now = menu.selected(), row = 0;
        for (int i = 0; i < 4; i++) {
            if (menu.type(i) < 0) continue;
            int x = leftPos + imageWidth - 2, y = topPos + 8 + row++ * (TAB + 2);
            Theme.card(g, x, y, TAB, TAB, 3, i == now ? Theme.PANEL_LIGHT : Theme.WINDOW, i == now ? Theme.ACCENT : Theme.BORDER);
            g.item(icon(menu.type(i)), x + 3, y + 3);
        }
        Theme.window(g, leftPos, topPos, imageWidth, imageHeight);
        Button hover = buttonAt(mouseX, mouseY);
        for (Button b : buttons()) draw(g, b, hover != null && hover.action == b.action);
        if (menu.hasFilter()) {
            for (int i = 0; i < ConnectorSettings.FILTER; i++) slot(g, ConduitMenu.FILTER_X + i * 18, ConduitMenu.FILTER_Y, Theme.alpha(Theme.ACCENT, 0x66));
        }
        if (menu.hasUpgrade()) {
            slot(g, ConduitMenu.UPGRADE_X, ConduitMenu.UPGRADE_Y, Theme.alpha(Theme.WARN, 0x99));
        }
        if (menu.hasComputer()) slot(g, ConduitMenu.COMPUTER_X, ConduitMenu.UPGRADE_Y, Theme.alpha(Theme.OK, 0x99));
        g.fill(leftPos + 8, topPos + 139, leftPos + imageWidth - 8, topPos + 140, Theme.BORDER);
        for (int col = 0; col < 9; col++) {
            for (int r = 0; r < 4; r++) slot(g, ConduitMenu.INV_X + col * 18, ConduitMenu.INV_Y + (r < 3 ? r * 18 : 58), Theme.BORDER);
        }
    }

    private void slot(GuiGraphicsExtractor g, int x, int y, int border) {
        Theme.card(g, leftPos + x - 1, topPos + y - 1, 18, 18, 3, Theme.SLOT, border);
    }

    private void draw(GuiGraphicsExtractor g, Button b, boolean hover) {
        int x = leftPos + b.x, y = topPos + b.y;
        Theme.card(g, x, y, b.w, b.h, 3, hover ? Theme.PANEL_LIGHT : Theme.PANEL, hover ? Theme.ACCENT : Theme.BORDER);
        if (b.icon != null) g.item(new ItemStack(b.icon), x + 1, y + 1);
        g.text(font, b.label, x + (b.icon != null ? 20 : 7), y + 5, b.on == null || b.on ? Theme.TEXT : Theme.MUTED, false);
        if (b.on == null) return;
        int sx = x + b.w - 27;
        Theme.round(g, sx, y + 4, 20, 10, 4, b.on ? Theme.OK : Theme.BORDER);
        Theme.round(g, b.on ? sx + 11 : sx + 1, y + 5, 8, 8, 3, b.on ? 0xFFFFFFFF : Theme.MUTED);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, tr("Anschluss: ") + title.getString(), 8, 8, Theme.TEXT, false);
        int now = menu.selected(), type = menu.type(now), off = menu.blocked(now);
        if (type < 0) return;
        g.text(font, icon(type).getHoverName(), 8, 22, Theme.MUTED, false);
        boolean closed = off == ConduitGeometry.OFF, redstone = type == ConduitTypes.REDSTONE;
        if (redstone) g.text(font, tr("Signalstärke: ") + menu.signal(), 8, 82, menu.signal() > 0 ? Theme.TEXT : Theme.MUTED, false);
        if (redstone) g.text(font, menu.controller() > 0 ? tr("Nur der Computer schaltet") : tr("Mini-PC: einzeln schalten"), 8, 103, Theme.MUTED, false);
        if (type == ConduitTypes.POWER) {
            g.text(font, tr("Upgrade fürs Stromnetz"), 8, 98, Theme.TEXT, false);
            g.text(font, tr("höchstens ") + String.format(de.marcel1853.crazypc.Lang.locale(), "%,d", menu.powerLimit()) + " FE/t", 8, 109, Theme.MUTED, false);
        }
        String state = closed ? tr("getrennt") : !menu.directional(now) ? "" : off == 0 ? tr("beides")
                : redstone ? off == ConduitGeometry.NO_INSERT ? tr("nur aufnehmen") : tr("nur ausgeben")
                : off == ConduitGeometry.NO_INSERT ? tr("nur Entnehmen") : tr("nur Einfügen");
        int pc = closed ? 0 : menu.controller();
        if (pc > 0) state = pc == 1 ? tr("Netzwerkkabel fehlt") : tr("Mini-PC bereit");
        g.text(font, state, imageWidth - 8 - font.width(state), 22, closed ? Theme.BAD : pc == 2 ? Theme.OK : Theme.WARN, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        int tab = tabAt(mouseX, mouseY);
        Button b = buttonAt(mouseX, mouseY);
        if (tab >= 0) g.setTooltipForNextFrame(font, icon(menu.type(tab)).getHoverName(), mouseX, mouseY);
        else if (b != null) g.setTooltipForNextFrame(font, Component.literal(b.help), mouseX, mouseY);
        else if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < ConnectorSettings.SIZE) {
            String help = hoveredSlot.index == ConnectorSettings.UPGRADE ? upgradeHelp()
                    : hoveredSlot.index == ConnectorSettings.COMPUTER ? menu.type(menu.selected()) == ConduitTypes.REDSTONE
                    ? tr("Mini-PC: Diesen Anschluss schaltet und liest nur noch der Computer. Dazu braucht es ein Netzwerkkabel im selben Block") : tr("Mini-PC: Er meldet dem Computer, was in diesem Behälter liegt. Jeder Behälter braucht einen, dazu ein Netzwerkkabel im selben Block (Weiß bis Grau, z. B. Limette)")
                    : menu.type(menu.selected()) == ConduitTypes.WATER ? tr("Filter: mit einem vollen Eimer anklicken") : tr("Filter: mit einem Item anklicken (es wird nicht verbraucht)");
            g.setTooltipForNextFrame(font, Component.literal(help), mouseX, mouseY);
        }
    }

    private String upgradeHelp() {
        return menu.type(menu.selected()) == ConduitTypes.POWER ? tr("Leitungs-Upgrade: 1,5-, 2- oder 3-faches Tempo, eines reicht fürs ganze Netz")
                : tr("Leitungs-Upgrade: 4-, 16- oder 64-fache Menge");
    }

    private void press(int slot, int action) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ConduitMenu.button(slot, action));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        int tab = tabAt(e.x(), e.y());
        Button b = buttonAt(e.x(), e.y());
        if (tab < 0 && b == null) return super.mouseClicked(e, doubleClick);
        press(tab >= 0 ? tab : menu.selected(), tab >= 0 ? ConduitMenu.SELECT : b.action);
        return true;
    }

    /** Klick auf einen Reiter neben dem Fenster gilt nicht als „außerhalb“. */
    @Override
    protected boolean hasClickedOutside(double mx, double my, int left, int top, int button) {
        return tabAt(mx, my) < 0 && super.hasClickedOutside(mx, my, left, top, button);
    }
}
