package de.marcel1853.crazypc.client.music;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.network.TrackDataPayload;
import de.marcel1853.crazypc.network.TrackRequestPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Musikdateien vom Server, gespeichert in .minecraft/crazypc_musik_cache/&lt;schlüssel&gt;.&lt;endung&gt;.
 * Einmal geladene Lieder bleiben dort und müssen nicht erneut übertragen werden.
 */
public final class TrackCache {
    private TrackCache() {
    }

    private static final Map<String, ByteArrayOutputStream> INCOMING = new HashMap<>();

    static Path dir() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("crazypc_musik_cache");
    }

    /** Fertige Datei oder null. Die Endung (mp3/ogg/wav) steht im Dateinamen. */
    static Path find(String key) {
        for (String ext : new String[]{"mp3", "ogg", "wav"}) {
            Path p = dir().resolve(key + "." + ext);
            if (Files.isRegularFile(p)) return p;
        }
        return null;
    }

    static void request(String key) {
        if (INCOMING.containsKey(key)) return;
        INCOMING.put(key, new ByteArrayOutputStream());
        ClientPacketDistributor.sendToServer(new TrackRequestPayload(key));
    }

    public static void receive(TrackDataPayload p) {
        ByteArrayOutputStream buf = INCOMING.get(p.key());
        if (buf == null || !p.key().matches("[0-9a-f]{40}")) return;
        buf.writeBytes(p.data());
        if (p.index() + 1 < p.total()) return;
        INCOMING.remove(p.key());
        byte[] all = buf.toByteArray();
        try {
            Files.createDirectories(dir());
            Path target = dir().resolve(p.key() + "." + sniff(all));
            Path tmp = dir().resolve(p.key() + ".part");
            Files.write(tmp, all);
            Files.move(tmp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            RadioPlayer.trackReady(p.key());
        } catch (Exception e) {
            CrazyPC.LOGGER.warn("Musikdatei konnte nicht gespeichert werden", e);
        }
    }

    /** Format am Dateianfang erkennen: "OggS", "RIFF", sonst MP3. */
    private static String sniff(byte[] d) {
        if (d.length >= 4 && d[0] == 'O' && d[1] == 'g' && d[2] == 'g' && d[3] == 'S') return "ogg";
        if (d.length >= 4 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F') return "wav";
        return "mp3";
    }

    static void forgetPending() {
        INCOMING.clear();
    }
}
