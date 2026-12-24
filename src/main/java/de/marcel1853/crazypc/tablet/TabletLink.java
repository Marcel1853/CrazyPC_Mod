package de.marcel1853.crazypc.tablet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Mit welchem Computer ein Tablet gekoppelt ist; slot -1 = Computerblock, sonst Einschub im Rack. */
public record TabletLink(GlobalPos pos, int slot, int computer) {
    public static final Codec<TabletLink> CODEC = RecordCodecBuilder.create(i -> i.group(GlobalPos.CODEC.fieldOf("pos").forGetter(TabletLink::pos),
            Codec.INT.fieldOf("slot").forGetter(TabletLink::slot), Codec.INT.fieldOf("computer").forGetter(TabletLink::computer)).apply(i, TabletLink::new));
    public static final StreamCodec<ByteBuf, TabletLink> STREAM_CODEC = StreamCodec.composite(GlobalPos.STREAM_CODEC, TabletLink::pos,
            ByteBufCodecs.VAR_INT, TabletLink::slot, ByteBufCodecs.VAR_INT, TabletLink::computer, TabletLink::new);
}
