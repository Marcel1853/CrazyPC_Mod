package de.marcel1853.crazypc.train;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.security.PlayerRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.phys.Vec3;

/** Stellt die Lok auf eine Schiene; vorn ist, wohin der Spieler schaut. */
public class LocomotiveItem extends de.marcel1853.crazypc.port.PortItem {
    private final boolean automatic;

    public LocomotiveItem(Properties properties, boolean automatic) {
        super(properties);
        this.automatic = automatic;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        if (!BaseRailBlock.isRail(ctx.getLevel(), pos)) return InteractionResult.FAIL;
        if (!(ctx.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        ItemStack item = ctx.getItemInHand();
        Locomotive l = Locomotive.create(level, new Vec3(pos.getX() + 0.5, pos.getY() + 0.0625, pos.getZ() + 0.5), automatic);
        l.setYRot(ctx.getHorizontalDirection().toYRot());
        Component name = item.get(DataComponents.CUSTOM_NAME);
        if (name != null) l.setCustomName(name);
        l.setEnergy(item.getOrDefault(ModComponents.TABLET_CHARGE.get(), 0));
        if (ctx.getPlayer() != null) l.setOwner(PlayerRef.of(ctx.getPlayer()));
        if (automatic) l.driver.shuttle(1);   // fährt von allein los
        level.addFreshEntity(l);
        item.consume(1, ctx.getPlayer());
        return InteractionResult.SUCCESS;
    }
}
