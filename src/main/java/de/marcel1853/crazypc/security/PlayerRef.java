package de.marcel1853.crazypc.security;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/** Ein Spieler, wie er gespeichert wird: Kennung und zuletzt bekannter Name. */
public record PlayerRef(UUID id, String name) {
    /** Niemand – z. B. bei Blöcken, die kein Spieler gesetzt hat. */
    public static final PlayerRef NONE = new PlayerRef(new UUID(0, 0), "");

    public static final Codec<PlayerRef> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(PlayerRef::id),
            Codec.STRING.fieldOf("name").forGetter(PlayerRef::name)).apply(i, PlayerRef::new));
    public static final StreamCodec<ByteBuf, PlayerRef> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, PlayerRef::id, ByteBufCodecs.STRING_UTF8, PlayerRef::name, PlayerRef::new);

    public static PlayerRef of(Player player) {
        return new PlayerRef(player.getUUID(), player.getScoreboardName());
    }

    public boolean isNone() {
        return id.equals(NONE.id);
    }

    public boolean is(UUID other) {
        return !isNone() && id.equals(other);
    }
}
