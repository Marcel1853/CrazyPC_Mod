package de.marcel1853.crazypc.core.init;

import com.mojang.serialization.Codec;
import de.marcel1853.crazypc.CrazyPC;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    private ModComponents() {
    }

    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CrazyPC.MODID);

    /** ID des Laufwerks (HDD/SSD/NVMe/Diskette) → Ordner im Weltordner. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> DRIVE_ID =
            COMPONENTS.registerComponentType("drive_id", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Fertiges Programm auf einem Medium (Name, siehe ProgramMedia). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> PROGRAM =
            COMPONENTS.registerComponentType("program", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** Computer-ID eines Server-Einschubs (bleibt beim Herausnehmen erhalten). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BLADE_ID =
            COMPONENTS.registerComponentType("blade_id", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Name (Label) eines Server-Einschubs. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> BLADE_LABEL =
            COMPONENTS.registerComponentType("blade_label", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** Einstellungen eines Netzwerkgeräts (Switch, Router, Funkbrücke, Netzwerkspeicher). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<de.marcel1853.crazypc.netdev.NetConfig>> NET_CONFIG =
            COMPONENTS.registerComponentType("net_config", b -> b.persistent(de.marcel1853.crazypc.netdev.NetConfig.CODEC)
                    .networkSynchronized(de.marcel1853.crazypc.netdev.NetConfig.STREAM_CODEC));

    /** Oberflächen von CrazyOS (Bitmaske, siehe Interfaces): auf einem Oberflächen-Stick oder in einem Server-Einschub installiert. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> INTERFACES =
            COMPONENTS.registerComponentType("interfaces", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
}
