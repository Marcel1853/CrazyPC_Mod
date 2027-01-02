package de.marcel1853.crazypc.network;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.ComputerUnit;
import de.marcel1853.crazypc.block.ServerRackBlockEntity;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.Pointer;
import de.marcel1853.crazypc.lua.LuaError;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Registriert alle Pakete und verarbeitet die vom Client kommenden. */
public final class ModNetwork {
    private ModNetwork() {
    }

    /** Größte Datei, die der Editor übertragen kann (Zeichen). */
    public static final int MAX_FILE = 30_000;

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar("1");
        // Server → Client (Handler werden im Client registriert, siehe ClientSetup)
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, TerminalPayload.TYPE, TerminalPayload.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, MonitorPayload.TYPE, MonitorPayload.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, de.marcel1853.crazypc.holo.HoloPayload.TYPE, de.marcel1853.crazypc.holo.HoloPayload.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, FsResponsePayload.TYPE, FsResponsePayload.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, KeyboardPayload.TYPE, KeyboardPayload.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, ConsoleListPayload.TYPE, ConsoleListPayload.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, de.marcel1853.crazypc.security.SecurityListPayload.TYPE, de.marcel1853.crazypc.security.SecurityListPayload.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, de.marcel1853.crazypc.door.DoorStatePayload.TYPE, de.marcel1853.crazypc.door.DoorStatePayload.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, de.marcel1853.crazypc.phone.PhoneStatePayload.TYPE, de.marcel1853.crazypc.phone.PhoneStatePayload.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, de.marcel1853.crazypc.station.DevicePanel.State.TYPE, de.marcel1853.crazypc.station.DevicePanel.State.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, RadioPayload.TYPE, RadioPayload.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, BoxMotionPayload.TYPE, BoxMotionPayload.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, TrackDataPayload.TYPE, TrackDataPayload.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, de.marcel1853.crazypc.station.ToastPayload.TYPE, de.marcel1853.crazypc.station.ToastPayload.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, PlayerMusicPayloads.Request.TYPE, PlayerMusicPayloads.Request.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, SettingsPayloads.State.TYPE, SettingsPayloads.State.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, RobotLogPayload.TYPE, RobotLogPayload.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, de.marcel1853.crazypc.suit.SuitPayloads.Face.TYPE, de.marcel1853.crazypc.suit.SuitPayloads.Face.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, de.marcel1853.crazypc.suit.SuitPayloads.Shield.TYPE, de.marcel1853.crazypc.suit.SuitPayloads.Shield.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, de.marcel1853.crazypc.suit.SuitPayloads.Ores.TYPE, de.marcel1853.crazypc.suit.SuitPayloads.Ores.CODEC);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, de.marcel1853.crazypc.suit.SuitPayloads.Hud.TYPE, de.marcel1853.crazypc.suit.SuitPayloads.Hud.CODEC);
        // Client → Server
        r.playToServer(SettingsPayloads.Set.TYPE, SettingsPayloads.Set.CODEC, SettingsPayloads.Set::handle);
        r.playToServer(PlayerMusicPayloads.Songs.TYPE, PlayerMusicPayloads.Songs.CODEC, PlayerMusicPayloads.Songs::handle);
        r.playToServer(PlayerMusicPayloads.Data.TYPE, PlayerMusicPayloads.Data.CODEC, PlayerMusicPayloads.Data::handle);
        r.playToServer(ComputerActionPayload.TYPE, ComputerActionPayload.CODEC, ModNetwork::handleAction);
        r.playToServer(MonitorInputPayload.TYPE, MonitorInputPayload.CODEC, MonitorInputPayload::handle);
        r.playToServer(ConsoleActionPayload.TYPE, ConsoleActionPayload.CODEC, ConsoleActionPayload::handle);
        r.playToServer(de.marcel1853.crazypc.security.SecurityActionPayload.TYPE, de.marcel1853.crazypc.security.SecurityActionPayload.CODEC,
                de.marcel1853.crazypc.security.SecurityActionPayload::handle);
        r.playToServer(de.marcel1853.crazypc.door.DoorActionPayload.TYPE, de.marcel1853.crazypc.door.DoorActionPayload.CODEC, de.marcel1853.crazypc.door.DoorActionPayload::handle);
        r.playToServer(de.marcel1853.crazypc.phone.PhoneActionPayload.TYPE, de.marcel1853.crazypc.phone.PhoneActionPayload.CODEC, de.marcel1853.crazypc.phone.PhoneActionPayload::handle);
        r.playToServer(de.marcel1853.crazypc.station.DevicePanel.Action.TYPE, de.marcel1853.crazypc.station.DevicePanel.Action.CODEC, de.marcel1853.crazypc.station.DevicePanel.Action::handle);
        r.playToServer(de.marcel1853.crazypc.suit.SuitActionPayload.TYPE, de.marcel1853.crazypc.suit.SuitActionPayload.CODEC, de.marcel1853.crazypc.suit.SuitActionPayload::handle);
        r.playToServer(TrainLookPayload.TYPE, TrainLookPayload.CODEC, TrainLookPayload::handle);
        r.playToServer(FsRequestPayload.TYPE, FsRequestPayload.CODEC, FsNetwork::handle);
        de.marcel1853.crazypc.port.ClientPayloads.playToClient(r, PlanPartPayload.TYPE, PlanPartPayload.CODEC);
        r.playToServer(PlanRequestPayload.TYPE, PlanRequestPayload.CODEC, PlanRequestPayload::handle);
        r.playToServer(PlanPlacePayload.TYPE, PlanPlacePayload.CODEC, PlanPlacePayload::handle);
        r.playToServer(PlanDataPayload.TYPE, PlanDataPayload.CODEC, PlanDataPayload::handle);
        r.playToServer(TrackRequestPayload.TYPE, TrackRequestPayload.CODEC, TrackRequestPayload::handle);
    }

    /** Recheneinheit an pos: slot -1 = Computerblock, 0–3 = Einschub im Server-Rack. */
    static ComputerUnit find(ServerPlayer player, net.minecraft.core.BlockPos pos, int slot) {
        if (!de.marcel1853.crazypc.block.RemoteConsoles.inReach(player, pos, 12)) return null;   // oder über eine Server-Konsole
        if (!player.level().isLoaded(pos)) return null;
        var be = player.level().getBlockEntity(pos);
        if (slot < 0) return be instanceof ComputerBlockEntity c ? c.unit() : null;
        return be instanceof ServerRackBlockEntity rack ? rack.unit(slot) : null;
    }

    /** Position kommt in 1/64 Zeichenfeld (b, c), a = Taste oder Scrollrichtung. */
    private static void pointer(Computer c, String name, ComputerActionPayload p, ServerPlayer player) {
        c.queueEvent(Pointer.event(name, (p.b() + 0.5) / Pointer.STEPS, (p.c() + 0.5) / Pointer.STEPS, c.terminal,
                player.getScoreboardName(), (double) p.a()));
    }

    private static void handleAction(ComputerActionPayload p, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;
        ComputerUnit be = find(player, p.pos(), p.slot());
        if (be == null) return;
        Computer c = be.getComputer();
        if (p.action() == ComputerActionPayload.CLOSE) {
            be.removeViewer(player);
            de.marcel1853.crazypc.keyboard.KeyboardLink.stop(player.getUUID());
            return;
        }
        if (!be.isViewer(player) || !de.marcel1853.crazypc.security.Security.allowed(player, p.pos())) return;
        boolean passive = p.action() == ComputerActionPayload.KEY_UP || p.action() == ComputerActionPayload.MOUSE_UP || p.action() == ComputerActionPayload.SHUTDOWN;
        if (!passive) c.trust.operated(player);
        switch (p.action()) {
            case ComputerActionPayload.KEY -> c.queueEvent("key", (double) p.a(), p.b() == 1);
            case ComputerActionPayload.KEY_UP -> c.queueEvent("key_up", (double) p.a());
            case ComputerActionPayload.CHAR -> {
                int cp = p.text().isEmpty() ? 0 : p.text().codePointAt(0);
                if (de.marcel1853.crazypc.computer.Unicode.typeable(cp)) c.queueEvent("char", Character.toString(cp));
            }
            case ComputerActionPayload.PASTE -> {
                String text = p.text().replace("\r", "").split("\n", 2)[0];
                if (!text.isEmpty()) c.queueEvent("paste", text.length() > 512 ? text.substring(0, 512) : text);
            }
            case ComputerActionPayload.TERMINATE -> c.queueEvent("terminate");
            case ComputerActionPayload.REBOOT -> c.reboot();
            case ComputerActionPayload.SHUTDOWN -> c.shutdown();
            case ComputerActionPayload.TURN_ON -> c.powerOn();
            case ComputerActionPayload.MOUSE_CLICK -> pointer(c, "mouse_click", p, player);
            case ComputerActionPayload.MOUSE_UP -> pointer(c, "mouse_up", p, player);
            case ComputerActionPayload.MOUSE_DRAG -> pointer(c, "mouse_drag", p, player);
            case ComputerActionPayload.RUN -> {
                if (!p.text().isBlank()) c.queueEvent("crazyos_run", p.text().length() > 256 ? p.text().substring(0, 256) : p.text());
            }
            case ComputerActionPayload.MOUSE_SCROLL -> pointer(c, "mouse_scroll", p, player);
            default -> {
            }
        }
    }
}
