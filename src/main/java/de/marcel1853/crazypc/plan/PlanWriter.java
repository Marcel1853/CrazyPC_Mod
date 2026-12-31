package de.marcel1853.crazypc.plan;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/** Schreibt Baupläne als .schem (Fassung 2), damit auch WorldEdit sie öffnen kann. */
public final class PlanWriter {
    private PlanWriter() {
    }

    public static byte[] write(BuildPlan plan) {
        CompoundTag tag = NbtUtils.addCurrentDataVersion(new CompoundTag()), palette = new CompoundTag();
        tag.putInt("Version", 2);
        tag.putShort("Width", (short) plan.width);
        tag.putShort("Height", (short) plan.height);
        tag.putShort("Length", (short) plan.length);
        List<net.minecraft.world.level.block.state.BlockState> states = plan.palette();
        for (int i = 0; i < states.size(); i++) palette.putInt(PlanStates.write(states.get(i)), i);
        tag.putInt("PaletteMax", states.size());
        tag.put("Palette", palette);
        ByteArrayOutputStream cells = new ByteArrayOutputStream(plan.volume());
        for (int i = 0; i < plan.volume(); i++) {
            int v = plan.cell(i);
            for (; v > 127; v >>>= 7) cells.write(v & 127 | 128);
            cells.write(v);
        }
        tag.putByteArray("BlockData", cells.toByteArray());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            NbtIo.writeCompressed(tag, out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }
}
