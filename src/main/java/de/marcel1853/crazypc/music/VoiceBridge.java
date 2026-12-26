package de.marcel1853.crazypc.music;

import de.marcel1853.crazypc.config.CrazyConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Optionale Verbindung zu Simple Voice Chat. Ist die Mod da, setzt deren Plugin ({@code music.voice}) beim Serverstart
 * {@link #impl}; dann laufen Lieder als Sprachkanal an Radio und Boxen. Spieler ohne Voice-Chat bekommen weiter die Datei.
 */
public final class VoiceBridge {
    /** Eigene Regler im Menü der Voice-Mod. Mehr als 16 Zeichen je Text lässt sie nicht zu, sonst fliegt jeder beim Beitreten raus. */
    public static final int MAX_CATEGORY = 16;
    public static final String RADIO_ID = "crazypc_radio", RADIO_NAME = "Radio (CrazyPC)", MIC_ID = "crazypc_mic", MIC_NAME = "Mikrofon";

    private VoiceBridge() {
    }

    public interface Impl {
        /** Hört dieser Spieler Voice-Chat (installiert, verbunden, nicht stumm)? */
        boolean hears(ServerPlayer player);

        /** Startet das Lied an allen spots ab offsetMs; false = geht nicht (z. B. OGG auf reinem Server). */
        boolean start(SoundGroup owner, ServerLevel level, List<BlockPos> spots, MusicFiles.Track track, long offsetMs);

        void stop(SoundGroup owner);

        /** Mikrofon des einen Spielers an den anderen weitergeben, bis {@link #hangUp} kommt. */
        default void connect(java.util.UUID a, java.util.UUID b) {
        }

        default void hangUp(java.util.UUID a, java.util.UUID b) {
        }

        /** Ist jemand mit Voice-Chat in Hörweite einer der Stellen, bis zu margin Blöcke darüber hinaus? */
        default boolean near(ServerLevel level, SoundGroup g, int margin) {
            for (ServerPlayer p : level.players()) {
                for (SoundGroup.Out o : g.outs()) {
                    BlockPos s = o.pos();
                    double range = o.range() + margin;
                    if (p.distanceToSqr(s.getX() + 0.5, s.getY() + 0.5, s.getZ() + 0.5) <= range * range && VoiceBridge.hears(p)) return true;
                }
            }
            return false;
        }
    }

    static volatile @Nullable Impl impl;

    public static void set(@Nullable Impl i) {
        impl = i;
    }

    static boolean start(SoundGroup owner, ServerLevel level, List<BlockPos> spots, MusicFiles.Track track, long offsetMs) {
        Impl i = impl;
        return i != null && i.start(owner, level, spots, track, offsetMs);
    }

    static void stop(SoundGroup owner) {
        Impl i = impl;
        if (i != null) i.stop(owner);
    }

    static boolean near(ServerLevel level, SoundGroup g, int margin) {
        Impl i = impl;
        return i != null && CrazyConfig.voiceEnabled() && i.near(level, g, margin);
    }

    /** Telefongespräch verbinden; ohne Voice-Chat passiert nichts. */
    public static void connect(java.util.UUID a, java.util.UUID b) {
        Impl i = impl;
        if (i != null) i.connect(a, b);
    }

    public static void hangUp(java.util.UUID a, java.util.UUID b) {
        Impl i = impl;
        if (i != null) i.hangUp(a, b);
    }

    public static boolean installed() {
        return impl != null;
    }

    /** Hat der Server diesem Spieler den Voice-Chat für CrazyPC erlaubt? */
    public static boolean allowed(ServerPlayer p) {
        return CrazyConfig.voiceAllowed(p.getGameProfile().getName());
    }

    public static boolean hears(ServerPlayer p) {
        Impl i = impl;
        return i != null && allowed(p) && i.hears(p);
    }
}
