package de.marcel1853.crazypc.train;

import com.mojang.serialization.Codec;
import de.marcel1853.crazypc.core.init.ModComponents;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/** Wählbares Aussehen von Loks und Waggons. Die Modelle baut tools/assets/design_train.py. */
public enum TrainLook implements StringRepresentable {
    BOX("box", 7), FREIGHT("freight", 7.5), HEAD("head", 2.5), STEAM("steam", 7.5), RETRO("retro", 3), PLOUGH("plough", 1);

    public static final Codec<TrainLook> CODEC = StringRepresentable.fromEnum(TrainLook::values);
    public static final StreamCodec<ByteBuf, TrainLook> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(TrainLook::at, TrainLook::ordinal);

    private final String id;
    /** So weit sitzt der Fahrer hinter der Mitte der Lok, in Blöcken. */
    final double seat;

    TrainLook(String id, double pixels) {
        this.id = id;
        seat = pixels / 16;
    }

    /** Auch für Zahlen außerhalb: Es geht im Kreis weiter. */
    public static TrainLook at(int i) {
        return values()[Math.floorMod(i, values().length)];
    }

    public static TrainLook byName(String name) {
        for (TrainLook l : values()) if (l.id.equals(name)) return l;
        return BOX;
    }

    public static TrainLook of(ItemStack s) {
        return s.getOrDefault(ModComponents.TRAIN_LOOK.get(), BOX);
    }

    /** Das Grundaussehen steht nicht im Item, damit es mit frisch gebauten Items gleich bleibt. */
    public ItemStack put(ItemStack s) {
        if (this == BOX) s.remove(ModComponents.TRAIN_LOOK.get());
        else s.set(ModComponents.TRAIN_LOOK.get(), this);
        return s;
    }

    public Component title(boolean wagon) {
        return Component.translatable("train_look.crazypc." + (wagon ? "wagon." : "loco.") + id);
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
