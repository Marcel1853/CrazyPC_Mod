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

    /** Welt, die sich ein Weltensplitter gemerkt hat. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>>> DIMENSION =
            COMPONENTS.registerComponentType("dimension", b -> b.persistent(net.minecraft.resources.ResourceKey.codec(Registries.DIMENSION))
                    .networkSynchronized(net.minecraft.resources.ResourceKey.streamCodec(Registries.DIMENSION)));

    /** Name (Label) eines Server-Einschubs. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> BLADE_LABEL =
            COMPONENTS.registerComponentType("blade_label", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** Aussehen einer Fassade für Leitungen. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.world.level.block.state.BlockState>> FACADE =
            COMPONENTS.registerComponentType("facade", b -> b.persistent(net.minecraft.world.level.block.state.BlockState.CODEC)
                    .networkSynchronized(ByteBufCodecs.idMapper(net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY)));

    /** Welche Leitungen der Schraubenschlüssel zeigt (siehe Facades). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WRENCH_VIEW =
            COMPONENTS.registerComponentType("wrench_view", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Text auf einem Ausdruck. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<de.marcel1853.crazypc.print.PrintText>> PRINT_TEXT =
            COMPONENTS.registerComponentType("print_text", b -> b.persistent(de.marcel1853.crazypc.print.PrintText.CODEC).networkSynchronized(de.marcel1853.crazypc.print.PrintText.STREAM_CODEC));

    /** Bauwerk auf einem Bauplan. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<de.marcel1853.crazypc.plan.PlanInfo>> PLAN =
            COMPONENTS.registerComponentType("plan", b -> b.persistent(de.marcel1853.crazypc.plan.PlanInfo.CODEC).networkSynchronized(de.marcel1853.crazypc.plan.PlanInfo.STREAM_CODEC));

    /** Wo ein Bauplan in der Welt festgesetzt ist. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<de.marcel1853.crazypc.plan.PlanPlace>> PLAN_PLACE =
            COMPONENTS.registerComponentType("plan_place", b -> b.persistent(de.marcel1853.crazypc.plan.PlanPlace.CODEC).networkSynchronized(de.marcel1853.crazypc.plan.PlanPlace.STREAM_CODEC));

    /** Nummer einer Keycard, vergeben beim ersten Kartenleser. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CARD_ID =
            COMPONENTS.registerComponentType("card_id", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Wem eine Keycard gehört; ohne Eintrag passt sie jedem. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<de.marcel1853.crazypc.security.PlayerRef>> CARD_OWNER =
            COMPONENTS.registerComponentType("card_owner", b -> b.persistent(de.marcel1853.crazypc.security.PlayerRef.CODEC).networkSynchronized(de.marcel1853.crazypc.security.PlayerRef.STREAM_CODEC));

    /** Mit welchem Computer ein Tablet gekoppelt ist. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<de.marcel1853.crazypc.tablet.TabletLink>> TABLET =
            COMPONENTS.registerComponentType("tablet", b -> b.persistent(de.marcel1853.crazypc.tablet.TabletLink.CODEC).networkSynchronized(de.marcel1853.crazypc.tablet.TabletLink.STREAM_CODEC));

    /** Funktastatur: gebundener Computer (gleicher Aufbau wie beim Tablet). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<de.marcel1853.crazypc.tablet.TabletLink>> KEYBOARD =
            COMPONENTS.registerComponentType("keyboard", b -> b.persistent(de.marcel1853.crazypc.tablet.TabletLink.CODEC).networkSynchronized(de.marcel1853.crazypc.tablet.TabletLink.STREAM_CODEC));

    /** Ladung des Tablets in FE; ohne Eintrag ist der Akku voll. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TABLET_CHARGE =
            COMPONENTS.registerComponentType("tablet_charge", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Ladung der Technik-Brustplatte in FE; ohne Eintrag ist der Akku leer. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SUIT_CHARGE =
            COMPONENTS.registerComponentType("suit_charge", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** NVMe in der Technik-Brustplatte. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.world.item.component.ItemContainerContents>> SUIT_DRIVE =
            COMPONENTS.registerComponentType("suit_drive", b -> b.persistent(net.minecraft.world.item.component.ItemContainerContents.CODEC)
                    .networkSynchronized(net.minecraft.world.item.component.ItemContainerContents.STREAM_CODEC));

    /** Eingesteckte Module eines Rüstungsteils und welche davon abgeschaltet sind (Bits). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.world.item.component.ItemContainerContents>> SUIT_MODULES =
            COMPONENTS.registerComponentType("suit_modules", b -> b.persistent(net.minecraft.world.item.component.ItemContainerContents.CODEC)
                    .networkSynchronized(net.minecraft.world.item.component.ItemContainerContents.STREAM_CODEC));
    /** Lager, an dem die Lager-Verbindung angemeldet ist. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.core.GlobalPos>> SUIT_LOCKER =
            COMPONENTS.registerComponentType("suit_locker", b -> b.persistent(net.minecraft.core.GlobalPos.CODEC).networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SUIT_OFF =
            COMPONENTS.registerComponentType("suit_off", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Helm der Technik-Rüstung: Visier oder Bildschirm hochgeklappt. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> SUIT_OPEN =
            COMPONENTS.registerComponentType("suit_open", b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /** Einstellungen eines Netzwerkgeräts (Switch, Router, Funkbrücke, Netzwerkspeicher). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<de.marcel1853.crazypc.netdev.NetConfig>> NET_CONFIG =
            COMPONENTS.registerComponentType("net_config", b -> b.persistent(de.marcel1853.crazypc.netdev.NetConfig.CODEC)
                    .networkSynchronized(de.marcel1853.crazypc.netdev.NetConfig.STREAM_CODEC));

    /** Gewähltes Aussehen einer Lok oder eines Waggons; ohne Eintrag das Grundaussehen. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<de.marcel1853.crazypc.train.TrainLook>> TRAIN_LOOK =
            COMPONENTS.registerComponentType("train_look", b -> b.persistent(de.marcel1853.crazypc.train.TrainLook.CODEC).networkSynchronized(de.marcel1853.crazypc.train.TrainLook.STREAM_CODEC));

    /** Aufdruck eines Fahrscheins. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<de.marcel1853.crazypc.ticket.Ticket>> TICKET =
            COMPONENTS.registerComponentType("ticket", b -> b.persistent(de.marcel1853.crazypc.ticket.Ticket.CODEC).networkSynchronized(de.marcel1853.crazypc.ticket.Ticket.STREAM_CODEC));

    /** Oberflächen von CrazyOS (Bitmaske, siehe Interfaces): auf einem Oberflächen-Stick oder in einem Server-Einschub installiert. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> INTERFACES =
            COMPONENTS.registerComponentType("interfaces", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
}
