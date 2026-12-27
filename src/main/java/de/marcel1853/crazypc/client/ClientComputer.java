package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.client.os.DesktopScreen;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.network.TerminalPayload;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

import java.util.List;

/** Was der Client über den gerade geöffneten Computer weiß (Bildschirm und Messwerte). */
public final class ClientComputer {
    public static final int OFF = 0, RUNNING = 1, CRASHED = 2;

    private static ClientComputer current;

    public final BlockPos pos;
    /** -1 = Computerblock, 0–3 = Einschub im Server-Rack. */
    public final int slot;
    public final Terminal terminal = new Terminal(70, 25, true);
    public int state;
    public double temperature, cpu, ram, energyUsage;
    public int energy, capacity;
    public boolean heatEnabled, energyEnabled;
    public String label = "";
    /** Installierte Oberflächen (siehe Interfaces). */
    public int interfaces;
    /** Fortschritt beim Hochfahren (0–1), negativ wenn er fertig oder aus ist. */
    public double boot = -1;

    private ClientComputer(BlockPos pos, int slot) {
        this.pos = pos;
        this.slot = slot;
    }

    public static ClientComputer current() {
        return current;
    }

    public static void clear() {
        current = null;
    }

    /** Tippmodus starten (Rechtsklick auf eine Tastatur): Computer merken und die schmale Tipp-Leiste öffnen. */
    public static void startTyping(BlockPos pos, int slot) {
        TypingPause.end();
        if (slot == de.marcel1853.crazypc.network.KeyboardPayload.LOST) {
            if (Minecraft.getInstance().gui.screen() instanceof KeyboardScreen) Minecraft.getInstance().gui.setScreen(null);
            return;
        }
        if (current == null || !current.is(pos, slot)) current = new ClientComputer(pos, slot);
        Minecraft.getInstance().gui.setScreen(new KeyboardScreen(current));
    }

    /** Verarbeitet ein Paket vom Server; öffnet bei Bedarf den Bildschirm. */
    public static void handle(TerminalPayload p) {
        if (current == null || !current.is(p.pos(), p.slot())) {
            if (!p.open()) return;
            current = new ClientComputer(p.pos(), p.slot());
        }
        current.update(p);
        Minecraft mc = Minecraft.getInstance();
        if (p.open() && !(mc.gui.screen() instanceof DesktopScreen ds && ds.computer == current)) {
            mc.gui.setScreen(new DesktopScreen(current));
        }
    }

    /** Der Sicherheitsblock erlaubt nur Zusehen. */
    public boolean viewOnly;

    private void update(TerminalPayload p) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(p.term()));
        terminal.read(buf);
        List<Integer> s = p.stats();
        if (s.size() >= 9) {
            state = s.get(0);
            temperature = s.get(1) / 10.0;
            cpu = s.get(2) / 1000.0;
            ram = s.get(3) / 1000.0;
            energy = s.get(4);
            capacity = s.get(5);
            energyUsage = s.get(6) / 10.0;
            heatEnabled = s.get(7) != 0;
            energyEnabled = s.get(8) != 0;
        }
        if (s.size() >= 10) interfaces = s.get(9);
        boot = s.size() >= 11 && state == RUNNING ? (s.get(10) - 1) / 1000.0 : -1;
        viewOnly = s.size() >= 12 && s.get(11) != 0;
        label = p.label();
    }

    public boolean is(BlockPos pos, int slot) {
        return this.pos.equals(pos) && this.slot == slot;
    }

    public boolean isBooting() {
        return boot >= 0;
    }

    public boolean isRunning() {
        return state == RUNNING;
    }
}
