package de.marcel1853.crazypc.netdev;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.security.PlayerRef;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Einstellungen eines Netzwerkgeräts; bleiben am Item, wenn man das Gerät abbaut oder aus dem Rack zieht.
 *
 * @param off   abgeschaltete Kabelfarben (ein Bit je Farbe)
 * @param sideB Router: Farben auf Seite B (alle anderen eingeschalteten: Seite A)
 * @param rules Router: was zwischen A und B durchdarf (WiredNetworks.MESSAGES …)
 * @param code  Funkbrücke: Kopplungscode, 0 = nicht gekoppelt
 * @param id    Nummer im Netzwerknamen, -1 = noch keine
 * @param locked Funkbrücke: privat, koppelt nur mit Brücken desselben Besitzers
 * @param owner Funkbrücke: wer sie gesetzt hat
 */
public record NetConfig(int off, int sideB, int rules, int code, int id, boolean locked, PlayerRef owner) {
    public static final int MAX_CODE = 9999;

    public static final Codec<NetConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("off").forGetter(NetConfig::off),
            Codec.INT.fieldOf("side_b").forGetter(NetConfig::sideB),
            Codec.INT.fieldOf("rules").forGetter(NetConfig::rules),
            Codec.INT.fieldOf("code").forGetter(NetConfig::code),
            Codec.INT.fieldOf("id").forGetter(NetConfig::id),
            Codec.BOOL.optionalFieldOf("locked", false).forGetter(NetConfig::locked),
            PlayerRef.CODEC.optionalFieldOf("owner", PlayerRef.NONE).forGetter(NetConfig::owner)).apply(i, NetConfig::new));
    public static final StreamCodec<ByteBuf, NetConfig> STREAM_CODEC = de.marcel1853.crazypc.port.PortCodecs.composite(
            ByteBufCodecs.VAR_INT, NetConfig::off, ByteBufCodecs.VAR_INT, NetConfig::sideB,
            ByteBufCodecs.VAR_INT, NetConfig::rules, ByteBufCodecs.VAR_INT, NetConfig::code,
            ByteBufCodecs.VAR_INT, NetConfig::id, ByteBufCodecs.BOOL, NetConfig::locked,
            PlayerRef.STREAM_CODEC, NetConfig::owner, NetConfig::new);

    /** Ein neuer Router lässt nichts durch, bis man die Kabel den Seiten zuordnet; danach zuerst nur Nachrichten. */
    public static NetConfig initial(NetDeviceKind kind) {
        return new NetConfig(kind == NetDeviceKind.ROUTER ? 0xFFFF : 0, 0, WiredNetworks.MESSAGES, 0, -1, false, PlayerRef.NONE);
    }

    public boolean on(int color) {
        return color >= 0 && (off & 1 << color) == 0;
    }

    /** Router: 0 = aus, 1 = Seite A, 2 = Seite B. */
    public int side(int color) {
        return !on(color) ? 0 : (sideB & 1 << color) != 0 ? 2 : 1;
    }

    public NetConfig withOn(int color, boolean on) {
        return new NetConfig(on ? off & ~(1 << color) : off | 1 << color, sideB, rules, code, id, locked, owner);
    }

    public NetConfig withSide(int color, int side) {
        int b = side == 2 ? sideB | 1 << color : sideB & ~(1 << color);
        return new NetConfig(side == 0 ? off | 1 << color : off & ~(1 << color), b, rules, code, id, locked, owner);
    }

    public NetConfig withRule(int rule, boolean allow) {
        return new NetConfig(off, sideB, allow ? rules | rule : rules & ~rule, code, id, locked, owner);
    }

    public NetConfig withCode(int c) {
        return new NetConfig(off, sideB, rules, Math.max(0, Math.min(MAX_CODE, c)), id, locked, owner);
    }

    public NetConfig withId(int i) {
        return new NetConfig(off, sideB, rules, code, i, locked, owner);
    }

    public NetConfig withLocked(boolean l) {
        return new NetConfig(off, sideB, rules, code, id, l, owner);
    }

    public NetConfig withOwner(PlayerRef o) {
        return new NetConfig(off, sideB, rules, code, id, locked, o);
    }
}
