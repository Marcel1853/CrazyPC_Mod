package de.marcel1853.crazypc.api;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.RomMount;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.capabilities.BlockCapability;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Schnittstelle für andere Mods. Nur das Paket {@code de.marcel1853.crazypc.api} ist dafür gedacht, alles andere kann
 * sich jederzeit ändern.
 *
 * <p>Inventare, Tanks und Stromspeicher mit den NeoForge-Capabilities kann der Computer schon ohne eigenes Zutun lesen.
 * Eigene Lua-Befehle für einen Block:
 * <pre>{@code
 * // im Mod-Event-Bus, nur wenn CrazyPC geladen ist (ModList.get().isLoaded("crazypc"))
 * static void capabilities(RegisterCapabilitiesEvent event) {
 *     event.registerBlockEntity(CrazyPcApi.PERIPHERAL, MEINE_MASCHINE.get(), (be, side) -> be.peripheral);
 * }
 * }</pre>
 * Das Objekt muss je Block dasselbe bleiben (Feld im BlockEntity), sonst meldet der Computer es ständig ab und an.
 */
public final class CrazyPcApi {
    /** Wird erhöht, wenn etwas dazukommt. */
    public static final int VERSION = 1;

    /** Eigene Lua-Befehle für einen Block, an der Seite des Computers oder über einen Adapter im Netz. */
    public static final BlockCapability<ApiPeripheral, @Nullable Direction> PERIPHERAL =
            BlockCapability.createSided(ResourceLocation.fromNamespaceAndPath("crazypc", "peripheral"), ApiPeripheral.class);

    private static final Map<String, Consumer<LuaMethods>> LIBRARIES = new ConcurrentHashMap<>();
    private static final Set<String> RESERVED = Set.of("term", "fs", "os", "redstone", "rs", "peripheral", "hw", "gpu", "network", "music",
            "broadcast", "enet", "string", "table", "math", "coroutine", "colors", "colours", "keys", "textutils", "window", "paintutils", "vector", "settings", "parallel", "package",
            "require", "shell", "bit32", "utf8", "debug", "io", "_G", "_ENV");

    private CrazyPcApi() {
    }

    /** Lua-Bibliothek für alle Computer: {@code registerLibrary("meinmod", m -> m.add("hallo", (c, a) -> "Hallo"))} → {@code meinmod.hallo()}. */
    public static void registerLibrary(String name, Consumer<LuaMethods> methods) {
        if (!name.matches("[A-Za-z_][A-Za-z0-9_]*")) throw new IllegalArgumentException(tr("Kein gültiger Lua-Name: ") + name);
        if (RESERVED.contains(name) || LIBRARIES.putIfAbsent(name, methods) != null) {
            throw new IllegalArgumentException(tr("Lua-Bibliothek gibt es schon: ") + name);
        }
    }

    /** Eigenes Programm für alle Computer: Datei {@code /rom/programs/<name>.lua}, im Terminal mit seinem Namen zu starten. */
    public static void registerProgram(String name, String lua) {
        if (!name.matches("[a-z0-9_]+")) throw new IllegalArgumentException(tr("Nur a–z, 0–9 und _: ") + name);
        if (!RomMount.get().add("programs/" + name + ".lua", lua)) throw new IllegalArgumentException(tr("Programm gibt es schon: ") + name);
    }

    /** Alle angemeldeten Bibliotheken (für den Computer). */
    public static Map<String, Consumer<LuaMethods>> libraries() {
        return Map.copyOf(LIBRARIES);
    }
}
