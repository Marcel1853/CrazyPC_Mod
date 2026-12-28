package de.marcel1853.crazypc.train;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.security.PlayerRef;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Stellt die Lok auf eine Schiene; vorn ist, wohin der Spieler schaut. */
public class LocomotiveItem extends RailVehicleItem {
    private final boolean automatic;

    public LocomotiveItem(Properties properties, boolean automatic) {
        super(properties);
        this.automatic = automatic;
    }

    @Override
    public boolean wagon() {
        return false;
    }

    @Override
    protected AbstractMinecart build(ServerLevel level, Vec3 at, ItemStack item, Player player) {
        Locomotive l = Locomotive.create(level, at, automatic);
        l.setLook(TrainLook.of(item));
        l.setEnergy(item.getOrDefault(ModComponents.TABLET_CHARGE.get(), 0));
        if (player != null) l.setOwner(PlayerRef.of(player));
        if (automatic) l.driver.shuttle(1);   // fährt von allein los
        return l;
    }
}
