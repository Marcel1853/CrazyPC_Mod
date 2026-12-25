package de.marcel1853.crazypc.port;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.Vec3;

/** Kleine Helfer für Methoden, die Minecraft 1.21.1 noch nicht hat. */
public final class PortUtil {
    public static final StreamCodec<ByteBuf, Vec3> VEC3 = StreamCodec.composite(ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);

    private PortUtil() {
    }

    public static <T extends BlockEntity> BlockEntityType<T> blockEntity(BlockEntityType.BlockEntitySupplier<? extends T> make, Block... blocks) {
        return BlockEntityType.Builder.<T>of(make, blocks).build(null);
    }

    /** Block, in dem die Lore fährt, oder die Schiene darunter (Schräge). */
    public static BlockPos railPos(AbstractMinecart cart) {
        BlockPos p = new BlockPos(Mth.floor(cart.getX()), Mth.floor(cart.getY()), Mth.floor(cart.getZ()));
        return cart.level().getBlockState(p.below()).is(BlockTags.RAILS) ? p.below() : p;
    }

    public static Vec3 vector(Direction d) {
        return Vec3.atLowerCornerOf(d.getNormal());
    }

    public static <T> void store(CompoundTag tag, String key, Codec<T> codec, DynamicOps<Tag> ops, T value) {
        codec.encodeStart(ops, value).ifSuccess(t -> tag.put(key, t));
    }

    /** Kartenfarbe als ARGB; 1.21.1 liefert Rot und Blau vertauscht. */
    public static int mapColor(int packed) {
        return net.minecraft.util.FastColor.ABGR32.fromArgb32(net.minecraft.world.level.material.MapColor.getColorFromPackedId(packed));
    }
}
