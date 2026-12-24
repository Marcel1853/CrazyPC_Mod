package de.marcel1853.crazypc.enet;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.security.Security;
import de.marcel1853.crazypc.security.SecurityBlockEntity;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Verschlüsselung der Funknachrichten (enet). Es gibt zwei Wege: ein gemeinsamer Schlüssel ({@code enet.setKey}) oder ein
 * Sicherheitsblock im Netz. Relais leiten Verschlüsseltes weiter, lesen kann es nur, wer dazugehört. Musik und Daten auf
 * einer Frequenz ({@code music}, {@code broadcast}) sind Rundfunk und bleiben für alle offen.
 * Nur auf dem Server-Thread benutzen.
 */
public final class EnetCrypt {
    private EnetCrypt() {
    }

    /** Sicherheitsblöcke, die den Computer schützen; leer = keiner. */
    static List<SecurityBlockEntity> locks(Computer c) {
        return c.host.getLevel() == null ? List.of() : Security.locks(c.host.getLevel(), c.host.getBlockPos());
    }

    /** Werden Nachrichten dieses Computers gerade verschlüsselt? */
    static boolean encrypts(Computer c) {
        return EnetState.of(c).key != null || !locks(c).isEmpty();
    }

    /** Kann der Computer die Nachricht lesen? Umgekehrt nimmt ein geschützter Computer auch nichts von Fremden an. */
    static boolean readable(EnetNetwork.Message m, Computer c) {
        return readable(m.key(), m.locks(), EnetState.of(c).key, locks(c));
    }

    /** Ein Schlüssel geht vor; ohne Schlüssel müssen sich die Besitzer beider Netze gegenseitig erlauben. */
    public static boolean readable(String keyA, List<SecurityBlockEntity> a, String keyB, List<SecurityBlockEntity> b) {
        if (keyA != null || keyB != null) return Objects.equals(keyA, keyB);
        if (a.isEmpty() || b.isEmpty()) return a.isEmpty() && b.isEmpty();
        return permits(a, b.get(0).owner().id()) && permits(b, a.get(0).owner().id());
    }

    private static boolean permits(List<SecurityBlockEntity> locks, UUID player) {
        for (SecurityBlockEntity s : locks) if (!s.permits(player)) return false;
        return true;
    }
}
