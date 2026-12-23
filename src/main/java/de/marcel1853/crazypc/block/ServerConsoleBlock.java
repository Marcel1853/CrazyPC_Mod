package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.menu.ServerConsoleMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Server-Konsole (KVM-Rack, Stufe 1) und Holo-Steuertisch (Stufe 2): am Netzwerkkabel; Rechtsklick öffnet die Serverübersicht. */
public class ServerConsoleBlock extends FacingEntityBlock implements de.marcel1853.crazypc.conduit.ConduitTarget {
    /** Holo-Steuertisch: alle Server statt höchstens {@link ServerList#BASIC_LIMIT}, Sammelbefehle. */
    public final boolean advanced;

    public ServerConsoleBlock(Properties properties, boolean advanced) {
        super(properties);
        this.advanced = advanced;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ServerConsoleBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof ServerConsoleBlockEntity) {
            sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new ServerConsoleMenu(id, pos, advanced, sp), getName()), buf -> {
                buf.writeBlockPos(pos);
                buf.writeBoolean(advanced);
            });
        }
        return InteractionResult.SUCCESS;
    }
}
