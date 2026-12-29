package de.marcel1853.crazypc.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.blueprint.NodeLibrary;
import de.marcel1853.crazypc.config.ServerOptions;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.train.TrainSwitch;
import net.minecraft.gametest.framework.GameTestHelper;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/** Abschaltbare Züge: Jedes Zug-Rezept hat die Bedingung, kein anderes; ausgeschaltet fehlen auch die Bausteine. */
final class TrainSwitchTests {
    private TrainSwitchTests() {
    }

    static void schalter(GameTestHelper h) {
        Set<String> known = new HashSet<>();
        ModItems.ITEMS.getEntries().forEach(e -> known.add(e.getId().getPath()));
        h.assertTrue(known.containsAll(TrainSwitch.ITEMS), "unbekanntes Item in TrainSwitch.ITEMS");
        Set<String> made = new HashSet<>();
        h.getLevel().getServer().getResourceManager().listResources("recipe", id -> id.getNamespace().equals(CrazyPC.MODID) && id.getPath().endsWith(".json")).forEach((id, res) -> {
            JsonObject o;
            try (var in = new InputStreamReader(res.open(), StandardCharsets.UTF_8)) {
                o = JsonParser.parseReader(in).getAsJsonObject();
            } catch (java.io.IOException ex) {
                throw new java.io.UncheckedIOException(ex);
            }
            if (!(o.get("result") instanceof JsonObject r) || !r.has("id")) return;
            String item = r.get("id").getAsString().replace("crazypc:", "");
            boolean gated = o.toString().contains("crazypc:trains_enabled");
            h.assertTrue(gated == TrainSwitch.ITEMS.contains(item), id + (gated ? " hat die Zug-Bedingung" : " ohne Zug-Bedingung"));
            if (gated) made.add(item);
        });
        h.assertTrue(made.equals(TrainSwitch.ITEMS), "Rezepte: " + made);
        NodeLibrary lib = new NodeLibrary();
        String before = ServerOptions.get(ServerOptions.ALL.get("trainsEnabled"));
        long all = lib.all().stream().filter(d -> d.id.contains("_train")).count();
        try {   // in einem Tick hin und zurück, andere Tests merken nichts
            h.assertTrue(ServerOptions.set("trainsEnabled", "false") && !TrainSwitch.on(), "geht nicht aus");
            h.assertTrue(lib.all().stream().noneMatch(d -> d.id.contains("_train")) && lib.get("ac_train_send") != null, "Bausteine");
        } finally {
            ServerOptions.set("trainsEnabled", before);
        }
        h.assertTrue(TrainSwitch.on() && all == 6, "wieder an: " + all);
        h.succeed();
    }
}
