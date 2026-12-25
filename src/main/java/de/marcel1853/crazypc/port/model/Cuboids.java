package de.marcel1853.crazypc.port.model;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

/** Einzelne Quaderflächen aus Koordinaten und Texturausschnitt. */
public final class Cuboids {
    private static final FaceBakery BAKERY = new FaceBakery();

    private Cuboids() {
    }

    /** from/to in Pixeln, uv in 0–16, turn in Grad; ao = mit Umgebungsschatten. */
    public static BakedQuad face(Vector3f from, Vector3f to, float[] uv, int turn, TextureAtlasSprite sprite, Direction d, ModelState state, int tint, boolean ao) {
        BakedQuad q = BAKERY.bakeQuad(from, to, new BlockElementFace(null, tint, "", new BlockFaceUV(uv.clone(), turn)), sprite, d, state, null, true);
        return ao ? q : new BakedQuad(q.getVertices(), q.getTintIndex(), q.getDirection(), q.getSprite(), q.isShade(), false);
    }

    public static BakedQuad face(Vector3f from, Vector3f to, float[] uv, int turn, TextureAtlasSprite sprite, Direction d, int tint, boolean ao) {
        return face(from, to, uv, turn, sprite, d, BlockModelRotation.X0_Y0, tint, ao);
    }
}
