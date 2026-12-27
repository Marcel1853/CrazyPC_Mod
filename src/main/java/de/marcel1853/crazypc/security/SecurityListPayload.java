package de.marcel1853.crazypc.security;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Server → Client: Stand eines Sicherheitsblocks. devices = geschützte Geräte im Netz. */
public record SecurityListPayload(BlockPos pos, PlayerRef owner, int status, int others, int devices, List<Row> rows) implements CustomPacketPayload {
    /** Zustand: kein Strom, schützt, ein älterer Block im Netz hat Vorrang, keine Leitung. */
    public static final int NO_POWER = 0, ACTIVE = 1, OVERRULED = 2, ALONE = 3;
    /** Spieler steht nicht auf der Liste (gerade online); sonst ist state seine Stufe + 1. */
    public static final int UNLISTED = 0;

    public record Row(PlayerRef player, int state, boolean online, boolean card) {
        static final StreamCodec<ByteBuf, Row> CODEC = StreamCodec.composite(PlayerRef.STREAM_CODEC, Row::player,
                ByteBufCodecs.VAR_INT, Row::state, ByteBufCodecs.BOOL, Row::online,
                ByteBufCodecs.BOOL, Row::card, Row::new);
    }

    public static final Type<SecurityListPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "security_list"));
    public static final StreamCodec<ByteBuf, SecurityListPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SecurityListPayload::pos, PlayerRef.STREAM_CODEC, SecurityListPayload::owner,
            ByteBufCodecs.VAR_INT, SecurityListPayload::status, ByteBufCodecs.VAR_INT, SecurityListPayload::others,
            ByteBufCodecs.VAR_INT, SecurityListPayload::devices, Row.CODEC.apply(ByteBufCodecs.list(1024)), SecurityListPayload::rows,
            SecurityListPayload::new);

    static SecurityListPayload of(ServerPlayer viewer, SecurityBlockEntity be) {
        var online = viewer.level().getServer().getPlayerList();
        List<Row> rows = new ArrayList<>();
        for (SecurityBlockEntity.Entry e : be.players()) {
            rows.add(new Row(e.player(), e.level().ordinal() + 1, online.getPlayer(e.player().id()) != null, e.card().isPresent()));
        }
        for (ServerPlayer p : online.getPlayers()) {
            if (rows.size() < 1024 && !be.owner().is(p.getUUID()) && be.entry(p.getUUID()) == null) rows.add(new Row(PlayerRef.of(p), UNLISTED, true, false));
        }
        BlockPos pos = be.getBlockPos();
        int devices = Security.network(viewer.level(), pos).size() - 1;
        int status = !be.isPowered() ? NO_POWER : devices == 0 ? ALONE : Security.locks(viewer.level(), pos).contains(be) ? ACTIVE : OVERRULED;
        return new SecurityListPayload(pos, be.owner(), status, be.others().ordinal(), devices, rows);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
