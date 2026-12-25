package de.marcel1853.crazypc.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** CrazyPC-Handbuch: Rechtsklick öffnet das Ingame-Wiki (nur auf dem Client, der Server macht nichts). */
public class ManualItem extends de.marcel1853.crazypc.port.PortItem {
    public ManualItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult portUse(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) de.marcel1853.crazypc.client.wiki.WikiScreen.open();
        return InteractionResult.SUCCESS;
    }
}
