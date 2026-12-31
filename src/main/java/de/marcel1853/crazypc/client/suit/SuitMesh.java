package de.marcel1853.crazypc.client.suit;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.marcel1853.crazypc.CrazyPC;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/** Form der Rüstung aus suit/mesh.json (erzeugt von design_suit.py), je Gruppe eine Liste von Flächen. */
final class SuitMesh {
    /** Art der Fläche: Metall, Metall mit Leuchtlinien, Glas, Bildschirm. */
    static final int PLAIN = 0, SHINY = 1, GLASS = 2, SCREEN = 3;
    /** 12 Ecken-Werte, 3 für die Richtung, 4 für die Textur. */
    private static final int SIZE = 19;

    private static Map<String, SuitMesh> groups;

    private final float[] data;
    private final int[] kinds;

    private SuitMesh(JsonArray quads, float w, float h) {
        data = new float[quads.size() * SIZE];
        kinds = new int[quads.size()];
        for (int q = 0; q < kinds.length; q++) {
            JsonArray a = quads.get(q).getAsJsonArray();
            for (int i = 0; i < SIZE; i++) {
                float v = a.get(i).getAsFloat();
                data[q * SIZE + i] = i < 12 ? v / 16 : i < 15 ? v : (i - 15) % 2 == 0 ? v / w : v / h;
            }
            kinds[q] = a.get(SIZE).getAsInt();
        }
    }

    /** Beim Neuladen der Ressourcen vergessen. */
    static void reset() {
        groups = null;
    }

    static SuitMesh get(String group) {
        if (groups == null) groups = load();
        return groups.get(group);
    }

    private static Map<String, SuitMesh> load() {
        Map<String, SuitMesh> out = new HashMap<>();
        try (Reader r = Minecraft.getInstance().getResourceManager().openAsReader(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "suit/mesh.json"))) {
            JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("groups").entrySet())
                out.put(e.getKey(), new SuitMesh(e.getValue().getAsJsonArray(), o.get("width").getAsFloat(), o.get("height").getAsFloat()));
        } catch (Exception e) {
            CrazyPC.LOGGER.error("Form der Rüstung nicht lesbar", e);
        }
        return out;
    }

    /** Zeichnet nur den Bildschirm, mit einem ganzen Bild darauf. */
    void drawScreen(PoseStack.Pose m, VertexConsumer buf, int light, int overlay) {
        for (int q = 0; q < kinds.length; q++) {
            if (kinds[q] != SCREEN) continue;
            int o = q * SIZE;
            for (int c = 0; c < 4; c++)
                buf.addVertex(m, data[o + c * 3], data[o + c * 3 + 1], data[o + c * 3 + 2]).setColor(-1).setUv(c < 2 ? 0 : 1, c == 0 || c == 3 ? 0 : 1).setOverlay(overlay).setLight(light)
                        .setNormal(m, data[o + 12], data[o + 13], data[o + 14]);
        }
    }

    /** Zeichnet alle Flächen, deren Art in der Maske steht. */
    void draw(PoseStack.Pose m, VertexConsumer buf, int mask, int light, int overlay) {
        for (int q = 0; q < kinds.length; q++) {
            if ((mask >> kinds[q] & 1) == 0) continue;
            int o = q * SIZE;
            for (int c = 0; c < 4; c++) {
                float u = data[o + (c < 2 ? 15 : 17)], v = data[o + (c == 0 || c == 3 ? 16 : 18)];
                buf.addVertex(m, data[o + c * 3], data[o + c * 3 + 1], data[o + c * 3 + 2]).setColor(-1).setUv(u, v).setOverlay(overlay).setLight(light)
                        .setNormal(m, data[o + 12], data[o + 13], data[o + 14]);
            }
        }
    }
}
