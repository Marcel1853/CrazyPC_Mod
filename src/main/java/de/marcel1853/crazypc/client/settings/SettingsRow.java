package de.marcel1853.crazypc.client.settings;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Eine Zeile im Einstellungsfenster. Das Fenster gibt Platz und Maus vor, die Zeile zeichnet sich und ändert ihren Wert. */
abstract class SettingsRow {
    final String label, tip;
    /** Nur ansehen (Serverseite ohne Rechte). */
    boolean locked;

    SettingsRow(String label, String tip) {
        this.label = label;
        this.tip = tip;
    }

    int height() {
        return 20;
    }

    abstract void draw(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my, boolean over);

    /** true = verarbeitet; mx und my zählen ab der linken oberen Ecke der Zeile. */
    boolean click(double mx, double my, int w) {
        return false;
    }

    void drag(double mx, int w) {
    }

    void release() {
    }

    /** Mausrad; false = diese Zeile hat keinen Regler. */
    boolean wheel(int dir) {
        return false;
    }

    private static void box(GuiGraphicsExtractor g, int x, int y, int w, boolean hot) {
        Theme.card(g, x, y, w, 17, 3, hot ? Theme.PANEL_LIGHT : Theme.PANEL, hot ? Theme.ACCENT : Theme.BORDER);
    }

    static final class Toggle extends SettingsRow {
        private final BooleanSupplier get;
        private final Consumer<Boolean> set;

        Toggle(String label, String tip, BooleanSupplier get, Consumer<Boolean> set) {
            super(label, tip);
            this.get = get;
            this.set = set;
        }

        @Override
        void draw(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my, boolean over) {
            boolean on = get.getAsBoolean();
            box(g, x, y, w, over && !locked);
            g.text(font, font.plainSubstrByWidth(label, w - 36), x + 6, y + 5, locked ? Theme.MUTED : Theme.TEXT, false);
            Theme.round(g, x + w - 26, y + 4, 20, 10, 4, on ? Theme.OK : Theme.BORDER);
            Theme.round(g, on ? x + w - 15 : x + w - 25, y + 5, 8, 8, 3, on ? 0xFFFFFFFF : Theme.MUTED);
        }

        @Override
        boolean click(double mx, double my, int w) {
            set.accept(!get.getAsBoolean());
            return true;
        }
    }

    /** Regler mit festen Schritten: live wirkt beim Ziehen, done beim Loslassen. */
    static final class Slider extends SettingsRow {
        private final int[] steps;
        private final IntFunction<String> text;
        private final IntSupplier get;
        private final IntConsumer live, done;
        private int value;
        private boolean dragging;

        Slider(String label, String tip, int[] steps, IntFunction<String> text, IntSupplier get, IntConsumer live, IntConsumer done) {
            super(label, tip);
            this.steps = steps;
            this.text = text;
            this.get = get;
            this.live = live;
            this.done = done;
        }

        @Override
        int height() {
            return 25;
        }

        private int index(int v) {
            int best = 0;
            for (int i = 0; i < steps.length; i++) if (Math.abs(steps[i] - v) < Math.abs(steps[best] - v)) best = i;
            return best;
        }

        @Override
        void draw(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my, boolean over) {
            int v = dragging ? value : get.getAsInt(), knob = x + index(v) * w / (steps.length - 1);
            String t = text.apply(v);
            g.text(font, label, x, y + 2, Theme.TEXT, false);
            g.text(font, t, x + w - font.width(t), y + 2, locked ? Theme.MUTED : Theme.ACCENT, false);
            Theme.round(g, x, y + 15, w, 4, 2, Theme.BORDER);
            if (knob > x) Theme.round(g, x, y + 15, knob - x, 4, 2, locked ? Theme.MUTED : Theme.ACCENT);
            if (!locked) Theme.round(g, Math.clamp(knob - 3, x, x + w - 6), y + 12, 6, 10, 2, over || dragging ? 0xFFFFFFFF : Theme.TEXT);
        }

        @Override
        boolean click(double mx, double my, int w) {
            value = get.getAsInt();
            dragging = true;
            drag(mx, w);
            return true;
        }

        @Override
        void drag(double mx, int w) {
            if (!dragging) return;
            int v = steps[Math.clamp((int) Math.round(mx * (steps.length - 1) / w), 0, steps.length - 1)];
            if (v == value) return;
            value = v;
            live.accept(v);
        }

        @Override
        void release() {
            if (dragging && value != get.getAsInt()) done.accept(value);
            dragging = false;
        }

        @Override
        boolean wheel(int dir) {
            if (dragging) return true;
            int old = get.getAsInt(), v = steps[Math.clamp(index(old) + dir, 0, steps.length - 1)];
            if (v != old) {
                live.accept(v);
                done.accept(v);
            }
            return true;
        }
    }

    /** Auswahl aus festen Namen: links vom Pfeil zurück, sonst weiter. */
    static final class Choice extends SettingsRow {
        private final String[] names;
        private final IntSupplier get;
        private final IntConsumer set;

        Choice(String label, String tip, String[] names, IntSupplier get, IntConsumer set) {
            super(label, tip);
            this.names = names;
            this.get = get;
            this.set = set;
        }

        @Override
        void draw(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my, boolean over) {
            box(g, x, y, w, over);
            g.text(font, label, x + 6, y + 5, Theme.TEXT, false);
            int half = w / 2;
            g.text(font, "‹", x + half, y + 5, over && mx < x + half + 12 ? Theme.TEXT : Theme.MUTED, false);
            g.text(font, "›", x + w - 10, y + 5, over && mx >= x + half + 12 ? Theme.TEXT : Theme.MUTED, false);
            g.centeredText(font, names[get.getAsInt()], x + half + (w - half) / 2, y + 5, Theme.ACCENT);
        }

        @Override
        boolean click(double mx, double my, int w) {
            boolean back = mx >= w / 2 && mx < w / 2 + 12;
            set.accept((get.getAsInt() + (back ? names.length - 1 : 1)) % names.length);
            return true;
        }
    }

    static final class Action extends SettingsRow {
        private final Runnable run;

        Action(String label, Runnable run) {
            super(label, "");
            this.run = run;
        }

        @Override
        void draw(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my, boolean over) {
            box(g, x, y, w, over);
            g.centeredText(font, label, x + w / 2, y + 5, Theme.TEXT);
        }

        @Override
        boolean click(double mx, double my, int w) {
            run.run();
            return true;
        }
    }

    /** Liste von Namen: Eingabefeld mit „Hinzufügen“, darunter jeder Eintrag mit ×. */
    static final class Names extends SettingsRow {
        private static final int ADD = 70, LIST_Y = 34, LINE = 13;
        private final String pattern;
        private final Supplier<List<String>> get;
        private final Consumer<List<String>> set;
        @Nullable EditBox input;

        Names(String label, String tip, String pattern, Supplier<List<String>> get, Consumer<List<String>> set) {
            super(label, tip);
            this.pattern = pattern;
            this.get = get;
            this.set = set;
        }

        EditBox field(Font font) {
            EditBox e = new EditBox(font, 0, 0, 120, 12, Component.literal(label));
            e.setMaxLength(100);
            e.setBordered(false);
            input = e;
            return e;
        }

        @Override
        int height() {
            return LIST_Y + Math.max(1, get.get().size()) * LINE + 4;
        }

        private String typed() {
            return input == null ? "" : input.getValue().strip();
        }

        @Override
        void draw(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my, boolean over) {
            g.text(font, label, x, y + 3, Theme.TEXT, false);
            if (input == null) return;
            boolean bad = !typed().isEmpty() && !typed().matches(pattern);
            Theme.card(g, x, y + 14, w - ADD - 4, 16, 3, Theme.SLOT, bad ? Theme.BAD : input.isFocused() ? Theme.ACCENT : Theme.BORDER);
            input.setX(x + 6);
            input.setY(y + 18);
            input.setWidth(w - ADD - 16);
            input.extractRenderState(g, mx, my, 0);
            boolean hot = over && mx >= x + w - ADD && my >= y + 14 && my < y + 30;
            Theme.card(g, x + w - ADD, y + 14, ADD, 16, 3, hot ? Theme.PANEL_LIGHT : Theme.PANEL, hot ? Theme.ACCENT : Theme.BORDER);
            g.centeredText(font, tr("Hinzufügen"), x + w - ADD / 2, y + 18, typed().isEmpty() || bad ? Theme.MUTED : Theme.TEXT);
            List<String> l = get.get();
            if (l.isEmpty()) g.text(font, tr("Liste ist leer"), x + 6, y + LIST_Y + 2, Theme.MUTED, false);
            for (int i = 0; i < l.size(); i++) {
                int ly = y + LIST_Y + i * LINE;
                boolean cross = over && mx >= x + w - 16 && my >= ly && my < ly + LINE;
                g.text(font, font.plainSubstrByWidth(l.get(i), w - 30), x + 6, ly + 2, Theme.TEXT, false);
                g.text(font, "×", x + w - 11, ly + 2, cross ? Theme.BAD : Theme.MUTED, false);
            }
        }

        void add() {
            if (typed().isEmpty() || !typed().matches(pattern)) return;
            List<String> l = new ArrayList<>(get.get());
            if (l.stream().noneMatch(typed()::equalsIgnoreCase)) l.add(typed());
            set.accept(l);
            if (input != null) input.setValue("");
        }

        /** Trifft die Maus das Eingabefeld? */
        boolean onField(double mx, double my, int w) {
            return my >= 14 && my < 30 && mx < w - ADD - 4;
        }

        @Override
        boolean click(double mx, double my, int w) {
            if (my >= 14 && my < 30 && mx >= w - ADD) add();
            int i = (int) Math.floor((my - LIST_Y) / LINE);
            if (mx >= w - 16 && i >= 0 && i < get.get().size()) {
                List<String> l = new ArrayList<>(get.get());
                l.remove(i);
                set.accept(l);
            }
            return true;
        }
    }
}
