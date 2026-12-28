package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.train.RailVehicleItem;
import de.marcel1853.crazypc.train.TrainLook;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client → Server: Aussehen der Lok oder des Waggons in der Hand ändern. */
public record TrainLookPayload(boolean offhand, TrainLook look) implements CustomPacketPayload {
    public static final Type<TrainLookPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "train_look"));
    public static final StreamCodec<ByteBuf, TrainLookPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, TrainLookPayload::offhand, TrainLook.STREAM_CODEC, TrainLookPayload::look, TrainLookPayload::new);

    static void handle(TrainLookPayload p, IPayloadContext ctx) {
        ItemStack s = ctx.player().getItemInHand(p.offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (s.getItem() instanceof RailVehicleItem) p.look.put(s);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
