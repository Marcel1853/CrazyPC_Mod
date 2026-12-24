package de.marcel1853.crazypc.blueprint;

import static de.marcel1853.crazypc.Lang.tr;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Bauplan eines Blueprint-Bausteins: Titel, Kategorie, Ein-/Ausgänge, einstellbare Werte
 * und wie daraus Lua-Code entsteht. Reine Datenklasse ohne Minecraft-Abhängigkeit.
 */
public final class NodeDef {

    /** Art einer Verbindung; EXEC ist der Programmablauf, alle anderen sind Werte. */
    public enum PinType {
        EXEC(0xFFE6EAF2), VALUE(0xFFA9B1C2), NUMBER(0xFF7FD6A4), TEXT(0xFFF08FC0), BOOL(0xFFFF7A7A);

        public final int color;

        PinType(int color) {
            this.color = color;
        }

        public boolean isExec() {
            return this == EXEC;
        }
    }

    public enum Category {
        EVENT("Ereignisse", 0xFFE5534B), FLOW("Ablauf", 0xFF9AA3B5), ACTION("Aktionen", 0xFF3DA9FC),
        UI("Oberfläche", 0xFFF08FC0), DATA("Werte", 0xFF3DDC97), LUA("Lua", 0xFF8B6CFF), CUSTOM("Eigene Bausteine", 0xFFFFB84D);

        private final String label;
        public final int color;

        Category(String label, int color) {
            this.label = label;
            this.color = color;
        }

        public String label() {
            return tr(label);
        }
    }

    /** Ein Anschluss. def = Standardwert, wenn ein Werteingang nicht verbunden ist. */
    public record Pin(String key, String label, PinType type, String def) {
        /** Beschriftung in der Sprache des Spielers; der Schlüssel bleibt immer gleich. */
        @Override
        public String label() {
            return tr(label);
        }

        public static Pin exec(String key, String label) {
            return new Pin(key, label, PinType.EXEC, "");
        }
    }

    /** Art eines einstellbaren Werts. */
    public enum ParamKind { TEXT, NUMBER, NAME, CHOICE, CODE }

    public record Param(String key, String label, ParamKind kind, String def, List<String> options) {
        @Override
        public String label() {
            return tr(label);
        }
    }

    /** Erzeugt Anweisungen (für Bausteine mit Ablauf). */
    public interface StatementGen {
        void emit(LuaCompiler.Ctx c, Node n);
    }

    /** Erzeugt einen Ausdruck für einen Ausgang (für reine Werte-Bausteine). */
    public interface ExprGen {
        String expr(LuaCompiler.Ctx c, Node n, String outPin);
    }

    public final String id;
    private final String title, description;
    public final Category category;
    final List<Pin> inputs = new ArrayList<>(), outputs = new ArrayList<>();
    final List<Param> params = new ArrayList<>();
    StatementGen statement;
    ExprGen expr;
    /** Bausteine der Oberfläche: Code zum Anlegen; ihr Ablauf beginnt hier wie bei einem Ereignis. */
    StatementGen setup;
    /** Ereignis-Bausteine: Lua-Ereignisname (oder null für Start/Funktion/Timer, siehe Compiler). */
    String event;
    /** Bausteine mit veränderlichen Ausgängen (z. B. Funktion mit eigenen Parametern). */
    Function<Node, List<Pin>> dynamicOutputs;
    /** Platzhalter für einen (noch) unbekannten Baustein. */
    boolean missing;

    NodeDef(String id, String title, Category category, String description) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.description = description == null ? "" : description;
    }

    // ---------------- Aufbau (Builder-Stil) ----------------

    NodeDef in(String key, String label, PinType type, String def) {
        inputs.add(new Pin(key, label, type, def));
        return this;
    }

    NodeDef execIn() {
        inputs.add(0, Pin.exec("in", ""));
        return this;
    }

    NodeDef out(String key, String label, PinType type) {
        outputs.add(new Pin(key, label, type, ""));
        return this;
    }

    NodeDef execOut(String key, String label) {
        outputs.add(Pin.exec(key, label));
        return this;
    }

    NodeDef param(String key, String label, ParamKind kind, String def, String... options) {
        params.add(new Param(key, label, kind, def, List.of(options)));
        return this;
    }

    NodeDef gen(StatementGen g) {
        this.statement = g;
        return this;
    }

    NodeDef expr(ExprGen g) {
        this.expr = g;
        return this;
    }

    NodeDef setup(StatementGen g) {
        this.setup = g;
        return this;
    }

    NodeDef event(String luaEvent) {
        this.event = luaEvent;
        return this;
    }

    NodeDef dynamicOutputs(Function<Node, List<Pin>> f) {
        this.dynamicOutputs = f;
        return this;
    }

    // ---------------- Abfragen ----------------

    /** Titel in der Sprache des Spielers; eigene Bausteine heißen immer so, wie ihr Autor sie nannte. */
    public String title() {
        return category == Category.CUSTOM ? title : tr(title);
    }

    public String description() {
        return category == Category.CUSTOM ? description : tr(description);
    }

    public List<Pin> inputs(Node n) {
        return inputs;
    }

    public List<Pin> outputs(Node n) {
        if (dynamicOutputs == null) return outputs;
        List<Pin> all = new ArrayList<>(outputs);
        all.addAll(dynamicOutputs.apply(n));
        return all;
    }

    public List<Param> params() {
        return params;
    }

    public boolean isEvent() {
        return category == Category.EVENT || setup != null;
    }

    /** Reiner Werte-Baustein (kein Ablauf-Eingang, berechnet nur Ausdrücke). */
    public boolean isPure() {
        return expr != null;
    }

    public Pin input(Node n, String key) {
        for (Pin p : inputs(n)) if (p.key().equals(key)) return p;
        return null;
    }

    public Pin output(Node n, String key) {
        for (Pin p : outputs(n)) if (p.key().equals(key)) return p;
        return null;
    }
}
