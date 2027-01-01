package de.marcel1853.crazypc.station;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.world.BlockMethods;
import de.marcel1853.crazypc.world.ItemPlace;
import de.marcel1853.crazypc.suit.SuitLocker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

/**
 * Spieler-Lager: eine Ablage mit 27 Plätzen, an die auch Item-Pipes anschließen. Computer legen Items aus der Ablage ins
 * Inventar des Besitzers oder holen sie von dort – nur wenn er das am Gerät selbst freigegeben hat und in der Nähe ist.
 * Pipes kommen nie an das Inventar, nur an die Ablage.
 */
public class PlayerLocker extends StationBlockEntity implements ItemPlace {
    public static final int SIZE = 27, HOTBAR = 9;

    public final SimpleContainer box = new SimpleContainer(SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            PlayerLocker.this.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && (player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= 64 || SuitLocker.linked(player, PlayerLocker.this));
        }
    };
    public final ResourceHandler<ItemResource> items = VanillaContainerWrapper.of(box);
    private boolean released;

    public PlayerLocker(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PLAYER_LOCKER.get(), "player_locker", pos, state);
    }

    @Override
    public ResourceHandler<ItemResource> items() {
        return items;
    }

    public boolean released() {
        return released;
    }

    /** Nur der Besitzer gibt sein Inventar frei. */
    boolean toggle(Player by) {
        if (!owner().is(by.getUUID())) return false;
        released = !released;
        setChanged();
        return true;
    }

    /** Der Besitzer, wenn er in der Nähe ist und sein Inventar freigegeben hat. */
    @Nullable ServerPlayer reachable() {
        ServerPlayer p = released && !owner().isNone() ? server().getServer().getPlayerList().getPlayer(owner().id()) : null;
        return p != null && p.isAlive() && !p.isSpectator() && p.level() == level && Nearby.near(worldPosition, p, CrazyConfig.stationRange()) ? p : null;
    }

    @Override
    protected void tick() {
        if (server().getGameTime() % 10 == 0) setLamp(reachable() != null);
    }

    @Override
    protected void use(ServerPlayer p) {
        LockerMenu.open(p, this);
    }

    private PlayerInventoryWrapper inventory() {
        ServerPlayer p = reachable();
        if (p == null) throw new LuaError(released ? tr("Der Besitzer ist nicht in der Nähe") : tr("Das Inventar ist nicht freigegeben"));
        return PlayerInventoryWrapper.of(p);
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.inventory(m, this, c);
        BlockMethods.main(m, c, "getOwner", a -> ret(owner().isNone() ? null : owner().name()));
        BlockMethods.main(m, c, "isAvailable", a -> ret(reachable() != null));
        BlockMethods.main(m, c, "listPlayer", a -> ret(BlockMethods.list(inventory().getMainSlots())));
        BlockMethods.main(m, c, "give", a -> {
            PlayerInventoryWrapper inv = inventory();
            return ret((double) move(items, inv, 0, a, "give"));
        });
        BlockMethods.main(m, c, "take", a -> ret((double) move(inventory().getMainSlots(), items, HOTBAR, a, "take")));
        return m;
    }

    /** give/take(item oder platz, höchstens): Beim Namen zählen nur Plätze ab {@code first} – die Schnellleiste bleibt verschont. */
    private static int move(ResourceHandler<ItemResource> from, ResourceHandler<ItemResource> to, int first, Object[] a, String fn) {
        int max = optInt(a, 1, fn, Integer.MAX_VALUE), moved = 0;
        if (arg(a, 0) instanceof Double) return BlockMethods.moveSlot(from, BlockMethods.slot(from, checkInt(a, 0, fn)), to, -1, max);
        Predicate<Item> want = Nearby.item(checkString(a, 0, fn));
        for (int i = first; i < from.size() && moved < max; i++) {
            if (from.getAmountAsLong(i) > 0 && want.test(from.getResource(i).getItem())) moved += BlockMethods.moveSlot(from, i, to, -1, max - moved);
        }
        return moved;
    }

    @Override
    public List<String> extraTypes() {
        return List.of("inventory");
    }

    @Override
    public double busPower() {
        return 1;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) Containers.dropContents(level, pos, box);
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, box.getItems());
        out.putBoolean("Released", released);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        box.getItems().clear();
        ContainerHelper.loadAllItems(in, box.getItems());
        released = in.getBooleanOr("Released", false);
    }
}
