package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel.Action;
import de.marcel1853.crazypc.station.DevicePanel.Kind;
import de.marcel1853.crazypc.station.DevicePanel.Row;
import de.marcel1853.crazypc.station.DevicePanel.State;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.KeyEvent;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import de.marcel1853.crazypc.port.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Zeichnet jedes Gerätefenster aus den Zeilen, die der Server schickt (siehe DevicePanel). */
public class DeviceScreen extends de.marcel1853.crazypc.port.PortContainerScreen<DeviceMenu> {
    private static final int W = 220, H = 208, X = 8, INNER = W - 16;

    private static @Nullable State data;
    private final Map<Integer, EditBox> fields = new HashMap<>();
    private final Map<Integer, String> sent = new HashMap<>();
    private final java.util.Set<Integer> locked = new java.util.HashSet<>();
    private final HelpButton help = new HelpButton();
    private final SoundButton sound = new SoundButton();
    private @Nullable String tip;
    private long copied;
    /** Höhe des Fensters, wächst mit dem Inhalt. */
    private int boxH = 120;

    public DeviceScreen(DeviceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, W, H);
    }

    public static void receive(State s) {
        data = s;
    }

    private @Nullable State state() {
        return data != null && data.menu() == menu.containerId ? data : null;
    }

    private static boolean box(State s) {
        return s.page().equals("boxen") || s.page().equals("subwoofer");
    }

    private static void send(int id, String value) {
        ClientPacketDistributor.sendToServer(new Action(id, value));
    }

    /** Alle geänderten Felder abschicken. */
    private void flush() {
        fields.forEach((id, f) -> {
            if (!locked.contains(id) && !f.getValue().equals(sent.get(id))) {
                sent.put(id, f.getValue());
                send(id, f.getValue());
            }
        });
    }

    @Override
    public void removed() {
        if (state() != null) flush();
        super.removed();
    }

    /** Übersetzt jeden Teil einer Beschriftung (siehe DevicePanel.parts). */
    private static String words(String text) {
        if (text.indexOf('\u0001') < 0) return tr(text);
        StringBuilder b = new StringBuilder();
        for (String p : text.split("\u0001")) {
            ResourceLocation id = p.startsWith("item:") ? ResourceLocation.tryParse(p.substring(5)) : null;
            b.append(id == null ? tr(p) : BuiltInRegistries.ITEM.getOptional(id).map(i -> new ItemStack(i).getHoverName().getString()).orElse(id.toString()));
        }
        return b.toString();
    }

    private int height(Row r) {
        return switch (r.type()) {
            case TEXT -> font.split(Component.literal(tr(r.label())), INNER).size() * 10 + 5;
            case INFO -> 13;
            case GRAPH -> 54;
            case RESULT -> 30;
            default -> 20;
        };
    }

    private EditBox field(Row r, int y) {
        EditBox f = fields.computeIfAbsent(r.id(), id -> {
            EditBox e = new EditBox(font, 0, 0, 110, 14, Component.literal(tr(r.label())));
            e.setMaxLength(256);
            e.setBordered(false);
            e.setValue(r.value());
            sent.put(id, r.value());
            addWidget(e);
            return e;
        });
        f.setEditable(!r.locked());
        if (r.locked()) locked.add(r.id());
        else locked.remove(r.id());
        // Stand vom Server übernehmen, solange hier niemand tippt
        if (!f.isFocused() && f.getValue().equals(sent.get(r.id())) && !f.getValue().equals(r.value())) {
            f.setValue(r.value());
            sent.put(r.id(), r.value());
        }
        f.setX(leftPos + W - X - 112);
        f.setY(topPos + y + 5);
        f.setWidth(108);
        return f;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        State s = state();
        if (s != null) boxH = 28 + s.rows().stream().mapToInt(this::height).sum();
        topPos = Math.max(0, (height - boxH) / 2);
        super.extractBackground(g, mouseX, mouseY, a);
        Theme.window(g, leftPos, topPos, imageWidth, boxH);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 8, 8, Theme.TEXT, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        State s = state();
        help.draw(g, font, leftPos + W - 19, topPos + 6, mouseX, mouseY, "");
        if (s == null) return;
        if (box(s)) sound.draw(g, font, leftPos + W - 33, topPos + 6, mouseX, mouseY);
        tip = null;
        int y = 24;
        for (Row r : s.rows()) {
            row(g, r, y, mouseX, mouseY, a);
            y += height(r);
        }
        if (tip != null) g.setTooltipForNextFrame(font, font.split(Component.literal(tip), 200), mouseX, mouseY);
    }

    private void row(GuiGraphicsExtractor g, Row r, int ry, int mx, int my, float a) {
        int x = leftPos + X, y = topPos + ry;
        boolean over = hit(mx, my, ry, 18);
        String label = words(r.label());
        if (over && r.locked()) tip = tr("Nur der Besitzer kann das ändern");
        boolean hover = over && !r.locked();
        switch (r.type()) {
            case TEXT -> {
                int i = 0;
                for (var line : font.split(Component.literal(label), INNER)) g.text(font, line, x, y + 10 * i++, Theme.MUTED, false);
            }
            case INFO -> {
                g.text(font, label, x, y + 2, Theme.MUTED, false);
                String v = r.on() ? words(r.value()) : r.value(), cut = font.plainSubstrByWidth(v, INNER - font.width(label) - 8);
                g.text(font, cut, x + INNER - font.width(cut), y + 2, Theme.TEXT, false);
                if (cut.length() < v.length() && hit(mx, my, ry, 12)) tip = v;
            }
            case SWITCH -> {
                card(g, y, hover);
                g.text(font, label, x + 6, y + 5, r.locked() ? Theme.MUTED : Theme.TEXT, false);
                Theme.round(g, x + INNER - 26, y + 4, 20, 10, 4, r.on() ? Theme.OK : Theme.BORDER);
                Theme.round(g, r.on() ? x + INNER - 15 : x + INNER - 25, y + 5, 8, 8, 3, r.on() ? 0xFFFFFFFF : Theme.MUTED);
            }
            case STEP -> {
                g.text(font, label, x, y + 5, Theme.TEXT, false);
                int minus = x + INNER - 82, plus = x + INNER - 16;
                small(g, minus, y, "−", !r.locked() && mx >= minus && mx < minus + 16 && over);
                small(g, plus, y, "+", !r.locked() && mx >= plus && over);
                g.centeredText(font, r.value(), x + INNER - 41, y + 5, Theme.TEXT);
            }
            case INPUT -> {
                g.text(font, label, x, y + 5, Theme.TEXT, false);
                EditBox f = field(r, ry);
                Theme.card(g, x + INNER - 116, y, 116, 18, 3, Theme.SLOT, f.isFocused() ? Theme.ACCENT : Theme.BORDER);
                f.render(g.real, mx, my, a);
            }
            case BUTTON -> {
                card(g, y, hover);
                String cut = font.plainSubstrByWidth(label, INNER - 10);
                g.centeredText(font, cut, x + INNER / 2, y + 5, r.locked() ? Theme.MUTED : Theme.TEXT);
                if (hover && (!r.value().isEmpty() || cut.length() < label.length())) tip = r.value().isEmpty() ? label : label + "\n" + tr("Gültig für") + ": " + r.value();
            }
            case GRAPH -> graph(g, r, label, x, y);
            case RESULT -> {
                boolean can = !r.value().isEmpty() && hit(mx, my, ry + 11, 16);
                g.text(font, label, x, y, Theme.MUTED, false);
                Theme.card(g, x, y + 11, INNER, 16, 3, Theme.SLOT, can ? Theme.ACCENT : Theme.BORDER);
                g.text(font, font.plainSubstrByWidth(tr(r.value()), INNER - 10), x + 5, y + 15, Theme.TEXT, false);
                if (can) tip = System.currentTimeMillis() - copied < 1500 ? tr("Kopiert") : tr("Klick: kopieren");
            }
        }
    }

    private void card(GuiGraphicsExtractor g, int y, boolean hover) {
        Theme.card(g, leftPos + X, y, INNER, 18, 3, hover ? Theme.PANEL_LIGHT : Theme.PANEL, hover ? Theme.ACCENT : Theme.BORDER);
    }

    private void small(GuiGraphicsExtractor g, int x, int y, String s, boolean hover) {
        Theme.card(g, x, y, 16, 18, 3, hover ? Theme.PANEL_LIGHT : Theme.PANEL, hover ? Theme.ACCENT : Theme.BORDER);
        g.centeredText(font, s, x + 8, y + 5, Theme.TEXT);
    }

    /** Verlauf der letzten Minute, rechts ist jetzt. */
    private void graph(GuiGraphicsExtractor g, Row r, String label, int x, int y) {
        Theme.card(g, x, y, INNER, 50, 3, Theme.SLOT, Theme.BORDER);
        int n = r.data().size(), max = Math.max(1, r.number());
        for (int i = 0; i < n; i++) {
            int h = (int) Math.round(r.data().get(i) * 36.0 / max), px = x + INNER - 3 - (n - i) * 3;
            if (h > 0) g.fill(px, y + 48 - h, px + 2, y + 48, i == n - 1 ? Theme.OK : Theme.ACCENT);
        }
        g.text(font, label, x + 4, y + 3, Theme.MUTED, false);
        String top = String.format(de.marcel1853.crazypc.Lang.locale(), "%,d FE/t", r.number());
        g.text(font, top, x + INNER - 4 - font.width(top), y + 3, Theme.MUTED, false);
    }

    private boolean hit(double mx, double my, int ry, int h) {
        return mx >= leftPos + X && mx < leftPos + X + INNER && my >= topPos + ry && my < topPos + ry + h;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        State s = state();
        if (s == null) return super.mouseClicked(e, doubleClick);
        if (help.click(e.x(), e.y(), s.page()) || box(s) && sound.click(e.x(), e.y())) return true;
        flush();
        fields.values().forEach(f -> f.setFocused(false));
        setFocused(null);
        int ry = 24;
        for (Row r : s.rows()) {
            if (hit(e.x(), e.y(), ry, height(r) - 2) && !r.locked()) {
                int rx = (int) e.x() - leftPos - X;
                if (r.type() == Kind.SWITCH || r.type() == Kind.BUTTON) send(r.id(), "");
                else if (r.type() == Kind.STEP && rx >= INNER - 82 && (rx < INNER - 66 || rx >= INNER - 16)) send(r.id(), (rx >= INNER - 16 ? "+" : "-") + (net.minecraft.client.gui.screens.Screen.hasShiftDown() ? 10 : 1));
                else if (r.type() == Kind.RESULT && !r.value().isEmpty()) {
                    minecraft.keyboardHandler.setClipboard(r.value());
                    copied = System.currentTimeMillis();
                } else if (r.type() == Kind.INPUT && rx >= INNER - 116) {
                    EditBox f = field(r, ry);
                    setFocused(f);
                    f.mouseClicked(e.x(), e.y(), e.button());
                    f.setFocused(true);
                }
                return true;
            }
            ry += height(r);
        }
        return super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        for (EditBox f : List.copyOf(fields.values())) {
            if (!f.isFocused() || e.key() == InputConstants.KEY_ESCAPE) continue;
            if (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER) {
                flush();
                f.setFocused(false);
                setFocused(null);
            } else f.keyPressed(e.key(), e.scancode(), e.modifiers());
            return true;   // Buchstaben gehören dem Feld, nicht den Tasten von Minecraft
        }
        return super.keyPressed(e);
    }
}
