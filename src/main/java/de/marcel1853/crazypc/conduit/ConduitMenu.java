package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.conduit.ConnectorSettings.Redstone;
import de.marcel1853.crazypc.conduit.ConnectorSettings.Spread;
import de.marcel1853.crazypc.core.init.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Fenster eines Geräteanschlusses (wie bei Ender IO): ein Reiter je Leitung. Strom, Items und Wasser am Tank haben Einfügen
 * und Entnehmen, Netzwerk und Kühlkreislauf nur verbunden oder getrennt. Redstone gibt es überall außer an der Redstone-Leitung selbst, Verteilung und
 * Filter bei Items und Wasser, das Upgrade dort und beim Strom.
 */
public class ConduitMenu extends AbstractContainerMenu {
    /** Knöpfe, siehe {@link #button}. */
    public static final int INSERT = 0, EXTRACT = 1, CONNECT = 2, REDSTONE = 3, SPREAD = 4, DENY = 5, EXACT = 6, SELECT = 7;
    /** Lage der Plätze im Fenster. */
    public static final int FILTER_X = 12, FILTER_Y = 119, UPGRADE_X = 158, UPGRADE_Y = 99, COMPUTER_X = 138, INV_X = 12, INV_Y = 144;
    /** Datenfelder: je Platz (Art + 1) | Sperren &lt;&lt; 5 | Richtung &lt;&lt; 7, dann der offene Reiter, seine Einstellungen und das Tempo des Stromnetzes bzw. der Stand des Mini-PCs. */
    private static final int DATA = 7;

    private final ContainerData data;
    private final @Nullable ConduitBlockEntity conduit;   // nur auf dem Server
    private final Direction side;
    private int selected;   // offener Reiter (nur Server, der Client liest ihn aus data)

    public ConduitMenu(int id, Inventory inv) {
        this(id, inv, null, Direction.NORTH, 0);
    }

    public ConduitMenu(int id, Inventory inv, @Nullable ConduitBlockEntity be, Direction side, int aimed) {
        super(ModMenus.CONDUIT.get(), id);
        this.conduit = be;
        this.side = side;
        this.selected = aimed;
        data = be == null ? new SimpleContainerData(DATA) : new ContainerData() {
            @Override
            public int get(int i) {
                if (i == 4) return selected;
                if (i == 5) {
                    ConnectorSettings s = be.settings(selected, side);
                    return s.redstone.ordinal() | s.spread.ordinal() << 2 | (s.deny ? 16 : 0) | (s.exact ? 32 : 0) | (selectedType() == ConduitTypes.REDSTONE && s.controller() ? s.power : be.signalPower()) << 6;
                }
                if (i == 6 && (selectedType() == ConduitTypes.ITEMS || selectedType() == ConduitTypes.REDSTONE)) return be.settings(selected, side).controller() ? be.hasNetwork() ? 2 : 1 : 0;
                if (i == 6) return selectedType() == ConduitTypes.POWER && be.getLevel() instanceof ServerLevel sl ? PowerNetworks.limit(sl, be.getBlockPos()) / 100 : 0;
                int type = ConduitGeometry.slotType(be.slots(), i);
                if (type < 0 || !be.accepted(type, side)) return 0;
                boolean directional = type == ConduitTypes.POWER || type == ConduitTypes.ITEMS || type == ConduitTypes.REDSTONE || type == ConduitTypes.WATER && be.tankAt(side);
                return type + 1 | ConduitGeometry.blocked(be.blocked(), i, side) << 5 | (directional ? 128 : 0);
            }

            @Override
            public void set(int i, int value) {
            }

            @Override
            public int getCount() {
                return DATA;
            }
        };
        Container box = be == null ? new SimpleContainer(ConnectorSettings.SIZE) : new ConnectorContainer(be, side, this::selectedType);
        for (int i = 0; i < ConnectorSettings.FILTER; i++) addSlot(new FilterSlot(box, i, FILTER_X + i * 18));
        for (int part : new int[]{ConnectorSettings.UPGRADE, ConnectorSettings.COMPUTER}) addSlot(new Slot(box, part, part == ConnectorSettings.UPGRADE ? UPGRADE_X : COMPUTER_X, UPGRADE_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isActive() && ConnectorSettings.partSlot(selectedType(), stack) == part;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public boolean isActive() {
                return part == ConnectorSettings.UPGRADE ? hasUpgrade() : hasComputer();
            }
        });
        addStandardInventorySlots(inv, INV_X, INV_Y);
        addDataSlots(data);
    }

    /** Filterplatz: merkt sich nur eine Kopie, das Item bleibt beim Spieler. */
    private class FilterSlot extends Slot {
        FilterSlot(Container box, int index, int x) {
            super(box, index, x, FILTER_Y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public boolean isActive() {
            return hasFilter();
        }
    }

    /** Leitungen des Bündels, die das Gerät an dieser Seite annimmt (auch abgeklemmte). */
    public static int[] lines(ConduitBlockEntity be, Direction side) {
        return java.util.Arrays.stream(ConduitTypes.ordered(be.types())).filter(t -> be.accepted(t, side)).toArray();
    }

    public static void open(ServerPlayer player, ConduitBlockEntity be, Direction side, int aimed) {
        BlockState device = player.level().getBlockState(be.getBlockPos().relative(side));
        int slot = be.slotOf(be.accepted(aimed, side) ? aimed : lines(be, side)[0]);
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new ConduitMenu(id, inv, be, side, slot), device.getBlock().getName()));
    }

    /** Nummer für {@link #clickMenuButton}: Platz der Leitung und Aktion. */
    public static int button(int slot, int action) {
        return slot * 8 + action;
    }

    /** Leitungsart auf dem Platz oder −1. */
    public int type(int slot) {
        return (data.get(slot) & 31) - 1;
    }

    public int blocked(int slot) {
        return data.get(slot) >> 5 & 3;
    }

    /** Hat der Anschluss eine Richtung (Einfügen/Entnehmen) oder nur an und aus? */
    public boolean directional(int slot) {
        return (data.get(slot) & 128) != 0;
    }

    public int selected() {
        return data.get(4) & 3;
    }

    private int selectedType() {
        return type(selected());
    }

    static boolean filters(int type) {
        return type == ConduitTypes.ITEMS || type == ConduitTypes.WATER;
    }

    /** Zeigt der offene Reiter den Upgrade-Platz? */
    public boolean hasUpgrade() {
        return hasFilter() || selectedType() == ConduitTypes.POWER;
    }

    /** Zeigt der offene Reiter den Platz für den Mini-PC? */
    public boolean hasComputer() {
        return hasFilter() && selectedType() == ConduitTypes.ITEMS || selectedType() == ConduitTypes.REDSTONE;
    }

    /** Strom: So viel FE pro Tick schafft das Netz höchstens. */
    public int powerLimit() {
        return data.get(6) * 100;
    }

    /** Mini-PC in diesem Anschluss: 0 = keiner, 1 = Netzwerkkabel fehlt, 2 = bereit. */
    public int controller() {
        return selectedType() == ConduitTypes.ITEMS || selectedType() == ConduitTypes.REDSTONE ? data.get(6) : 0;
    }

    /** Zeigt der offene Reiter Verteilung und Filter? */
    public boolean hasFilter() {
        return filters(selectedType()) && directional(selected());
    }

    /** Signal, das die Redstone-Leitung gerade führt. */
    public int signal() {
        return data.get(5) >> 6 & 15;
    }

    public Redstone redstone() {
        return Redstone.values()[Math.min(2, data.get(5) & 3)];
    }

    public Spread spread() {
        return Spread.values()[data.get(5) >> 2 & 3];
    }

    public boolean deny() {
        return (data.get(5) & 16) != 0;
    }

    public boolean exact() {
        return (data.get(5) & 32) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        int slot = id >> 3, action = id & 7;
        if (conduit == null || slot < 0 || slot > 3 || !stillValid(player)) return false;
        int type = type(slot), now = blocked(slot);
        if (type < 0) return false;
        if (action == SELECT) {
            selected = slot;
            return true;
        }
        if (action <= CONNECT) {
            if (directional(slot) == (action == CONNECT)) return false;
            conduit.setBlocked(type, side, switch (action) {
                case INSERT -> now ^ ConduitGeometry.NO_INSERT;
                case EXTRACT -> now ^ ConduitGeometry.NO_EXTRACT;
                default -> now == ConduitGeometry.OFF ? 0 : ConduitGeometry.OFF;
            });
            return true;
        }
        if (type == ConduitTypes.REDSTONE) return false;   // ihr eigenes Signal kann sie nicht schalten
        if (action != REDSTONE && !(filters(type) && directional(slot))) return false;
        ConnectorSettings s = conduit.editSettings(type, side);
        switch (action) {
            case REDSTONE -> s.redstone = Redstone.values()[(s.redstone.ordinal() + 1) % 3];
            case SPREAD -> s.spread = Spread.values()[(s.spread.ordinal() + 1) % 4];
            case DENY -> s.deny = !s.deny;
            default -> s.exact = !s.exact;
        }
        conduit.settingsChanged();
        return true;
    }

    @Override
    public void clicked(int index, int button, ContainerInput input, Player player) {
        if (index < 0 || index >= ConnectorSettings.FILTER) {
            super.clicked(index, button, input, player);
            return;
        }
        // Filterplatz: Item in der Hand eintragen, sonst leeren – nie etwas bewegen
        if (!hasFilter() || input != ContainerInput.PICKUP && input != ContainerInput.QUICK_MOVE) return;
        ItemStack hand = input == ContainerInput.PICKUP ? getCarried() : ItemStack.EMPTY;
        if (hand.isEmpty() || ConnectorSettings.filterItem(selectedType(), hand)) slots.get(index).set(hand.copyWithCount(1));
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return !(slot instanceof FilterSlot);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
        return !(target instanceof FilterSlot);
    }

    /** Umschalt-Klick: Upgrade oder Mini-PC einsetzen oder herausnehmen, alles andere kommt als Kopie in den Filter. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (index < ConnectorSettings.FILTER || !slot.hasItem() || !hasUpgrade() && !hasComputer()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        int first = ConnectorSettings.SIZE;
        int part = ConnectorSettings.partSlot(selectedType(), stack);
        if (index < first || part >= 0) {
            boolean moved = index < first ? moveItemStackTo(stack, first, slots.size(), true)
                    : moveItemStackTo(stack, part, part + 1, false);
            if (moved && stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else if (moved) slot.setChanged();
            return ItemStack.EMPTY;
        }
        if (!ConnectorSettings.filterItem(selectedType(), stack)) return ItemStack.EMPTY;
        int free = -1;
        for (int i = ConnectorSettings.FILTER - 1; i >= 0; i--) {
            ItemStack f = slots.get(i).getItem();
            if (f.isEmpty()) free = i;
            else if (ItemStack.isSameItemSameComponents(f, stack)) return ItemStack.EMPTY;
        }
        if (free >= 0) slots.get(free).set(stack.copyWithCount(1));
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        if (conduit == null) return true;
        BlockPos pos = conduit.getBlockPos();
        return !conduit.isRemoved() && lines(conduit, side).length > 0 && player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64;
    }
}
