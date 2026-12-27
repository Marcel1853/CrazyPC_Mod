package de.marcel1853.crazypc.gps;

import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Merkt sich auf dem Client, wie weit die Schüssel gedreht ist, damit sie beim Ausschalten stehen bleibt. */
public class GpsHeadBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity {
    /** Grad je Tick: eine Umdrehung in 30 Sekunden. */
    private static final float SPEED = 0.6f;
    private float angle;
    private double last = -1;

    public GpsHeadBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GPS_HEAD.get(), pos, state);
    }

    public float angle(float partialTicks) {
        double now = level == null ? 0 : level.getGameTime() + (double) partialTicks, step = now - last;
        if (last >= 0 && step > 0 && step < 40 && getBlockState().getValue(GpsHeadBlock.ON)) angle = (angle + (float) step * SPEED) % 360;
        last = now;
        return angle;
    }
}
