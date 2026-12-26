package de.marcel1853.crazypc.core.init;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.computer.ProgramMedia;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModTabs {
    private ModTabs() {
    }

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CrazyPC.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.crazypc"))
            .icon(() -> ModItems.COMPUTER.get().getDefaultInstance())
            .displayItems((params, out) -> {
                ModItems.ITEMS.getEntries().forEach(e -> {
                    if (e != ModItems.PRINTOUT) out.accept(e.get());   // ein leerer Ausdruck nützt niemandem
                });
                // Medien mit fertigen Programmen (sonst nur im Datenbunker)
                for (String p : ProgramMedia.DEMOS) out.accept(ProgramMedia.with(new ItemStack(ModItems.FLOPPY_DISK.get()), p));
                for (String p : ProgramMedia.PROGRAMS) out.accept(ProgramMedia.with(new ItemStack(ModItems.FLOPPY_DISK.get()), p));
            })
            .build());
}
