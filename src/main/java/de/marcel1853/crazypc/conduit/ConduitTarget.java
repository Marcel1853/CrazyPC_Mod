package de.marcel1853.crazypc.conduit;

import net.minecraft.world.level.block.state.BlockState;

/** Blöcke, an die Leitungen anschließen: Netzwerkgeräte (Computer, Monitor …), Wasserkreislauf-Teile, Stromgeräte. */
public interface ConduitTarget {
    default boolean connectsNetwork(BlockState state) {
        return true;
    }

    default boolean connectsWater(BlockState state) {
        return false;
    }

    /** Nimmt oder gibt das Gerät Strom (FE) über Stromkabel? */
    default boolean connectsPower(BlockState state) {
        return false;
    }

    /** Leitet das Gerät das Netzwerk weiter: Kabel gleicher Farbe hindurch und direkt an Nachbarn (Server-Konsole)? */
    default boolean passesNetwork(BlockState state) {
        return false;
    }
}
