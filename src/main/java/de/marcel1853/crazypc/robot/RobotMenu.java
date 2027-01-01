package de.marcel1853.crazypc.robot;

import de.marcel1853.crazypc.core.init.ModMenus;
import de.marcel1853.crazypc.item.Media;
import de.marcel1853.crazypc.security.Security;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Fenster des Roboters: drei Steckplätze, 16 Fächer, Speichermedium, Bauplan und die Logs. Bleibt offen, während er fährt. */
public class RobotMenu extends LogMenu {
    public static final int MEDIUM = RobotCore.GEAR + RobotCore.ITEMS, PLAN = MEDIUM + 1, MEDIUM_X = 9, MEDIUM_Y = 118;
    public static final int[][] GEAR_POS = {{12, 47}, {72, 47}, {42, 77}};
    public static final int ITEMS_X = 97, ITEMS_Y = 24, INV_Y = 150;
    private static final int DATA = 4;

    private final @Nullable RobotCore core;   // nur auf dem Server
    private final ContainerData data;

    public RobotMenu(int id, Inventory inv) {
        this(id, inv, null, new SimpleContainer(RobotCore.GEAR), new SimpleContainer(RobotCore.ITEMS), new SimpleContainer(1), new SimpleContainer(1), new SimpleContainerData(DATA));
    }

    RobotMenu(int id, Inventory inv, RobotCore core) {
        this(id, inv, core, core.gear, core.items, core.medium, core.sheet, data(core));
    }

    private RobotMenu(int id, Inventory inv, @Nullable RobotCore core, Container gear, Container items, Container medium, Container sheet, ContainerData data) {
        super(ModMenus.ROBOT.get(), id, inv);
        this.core = core;
        this.data = data;
        for (int i = 0; i < RobotCore.GEAR; i++) {
            addSlot(new Place(gear, i, GEAR_POS[i][0], GEAR_POS[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return RobotCore.fits(getContainerSlot(), stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        for (int i = 0; i < RobotCore.ITEMS; i++) addSlot(new Place(items, i, ITEMS_X + i % 4 * 18, ITEMS_Y + i / 4 * 18));
        addSlot(new Place(medium, 0, MEDIUM_X, MEDIUM_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return Media.of(stack) != Media.NONE;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addSlot(new Place(sheet, 0, 72, 77) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return RobotCore.isPlan(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addInventory(inv, INV_Y);
        addDataSlots(data);
    }

    private static ContainerData data(RobotCore core) {
        return new ContainerData() {
            @Override
            public int get(int i) {   // Strom in Zehnern, damit er in 16 Bit passt
                return switch (i) {
                    case 0 -> core.be.getEnergyStored() / 10;
                    case 1 -> core.be.energyCapacity() / 10;
                    case 2 -> core.selected;
                    default -> core.be.getComputer().isOn() ? 1 : 0;
                };
            }

            @Override
            public void set(int i, int value) {
            }

            @Override
            public int getCount() {
                return DATA;
            }
        };
    }

    public int energy() {
        return data.get(0) * 10;
    }

    public int capacity() {
        return Math.max(1, data.get(1) * 10);
    }

    public int selected() {
        return data.get(2);
    }

    @Override
    public boolean isOn() {
        return data.get(3) != 0;
    }

    @Override
    protected @Nullable RobotLog output() {
        return core == null ? null : core.log;
    }

    @Override
    protected void run(ServerPlayer p) {
        if (core.be.getComputer().isOn()) core.stop();
        else core.start(p.clientInformation().language());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        int own = PLAN + 1;
        boolean moved = false;
        if (index < own) moved = moveItemStackTo(stack, own, slots.size(), true);
        else {
            // Medium an seinen Platz, Module erst nach hinten, Werkzeuge nach links und rechts, alles andere ins Inventar
            if (!slots.get(MEDIUM).hasItem() && Media.of(stack) != Media.NONE) moved = moveItemStackTo(stack, MEDIUM, PLAN, false);
            if (!moved && !slots.get(PLAN).hasItem() && RobotCore.isPlan(stack)) moved = moveItemStackTo(stack, PLAN, own, false);
            for (int i : new int[]{RobotCore.BACK, RobotCore.LEFT, RobotCore.RIGHT})
                if (!moved && !slots.get(i).hasItem() && RobotCore.fits(i, stack)) moved = moveItemStackTo(stack, i, i + 1, false);
            if (!moved) moved = moveItemStackTo(stack, RobotCore.GEAR, MEDIUM, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        if (core == null) return true;
        RobotBlockEntity be = core.be;
        return !be.isRemoved() && be.getLevel() == player.level() && player.distanceToSqr(Vec3.atCenterOf(be.getBlockPos())) <= 64
                && (!(player instanceof ServerPlayer sp) || Security.allowed(sp, be.getBlockPos()));
    }
}
