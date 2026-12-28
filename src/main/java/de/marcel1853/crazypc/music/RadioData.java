package de.marcel1853.crazypc.music;

import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.menu.RadioMenu;
import net.minecraft.world.inventory.ContainerData;

/**
 * Zahlen fürs Radiofenster: Frequenz, Modus, spielt?, Quelle, Liedindex, Liederzahl, Play gedrückt?, Strom (−1 = Strom ist
 * ausgeschaltet), Lieder vom PC möglich?, Lautstärke.
 */
record RadioData(MusicRadioBlockEntity radio) implements ContainerData {
    @Override
    public int get(int i) {
        return switch (i) {
            case 0 -> radio.frequency;
            case 1 -> radio.mode;
            case 2 -> radio.isPlaying() ? 1 : 0;
            case 3 -> radio.sourceKind();
            case 4 -> radio.index;
            case 5 -> radio.sourceKind() == 1 ? 1 : radio.playlist().size();
            case 6 -> radio.wantPlay ? 1 : 0;
            case 8 -> PlayerMusic.available() ? 1 : 0;
            case 9 -> radio.volume();
            default -> CrazyConfig.energyEnabled() ? radio.energy.getAmountAsInt() : -1;
        };
    }

    @Override
    public void set(int i, int v) {
    }

    @Override
    public int getCount() {
        return RadioMenu.DATA_COUNT;
    }
}
