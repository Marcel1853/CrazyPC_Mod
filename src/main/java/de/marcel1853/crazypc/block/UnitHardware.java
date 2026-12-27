package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.computer.Hardware;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.computer.ProgramMedia;
import de.marcel1853.crazypc.expansion.ExpansionUnit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Zählt zusammen, was in einer Recheneinheit und ihrem Erweiterungsblock steckt. */
final class UnitHardware {
    private static final int[] RAM_SLOTS = {ComputerUnit.SLOT_RAM1, ComputerUnit.SLOT_RAM2, ComputerUnit.SLOT_RAM3, ComputerUnit.SLOT_RAM4};

    private UnitHardware() {
    }

    static Hardware read(ComputerUnit unit, @Nullable ExpansionUnit e) {
        SimpleContainer parts = unit.getParts();
        List<PartKind> ram = new ArrayList<>();
        for (int s : RAM_SLOTS) if (s != PartSlots.soundSlot(parts.getContainerSize()) && unit.kindIn(s) != null) ram.add(unit.kindIn(s));
        List<PartKind> cool = new ArrayList<>();
        if (unit.kindIn(ComputerUnit.SLOT_COOL1) != null) cool.add(unit.kindIn(ComputerUnit.SLOT_COOL1));
        if (unit.kindIn(ComputerUnit.SLOT_COOL2) != null) cool.add(unit.kindIn(ComputerUnit.SLOT_COOL2));
        PartKind storage = unit.kindIn(ComputerUnit.SLOT_STORAGE);
        int storageId = -1;
        if (storage != null && unit.owner().ownerLevel() instanceof ServerLevel sl) {
            storageId = ProgramMedia.idOf(sl.getServer(), parts.getItem(ComputerUnit.SLOT_STORAGE));
        }
        List<PartKind> gpus = new ArrayList<>(), sounds = new ArrayList<>(), extra = List.of();
        if (unit.kindIn(ComputerUnit.SLOT_GPU) != null) gpus.add(unit.kindIn(ComputerUnit.SLOT_GPU));
        PartKind sound = unit.kindIn(PartSlots.soundSlot(parts.getContainerSize())), storage2 = null;
        if (sound != null) sounds.add(sound);
        int storage2Id = -1;
        if (e != null) {
            extra = e.kinds(0, ExpansionUnit.SIZE);
            ram.addAll(e.kinds(ExpansionUnit.RAM, ExpansionUnit.GPU));
            gpus.addAll(e.kinds(ExpansionUnit.GPU, ExpansionUnit.SOUND));
            sounds.addAll(e.kinds(ExpansionUnit.SOUND, ExpansionUnit.STORAGE));
            cool.addAll(e.kinds(ExpansionUnit.COOLING, ExpansionUnit.SIZE));
            storage2Id = e.driveId();
            if (storage2Id >= 0) storage2 = e.kinds(ExpansionUnit.STORAGE, ExpansionUnit.COOLING).getFirst();
        }
        return new Hardware(unit.kindIn(ComputerUnit.SLOT_CPU), ram, storage, storageId, cool, gpus, sounds, storage2, storage2Id, extra);
    }
}
