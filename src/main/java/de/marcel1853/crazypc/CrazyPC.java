package de.marcel1853.crazypc;

import com.mojang.logging.LogUtils;
import de.marcel1853.crazypc.core.init.ItemInit;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(CrazyPC.MODID)
public class CrazyPC {

    public static final String MODID = "crazypc";
    private static final Logger LOGGER = LogUtils.getLogger();

    public CrazyPC() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ItemInit.register(modEventBus);

        MinecraftForge.EVENT_BUS.register(this);
    }

}
