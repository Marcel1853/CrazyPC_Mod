package de.marcel1853.crazypc.robot;

import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.network.RobotLogPayload;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Fenster eines Geräts, das ein Programm vom Medium ausführt (Roboter, Automatik-Lok): Start, Stopp und die Logs. */
public abstract class LogMenu extends de.marcel1853.crazypc.port.PortMenu {
    /** Knöpfe: starten oder anhalten, Logs zuklappen, ab TABS ein Tab der Logs. */
    public static final int RUN = 0, CLOSE_LOG = 1, TABS = 10;

    protected final Player player;
    /** Client: zuletzt empfangene Ausgaben und ob die Logs aufgeklappt sind (dann sind die Fächer weg). */
    public @Nullable RobotLogPayload log;
    public boolean logOpen;

    // Server: welcher Tab zu sehen ist (−1 = zugeklappt) und was der Spieler schon hat
    private int tab = -1, sentTab = -2, sentCount, sentMain, sentShown;

    /** Fach, das hinter den aufgeklappten Logs verschwindet. */
    protected class Place extends Slot {
        public Place(Container c, int i, int x, int y) {
            super(c, i, x, y);
        }

        @Override
        public boolean isActive() {
            return !logOpen;
        }
    }

    protected LogMenu(MenuType<?> type, int id, Inventory inv) {
        super(type, id);
        player = inv.player;
    }

    /** Ausgaben des Geräts; auf dem Client null. */
    protected abstract @Nullable RobotLog output();

    /** Start oder Stopp gedrückt (Server). */
    protected abstract void run(ServerPlayer p);

    public abstract boolean isOn();

    protected void addInventory(Inventory inv, int y) {
        for (int i = 0; i < 27; i++) addSlot(new Place(inv, 9 + i, 8 + i % 9 * 18, y + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Place(inv, i, 8 + i * 18, y + 58));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (output() == null || !(player instanceof ServerPlayer sp)) return false;
        if (id == RUN) run(sp);
        else if (id == CLOSE_LOG) tab = -1;
        else if (id >= TABS && id < TABS + RobotLog.MAX) tab = id - TABS;
        else return false;
        return true;
    }

    /** Schickt neue Ausgaben an den Spieler, höchstens fünfmal pro Sekunde. */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        RobotLog out = output();
        if (out == null || !(player instanceof ServerPlayer sp) || sp.tickCount % 4 != 0 || !sp.connection.hasChannel(RobotLogPayload.TYPE)) return;
        List<RobotLog.Tab> tabs = out.tabs();
        int shown = Math.min(tab, tabs.size() - 1), main = out.main().version();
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
        int y = out.lastLine();
        String last = y < 0 ? "" : out.main().getLine(y).strip();
        int color = y < 0 ? 0 : out.main().fgAt(0, y);
        PacketDistributor.sendToPlayer(sp, new RobotLogPayload(containerId, tabs.stream().map(RobotLog.Tab::name).toList(), shown, bytes, last, color));
    }

    /** Client: neue Ausgaben für das offene Fenster. */
    public static void handle(Player player, RobotLogPayload p) {
        if (player.containerMenu instanceof LogMenu m && m.containerId == p.menu()) m.log = p;
    }
}
