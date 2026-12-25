package de.marcel1853.crazypc.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Meldet die Spieltests in 1.21.1 an. Dauer und Bauplatz stehen wie in 26.3 in den Dateien unter test_instance. */
public final class PortTests {
    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();

    private PortTests() {
    }

    /** Block mit Daten an dieser Stelle, geprüft auf seine Art. */
    @SuppressWarnings("unchecked")
    static <T extends BlockEntity> T be(GameTestHelper h, BlockPos pos, Class<T> type) {
        BlockEntity be = h.getLevel().getBlockEntity(h.absolutePos(pos));
        if (!type.isInstance(be)) throw new GameTestAssertException("An " + pos + " ist kein " + type.getSimpleName() + ", sondern " + be);
        return (T) be;
    }

    static void register(RegisterGameTestsEvent event, Consumer<Map<String, Consumer<GameTestHelper>>> all) {
        all.accept(TESTS);
        event.register(PortTests.class);
    }

    @GameTestGenerator
    public static Collection<TestFunction> tests() throws Exception {
        String only = System.getenv("CRAZYPC_TESTS");
        List<String> names = only == null || only.isBlank() ? List.of() : List.of(only.replace("crazypc:", "").split(","));
        List<TestFunction> out = new ArrayList<>();
        for (Map.Entry<String, Consumer<GameTestHelper>> e : TESTS.entrySet()) {
            if (!names.isEmpty() && !names.contains(e.getKey())) continue;
            JsonObject j;
            try (var in = PortTests.class.getResourceAsStream("/data/crazypc/test_instance/" + e.getKey() + ".json")) {
                j = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            }
            int setup = j.has("setup_ticks") ? j.get("setup_ticks").getAsInt() : 0;
            boolean sky = j.has("sky_access") && j.get("sky_access").getAsBoolean();
            out.add(new TestFunction(j.get("environment").getAsString().replace(':', '_'), "crazypc." + e.getKey(), j.get("structure").getAsString(), Rotation.NONE,
                    j.get("max_ticks").getAsInt(), setup, true, false, 1, 1, sky, e.getValue()));
        }
        return out;
    }
}
