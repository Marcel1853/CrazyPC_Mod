package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client → Server: Dateioperation für die CrazyOS-Apps (Editor, Dateimanager).
 * req ist eine Nummer, die in der Antwort zurückkommt; arg je nach op (Inhalt oder Zielpfad).
 */
public record FsRequestPayload(BlockPos pos, int slot, int req, int op, String path, String arg) implements CustomPacketPayload {
    public static final int LIST = 0, READ = 1, WRITE = 2, MKDIR = 3, DELETE = 4, MOVE = 5, COPY = 6, NODES = 7,
            /** Angeschlossene Geräte: Einträge „name|art“. */
            DEVICES = 8,
            /** Programm aus dem Internet holen: path = Ordner, arg = Adresse. */
            IMPORT = 9,
            /** Umzug: alles von path auf den Datenträger arg; Antworttext „kopiert|übersprungen“. */
            TRANSFER = 10,
            /** Neue leere Datei; Fehler, wenn es den Namen schon gibt. */
            CREATE = 11,
            /** Bauplan drucken, der vorher mit {@link PlanDataPayload} kam: path = Name des Druckers, arg = Name des Bauwerks. */
            PRINT_PLAN = 12;

    public static final Type<FsRequestPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "fs_request"));
    public static final StreamCodec<ByteBuf, FsRequestPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, FsRequestPayload::pos,
            ByteBufCodecs.VAR_INT, FsRequestPayload::slot,
            ByteBufCodecs.VAR_INT, FsRequestPayload::req,
            ByteBufCodecs.VAR_INT, FsRequestPayload::op,
            ByteBufCodecs.stringUtf8(256), FsRequestPayload::path,
            ByteBufCodecs.stringUtf8(ModNetwork.MAX_FILE), FsRequestPayload::arg,
            FsRequestPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
