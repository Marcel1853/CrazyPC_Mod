package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.client.wiki.WikiPages;
import de.marcel1853.crazypc.train.TrainSwitch;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.CreativeModeTabSearchRegistry;

import java.util.List;

/** Züge an- oder abgeschaltet: Kreativ-Tabs, Suche und Wiki neu zusammenstellen. */
final class TrainListing {
    private static boolean shown = true;

    private TrainListing() {
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || shown == TrainSwitch.on()) return;
        shown = TrainSwitch.on();
        WikiPages.reload();
        var params = new CreativeModeTab.ItemDisplayParameters(mc.level.enabledFeatures(), mc.player.canUseGameMasterBlocks() && mc.options.operatorItemsTab().get(), mc.level.registryAccess());
        BuiltInRegistries.CREATIVE_MODE_TAB.entrySet().stream().filter(e -> e.getKey().identifier().getNamespace().equals(CrazyPC.MODID)).forEach(e -> e.getValue().buildContents(params));
        CreativeModeTabs.searchTab().buildContents(params);
        if (mc.getConnection() == null) return;
        var trees = mc.getConnection().searchTrees();
        CreativeModeTabs.allTabs().stream().filter(CreativeModeTab::hasSearchBar).forEach(tab -> {
            List<ItemStack> list = List.copyOf(tab.getDisplayItems());
            trees.updateCreativeTooltips(mc.level.registryAccess(), list, CreativeModeTabSearchRegistry.getNameSearchKey(tab));
            trees.updateCreativeTags(list, CreativeModeTabSearchRegistry.getTagSearchKey(tab));
        });
    }
}
