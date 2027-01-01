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

    /** Lässt sich das Gerät mit Redstone schalten? Dann schließt sich die Redstone-Leitung von selbst an. */
    default boolean connectsRedstone(BlockState state) {
        return false;
    }

    /** Strom nur an bestimmten Seiten? Dann zählt dort der Stromanschluss des Blocks wie bei anderen Mods. */
    default boolean sidedPower() {
        return false;
    }

    /** Leitet das Gerät das Netzwerk weiter: Kabel gleicher Farbe hindurch und direkt an Nachbarn (Server-Konsole)? */
    default boolean passesNetwork(BlockState state) {
        return false;
    }
}
