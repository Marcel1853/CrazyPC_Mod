package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.config.CrazyConfig;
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

import java.util.List;

/** Fenster „Ton“, Seite „Server“: Stand abfragen und ändern. Ändern darf nur, wer {@link Security#serverOwner} ist. */
public final class SoundPayloads {
    private SoundPayloads() {
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, name));
    }

    /** Client → Server. ASK: nur nachsehen; sonst value bzw. name setzen. */
    public record Set(int what, int value, String name) implements CustomPacketPayload {
        public static final int ASK = 0, VOICE = 1, LISTED = 2, PLAYER_MUSIC = 3, LOUDNESS = 4, HEARING = 5, MOTION = 6, PLAYER = 7;
        public static final Type<Set> TYPE = SoundPayloads.type("sound_set");
        public static final StreamCodec<ByteBuf, Set> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Set::what, ByteBufCodecs.VAR_INT, Set::value, ByteBufCodecs.stringUtf8(16), Set::name, Set::new);

        public static void handle(Set p, IPayloadContext ctx) {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            apply(sp, p);
            PacketDistributor.sendToPlayer(sp, State.now(sp));
        }

        /** false = nichts geändert, weil nur nachgesehen wurde oder der Spieler nicht darf. */
        public static boolean apply(ServerPlayer sp, Set p) {
            if (p.what() == ASK || !Security.serverOwner(sp)) return false;
            boolean on = p.value() != 0;
            int loud = CrazyConfig.loudness(), hear = CrazyConfig.hearing(), motion = CrazyConfig.motionRange();
            switch (p.what()) {
                case VOICE -> CrazyConfig.setVoiceEnabled(on);
                case LISTED -> CrazyConfig.setVoiceOnlyListed(on);
                case PLAYER_MUSIC -> CrazyConfig.setPlayerMusic(on);
                case LOUDNESS -> CrazyConfig.setSound(p.value(), hear, motion);
                case HEARING -> CrazyConfig.setSound(loud, p.value(), motion);
                case MOTION -> CrazyConfig.setSound(loud, hear, p.value());
                case PLAYER -> {
                    if (!p.name().matches("[A-Za-z0-9_]{1,16}")) return false;
                    CrazyConfig.setVoicePlayer(p.name(), on);
                }
                default -> {
                    return false;
                }
            }
            return true;
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server → Client: was gerade gilt; flags siehe Konstanten. */
    public record State(int flags, int loudness, int hearing, int motion, List<String> players) implements CustomPacketPayload {
        public static final int MAY_EDIT = 1, VOICE_MOD = 2, VOICE = 4, LISTED = 8, PLAYER_MUSIC = 16;
        private static final int MAX_NAMES = 200;
        public static final Type<State> TYPE = SoundPayloads.type("sound_state");
        public static final StreamCodec<ByteBuf, State> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, State::flags, ByteBufCodecs.VAR_INT, State::loudness, ByteBufCodecs.VAR_INT, State::hearing,
                ByteBufCodecs.VAR_INT, State::motion, ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(MAX_NAMES)), State::players, State::new);

        public boolean has(int flag) {
            return (flags & flag) != 0;
        }

        public static State now(ServerPlayer sp) {
            boolean owner = Security.serverOwner(sp);
            int f = (owner ? MAY_EDIT : 0) | (VoiceBridge.installed() ? VOICE_MOD : 0) | (CrazyConfig.voiceEnabled() ? VOICE : 0)
                    | (CrazyConfig.voiceOnlyListed() ? LISTED : 0) | (CrazyConfig.playerMusic() ? PLAYER_MUSIC : 0);
            List<String> names = owner ? CrazyConfig.voicePlayers().stream().filter(n -> n.length() <= 16).limit(MAX_NAMES).toList() : List.of();
            return new State(f, CrazyConfig.loudness(), CrazyConfig.hearing(), CrazyConfig.motionRange(), names);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
