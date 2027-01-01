package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.ComputerUnit;
import de.marcel1853.crazypc.block.RemoteConsoles;
import de.marcel1853.crazypc.block.ServerList;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.security.Security;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client → Server: Knopf in der Server-Konsole (Start, Stopp, Neustart, Konsole öffnen) für den Computer id; id ALL = alle (nur Holo). */
public record ConsoleActionPayload(BlockPos pos, int id, int action) implements CustomPacketPayload {
    public static final Type<ConsoleActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "console_action"));
    public static final StreamCodec<ByteBuf, ConsoleActionPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ConsoleActionPayload::pos,
            ByteBufCodecs.VAR_INT, ConsoleActionPayload::id,
            ByteBufCodecs.VAR_INT, ConsoleActionPayload::action,
            ConsoleActionPayload::new);

    public static final int ALL = -1;

    static void handle(ConsoleActionPayload p, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player) || !RemoteConsoles.nearConsole(player, p.pos()) || !Security.allowed(player, p.pos())) return;
        if (p.id() == ALL) {
            if (!ServerList.advanced(player.level(), p.pos()) || p.action() == ServerList.OPEN) return;
            for (Computer c : ServerList.computers(player.level(), p.pos())) ServerList.act(c, p.action());
            return;
        }
        Computer c = ServerList.find(player.level(), p.pos(), p.id());
        if (c == null) return;
        if (p.action() == ServerList.OPEN) {
            if (!(c.host instanceof ComputerUnit unit)) return;
            RemoteConsoles.grant(player, p.pos());
            unit.openTerminal(player);
        } else {
            ServerList.act(c, p.action());
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
