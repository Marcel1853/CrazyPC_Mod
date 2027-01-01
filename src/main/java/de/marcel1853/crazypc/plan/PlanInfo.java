package de.marcel1853.crazypc.plan;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Was auf einem gedruckten Bauplan steht: Kennung in der Ablage ({@link PlanStore}), Name, Maße und Zahl der Blöcke. */
public record PlanInfo(String id, String name, int width, int height, int length, int blocks) {
    public static final int MAX_NAME = 60;

    public static final Codec<PlanInfo> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.string(32, 32).fieldOf("id").forGetter(PlanInfo::id),
            Codec.string(0, MAX_NAME).fieldOf("name").forGetter(PlanInfo::name),
            Codec.INT.fieldOf("width").forGetter(PlanInfo::width),
            Codec.INT.fieldOf("height").forGetter(PlanInfo::height),
            Codec.INT.fieldOf("length").forGetter(PlanInfo::length),
            Codec.INT.fieldOf("blocks").forGetter(PlanInfo::blocks)).apply(i, PlanInfo::new));
    public static final StreamCodec<ByteBuf, PlanInfo> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(32), PlanInfo::id, ByteBufCodecs.stringUtf8(MAX_NAME), PlanInfo::name,
            ByteBufCodecs.VAR_INT, PlanInfo::width, ByteBufCodecs.VAR_INT, PlanInfo::height, ByteBufCodecs.VAR_INT, PlanInfo::length,
            ByteBufCodecs.VAR_INT, PlanInfo::blocks, PlanInfo::new);

    static PlanInfo of(String id, String name, BuildPlan p) {
        return new PlanInfo(id, title(name), p.width, p.height, p.length, p.blocks());
    }

    /** Name zum Anzeigen; die mitgelieferten Pläne haben ihn in beiden Sprachen. */
    public Component label() {
        return Component.translatableWithFallback("crazypc.plan." + id, name);
    }

    /** Name ohne Steuerzeichen und nicht zu lang. */
    static String title(String name) {
        String s = name.replaceAll("[\\p{Cntrl}§]", "").strip();
        return s.length() > MAX_NAME ? s.substring(0, Character.isHighSurrogate(s.charAt(MAX_NAME - 1)) ? MAX_NAME - 1 : MAX_NAME) : s;
    }

    public String size() {
        return width + " × " + height + " × " + length;
    }
}
