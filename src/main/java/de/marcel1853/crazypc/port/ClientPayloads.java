package de.marcel1853.crazypc.port;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Pakete an den Client: Die Typen meldet die Mod an, die Empfänger trägt nur der Client ein. */
public final class ClientPayloads {
    private static final Map<CustomPacketPayload.Type<?>, IPayloadHandler<?>> HANDLERS = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    public static <T extends CustomPacketPayload> void playToClient(PayloadRegistrar r, CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        r.playToClient(type, codec, (p, ctx) -> {
            IPayloadHandler<T> h = (IPayloadHandler<T>) HANDLERS.get(type);
            if (h != null) h.handle(p, ctx);
        });
    }

    public <T extends CustomPacketPayload> void register(CustomPacketPayload.Type<T> type, IPayloadHandler<T> handler) {
        HANDLERS.put(type, handler);
    }
}
