package de.marcel1853.crazypc.music.voice;

import de.marcel1853.crazypc.microphone.MicSound;
import de.marcel1853.crazypc.music.VoiceBridge;
import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Leitet die Stimme eines Spielers, der vor einem Mikrofon-Block steht, an die Boxen weiter. Läuft im Sprach-Thread. */
final class VoiceMic {
    private static final int KEEP = 16;
    private final VoicechatServerApi api;

    /** Umrechnung einer Stimme: ein Dekoder, je Lautstärke ein Kodierer. */
    private static final class Voice {
        final OpusDecoder decoder;
        final Map<Integer, OpusEncoder> encoders = new HashMap<>();

        Voice(OpusDecoder decoder) {
            this.decoder = decoder;
        }

        void close() {
            decoder.close();
            encoders.values().forEach(OpusEncoder::close);
        }
    }

    private final Map<UUID, Voice> voices = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, Voice> e) {
            if (size() <= KEEP) return false;
            e.getValue().close();
            return true;
        }
    };

    VoiceMic(VoicechatServerApi api) {
        this.api = api;
    }

    synchronized void close() {
        voices.values().forEach(Voice::close);
        voices.clear();
    }

    synchronized void packet(MicrophonePacketEvent e) {
        VoicechatConnection from = e.getSenderConnection();
        if (from == null || e.isCancelled() || !(from.getPlayer().getPlayer() instanceof ServerPlayer speaker) || !VoiceBridge.allowed(speaker)) return;
        // Wer in einer geschlossenen Gruppe spricht, soll nicht über die Boxen zu hören sein
        Group group = from.getGroup();
        if (group != null && group.getType() != Group.Type.OPEN) return;
        Vec3 at = speaker.getEyePosition();
        MicSound.Live mic = MicSound.find(speaker.level(), at);
        if (mic == null) return;
        byte[] opus = e.getPacket().getOpusEncodedData();
        if (opus.length > 0) mic.mic().heard(speaker.getScoreboardName());
        Map<Integer, byte[]> ready = new HashMap<>();   // Lautstärke in Prozent → fertiges Paket
        short[] pcm = null;
        for (ServerPlayer p : mic.players()) {
            if (p.level() != mic.level() || !VoiceBridge.hears(p)) continue;
            MicSound.Box box = MicSound.target(mic, p.getUUID().equals(speaker.getUUID()), at, p.getEyePosition());
            VoicechatConnection to = box == null ? null : api.getConnectionOf(p.getUUID());
            if (to == null) continue;
            int gain = Math.round(box.gain() * 100);
            byte[] data = opus.length == 0 || gain == 100 ? opus : ready.get(gain);
            if (data == null) {
                Voice v = voices.computeIfAbsent(speaker.getUUID(), id -> new Voice(api.createDecoder()));
                if (pcm == null) pcm = v.decoder.decode(opus);
                data = v.encoders.computeIfAbsent(gain, g -> api.createEncoder()).encode(MicSound.amplify(pcm, gain / 100f));
                ready.put(gain, data);
            }
            api.sendLocationalSoundPacketTo(to, e.getPacket().locationalSoundPacketBuilder().channelId(mic.channel()).opusEncodedData(data)
                    .category(CrazyVoicePlugin.MICROPHONE).position(api.createPosition(box.pos().x, box.pos().y, box.pos().z)).distance(box.range()).build());
        }
        // Ende des Satzes: Der nächste fängt frisch an
        if (opus.length == 0) {
            Voice v = voices.remove(speaker.getUUID());
            if (v != null) v.close();
        }
    }
}
