package de.marcel1853.crazypc.train;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Stellt einen Waggon auf eine Schiene. */
public class WagonItem extends RailVehicleItem {
    public WagonItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean wagon() {
        return true;
    }

    @Override
    protected AbstractMinecart build(ServerLevel level, Vec3 at, ItemStack item, Player player) {
        Wagon w = Wagon.create(level, at);
        w.setLook(TrainLook.of(item));
        return w;
    }
}
