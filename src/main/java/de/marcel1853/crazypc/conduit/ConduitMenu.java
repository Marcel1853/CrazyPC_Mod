package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.core.init.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Fenster eines Geräteanschlusses (wie bei Ender IO): ein Reiter je Leitung. Stromkabel haben Einfügen und Entnehmen,
 * Netzwerk und Wasser (geschlossener Kreislauf) nur verbunden oder getrennt.
 */
public class ConduitMenu extends AbstractContainerMenu {
    /** Knöpfe: Platz · 4 + Aktion. */
    public static final int INSERT = 0, EXTRACT = 1, CONNECT = 2;
    /** Datenfelder: je Platz (Art + 1) | Sperren &lt;&lt; 5, dazu der Platz, der beim Öffnen angezielt war. */
    private static final int DATA = 5;

    private final ContainerData data;
    private final @Nullable ConduitBlockEntity conduit;   // nur auf dem Server
    private final Direction side;

    public ConduitMenu(int id, Inventory inv) {
        this(id, null, Direction.NORTH, 0);
    }

    public ConduitMenu(int id, @Nullable ConduitBlockEntity be, Direction side, int aimed) {
        super(ModMenus.CONDUIT.get(), id);
        this.conduit = be;
        this.side = side;
        data = be == null ? new SimpleContainerData(DATA) : new ContainerData() {
            @Override
            public int get(int i) {
                if (i == 4) return aimed;
                int type = ConduitGeometry.slotType(be.slots(), i);
                return type < 0 || !accepts(be, side, type) ? 0 : type + 1 | ConduitGeometry.blocked(be.blocked(), i, side) << 5;
            }

            @Override
            public void set(int i, int value) {
            }

            @Override
            public int getCount() {
                return DATA;
            }
        };
        addDataSlots(data);
    }

    private static boolean accepts(ConduitBlockEntity be, Direction side, int type) {
        return be.getLevel() != null && ConduitGeometry.deviceAccepts(type, be.getLevel().getBlockState(be.getBlockPos().relative(side)));
    }

    /** Leitungen des Bündels, die das Gerät an dieser Seite annimmt (auch abgeklemmte). */
    public static int[] lines(ConduitBlockEntity be, Direction side) {
        return java.util.Arrays.stream(ConduitTypes.ordered(be.types())).filter(t -> accepts(be, side, t)).toArray();
    }

    public static void open(ServerPlayer player, ConduitBlockEntity be, Direction side, int aimed) {
        BlockState device = player.level().getBlockState(be.getBlockPos().relative(side));
        int slot = be.slotOf(accepts(be, side, aimed) ? aimed : lines(be, side)[0]);
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new ConduitMenu(id, be, side, slot), device.getBlock().getName()));
    }

    /** Leitungsart auf dem Platz oder −1. */
    public int type(int slot) {
        return (data.get(slot) & 31) - 1;
    }

    public int blocked(int slot) {
        return data.get(slot) >> 5 & 3;
    }

    public int aimedSlot() {
        return data.get(4);
    }

    /** Hat die Leitung eine Richtung (Einfügen/Entnehmen) oder nur an und aus? */
    public static boolean directional(int type) {
        return type == ConduitTypes.POWER;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        int slot = id >> 2, action = id & 3;
        if (conduit == null || slot < 0 || slot > 3 || !stillValid(player)) return false;
        int type = type(slot), now = blocked(slot);
        if (type < 0 || directional(type) == (action == CONNECT)) return false;
        conduit.setBlocked(type, side, switch (action) {
            case INSERT -> now ^ ConduitGeometry.NO_INSERT;
            case EXTRACT -> now ^ ConduitGeometry.NO_EXTRACT;
            case CONNECT -> now == ConduitGeometry.OFF ? 0 : ConduitGeometry.OFF;
            default -> now;
        });
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        if (conduit == null) return true;
        BlockPos pos = conduit.getBlockPos();
        return !conduit.isRemoved() && lines(conduit, side).length > 0 && player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64;
    }
}
