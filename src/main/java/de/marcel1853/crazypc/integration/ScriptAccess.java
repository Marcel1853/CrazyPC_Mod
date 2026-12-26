package de.marcel1853.crazypc.integration;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.api.BlockAccess;
import de.marcel1853.crazypc.api.BlockCommands;
import de.marcel1853.crazypc.api.ComputerAccess;
import de.marcel1853.crazypc.api.CrazyPcApi;
import de.marcel1853.crazypc.api.LuaArguments;
import de.marcel1853.crazypc.api.LuaMethods;
import de.marcel1853.crazypc.api.ProgramContext;
import de.marcel1853.crazypc.api.ProgramLanguage;
import de.marcel1853.crazypc.computer.RomMount;
import de.marcel1853.crazypc.world.ApiBridge;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Die Mod-API für Skripte (KubeJS), dort unter dem Namen {@code CrazyPC}. Nach /reload dürfen Skripte dasselbe noch einmal
 * anmelden, das Neue ersetzt das Alte. Skriptfunktionen laufen immer auf dem Server-Thread.
 */
public final class ScriptAccess {
    public static final ScriptAccess INSTANCE = new ScriptAccess();

    @FunctionalInterface
    public interface Command {
        @Nullable Object call(ComputerAccess computer, LuaArguments args);
    }

    @FunctionalInterface
    public interface BlockCommand {
        @Nullable Object call(BlockAccess block, LuaArguments args);
    }

    @FunctionalInterface
    public interface Translator {
        String translate(String source, String path);
    }

    /** Sammelt die Befehle schon beim Laden des Skripts, denn Computer starten auf anderen Threads. */
    public static final class LibraryCommands {
        private final Map<String, Command> all = new LinkedHashMap<>();

        public LibraryCommands add(String name, Command command) {
            all.put(name, command);
            return this;
        }
    }

    public static final class BlockCommandList {
        private final Map<String, BlockCommand> all = new LinkedHashMap<>();

        public BlockCommandList add(String name, BlockCommand command) {
            all.put(name, command);
            return this;
        }
    }

    private record BlockRule(Predicate<BlockState> matches, Map<String, BlockCommand> commands) {
    }

    private record Language(String name, Translator translator) {
    }

    private final Map<String, Map<String, Command>> libraries = new ConcurrentHashMap<>();
    private final Map<String, BlockRule> blocks = new ConcurrentHashMap<>();
    private final Map<String, Language> languages = new ConcurrentHashMap<>();
    private final Map<String, String> programs = new ConcurrentHashMap<>();

    private ScriptAccess() {
    }

    /** {@code CrazyPC.library('pack', lib => lib.add('hallo', (computer, args) => 'Hallo ' + args.getString(0)))} → Lua: {@code pack.hallo("Du")}. */
    public void library(String name, Consumer<LibraryCommands> commands) {
        LibraryCommands c = new LibraryCommands();
        commands.accept(c);
        if (!libraries.containsKey(name)) {
            CrazyPcApi.registerLibrary(name, m -> libraries.get(name).forEach((n, f) -> m.add(n, f::call)));
        }
        libraries.put(name, c.all);
    }

    /**
     * Befehle für einen Block oder ein Tag ({@code '#minecraft:beehives'}):
     * {@code CrazyPC.block('minecraft:beehive', 'beehive', list => list.add('getHoney', (block, args) => …))}.
     */
    public void block(String block, String type, Consumer<BlockCommandList> commands) {
        BlockCommandList c = new BlockCommandList();
        commands.accept(c);
        BlockRule rule = new BlockRule(matcher(block), c.all);
        if (!blocks.containsKey(type)) CrazyPcApi.registerBlockCommands(type, new BlockCommands() {
            @Override
            public boolean matches(BlockState state, @Nullable BlockEntity entity) {
                BlockRule r = blocks.get(type);
                return r != null && r.matches.test(state);
            }

            @Override
            public void methods(BlockAccess access, LuaMethods m) {
                blocks.get(type).commands.forEach((n, f) -> m.add(n, (computer, args) -> f.call(access, args)));
            }
        });
        blocks.put(type, rule);
    }

    private static Predicate<BlockState> matcher(String block) {
        ResourceLocation id = ResourceLocation.tryParse(block.startsWith("#") ? block.substring(1) : block);
        if (id == null) throw new IllegalArgumentException(tr("Kein gültiger Block: ") + block);
        if (!block.startsWith("#")) return s -> BuiltInRegistries.BLOCK.getKey(s.getBlock()).equals(id);
        TagKey<Block> tag = TagKey.create(Registries.BLOCK, id);
        return s -> s.is(tag);
    }

    /** Lua-Programm für alle Computer, im Terminal mit seinem Namen zu starten. */
    public void program(String name, String lua) {
        if (programs.containsKey(name)) RomMount.get().replace("programs/" + name + ".lua", lua);
        else CrazyPcApi.registerProgram(name, lua);
        programs.put(name, lua);
    }

    /** Sprache für Dateien mit dieser Endung; {@code translate(quelltext, pfad)} liefert Lua. */
    public void language(String extension, String name, Translator translate) {
        if (!languages.containsKey(extension)) CrazyPcApi.registerLanguage(extension, new ProgramLanguage() {
            @Override
            public String name() {
                return languages.get(extension).name;
            }

            @Override
            public @Nullable Object run(ProgramContext program) {
                Object[] out = program.runLua(ApiBridge.onServer(program.computer(),
                        () -> languages.get(extension).translator.translate(program.source(), program.path())));
                return out.length == 0 ? null : out[0];
            }
        });
        languages.put(extension, new Language(name, translate));
    }
}
