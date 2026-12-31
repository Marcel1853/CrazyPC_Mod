package com.simibubi.create.content.contraptions.elevator;

/** Nur zum Kompilieren: die Namen aus der Mod Create, die CrazyPC benutzt. Landet nicht in der Mod-Datei. */
public class ElevatorContactBlock extends net.minecraft.world.level.block.Block {
    protected ElevatorContactBlock() {
        super(null);
    }

    public static ElevatorColumn.ColumnCoords getColumnCoords(net.minecraft.world.level.LevelAccessor level, net.minecraft.core.BlockPos pos) {
        return null;
    }

    public void callToContactAndUpdate(ElevatorColumn column, net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, boolean powered) {
    }
}
