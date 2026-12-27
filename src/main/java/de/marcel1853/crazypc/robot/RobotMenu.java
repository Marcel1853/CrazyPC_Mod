package de.marcel1853.crazypc.robot;

import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.core.init.ModMenus;
import de.marcel1853.crazypc.item.Media;
import de.marcel1853.crazypc.network.RobotLogPayload;
import de.marcel1853.crazypc.security.Security;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Fenster des Roboters: drei Steckplätze, 16 Fächer, das Speichermedium und die Logs. Bleibt offen, während er fährt. */
public class RobotMenu extends AbstractContainerMenu {
    /** Knöpfe: starten oder anhalten, Logs zuklappen, ab TABS ein Tab der Logs. */
    public static final int RUN = 0, CLOSE_LOG = 1, TABS = 10;
    public static final int MEDIUM = RobotCore.GEAR + RobotCore.ITEMS, MEDIUM_X = 9, MEDIUM_Y = 118;
    public static final int[][] GEAR_POS = {{12, 47}, {72, 47}, {42, 77}};
    public static final int ITEMS_X = 97, ITEMS_Y = 24, INV_Y = 150;
    private static final int DATA = 4;

    private final @Nullable RobotCore core;   // nur auf dem Server
    private final ContainerData data;
    private final Player player;

    /** Client: zuletzt empfangene Ausgaben und ob die Logs aufgeklappt sind (dann sind die Fächer weg). */
    public @Nullable RobotLogPayload log;
    public boolean logOpen;

    // Server: welcher Tab zu sehen ist (−1 = zugeklappt) und was der Spieler schon hat
    private int tab = -1, sentTab = -2, sentCount, sentMain, sentShown;

    /** Fach, das hinter den aufgeklappten Logs verschwindet. */
    private class Place extends Slot {
        Place(Container c, int i, int x, int y) {
            super(c, i, x, y);
        }

        @Override
        public boolean isActive() {
            return !logOpen;
        }
    }

    public RobotMenu(int id, Inventory inv) {
        this(id, inv, null, new SimpleContainer(RobotCore.GEAR), new SimpleContainer(RobotCore.ITEMS), new SimpleContainer(1), new SimpleContainerData(DATA));
    }

    RobotMenu(int id, Inventory inv, RobotCore core) {
        this(id, inv, core, core.gear, core.items, core.medium, data(core));
    }

    private RobotMenu(int id, Inventory inv, @Nullable RobotCore core, Container gear, Container items, Container medium, ContainerData data) {
        super(ModMenus.ROBOT.get(), id);
        this.core = core;
        this.data = data;
        player = inv.player;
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
        for (int i = 0; i < 27; i++) addSlot(new Place(inv, 9 + i, 8 + i % 9 * 18, INV_Y + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Place(inv, i, 8 + i * 18, INV_Y + 58));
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

    public boolean isOn() {
        return data.get(3) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (core == null || !(player instanceof ServerPlayer sp)) return false;
        if (id == RUN) {
            if (core.be.getComputer().isOn()) core.stop();
            else core.start(sp.clientInformation().language());
        } else if (id == CLOSE_LOG) tab = -1;
        else if (id >= TABS && id < TABS + RobotLog.MAX) tab = id - TABS;
        else return false;
        return true;
    }

    // ------------------------------------------------------------------ Logs

    /** Schickt neue Ausgaben an den Spieler, höchstens fünfmal pro Sekunde. */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (core == null || !(player instanceof ServerPlayer sp) || sp.tickCount % 4 != 0 || !sp.connection.hasChannel(RobotLogPayload.TYPE)) return;
        List<RobotLog.Tab> tabs = core.log.tabs();
        int shown = Math.min(tab, tabs.size() - 1), main = core.log.main().version();
        Terminal screen = shown < 0 ? null : tabs.get(shown).screen();
        int version = screen == null ? 0 : screen.version();
        if (shown == sentTab && tabs.size() == sentCount && main == sentMain && version == sentShown) return;
        sentTab = shown;
        sentCount = tabs.size();
        sentMain = main;
        sentShown = version;
        byte[] bytes = new byte[0];
        if (screen != null) {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            screen.withHistory().writeText(buf);
            bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);
        }
        int y = core.log.lastLine();
        String last = y < 0 ? "" : core.log.main().getLine(y).strip();
        int color = y < 0 ? 0 : core.log.main().fgAt(0, y);
        PacketDistributor.sendToPlayer(sp, new RobotLogPayload(containerId, tabs.stream().map(RobotLog.Tab::name).toList(), shown, bytes, last, color));
    }

    /** Client: neue Ausgaben für das offene Fenster. */
    public static void handle(Player player, RobotLogPayload p) {
        if (player.containerMenu instanceof RobotMenu m && m.containerId == p.menu()) m.log = p;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        int own = MEDIUM + 1;
        boolean moved = false;
        if (index < own) moved = moveItemStackTo(stack, own, slots.size(), true);
        else {
            // Medium an seinen Platz, Module erst nach hinten, Werkzeuge nach links und rechts, alles andere ins Inventar
            if (!slots.get(MEDIUM).hasItem() && Media.of(stack) != Media.NONE) moved = moveItemStackTo(stack, MEDIUM, own, false);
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
