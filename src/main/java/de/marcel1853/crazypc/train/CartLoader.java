package de.marcel1853.crazypc.train;

import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModTrains;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.rail.RailSensor;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.BlockMethods;
import de.marcel1853.crazypc.world.ItemPlace;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Belader und Entlader: räumt Items zwischen seinem Vorrat und der Kistenlore, die vor ihm steht. An den Vorrat kommen Item-Pipe und Trichter. */
public class CartLoader extends StationBlockEntity implements ItemPlace {
    public static final int SIZE = 27;
    /** Alle 4 Ticks bis zu 8 Items. */
    private static final int EVERY = 4, STEP = 8;

    public final SimpleContainer box = new SimpleContainer(SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            CartLoader.this.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= 64;
        }
    };
    public final ResourceHandler<ItemResource> items = VanillaContainerWrapper.of(box);
    private final boolean loads;
    private boolean enabled = true, busy;

    public CartLoader(BlockPos pos, BlockState state, boolean loads) {
        super(loads ? ModTrains.CART_LOADER_BE.get() : ModTrains.CART_UNLOADER_BE.get(), loads ? "cart_loader" : "cart_unloader", pos, state);
        this.loads = loads;
    }

    /** Die stehende Lore mit Laderaum vor dem Gerät. */
    private @Nullable AbstractMinecart cart() {
        AABB front = new AABB(worldPosition.relative(getBlockState().getValue(StationBlock.FACING))).inflate(0.1, 0.3, 0.1);
        for (AbstractMinecart c : level.getEntitiesOfClass(AbstractMinecart.class, front)) {
            if (c.isAlive() && c instanceof Container && c.getDeltaMovement().horizontalDistanceSqr() < 1.0e-4) return c;
        }
        return null;
    }

    @Override
    protected void tick() {
        if (server().getGameTime() % EVERY != 0) return;
        AbstractMinecart c = enabled ? cart() : null;
        busy = c != null && (loads ? move(box, (Container) c) : move((Container) c, box));
        setCalmLamp(busy);
    }

    private static boolean move(Container from, Container to) {
        ResourceHandler<ItemResource> a = VanillaContainerWrapper.of(from), b = VanillaContainerWrapper.of(to);
        int left = STEP;
        for (int i = 0; i < a.size() && left > 0; i++) if (a.getAmountAsLong(i) > 0) left -= BlockMethods.moveSlot(a, i, b, -1, left);
        return left < STEP;
    }

    @Override
    public ResourceHandler<ItemResource> items() {
        return items;
    }

    @Override
    protected void use(ServerPlayer p) {
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new ChestMenu(MenuType.GENERIC_9x3, id, inv, box, 3), getBlockState().getBlock().getName()));
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.inventory(m, this, c);
        BlockMethods.main(m, c, "getCart", a -> ret(cart() == null ? null : RailSensor.describe(cart())));
        BlockMethods.main(m, c, "isBusy", a -> ret(busy));
        BlockMethods.main(m, c, "isEnabled", a -> ret(enabled));
        BlockMethods.main(m, c, "setEnabled", a -> {
            enabled = checkBoolean(a, 0, "setEnabled");
            setChanged();
            return ret();
        });
        return m;
    }

    @Override
    public List<String> extraTypes() {
        return List.of("inventory");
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
        out.putBoolean("Enabled", enabled);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        box.getItems().clear();
        ContainerHelper.loadAllItems(in, box.getItems());
        enabled = in.getBooleanOr("Enabled", true);
    }
}
