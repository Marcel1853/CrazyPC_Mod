package de.marcel1853.crazypc.enet;

import de.marcel1853.crazypc.station.DevicePanel;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import org.jspecify.annotations.Nullable;

import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.UUID;

/**
 * Netz-ID der Funkgeräte und GPS-Stationen: Nur gleiche IDs verbinden sich, leer = offenes Netz für alle.
 * Jeder Spieler hat eine eigene ID; was er aufstellt, kommt von selbst in sein Netz.
 */
public final class NetId {
    public static final int MAX = 24;
    private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";   // ohne 0/O und 1/I

    private NetId() {
    }

    /** Eigene ID eines Spielers in dieser Welt, z. B. K7F2-QX9M. Ohne den Startwert der Welt kann sie niemand ausrechnen. */
    public static String own(MinecraftServer server, UUID player) {
        byte[] in = ByteBuffer.allocate(24).putLong(server.overworld().getSeed()).putLong(player.getMostSignificantBits()).putLong(player.getLeastSignificantBits()).array();
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(in);
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < 8; i++) s.append(i == 4 ? "-" : "").append(LETTERS.charAt(h[i] & 31));
            return s.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Eingabe aufräumen: Großbuchstaben, keine Steuerzeichen, höchstens {@link #MAX} Zeichen. */
    public static String clean(String text) {
        String s = StringUtil.filterText(text).replace("§", "").strip().toUpperCase(Locale.ROOT);
        return s.length() > MAX ? s.substring(0, MAX).strip() : s;
    }

    /** Zeilen eines Fensters; die ID selbst sieht nur, wer das Gerät einstellen darf. Belegt die Nummern id bis id + 2. */
    public static void rows(DevicePanel.Rows r, int id, String net, boolean mine) {
        r.word("Funknetz", net.isEmpty() ? "offen für alle" : "privat");
        if (!mine) return;
        r.input(id, "Netz-ID", net);
        r.button(id + 1, "Meine eigene Netz-ID nehmen", false);
        if (!net.isEmpty()) r.button(id + 2, "Netz für alle öffnen", false);
    }

    /** Neue ID nach einer Eingabe in {@link #rows}; null = die Zeile gehört nicht dazu. */
    public static @Nullable String action(ServerPlayer p, int first, int id, String value) {
        if (id == first) return clean(value);
        if (id == first + 1) return own(p.level().getServer(), p.getUUID());
        return id == first + 2 ? "" : null;
    }
}
