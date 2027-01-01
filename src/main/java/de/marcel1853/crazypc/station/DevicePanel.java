package de.marcel1853.crazypc.station;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Baukasten für einfache Gerätefenster: Das Gerät beschreibt seine Zeilen, der Server schickt sie, der Client zeichnet
 * sie. Beschriftungen sind deutsche Texte und werden erst beim Zeichnen übersetzt.
 */
public interface DevicePanel {
    /** Wiki-Seite hinter dem Fragezeichen. */
    String wikiPage();

    void rows(Rows r, DeviceMenu menu);

    /** Darf dieser Spieler das Gerät einstellen? */
    default boolean mayEdit(ServerPlayer p) {
        return true;
    }

    /** Eingabe in Zeile {@code id}; {@code value} ist der Text eines Feldes oder „+“ und „-“ mit der Schrittweite. */
    void action(ServerPlayer p, DeviceMenu menu, int id, String value);

    /** „+10“ oder „-1“ als Zahl. */
    default int stepOf(String value) {
        return value.matches("[+-]\\d{1,3}") ? Integer.parseInt(value) : 0;
    }

    /** Beschriftung aus mehreren Teilen: Der Client übersetzt jeden für sich, „item:…“ wird zum Namen des Items. */
    static String parts(String... p) {
        return String.join("\u0001", p);
    }

    /** Mehr passt nicht in ein Paket; der Spieler würde sonst vom Server getrennt. */
    int MAX_ROWS = 32, MAX_DATA = 120;

    enum Kind {TEXT, INFO, SWITCH, STEP, INPUT, BUTTON, GRAPH, RESULT}

    /** {@code number}: Bit 0 = an, Bit 1 = gesperrt; bei GRAPH der Höchstwert. */
    record Row(int kind, int id, String label, String value, int number, List<Integer> data) {
        static final StreamCodec<ByteBuf, Row> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Row::kind, ByteBufCodecs.VAR_INT, Row::id,
                ByteBufCodecs.STRING_UTF8, Row::label, ByteBufCodecs.STRING_UTF8, Row::value, ByteBufCodecs.VAR_INT, Row::number,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(MAX_DATA)), Row::data, Row::new);

        public Kind type() {
            return Kind.values()[Math.floorMod(kind, Kind.values().length)];
        }

        public boolean on() {
            return (number & 1) != 0;
        }

        public boolean locked() {
            return (number & 2) != 0;
        }
    }

    /** Sammelt die Zeilen; {@code mine} = der Betrachter darf einstellen. */
    final class Rows {
        final List<Row> list = new ArrayList<>();
        private final int lock;

        Rows(boolean mine) {
            lock = mine ? 0 : 2;
        }

        private Rows add(Kind k, int id, String label, String value, int number, List<Integer> data) {
            if (list.size() < MAX_ROWS) list.add(new Row(k.ordinal(), id, label, value, number, data.size() > MAX_DATA ? data.subList(data.size() - MAX_DATA, data.size()) : data));
            return this;
        }

        public Rows text(String text) {
            return add(Kind.TEXT, 0, text, "", 0, List.of());
        }

        public Rows info(String label, String value) {
            return add(Kind.INFO, 0, label, value, 0, List.of());
        }

        /** Wie info, der Wert wird übersetzt. */
        public Rows word(String label, String value) {
            return add(Kind.INFO, 0, label, value, 1, List.of());
        }

        public Rows toggle(int id, String label, boolean on) {
            return add(Kind.SWITCH, id, label, "", (on ? 1 : 0) | lock, List.of());
        }

        public Rows step(int id, String label, String value) {
            return add(Kind.STEP, id, label, value, lock, List.of());
        }

        public Rows input(int id, String label, String value) {
            return add(Kind.INPUT, id, label, value, lock, List.of());
        }

        /** Feld und Knopf, die jeder benutzen darf. */
        public Rows openInput(int id, String label, String value) {
            return add(Kind.INPUT, id, label, value, 0, List.of());
        }

        public Rows button(int id, String label, boolean everyone) {
            return add(Kind.BUTTON, id, label, "", everyone ? 0 : lock, List.of());
        }

        /** Knopf für jeden; {@code hint} steht beim Zeigen darauf. */
        public Rows offer(int id, String label, String hint) {
            return add(Kind.BUTTON, id, label, hint, 0, List.of());
        }

        public Rows graph(String label, List<Integer> values, int max) {
            return add(Kind.GRAPH, 0, label, "", max, values);
        }

        public Rows result(String label, String value) {
            return add(Kind.RESULT, 0, label, value, 0, List.of());
        }
    }

    /** Server → Client: alle Zeilen eines Fensters. */
    record State(int menu, String page, List<Row> rows) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "device_state"));
        public static final StreamCodec<ByteBuf, State> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, State::menu, ByteBufCodecs.STRING_UTF8, State::page,
                Row.CODEC.apply(ByteBufCodecs.list(MAX_ROWS)), State::rows, State::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client → Server: Eingabe im offenen Fenster; welches Gerät gemeint ist, weiß der Server selbst. */
    record Action(int id, String value) implements CustomPacketPayload {
        public static final int MAX = 1024;
        public static final Type<Action> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "device_action"));
        public static final StreamCodec<ByteBuf, Action> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Action::id, ByteBufCodecs.stringUtf8(MAX), Action::value, Action::new);

        public static void handle(Action a, IPayloadContext ctx) {
            if (ctx.player() instanceof ServerPlayer sp) apply(sp, a);
        }

        /** Gesperrte Zeilen prüft der Server noch einmal selbst. */
        public static void apply(ServerPlayer sp, Action a) {
            if (!(sp.containerMenu instanceof DeviceMenu menu) || !(menu.panel(sp) instanceof DevicePanel p)) return;
            if (menu.build(p).stream().noneMatch(r -> r.id() > 0 && r.id() == a.id() && r.type().ordinal() >= Kind.SWITCH.ordinal() && !r.locked())) return;
            p.action(sp, menu, a.id(), a.value());
            menu.refresh();
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
