package de.marcel1853.crazypc.music.voice;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.music.VoiceBridge;
import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStoppedEvent;

/** Wird von Simple Voice Chat gefunden und geladen (nur wenn die Mod installiert ist). */
@ForgeVoicechatPlugin
public class CrazyVoicePlugin implements VoicechatPlugin {
    public static final String CATEGORY = VoiceBridge.RADIO_ID, MICROPHONE = VoiceBridge.MIC_ID;

    private volatile @org.jspecify.annotations.Nullable VoiceRadio radio;

    @Override
    public String getPluginId() {
        return CrazyPC.MODID;
    }

    @Override
    public void registerEvents(EventRegistration events) {
        events.registerEvent(VoicechatServerStartedEvent.class, e -> {
            VoicechatServerApi api = e.getVoicechat();
            api.registerVolumeCategory(api.volumeCategoryBuilder().setId(CATEGORY).setName(VoiceBridge.RADIO_NAME)
                    .setNameTranslationKey("voicechat.crazypc.radio").setDescription("Musik aus CrazyPC-Radios")
                    .setDescriptionTranslationKey("voicechat.crazypc.radio.description").build());
            api.registerVolumeCategory(api.volumeCategoryBuilder().setId(MICROPHONE).setName(VoiceBridge.MIC_NAME)
                    .setNameTranslationKey("voicechat.crazypc.microphone").setDescription("Stimmen aus CrazyPC-Boxen")
                    .setDescriptionTranslationKey("voicechat.crazypc.microphone.description").build());
            VoiceBridge.set(radio = new VoiceRadio(api));
            CrazyPC.LOGGER.info("Simple Voice Chat gefunden: Radio-Musik läuft über den Voice-Chat");
        });
        events.registerEvent(de.maxhenkel.voicechat.api.events.ClientReceiveSoundEvent.LocationalSound.class, OwnSound::receive);
        events.registerEvent(VoicechatServerStoppedEvent.class, e -> {
            VoiceRadio r = radio;
            VoiceBridge.set(radio = null);
            if (r == null) return;
            r.mic.close();
            r.meter.close();
        });
        events.registerEvent(de.maxhenkel.voicechat.api.events.MicrophonePacketEvent.class, e -> {
            VoiceRadio r = radio;
            if (r != null) r.microphone(e);
        });
    }
}
