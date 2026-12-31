package de.marcel1853.crazypc.compat.create;

import static de.marcel1853.crazypc.Lang.tr;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import de.marcel1853.crazypc.api.BlockAccess;
import de.marcel1853.crazypc.api.BlockCommands;
import de.marcel1853.crazypc.api.CrazyPcApi;
import de.marcel1853.crazypc.api.LuaApiException;
import de.marcel1853.crazypc.api.LuaArguments;
import de.marcel1853.crazypc.api.LuaMethods;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * Lua-Befehle für die Maschinen der Mod Create, nur für Minecraft 1.21.1. Wird nur geladen, wenn Create da ist, und
 * nutzt dieselbe Schnittstelle wie jede Zusatzmod. Jede Eigenschaft (dreht sich, hat einen Filter …) ist ein eigener Gerätetyp.
 */
public final class CreateCompat {
    private CreateCompat() {
    }

    private record Part(Predicate<BlockEntity> has, BiConsumer<BlockEntity, Map<String, Object>> status) {
    }

    private static final List<Part> PARTS = new ArrayList<>();

    /** Ein Befehl an einer Maschine, läuft auf dem Server-Thread. */
    interface Command<T> {
        Object run(T machine, LuaArguments args, BlockAccess block);
    }

    /** Sammelt die Befehle eines Gerätetyps. */
    static final class Type<T extends BlockEntity> {
        private final Map<String, Command<T>> commands = new LinkedHashMap<>();

        Type<T> add(String name, Command<T> command) {
            commands.put(name, command);
            return this;
        }
    }

    public static void register() {
        CreateMachines.register();
        CreateGoods.register();
        CreateTrains.register();
        type("create", SmartBlockEntity.class, be -> true, (be, t) -> {
        }).add("getStatus", (be, a, b) -> {
            Map<String, Object> t = new LinkedHashMap<>();
            for (Part p : PARTS) if (p.has.test(be)) p.status.accept(be, t);
            return t;
        });
    }

    /** Neuer Gerätetyp für alle Blöcke dieser Klasse, auf die {@code when} zutrifft; {@code status} liefert Werte für getStatus(). */
    static <T extends BlockEntity> Type<T> type(String name, Class<T> of, Predicate<T> when, BiConsumer<T, Map<String, Object>> status) {
        Type<T> type = new Type<>();
        Predicate<BlockEntity> has = be -> of.isInstance(be) && when.test(of.cast(be));
        PARTS.add(new Part(has, (be, t) -> status.accept(of.cast(be), t)));
        CrazyPcApi.registerBlockCommands(name, new BlockCommands() {
            @Override
            public boolean matches(BlockState state, @Nullable BlockEntity entity) {
                return has.test(entity);
            }

            @Override
            public void methods(BlockAccess block, LuaMethods methods) {
                type.commands.forEach((command, code) -> methods.add(command, (computer, args) -> {
                    BlockEntity be = block.entity();
                    if (!has.test(be)) throw new LuaApiException(tr("Der Block ist nicht mehr da"));
                    try {
                        return code.run(of.cast(be), args, block);
                    } catch (LinkageError e) {
                        throw new LuaApiException(tr("Das geht mit dieser Version von Create nicht"));
                    }
                }));
            }
        });
        return type;
    }

    static String lower(Enum<?> e) {
        return e.name().toLowerCase(java.util.Locale.ROOT);
    }
}
