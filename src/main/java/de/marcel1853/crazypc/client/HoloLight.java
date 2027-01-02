package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent;

/** So werden Hologramme gezeichnet. Nichts davon muss nach Entfernung sortiert werden, das kostete vorher die halbe Zeit. */
final class HoloLight {
    /** Lichtkegel: verdeckt nichts, was dahinter liegt. */
    static final RenderType BEAM = RenderType.dragonRays();
    /** Kanten verdecken, was hinter ihnen liegt; gefüllte Flächen nicht. */
    static final RenderType EDGES = quads("crazypc_holo_edges", RenderStateShard.COLOR_DEPTH_WRITE), FILLS = quads("crazypc_holo_fills", RenderStateShard.COLOR_WRITE);

    private HoloLight() {
    }

    private static RenderType quads(String name, RenderStateShard.WriteMaskStateShard write) {
        return RenderType.create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 16, false, false,
                RenderType.CompositeState.builder().setShaderState(RenderStateShard.POSITION_COLOR_SHADER).setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL).setWriteMaskState(write).createCompositeState(false));
    }

    /** Eigene Puffer: alle Hologramme kommen gemeinsam auf einen Schlag zur Grafikkarte. */
    static void register(RegisterRenderBuffersEvent e) {
        e.registerRenderBuffer(EDGES);
        e.registerRenderBuffer(FILLS);
    }
}
