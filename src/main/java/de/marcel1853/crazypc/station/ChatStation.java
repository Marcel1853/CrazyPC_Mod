package de.marcel1853.crazypc.station;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Chat-Gerät: hört öffentliche Nachrichten von Spielern im Umkreis (nie private) und schreibt selbst in den Chat.
 * Jede Nachricht trägt den Namen des Geräts, beim Zeigen darauf auch den Besitzer – so kann sich niemand als jemand
 * anderes ausgeben. Ein Gerät darf kurz hintereinander nur wenige Nachrichten schicken.
 */
public class ChatStation extends StationBlockEntity implements DevicePanel {
    public static final int MAX_TEXT = 256, MAX_TITLE = 32;
    /** So viele Nachrichten auf einmal, danach kommt jede Sekunde eine dazu. An alle: höchstens eine alle 5 Sekunden, für den ganzen Server. */
    private static final int BURST = 5, REFILL = 20, ALL_WAIT = 100;
    private static final Set<ChatStation> LOADED = ConcurrentHashMap.newKeySet();
    private static long lastAll = Long.MIN_VALUE / 2;

    private String name = "";
    /** Nachrichten des Besitzers mit diesem Anfang sind nur für den Computer und erscheinen nicht im Chat. */
    private volatile String prefix = "";
    private int tokens = BURST;
    private long lamp;

    public ChatStation(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHAT_STATION.get(), "chat_station", pos, state);
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, ChatStation::onChat);
    }

    private static void onChat(ServerChatEvent e) {
        ServerPlayer p = e.getPlayer();
        String text = e.getRawText();
        for (ChatStation s : LOADED) {
            if (s.isRemoved() || s.level != p.level() || s.computers.isEmpty() || !Nearby.near(s.worldPosition, p, CrazyConfig.stationRange())) continue;
            boolean secret = !s.prefix.isEmpty() && s.owner().is(p.getUUID()) && text.startsWith(s.prefix);
            if (secret) e.setCanceled(true);
            else if (e.isCanceled()) continue;   // eine andere Mod hat die Nachricht verschluckt
            s.event("chat", p.getScoreboardName(), secret ? text.substring(s.prefix.length()).strip() : text, secret);
            s.blink();
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) LOADED.add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        LOADED.remove(this);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        LOADED.remove(this);
    }

    private void blink() {
        if (level != null) lamp = level.getGameTime() + 10;
    }

    @Override
    protected void tick() {
        long now = server().getGameTime();
        if (now % REFILL == 0 && tokens < BURST) tokens++;
        if (now % 5 == 0) setLamp(now < lamp);
    }

    @Override
    protected void use(ServerPlayer p) {
        DeviceMenu.open(p, this);
    }

    @Override
    public String wikiPage() {
        return "chatgeraet";
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        r.text("Dein Computer schreibt damit in den Chat und hört, was Spieler in der Nähe schreiben.");
        r.input(1, "Name im Chat", label());
        r.input(2, "Geheimzeichen", menu.mayEdit(this) ? prefix : prefix.isEmpty() ? "" : "•••");
        r.text("Fängt deine Nachricht mit dem Geheimzeichen an, z. B. !, liest sie nur dein Computer.");
        r.info("Hört im Umkreis von", CrazyConfig.stationRange() + " m");
        computerRow(r);
        r.button(3, "Testnachricht senden", false);
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        if (id == 1) name = value.equals(networkName()) ? "" : clean(value, 20);
        else if (id == 2 && value.strip().length() <= 8 && !value.startsWith("/")) prefix = value.strip();
        else if (id == 3 && spend()) {
            Component msg = message("Hallo!");
            for (ServerPlayer q : server().players()) if (Nearby.near(worldPosition, q, CrazyConfig.stationRange())) q.sendSystemMessage(msg);
        }
        setChanged();
    }

    private String label() {
        return name.isEmpty() ? networkName() : name;
    }

    @Override
    public double busPower() {
        return 2;
    }

    /** Steuerzeichen und Farbcodes fallen weg, zu lange Texte werden gekürzt. */
    private static String clean(String text, int max) {
        String s = StringUtil.filterText(text).replace("§", "").strip();
        return s.length() > max ? s.substring(0, max) : s;
    }

    private MutableComponent message(String text) {
        String by = owner().isNone() ? "?" : owner().name();
        Component info = Component.translatable("message.crazypc.chat_from", by, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
        return Component.literal("[" + label() + "] ").withStyle(st -> st.withColor(ChatFormatting.AQUA).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, info)))
                .append(Component.literal(clean(text, MAX_TEXT)).withStyle(st -> st.withColor(ChatFormatting.WHITE)));
    }

    /** false, wenn das Gerät gerade zu viel geredet hat. */
    private boolean spend() {
        if (tokens <= 0) return false;
        tokens--;
        blink();
        return true;
    }

    /** Spieler, die dieses Gerät ansprechen darf: alle im Umkreis und den Besitzer überall. */
    private ServerPlayer reach(String player) {
        for (ServerPlayer p : server().players()) if (p.getScoreboardName().equalsIgnoreCase(player) && Nearby.near(worldPosition, p, CrazyConfig.stationRange())) return p;
        ServerPlayer mine = owner().isNone() ? null : server().getServer().getPlayerList().getPlayer(owner().id());
        return mine != null && mine.getScoreboardName().equalsIgnoreCase(player) ? mine : null;
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "say", a -> {
            String text = checkString(a, 0, "say");
            double range = Nearby.range(optNumber(a, 1, "say", CrazyConfig.stationRange()));
            if (!spend()) return ret(false, tr("Zu viele Nachrichten, warte kurz"));
            List<ServerPlayer> near = server().players().stream().filter(p -> Nearby.near(worldPosition, p, range)).toList();
            Component msg = message(text);
            near.forEach(p -> p.sendSystemMessage(msg));
            return ret(true, (double) near.size());
        });
        BlockMethods.main(m, c, "sayAll", a -> {
            String text = checkString(a, 0, "sayAll");
            if (!CrazyConfig.stationBroadcast()) return ret(false, tr("Der Server erlaubt keine Nachrichten an alle"));
            long now = server().getServer().getTickCount();
            if (now >= lastAll && now - lastAll < ALL_WAIT || !spend()) return ret(false, tr("Zu viele Nachrichten, warte kurz"));
            lastAll = now;
            server().getServer().getPlayerList().broadcastSystemMessage(message(text), false);
            return ret(true);
        });
        BlockMethods.main(m, c, "tell", a -> {
            String player = checkString(a, 0, "tell"), text = checkString(a, 1, "tell");
            ServerPlayer p = reach(player);
            if (p == null) return ret(false, tr("Spieler nicht in der Nähe: ") + player);
            if (!spend()) return ret(false, tr("Zu viele Nachrichten, warte kurz"));
            p.sendSystemMessage(message(text).withStyle(ChatFormatting.ITALIC));
            return ret(true);
        });
        BlockMethods.main(m, c, "toast", a -> {
            String player = checkString(a, 0, "toast"), title = checkString(a, 1, "toast"), text = optString(a, 2, "toast", "");
            ServerPlayer p = reach(player);
            if (p == null) return ret(false, tr("Spieler nicht in der Nähe: ") + player);
            if (!spend()) return ret(false, tr("Zu viele Nachrichten, warte kurz"));
            // ohne passenden Client bleibt es bei einer Zeile im Chat
            if (!p.connection.hasChannel(ToastPayload.TYPE)) p.sendSystemMessage(message(title + ": " + text));
            else PacketDistributor.sendToPlayer(p, new ToastPayload("[" + clean(label(), 20) + "] " + clean(title, MAX_TITLE), clean(text, MAX_TEXT)));
            return ret(true);
        });
        BlockMethods.main(m, c, "setName", a -> {
            name = clean(checkString(a, 0, "setName"), 20);
            setChanged();
            return ret();
        });
        BlockMethods.main(m, c, "getName", a -> ret(label()));
        BlockMethods.main(m, c, "setSecretPrefix", a -> {
            String s = optString(a, 0, "setSecretPrefix", "").strip();
            if (s.length() > 8 || s.startsWith("/")) throw new LuaError(tr("Höchstens 8 Zeichen und kein / am Anfang"));
            prefix = s;
            setChanged();
            return ret();
        });
        BlockMethods.main(m, c, "getRange", a -> ret((double) CrazyConfig.stationRange()));
        return m;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!name.isEmpty()) out.putString("Name", name);
        if (!prefix.isEmpty()) out.putString("Prefix", prefix);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        name = in.getStringOr("Name", "");
        prefix = in.getStringOr("Prefix", "");
    }
}
