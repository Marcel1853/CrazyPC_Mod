package de.marcel1853.crazypc.api;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.RomMount;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.capabilities.BlockCapability;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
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
    public static final int VERSION = 2;

    /** Eigene Lua-Befehle für einen Block, an der Seite des Computers oder über einen Adapter im Netz. */
    public static final BlockCapability<ApiPeripheral, @Nullable Direction> PERIPHERAL =
            BlockCapability.createSided(ResourceLocation.fromNamespaceAndPath("crazypc", "peripheral"), ApiPeripheral.class);

    private static final Map<String, Consumer<LuaMethods>> LIBRARIES = new ConcurrentHashMap<>();
    private static final Map<String, ProgramLanguage> LANGUAGES = new ConcurrentHashMap<>();
    private static final Map<String, BlockCommands> BLOCKS = new ConcurrentSkipListMap<>();
    /** Endungen, die CrazyOS selbst benutzt. */
    private static final Set<String> OWN_FILES = Set.of("lua", "bp", "img", "txt");
    private static final Set<String> RESERVED = Set.of("term", "fs", "os", "redstone", "rs", "peripheral", "hw", "gpu", "network", "music",
            "broadcast", "enet", "string", "table", "math", "coroutine", "colors", "colours", "keys", "textutils", "window", "paintutils", "vector", "settings", "parallel", "package",
            "require", "shell", "bit32", "utf8", "debug", "io", "_G", "_ENV",
            "type", "tostring", "tonumber", "next", "pairs", "ipairs", "rawget", "rawset", "rawequal", "rawlen", "setmetatable", "getmetatable", "assert", "error",
            "pcall", "xpcall", "select", "unpack", "load", "loadstring", "collectgarbage", "print", "printError", "write", "read", "sleep", "loadfile", "dofile",
            "robot", "train", "suit", "gps", "http", "image", "unicode", "_VERSION");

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

    /**
     * Programmiersprache für alle Dateien mit dieser Endung (ohne Punkt): {@code registerLanguage("py", new Python())}.
     * Eine Sprache darf mehrere Endungen haben. Auf Server und Client anmelden, sonst fehlen im Editor Farben und Startknopf.
     */
    public static void registerLanguage(String extension, ProgramLanguage language) {
        if (!extension.matches("[a-z0-9]+")) throw new IllegalArgumentException(tr("Nur a–z und 0–9: ") + extension);
        if (OWN_FILES.contains(extension) || LANGUAGES.putIfAbsent(extension, language) != null) {
            throw new IllegalArgumentException(tr("Dateiendung ist schon vergeben: ") + extension);
        }
    }

    /**
     * Zusätzliche Befehle für Blöcke, die einem nicht gehören. {@code type} kommt zu den Typen des Blocks dazu:
     * {@code registerBlockCommands("beehive", …)} → {@code peripheral.find("beehive")}.
     */
    public static void registerBlockCommands(String type, BlockCommands commands) {
        if (!type.matches("[a-z0-9_]+")) throw new IllegalArgumentException(tr("Nur a–z, 0–9 und _: ") + type);
        if (BLOCKS.putIfAbsent(type, commands) != null) throw new IllegalArgumentException(tr("Diesen Gerätetyp gibt es schon: ") + type);
    }

    /** Alle Sprachen nach Dateiendung, ohne Lua. */
    public static Map<String, ProgramLanguage> languages() {
        return Map.copyOf(LANGUAGES);
    }

    /** Sprache für diese Datei; null bei Lua und allem, was keine Mod angemeldet hat. */
    public static @Nullable ProgramLanguage languageOf(String path) {
        return LANGUAGES.get(path.substring(path.lastIndexOf('.') + 1));
    }

    /** Lässt sich die Datei starten (Lua oder angemeldete Sprache)? */
    public static boolean isProgram(String path) {
        return path.endsWith(".lua") || path.contains(".") && languageOf(path) != null;
    }

    /** Alle angemeldeten Block-Befehle nach Typ. */
    public static Map<String, BlockCommands> blockCommands() {
        return Collections.unmodifiableMap(BLOCKS);
    }

    /** Alle angemeldeten Bibliotheken (für den Computer). */
    public static Map<String, Consumer<LuaMethods>> libraries() {
        return Map.copyOf(LIBRARIES);
    }
}
