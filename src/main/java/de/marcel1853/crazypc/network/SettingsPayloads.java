package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.config.ServerOptions;
import de.marcel1853.crazypc.music.VoiceBridge;
import de.marcel1853.crazypc.security.Security;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;

/** Einstellungsfenster, Bereich „Server“: Stand abfragen und ändern. Ändern darf nur, wer {@link Security#serverOwner} ist. */
public final class SettingsPayloads {
    private static final int MAX_TEXT = 24_000;

    private SettingsPayloads() {
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, name));
    }

    /** Client → Server: Einstellung ändern; leerer Schlüssel = nur nachsehen. */
    public record Set(String key, String value) implements CustomPacketPayload {
        public static final Type<Set> TYPE = SettingsPayloads.type("settings_set");
        public static final StreamCodec<ByteBuf, Set> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(64), Set::key, ByteBufCodecs.stringUtf8(MAX_TEXT), Set::value, Set::new);

        public static void handle(Set p, IPayloadContext ctx) {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            apply(sp, p);
            PacketDistributor.sendToPlayer(sp, State.now(sp));
        }

        /** false = nichts geändert, weil nur nachgesehen wurde, der Wert nicht passt oder der Spieler nicht darf. */
        public static boolean apply(ServerPlayer sp, Set p) {
            return !p.key().isEmpty() && Security.serverOwner(sp) && ServerOptions.set(p.key(), p.value());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server → Client: alle Werte. Listen (Spielernamen, Internetseiten) bekommt nur, wer sie auch ändern darf. */
    public record State(boolean mayEdit, boolean voiceMod, Map<String, String> values) implements CustomPacketPayload {
        public static final Type<State> TYPE = SettingsPayloads.type("settings_state");
        public static final StreamCodec<ByteBuf, State> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, State::mayEdit, ByteBufCodecs.BOOL, State::voiceMod,
                ByteBufCodecs.map(HashMap::new, ByteBufCodecs.stringUtf8(64), ByteBufCodecs.stringUtf8(MAX_TEXT), 64), State::values, State::new);

        public static State now(ServerPlayer sp) {
            boolean owner = Security.serverOwner(sp);
            Map<String, String> m = new HashMap<>();
            for (ServerOptions.Option o : ServerOptions.ALL.values()) if (owner || o.kind() != ServerOptions.Kind.LIST) m.put(o.key(), ServerOptions.get(o));
            return new State(owner, VoiceBridge.installed(), m);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
