package de.marcel1853.crazypc.client.suit;

import de.marcel1853.crazypc.suit.Suit;
import de.marcel1853.crazypc.suit.SuitPayloads;
import de.marcel1853.crazypc.suit.SuitShield;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Einblendung im geschlossenen Visier: Akku und die Felder des eigenen Programms. */
final class SuitHud {
    private static final int MIN = 60, ROW = 11, HEAD = 13, BLUE = 0xFF57A5FF, VIOLET = 0xFF9A7BFF;
    private static final String MAIN = "main";
    private static final SuitPayloads.Panel START = new SuitPayloads.Panel(MAIN, new SuitPayloads.Place(0, 6, 6, 0, 100, true), List.of(), false);
    /** Anzeigen von Minecraft, die ein Programm abschalten darf. */
    private static final Map<Identifier, Integer> VANILLA = Map.of(VanillaGuiLayers.PLAYER_HEALTH, SuitPayloads.Hud.HEALTH, VanillaGuiLayers.FOOD_LEVEL, SuitPayloads.Hud.FOOD,
            VanillaGuiLayers.ARMOR_LEVEL, SuitPayloads.Hud.ARMOR, VanillaGuiLayers.AIR_LEVEL, SuitPayloads.Hud.AIR, VanillaGuiLayers.EXPERIENCE_LEVEL, SuitPayloads.Hud.EXPERIENCE,
            VanillaGuiLayers.CONTEXTUAL_INFO_BAR, SuitPayloads.Hud.EXPERIENCE, VanillaGuiLayers.CONTEXTUAL_INFO_BAR_BACKGROUND, SuitPayloads.Hud.EXPERIENCE,
            VanillaGuiLayers.HOTBAR, SuitPayloads.Hud.HOTBAR);

    private static final Map<String, SuitPayloads.Panel> PANELS = new LinkedHashMap<>(Map.of(MAIN, START));
    private static int hidden;
    /** Schildpunkte + 1; 0 = kein Schild. */
    static int shield;

    private SuitHud() {
    }

    static void set(SuitPayloads.Hud hud) {
        hidden = hud.hidden();
        for (SuitPayloads.Panel p : hud.panels()) {
            if (p.gone()) PANELS.remove(p.name());
            else PANELS.put(p.name(), p);
        }
    }

    static void reset() {
        PANELS.clear();
        PANELS.put(MAIN, START);
        hidden = 0;
        shield = 0;
    }

    /** Nur mit Helm, Strom und geschlossenem Visier; sonst sind Herzen und Hunger immer zu sehen. */
    static boolean active() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && Suit.wears(p, EquipmentSlot.HEAD) && Suit.powered(p) && !Suit.open(p.getItemBySlot(EquipmentSlot.HEAD));
    }

    static boolean hides(Identifier layer) {
        return hidden != 0 && (hidden & VANILLA.getOrDefault(layer, 0)) != 0 && active();
    }

    static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        if (!active()) return;
        for (SuitPayloads.Panel p : PANELS.values()) panel(g, p);
    }

    private static void panel(GuiGraphicsExtractor g, SuitPayloads.Panel p) {
        boolean battery = p.name().equals(MAIN) && (hidden & SuitPayloads.Hud.BATTERY) == 0;
        String warning = p.name().equals(MAIN) ? SuitSense.warning(Minecraft.getInstance().player) : null;
        if (!battery && warning == null && p.lines().isEmpty()) return;
        Font font = Minecraft.getInstance().font;
        SuitPayloads.Place at = p.place();
        int w = at.width();
        if (w == 0) {
            w = MIN;
            for (SuitPayloads.Line l : p.lines()) w = Math.max(w, font.width(l.text()));
            if (warning != null) w = Math.max(w, font.width(warning));
        }
        int h = (battery ? HEAD : 0) + (warning == null ? 0 : ROW) + p.lines().stream().mapToInt(SuitHud::height).sum() + 4, full = w + 10;
        float scale = at.scale() / 100f;
        // Spalte und Reihe des Platzes: 0 = links/oben, 1 = Mitte, 2 = rechts/unten
        float x = (g.guiWidth() - full * scale) * (at.anchor() % 3) / 2 + at.x(), y = (g.guiHeight() - h * scale) * (at.anchor() / 3) / 2 + at.y();
        x = MinimapArea.beside(x, y, full * scale, h * scale, g.guiWidth(), g.guiHeight());
        g.pose().pushMatrix();
        g.pose().translate(Math.round(x), Math.round(y));
        g.pose().scale(scale, scale);
        if (at.background()) {
            g.fill(0, 0, full, h, 0x70080C16);
            g.fillGradient(0, 0, 2, h, BLUE, VIOLET);
        }
        int row = 3;
        if (battery) {
            battery(g, font);
            row += HEAD;
        }
        if (warning != null) {
            g.text(font, warning, 6, row, 0xFFFF6B6B);
            row += ROW;
        }
        for (SuitPayloads.Line l : p.lines()) {
            g.text(font, font.plainSubstrByWidth(l.text(), w), 6, row, l.color());
            if (l.bar() >= 0) {
                g.fill(6, row + 10, 6 + w, row + 13, 0xFF1C2233);
                g.fill(6, row + 10, 6 + w * l.bar() / 100, row + 13, l.color());
            }
            row += height(l);
        }
        g.pose().popMatrix();
    }

    private static void battery(GuiGraphicsExtractor g, Font font) {
        int percent = Suit.percent(Minecraft.getInstance().player.getItemBySlot(EquipmentSlot.CHEST));
        g.fill(6, 3, 24, 11, 0xFF3A4358);
        g.fill(24, 5, 26, 9, 0xFF3A4358);
        g.fill(7, 4, 7 + 16 * percent / 100, 10, percent > 50 ? BLUE : percent > 20 ? 0xFFFFB84D : 0xFFFF5555);
        g.text(font, percent + " %", 30, 3, 0xFFEAF2FF);
        if (shield > 0) {   // schmale Leiste unter dem Akku
            g.fill(6, 12, 26, 14, 0xFF1C2233);
            g.fill(6, 12, 6 + 20 * (shield - 1) / SuitShield.MAX, 14, 0xFF5FE3FF);
        }
    }

    private static int height(SuitPayloads.Line l) {
        return l.bar() >= 0 ? ROW + 5 : ROW;
    }
}
