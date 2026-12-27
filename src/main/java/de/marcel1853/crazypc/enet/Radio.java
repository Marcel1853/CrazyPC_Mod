package de.marcel1853.crazypc.enet;

import de.marcel1853.crazypc.computer.Computer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.Set;

/** Ein Teilnehmer im {@link EnetNetwork}: Funkgerät in der Welt oder Funkmodul im Roboter. */
public interface Radio {
    RadioKind kind();

    /** Reichweite in Blöcken; sie zählt beim Sender. */
    int range();

    boolean isActive();

    /** Netz-ID, siehe {@link NetId}. */
    String net();

    ResourceKey<Level> dimension();

    @Nullable Level getLevel();

    BlockPos getBlockPos();

    /** Computer, die über dieses Gerät senden und empfangen. */
    Set<Computer> computers();

    /** Leitet das Gerät die Nachricht weiter? */
    default boolean forwards(EnetNetwork.Message m) {
        return false;
    }

    /** Solange eine Sendung über das Gerät läuft, jede Sekunde aufgerufen. */
    default void markOnAir() {
    }

    /** Nur Ender-Sender: Zielwelt und Bezahlen einer Nachricht dorthin. */
    default @Nullable ResourceKey<Level> target() {
        return null;
    }

    default boolean payFuel() {
        return false;
    }

    /** Briefkasten; nur Geräte, die ihren Chunk geladen halten. */
    default void storeMail(EnetNetwork.Message m) {
    }
}
