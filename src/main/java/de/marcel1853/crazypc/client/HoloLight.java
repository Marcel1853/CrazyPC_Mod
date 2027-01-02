package de.marcel1853.crazypc.client;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import de.marcel1853.crazypc.CrazyPC;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

/** So werden Hologramme gezeichnet. Nichts davon muss nach Entfernung sortiert werden, das kostete vorher die halbe Zeit. */
final class HoloLight {
    private static final RenderPipeline BEAM_LINE = pipeline(RenderPipeline.builder(RenderPipelines.DRAGON_RAYS_SNIPPET)
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING)), "holo_light", false);
    private static final RenderPipeline EDGE_LINE = pipeline(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET), "holo_edges", true);
    private static final RenderPipeline FILL_LINE = pipeline(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET), "holo_fills", false);

    /** Lichtkegel: verdeckt nichts, was dahinter liegt. */
    static final RenderType BEAM = type("light", BEAM_LINE, RenderPipelines.OIT_DRAGON_RAYS);
    /** Kanten verdecken, was hinter ihnen liegt; gefüllte Flächen nicht. */
    static final RenderType EDGES = type("edges", EDGE_LINE, RenderPipelines.OIT_DEBUG_QUADS), FILLS = type("fills", FILL_LINE, RenderPipelines.OIT_DEBUG_QUADS);

    private HoloLight() {
    }

    private static RenderPipeline pipeline(RenderPipeline.Builder b, String name, boolean depth) {
        return b.withLocation(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "pipeline/" + name))
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, depth)).build();
    }

    private static RenderType type(String name, RenderPipeline p, OitPipelineSet oit) {
        return RenderType.create("crazypc_holo_" + name, RenderSetup.builder(p).setOitPipelines(oit).createRenderSetup());
    }

    static void register(RegisterRenderPipelinesEvent e) {
        e.registerPipeline(BEAM_LINE);
        e.registerPipeline(EDGE_LINE);
        e.registerPipeline(FILL_LINE);
    }
}
