package de.marcel1853.crazypc.robot;

import com.mojang.authlib.GameProfile;
import de.marcel1853.crazypc.security.PlayerRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.UUID;
import java.util.function.Function;

/**
 * Der Roboter handelt im Namen dessen, der ihn hingestellt hat. So gelten Sicherheitsblock, Spawnschutz und
 * Grundstücks-Mods für ihn genauso wie für diesen Spieler.
 */
final class RobotHand {
    private static final GameProfile NOBODY = new GameProfile(UUID.fromString("6f1e2b0c-5b1d-4c55-9a30-6372617a7970"), "[CrazyPC]");

    private RobotHand() {
    }

    /** Führt etwas mit diesem Item in der Hand aus; danach ist die Hand wieder leer. */
    static <T> T with(ServerLevel level, RobotCore core, Direction look, ItemStack item, Function<FakePlayer, T> action) {
        PlayerRef owner = core.be.netOwner();
        FakePlayer p = FakePlayerFactory.get(level, owner.isNone() ? NOBODY : new GameProfile(owner.id(), owner.name()));
        if (p.isCreative()) {   // in Kreativ-Welten: trotzdem Items verbrauchen und bekommen
            var mode = new net.minecraft.nbt.CompoundTag();
            mode.putInt("playerGameType", 0);
            p.loadGameTypes(mode);
        }
        Vec3 at = Vec3.atBottomCenterOf(core.be.getBlockPos());
        float yaw = core.be.getFacing().toYRot(), pitch = look == Direction.UP ? -90 : look == Direction.DOWN ? 90 : 0;
        p.setPos(at.x, at.y, at.z);
        p.setYRot(look.getAxis().isHorizontal() ? look.toYRot() : yaw);
        p.setXRot(pitch);
        p.setOnGround(true);   // sonst baut er fünfmal so langsam ab
        p.setItemInHand(InteractionHand.MAIN_HAND, item);
        // Verzauberungen wie Effizienz wirken über Eigenschaften des Spielers
        item.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            var a = p.getAttribute(attribute);
            if (a != null) a.addOrUpdateTransientModifier(modifier);
        });
        ItemStack before = item.copy();
        try {
            return action.apply(p);
        } finally {
            before.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
                var a = p.getAttribute(attribute);
                if (a != null) a.removeModifier(modifier.id());
            });
            p.getInventory().clearContent();
        }
    }

    static BlockHitResult hit(BlockPos pos, Direction from) {
        return new BlockHitResult(Vec3.atCenterOf(pos), from.getOpposite(), pos, false);
    }

    /** Darf er hier einen Block hinsetzen oder selbst hinfahren? */
    static boolean mayBuild(ServerLevel level, FakePlayer p, BlockPos pos, BlockState placed) {
        if (!level.mayInteract(p, pos)) return false;
        var event = new BlockEvent.EntityPlaceEvent(BlockSnapshot.create(level.dimension(), level, pos), placed, p);
        return !NeoForge.EVENT_BUS.post(event).isCanceled();
    }

    /** Darf er an die Kiste oder Maschine an dieser Stelle? */
    static boolean mayUse(ServerLevel level, FakePlayer p, BlockPos pos, Direction from) {
        if (!level.mayInteract(p, pos)) return false;
        var event = CommonHooks.onRightClickBlock(p, InteractionHand.MAIN_HAND, pos, hit(pos, from));
        return !event.isCanceled() && !event.getUseBlock().isFalse();
    }
}
