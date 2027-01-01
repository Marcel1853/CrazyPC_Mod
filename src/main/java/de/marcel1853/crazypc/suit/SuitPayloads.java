package de.marcel1853.crazypc.suit;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** Server → Client: was die Rüstung anzeigt. */
public final class SuitPayloads {
    private SuitPayloads() {
    }

    /** Gesicht eines Spielers, für alle in der Nähe. */
    public record Face(int player, SuitFace face) implements CustomPacketPayload {
        public static final Type<Face> TYPE = new Type<>(Suit.id("suit_face"));
        public static final StreamCodec<ByteBuf, Face> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Face::player, SuitFace.CODEC, Face::face, Face::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Eine Zeile der Einblendung; bar = Füllstand 0 bis 100 oder −1 ohne Balken. */
    public record Line(String text, int color, int bar) {
        static final Line EMPTY = new Line("", -1, -1);
        static final StreamCodec<ByteBuf, Line> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(SuitPanels.TEXT), Line::text,
                ByteBufCodecs.INT, Line::color, ByteBufCodecs.VAR_INT, Line::bar, Line::new);
    }

    /** Schildpunkte + 1; 0 = kein Schild-Modul aktiv. */
    public record Shield(int points) implements CustomPacketPayload {
        public static final Type<Shield> TYPE = new Type<>(Suit.id("suit_shield"));
        public static final StreamCodec<ByteBuf, Shield> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Shield::points, Shield::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Ore(BlockPos pos, int color) {
        static final StreamCodec<ByteBuf, Ore> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Ore::pos, ByteBufCodecs.INT, Ore::color, Ore::new);
    }

    /** Fund des Erz-Sensors, nur für den Träger. */
    public record Ores(List<Ore> ores) implements CustomPacketPayload {
        public static final Type<Ores> TYPE = new Type<>(Suit.id("suit_ores"));
        public static final StreamCodec<ByteBuf, Ores> CODEC = StreamCodec.composite(Ore.CODEC.apply(ByteBufCodecs.list(OreScan.MAX)), Ores::ores, Ores::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Lage eines Feldes: Ecke oder Kante, Abstand dazu, Breite (0 = nach Inhalt), Größe in Prozent, Hintergrund. */
    public record Place(int anchor, int x, int y, int width, int scale, boolean background) {
        static final StreamCodec<ByteBuf, Place> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Place::anchor, ByteBufCodecs.VAR_INT, Place::x, ByteBufCodecs.VAR_INT, Place::y,
                ByteBufCodecs.VAR_INT, Place::width, ByteBufCodecs.VAR_INT, Place::scale, ByteBufCodecs.BOOL, Place::background, Place::new);
    }

    public record Panel(String name, Place place, List<Line> lines, boolean gone) {
        static final StreamCodec<ByteBuf, Panel> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), Panel::name, Place.CODEC, Panel::place,
                Line.CODEC.apply(ByteBufCodecs.list(SuitPanels.LINES)), Panel::lines, ByteBufCodecs.BOOL, Panel::gone, Panel::new);
    }

    /** Geänderte Felder des eigenen Programms und die ausgeblendeten Anzeigen (Bits), nur für den Träger. */
    public record Hud(int hidden, List<Panel> panels) implements CustomPacketPayload {
        public static final int HEALTH = 1, FOOD = 2, ARMOR = 4, AIR = 8, EXPERIENCE = 16, HOTBAR = 32, BATTERY = 64;
        public static final Type<Hud> TYPE = new Type<>(Suit.id("suit_hud"));
        public static final StreamCodec<ByteBuf, Hud> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Hud::hidden, Panel.CODEC.apply(ByteBufCodecs.list(64)), Hud::panels, Hud::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
