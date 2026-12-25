package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Server → Client: Antwort auf eine {@link FsRequestPayload}.
 * text = Dateiinhalt (READ) oder Fehlermeldung (ok = false).
 * entries (LIST) = "d:name" für Ordner, "f:name:größe" für Dateien, "r:..." davor bei schreibgeschützten.
 */
public record FsResponsePayload(BlockPos pos, int slot, int req, int op, String path, boolean ok, String text, List<String> entries)
        implements CustomPacketPayload {
    public static final Type<FsResponsePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "fs_response"));
    public static final StreamCodec<ByteBuf, FsResponsePayload> CODEC = de.marcel1853.crazypc.port.PortCodecs.composite(
            BlockPos.STREAM_CODEC, FsResponsePayload::pos,
            ByteBufCodecs.VAR_INT, FsResponsePayload::slot,
            ByteBufCodecs.VAR_INT, FsResponsePayload::req,
            ByteBufCodecs.VAR_INT, FsResponsePayload::op,
            ByteBufCodecs.stringUtf8(256), FsResponsePayload::path,
            ByteBufCodecs.BOOL, FsResponsePayload::ok,
            ByteBufCodecs.stringUtf8(ModNetwork.MAX_FILE), FsResponsePayload::text,
            ByteBufCodecs.stringUtf8(512).apply(ByteBufCodecs.list(1024)), FsResponsePayload::entries,
            FsResponsePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
