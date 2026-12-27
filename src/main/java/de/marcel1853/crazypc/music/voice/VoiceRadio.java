package de.marcel1853.crazypc.music.voice;

import de.marcel1853.crazypc.music.MusicFiles;
import de.marcel1853.crazypc.music.PcmSources;
import de.marcel1853.crazypc.music.SoundGroup;
import de.marcel1853.crazypc.music.SoundMix;
import de.marcel1853.crazypc.music.VoiceBridge;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.AudioPlayer;
import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoderMode;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Spielt eigene Lieder als Orts-Sprachkanal an Radio und Boxen ab (48 kHz mono, Opus im Musik-Modus). */
final class VoiceRadio implements VoiceBridge.Impl {
    private record Running(AudioPlayer player, PcmFeed feed) {
    }

    private final VoicechatServerApi api;
    private final Map<SoundGroup, Running> running = new ConcurrentHashMap<>();

    /** Stimmen, die in einen Mikrofon-Block sprechen. */
    final VoiceMic mic;
    /** Pegel der Telefonierenden. */
    final VoiceMeter meter;

    VoiceRadio(VoicechatServerApi api) {
        this.api = api;
        mic = new VoiceMic(api);
        meter = new VoiceMeter(api);
    }

    @Override
    public boolean hears(ServerPlayer player) {
        VoicechatConnection c = api.getConnectionOf(player.getUUID());
        return c != null && c.isInstalled() && c.isConnected() && !c.isDisabled();
    }

    /** Telefongespräche: Wer spricht mit wem? Wird vom Sprach-Thread gelesen. */
    private final Map<UUID, UUID> calls = new ConcurrentHashMap<>();

    @Override
    public void connect(UUID a, UUID b) {
        calls.put(a, b);
        calls.put(b, a);
    }

    @Override
    public void hangUp(UUID a, UUID b) {
        calls.remove(a, b);
        calls.remove(b, a);
        for (UUID id : List.of(a, b)) if (!calls.containsKey(id)) meter.remove(id);
    }

    @Override
    public int level(UUID player) {
        return meter.level(player);
    }

    /** Mikrofonpaket eines Spielers: läuft ein Gespräch, geht es zusätzlich an den anderen, egal wie weit er weg ist. */
    void microphone(de.maxhenkel.voicechat.api.events.MicrophonePacketEvent e) {
        mic.packet(e);
        VoicechatConnection from = e.getSenderConnection();
        UUID other = from == null ? null : calls.get(from.getPlayer().getUuid());
        if (other != null) meter.packet(from.getPlayer().getUuid(), e.getPacket().getOpusEncodedData());
        VoicechatConnection to = other == null ? null : api.getConnectionOf(other);
        if (to == null || !to.isConnected() || to.isDisabled() || e.getPacket().getOpusEncodedData().length == 0) return;
        api.sendStaticSoundPacketTo(to, e.getPacket().staticSoundPacketBuilder().build());
    }

    @Override
    public boolean start(SoundGroup owner, ServerLevel level, List<BlockPos> spots, MusicFiles.Track track, long offsetMs) {
        stop(owner);
        if (!PcmSources.canDecode(track.path())) return false;
        List<LocationalAudioChannel> channels = new ArrayList<>();
        for (SoundGroup.Out o : owner.outs()) {
            BlockPos p = o.pos();
            LocationalAudioChannel ch = api.createLocationalAudioChannel(OwnSound.channel(), api.fromServerLevel(level),
                    api.createPosition(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5));
            if (ch == null) return false;
            ch.setDistance(o.range());
            ch.setCategory(CrazyVoicePlugin.CATEGORY);
            ch.setFilter(who -> who.getPlayer() instanceof ServerPlayer sp && VoiceBridge.allowed(sp)   // die anderen bekommen die Datei
                    && p.equals(SoundMix.spot(sp.getUUID(), owner)));
            channels.add(ch);
        }
        if (channels.isEmpty()) return false;
        try {
            PcmFeed feed = new PcmFeed(PcmSources.open(track.path(), offsetMs), BoxMixer.HEADROOM);
            OpusEncoder encoder = new BoxMixer(owner.outs(), channels, () -> api.createEncoder(OpusEncoderMode.AUDIO));
            AudioPlayer player = api.createAudioPlayer(channels.getFirst(), encoder, feed);
            running.put(owner, new Running(player, feed));
            player.setOnStopped(() -> {
                feed.close();
                if (!encoder.isClosed()) encoder.close();
            });
            player.startPlaying();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void stop(SoundGroup owner) {
        Running r = running.remove(owner);
        if (r != null) {
            r.player().stopPlaying();
            r.feed().close();
        }
    }
}
