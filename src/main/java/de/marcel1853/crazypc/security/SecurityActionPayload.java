package de.marcel1853.crazypc.security;

import de.marcel1853.crazypc.CrazyPC;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Client → Server: Knopf im offenen Fenster des Sicherheitsblocks. Welcher Block gemeint ist, weiß der Server selbst. */
public record SecurityActionPayload(int action, UUID player, int level) implements CustomPacketPayload {
    public static final int SET = 0, REMOVE = 1, OTHERS = 2;

    public static final Type<SecurityActionPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "security_action"));
    public static final StreamCodec<ByteBuf, SecurityActionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SecurityActionPayload::action, UUIDUtil.STREAM_CODEC, SecurityActionPayload::player,
            ByteBufCodecs.VAR_INT, SecurityActionPayload::level, SecurityActionPayload::new);

    public static void handle(SecurityActionPayload p, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer sp) || !(sp.containerMenu instanceof SecurityMenu menu) || !menu.stillValid(sp)) return;
        if (sp.level().getBlockEntity(menu.pos) instanceof SecurityBlockEntity be) apply(sp, be, p);
        menu.refresh();
    }

    private static void apply(ServerPlayer sp, SecurityBlockEntity be, SecurityActionPayload p) {
        switch (p.action()) {
            case SET -> {
                // nur Spieler, die online oder schon auf der Liste sind – den Namen liefert der Server, nicht der Client
                ServerPlayer online = sp.level().getServer().getPlayerList().getPlayer(p.player());
                SecurityBlockEntity.Entry old = be.entry(p.player());
                PlayerRef ref = online != null ? PlayerRef.of(online) : old != null ? old.player() : PlayerRef.NONE;
                be.put(ref, SecurityLevel.of(p.level()));
            }
            case REMOVE -> {
                net.minecraft.world.item.ItemStack card = be.remove(p.player());
                if (!card.isEmpty()) sp.getInventory().placeItemBackInInventory(card, net.minecraft.util.Prediction.SERVER_ONLY);
            }
            case OTHERS -> be.setOthers(SecurityLevel.of(p.level()));
            default -> {
            }
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
