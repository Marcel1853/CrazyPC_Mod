package de.marcel1853.crazypc.port;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ClientPacketDistributor {
    private ClientPacketDistributor() {
    }

    public static void sendToServer(CustomPacketPayload p, CustomPacketPayload... more) {
        PacketDistributor.sendToServer(p, more);
    }
}
