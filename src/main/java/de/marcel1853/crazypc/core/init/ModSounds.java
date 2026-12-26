package de.marcel1853.crazypc.core.init;

import de.marcel1853.crazypc.CrazyPC;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    private ModSounds() {
    }

    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, CrazyPC.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> COMPUTER_START = sound("computer_start");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMPUTER_SHUTDOWN = sound("computer_shutdown");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMPUTER_POWER = sound("computer_power");
    public static final DeferredHolder<SoundEvent, SoundEvent> HDD_SPINUP = sound("hdd_spinup");
    public static final DeferredHolder<SoundEvent, SoundEvent> HDD_SEEK = sound("hdd_seek");
    public static final DeferredHolder<SoundEvent, SoundEvent> HDD_CRASH = sound("hdd_crash");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLOPPY_READ = sound("floppy_read");
    public static final DeferredHolder<SoundEvent, SoundEvent> DISK_INSERT = sound("disk_insert");
    public static final DeferredHolder<SoundEvent, SoundEvent> DISK_EJECT = sound("disk_eject");
    public static final DeferredHolder<SoundEvent, SoundEvent> BEEP = sound("beep");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_STREAM = sound("radio_stream");   // eigene Musik im Radio
    public static final DeferredHolder<SoundEvent, SoundEvent> OVERHEAT_WARNING = sound("overheat_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> PART_BURNOUT = sound("part_burnout");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, name)));
    }
}
