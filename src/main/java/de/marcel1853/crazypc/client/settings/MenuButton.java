package de.marcel1853.crazypc.client.settings;

import static de.marcel1853.crazypc.Lang.tr;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.Comparator;
import java.util.List;

/** Kleiner Knopf mit Bildschirm im Haupt- und Pausemenü: öffnet die Einstellungen von CrazyPC. */
public final class MenuButton extends Button {
    private static final int SIZE = 20;

    private MenuButton(int x, int y, Screen menu) {
        super(x, y, SIZE, SIZE, Component.empty(), b -> SettingsScreen.open(menu), s -> Component.literal(tr("CrazyPC – Einstellungen")));
        setTooltip(Tooltip.create(Component.literal(tr("CrazyPC – Einstellungen"))));
    }

    /** Zuletzt, damit die Knöpfe anderer Mods schon da sind. */
    public static void register(IEventBus bus) {
        bus.addListener(EventPriority.LOWEST, MenuButton::add);
    }

    private static void add(ScreenEvent.Init.Post e) {
        Screen s = e.getScreen();
        if (!(s instanceof TitleScreen) && !(s instanceof PauseScreen p && p.showsPauseMenu())) return;
        List<AbstractWidget> all = e.getListenersList().stream().filter(l -> l instanceof AbstractWidget a && a.visible).map(l -> (AbstractWidget) l)
                .sorted(Comparator.comparingInt(AbstractWidget::getY)).toList();
        int x = s.width - SIZE - 4, y = 4;   // Notlösung für ganz andere Menüs
        for (AbstractWidget a : all) {
            int nx = a.getX() + a.getWidth() + 4, ny = a.getY();
            if (a.getWidth() < 90 || a.getHeight() != SIZE || nx + SIZE > s.width || all.stream().anyMatch(o -> hits(o, nx, ny))) continue;
            x = nx;
            y = ny;
            break;
        }
        e.addListener(new MenuButton(x, y, s));
    }

    private static boolean hits(AbstractWidget o, int x, int y) {
        return o.getX() < x + SIZE && o.getX() + o.getWidth() > x && o.getY() < y + SIZE && o.getY() + o.getHeight() > y;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float a) {
        extractDefaultSprite(g);
        int x = getX() + 4, y = getY() + 4;
        g.fill(x, y, x + 12, y + 9, 0xFF8B6CFF);          // Bildschirm mit Rahmen
        g.fill(x + 1, y + 1, x + 11, y + 8, 0xFF0A0C10);
        g.fill(x + 2, y + 3, x + 3, y + 4, 0xFF3DDC97);   // Eingabezeichen
        g.fill(x + 3, y + 4, x + 4, y + 5, 0xFF3DDC97);
        g.fill(x + 2, y + 5, x + 3, y + 6, 0xFF3DDC97);
        g.fill(x + 5, y + 5, x + 9, y + 6, isHoveredOrFocused() ? 0xFFFFFFFF : 0xFF3DA9FC);
        g.fill(x + 5, y + 9, x + 7, y + 11, 0xFF8A93A6);  // Fuß
        g.fill(x + 3, y + 11, x + 9, y + 12, 0xFFE6EAF2);
    }
}
