package de.marcel1853.crazypc.holo;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

/** Was ein Spieler sieht: Größe und Höhe in Blöcken, Drehung in Grad je Sekunde und alle Teile. */
public record HoloView(boolean on, float size, float height, float spin, List<HoloShape> shapes) {
    public static final HoloView OFF = new HoloView(false, 1, 0, 0, List.of());
    private static final StreamCodec<ByteBuf, HoloView> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, HoloView::on, ByteBufCodecs.FLOAT, HoloView::size,
            ByteBufCodecs.FLOAT, HoloView::height, ByteBufCodecs.FLOAT, HoloView::spin, HoloShape.CODEC.apply(ByteBufCodecs.list(HoloScene.MAX)), HoloView::shapes, HoloView::new);

    public byte[] pack() {
        ByteBuf buf = Unpooled.buffer();
        CODEC.encode(buf, this);
        byte[] out = new byte[buf.readableBytes()];
        buf.readBytes(out);
        return out;
    }

    public static HoloView unpack(byte[] data) {
        return CODEC.decode(Unpooled.wrappedBuffer(data));
    }
}
