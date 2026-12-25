package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.ServerList;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** Server → Client: Serverliste einer Konsole. values = je Eintrag [id, Zustand, CPU‰, Temperatur·10, Wasser, Einschub]; total = alle im Netz; usage = FE/t. */
public record ConsoleListPayload(BlockPos pos, List<Integer> values, List<String> labels, int total,
                                 boolean powered, int usage) implements CustomPacketPayload {
    public static final int FIELDS = 6;
    public static final Type<ConsoleListPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "console_list"));
    public static final StreamCodec<ByteBuf, ConsoleListPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ConsoleListPayload::pos,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(FIELDS * 1024)), ConsoleListPayload::values,
            ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(1024)), ConsoleListPayload::labels,
            ByteBufCodecs.VAR_INT, ConsoleListPayload::total,
            ByteBufCodecs.BOOL, ConsoleListPayload::powered,
            ByteBufCodecs.VAR_INT, ConsoleListPayload::usage,
            ConsoleListPayload::new);

    public static ConsoleListPayload of(BlockPos pos, List<ServerList.Entry> entries, int total, boolean powered, int usage) {
        List<Integer> v = new ArrayList<>();
        List<String> l = new ArrayList<>();
        for (ServerList.Entry e : entries.subList(0, Math.min(1024, entries.size()))) {
            v.addAll(List.of(e.id(), e.state(), e.cpu(), e.temp(), e.water(), e.blade() ? 1 : 0));
            l.add(e.label().length() > 64 ? e.label().substring(0, 64) : e.label());
        }
        return new ConsoleListPayload(pos, v, l, total, powered, usage);
    }

    public List<ServerList.Entry> entries() {
        List<ServerList.Entry> out = new ArrayList<>();
        for (int i = 0; i < labels.size() && (i + 1) * FIELDS <= values.size(); i++) {
            int b = i * FIELDS;
            out.add(new ServerList.Entry(values.get(b), labels.get(i), values.get(b + 1), values.get(b + 2),
                    values.get(b + 3), values.get(b + 4), values.get(b + 5) != 0));
        }
        return out;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
