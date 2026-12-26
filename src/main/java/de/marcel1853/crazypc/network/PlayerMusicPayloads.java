package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.music.PlayerMusic;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/** Musik vom PC des Spielers: erst nur die Liste, die Datei holt sich der Server beim Abspielen in kleinen Stücken. */
public final class PlayerMusicPayloads {
    private PlayerMusicPayloads() {
    }

    /** Ein Lied im Musikordner des Spielers. */
    public record Entry(String name, long size, long modified) {
        static final StreamCodec<ByteBuf, Entry> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(PlayerMusic.MAX_NAME), Entry::name,
                ByteBufCodecs.VAR_LONG, Entry::size, ByteBufCodecs.VAR_LONG, Entry::modified, Entry::new);
    }

    /** Client → Server: Diese Lieder habe ich. */
    public record Songs(List<Entry> songs) implements CustomPacketPayload {
        public static final Type<Songs> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "player_songs"));
        public static final StreamCodec<ByteBuf, Songs> CODEC = Entry.CODEC.apply(ByteBufCodecs.list(PlayerMusic.MAX_SONGS)).map(Songs::new, Songs::songs);

        static void handle(Songs p, IPayloadContext ctx) {
            if (ctx.player() instanceof ServerPlayer sp) PlayerMusic.announce(sp.getUUID(), sp.getScoreboardName(), p.songs());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server → Client: Schick mir dieses Lied. */
    public record Request(String key, String name) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "player_song_request"));
        public static final StreamCodec<ByteBuf, Request> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Request::key,
                ByteBufCodecs.stringUtf8(PlayerMusic.MAX_NAME), Request::name, Request::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client → Server: Stück index des Liedes; leer = geht nicht (Datei weg). */
    public record Data(String key, int index, byte[] data) implements CustomPacketPayload {
        public static final Type<Data> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "player_song_data"));
        public static final StreamCodec<ByteBuf, Data> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Data::key,
                ByteBufCodecs.VAR_INT, Data::index, ByteBufCodecs.byteArray(PlayerMusic.CHUNK), Data::data, Data::new);

        static void handle(Data p, IPayloadContext ctx) {
            if (ctx.player() instanceof ServerPlayer sp) PlayerMusic.receive(sp.getUUID(), p.key(), p.index(), p.data());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
