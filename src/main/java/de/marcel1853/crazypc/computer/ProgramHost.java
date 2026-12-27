package de.marcel1853.crazypc.computer;

import net.minecraft.server.MinecraftServer;
import org.jspecify.annotations.Nullable;

/** Ein Gerät ohne CrazyOS (Roboter): Es führt nur das Programm vom eingesteckten Medium aus und zeigt seine Ausgaben. */
public interface ProgramHost {
    /** Hierhin schreiben print und term. Bleibt nach dem Ausschalten stehen. */
    Terminal screen();

    /** Neuer Start: alte Ausgaben weg. */
    void starting();

    void log(int color, String text);

    /** Fest eingebaute Technik. */
    Hardware hardware();

    /** Was außer fehlendem Strom den Start verhindert (Text zum Übersetzen) oder null. */
    @Nullable String problem();

    /** Eingebautes Funkgerät oder null. */
    default de.marcel1853.crazypc.enet.@Nullable Radio radio() {
        return null;
    }

    /** Das Medium als Hauptlaufwerk. */
    FileSystem.Mount medium(MinecraftServer server);
}
