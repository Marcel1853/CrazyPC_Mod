package de.marcel1853.crazypc.tablet;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.ComputerUnit;
import de.marcel1853.crazypc.block.ServerRackBlock;
import de.marcel1853.crazypc.block.ServerRackBlockEntity;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.enet.EnetNetwork;
import de.marcel1853.crazypc.enet.Radio;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.security.Security;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import de.marcel1853.crazypc.port.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Tablet: zeigt nur den Bildschirm eines gekoppelten Computers und rechnet selbst nichts. Der Computer muss laufen und
 * ein Funkgerät haben, dessen Netz bis zum Spieler reicht.
 */
public class TabletItem extends de.marcel1853.crazypc.port.PortItem {
    /** So lange (Ticks) bleibt das Bild nach einem Funkloch oder Neustart stehen. */
    private static final int GRACE = 100, CHECK = 20;

    private record Seen(BlockPos pos, long checked, long ok) {
    }

    private static final Map<UUID, Seen> SEEN = new ConcurrentHashMap<>();

    public TabletItem(Properties properties) {
        super(properties);
    }

    // ------------------------------------------------------------------ Koppeln (Schleichen + Rechtsklick) und Öffnen

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getPlayer() == null || !ctx.getPlayer().isShiftKeyDown()) return InteractionResult.PASS;
        var be = ctx.getLevel().getBlockEntity(ctx.getClickedPos());
        if (!(be instanceof ComputerBlockEntity) && !(be instanceof ServerRackBlockEntity)) return InteractionResult.PASS;
        if (ctx.getPlayer() instanceof ServerPlayer p) {
            int slot = be instanceof ServerRackBlockEntity
                    ? ServerRackBlock.bayAt(new BlockHitResult(ctx.getClickLocation(), ctx.getClickedFace(), ctx.getClickedPos(), false), ctx.getClickedPos()) : -1;
            pair(p, ctx.getItemInHand(), ctx.getClickedPos(), slot);
        }
        return InteractionResult.SUCCESS;
    }

    public static boolean pair(ServerPlayer p, ItemStack tablet, BlockPos pos, int slot) {
        ComputerUnit unit = unit(p.level(), pos, slot);
        if (unit == null || !Security.check(p, pos)) return false;
        tablet.set(ModComponents.TABLET.get(), new TabletLink(GlobalPos.of(p.level().dimension(), pos.immutable()), slot, unit.getComputer().getId()));
        say(p, "paired", unit.getComputer().getId());
        return true;
    }

    @Override
    public InteractionResult portUse(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p) open(p, player.getItemInHand(hand));
        return InteractionResult.SUCCESS;
    }

    public static boolean open(ServerPlayer p, ItemStack tablet) {
        TabletLink link = tablet.get(ModComponents.TABLET.get());
        if (link == null) {
            say(p, "unpaired");
            return false;
        }
        if (!TabletBattery.usable(tablet)) {
            say(p, "empty");
            return false;
        }
        SEEN.remove(p.getUUID());
        ComputerUnit unit = reachable(p, link);
        if (unit == null) {
            say(p, "no_link");
            return false;
        }
        if (!Security.maySee(p, link.pos().pos())) {
            Security.deny(p);
            return false;
        }
        unit.openTerminal(p);
        TabletBattery.opened(p, link.pos().pos());
        return true;
    }

    private static void say(ServerPlayer p, String key, Object... args) {
        p.displayClientMessage(Component.translatable("message.crazypc.tablet_" + key, args), true);
    }

    // ------------------------------------------------------------------ Verbindung

    private static @Nullable ComputerUnit unit(Level level, BlockPos pos, int slot) {
        if (!level.isLoaded(pos)) return null;
        var be = level.getBlockEntity(pos);
        if (slot < 0) return be instanceof ComputerBlockEntity c ? c.unit() : null;
        return be instanceof ServerRackBlockEntity rack ? rack.unit(slot) : null;
    }

    /** Der gekoppelte Computer, auch außer Reichweite; null, wenn er aus oder nicht geladen ist. */
    public static @Nullable Computer linked(ServerPlayer p, @Nullable TabletLink link) {
        if (link == null || link.pos().dimension() != p.level().dimension()) return null;
        ComputerUnit unit = unit(p.level(), link.pos().pos(), link.slot());
        return unit != null && unit.getComputer().isOn() && unit.getComputer().getId() == link.computer() ? unit.getComputer() : null;
    }

    /** Der gekoppelte Computer, wenn er läuft und sein Funknetz bis zum Spieler reicht. */
    private static @Nullable ComputerUnit reachable(ServerPlayer p, TabletLink link) {
        if (link.pos().dimension() != p.level().dimension()) return null;
        ComputerUnit unit = unit(p.level(), link.pos().pos(), link.slot());
        if (unit == null) return null;
        Computer c = unit.getComputer();
        if (!c.isOn() || c.getId() != link.computer()) return null;
        for (Radio r : EnetNetwork.reach(EnetNetwork.radiosOf(c), EnetNetwork.message(c.getId(), -1, null, "tablet", null), false)) {
            double range = r.range();
            if (p.distanceToSqr(Vec3.atCenterOf(r.getBlockPos())) <= range * range) return unit;
        }
        return null;
    }

    /** Hält ein Tablet in der Tasche die Verbindung zum Computer an pos? Wird jeden Tastendruck gefragt, darum gemerkt. */
    public static boolean connected(ServerPlayer p, BlockPos pos) {
        long now = p.level().getGameTime();
        Seen s = SEEN.get(p.getUUID());
        if (s == null || !s.pos().equals(pos) || now - s.checked() >= CHECK || now < s.checked()) {
            Boolean carried = search(p, pos);
            long before = s != null && s.pos().equals(pos) && now >= s.ok() ? s.ok() : now - GRACE - 1;
            s = new Seen(pos.immutable(), now, carried == null ? now - GRACE - 1 : carried ? now : before);
            SEEN.put(p.getUUID(), s);
        }
        return now - s.ok() <= GRACE;
    }

    /** null = kein Tablet für diesen Computer dabei, sonst ob es gerade Empfang hat. */
    private static @Nullable Boolean search(ServerPlayer p, BlockPos pos) {
        Boolean found = null;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            TabletLink link = p.getInventory().getItem(i).get(ModComponents.TABLET.get());
            if (link == null || !link.pos().pos().equals(pos) || !TabletBattery.usable(p.getInventory().getItem(i))) continue;
            if (reachable(p, link) != null) return true;
            found = false;
        }
        return found;
    }

    /** Akku abrechnen; ist er leer, geht das Fenster zu. */
    public static boolean powered(ServerPlayer p, BlockPos pos) {
        if (TabletBattery.pay(p, pos)) return true;
        SEEN.remove(p.getUUID());
        p.connection.send(new ClientboundContainerClosePacket(0));
        say(p, "empty");
        return false;
    }

    // ------------------------------------------------------------------ Akku-Balken unter dem Item

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return TabletBattery.get(stack) < TabletBattery.CAPACITY;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * TabletBattery.get(stack) / TabletBattery.CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return TabletBattery.get(stack) * 5 < TabletBattery.CAPACITY ? 0xE5534B : 0x3DDC97;
    }

    /** Verbindung gerissen: Fenster schließen und sagen, warum. */
    public static void lost(ServerPlayer p, BlockPos pos) {
        Seen s = SEEN.get(p.getUUID());
        if (s == null || !s.pos().equals(pos)) return;
        SEEN.remove(p.getUUID());
        if (search(p, pos) == null) return;
        p.connection.send(new ClientboundContainerClosePacket(0));
        say(p, "no_link");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        TabletLink link = stack.get(ModComponents.TABLET.get());
        tip.accept((link == null ? Component.translatable("tooltip.crazypc.tablet_new") : Component.translatable("tooltip.crazypc.tablet_link", link.computer()))
                .withStyle(ChatFormatting.GRAY));
        tip.accept(Component.translatable("tooltip.crazypc.tablet_charge", (TabletBattery.get(stack) * 100L + TabletBattery.CAPACITY - 1) / TabletBattery.CAPACITY)
                .withStyle(ChatFormatting.GRAY));
    }

    /** Welt geschlossen, siehe {@link de.marcel1853.crazypc.core.WorldMemory}. */
    public static void forgetAll() {
        SEEN.clear();
    }
}
