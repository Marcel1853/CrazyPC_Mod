package de.marcel1853.crazypc.rail;

import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Merkt sich, wie die Weiche stehen soll, und stellt sie um, sobald keine Lore mehr darauf ist. */
public class RailSwitch extends StationBlockEntity {
    private boolean wanted, redstone;

    public RailSwitch(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RAIL_SWITCH.get(), "rail_switch", pos, state);
        wanted = state.getValue(RailSwitchBlock.BRANCH);
    }

    @Override
    protected void use(ServerPlayer p) {
    }

    boolean branch() {
        return getBlockState().getValue(RailSwitchBlock.BRANCH);
    }

    void redstone(boolean on) {
        if (on == redstone) return;
        redstone = on;
        want(on);
    }

    void want(boolean branch) {
        wanted = branch;
        setChanged();
        apply();
    }

    void apply() {
        if (level == null || level.isClientSide() || isRemoved() || wanted == branch()) return;
        if (!Track.carts(level, worldPosition).isEmpty()) {
            level.scheduleTick(worldPosition, getBlockState().getBlock(), 4);
            return;
        }
        level.setBlock(worldPosition, getBlockState().setValue(RailSwitchBlock.BRANCH, wanted), Block.UPDATE_ALL);
        level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, 0.4f, 1.4f);
        RailSignal.trackChanged();
        event("rail_switch", wanted);
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "setBranch", a -> {
            want(checkBoolean(a, 0, "setBranch"));
            return ret(branch() == wanted);
        });
        BlockMethods.main(m, c, "toggle", a -> {
            want(!wanted);
            return ret(branch() == wanted);
        });
        BlockMethods.main(m, c, "isBranch", a -> ret(branch()));
        BlockMethods.main(m, c, "isOccupied", a -> ret(!Track.carts(level, worldPosition).isEmpty()));
        return m;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("Wanted", wanted);
        out.putBoolean("Redstone", redstone);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        wanted = in.getBooleanOr("Wanted", wanted);
        redstone = in.getBooleanOr("Redstone", false);
    }
}
