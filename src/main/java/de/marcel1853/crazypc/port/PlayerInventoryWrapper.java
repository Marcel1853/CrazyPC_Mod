package de.marcel1853.crazypc.port;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

/** Inventar eines Spielers: Rüstung und Zweithand bleiben beim Einlegen unberührt. */
public final class PlayerInventoryWrapper extends VanillaContainerWrapper {
    private PlayerInventoryWrapper(Inventory inv) {
        super(inv);
    }

    public static PlayerInventoryWrapper of(Player p) {
        return new PlayerInventoryWrapper(p.getInventory());
    }

    /** Schnellleiste und Rucksack. */
    public ResourceHandler<ItemResource> getMainSlots() {
        return new VanillaContainerWrapper(box) {
            @Override
            public int size() {
                return Inventory.INVENTORY_SIZE;
            }
        };
    }

    @Override
    public int insert(ItemResource r, int amount, TransactionContext tx) {
        return ResourceHandlerUtil.insertStacking(getMainSlots(), r, amount, tx);
    }
}
