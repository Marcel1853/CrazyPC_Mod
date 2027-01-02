package de.marcel1853.crazypc.client;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import de.marcel1853.crazypc.CrazyPC;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

/** Licht, das nichts verdeckt: wie dragonRays, schreibt aber keine Tiefe. Sonst fehlte im Hologramm alles hinter dem Kegel. */
final class HoloLight {
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.DRAGON_RAYS_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "pipeline/holo_light"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)).build();
    static final RenderType TYPE = RenderType.create("crazypc_holo_light",
            RenderSetup.builder(PIPELINE).setOitPipelines(RenderPipelines.OIT_DRAGON_RAYS).createRenderSetup());

    private HoloLight() {
    }

    static void register(RegisterRenderPipelinesEvent e) {
        e.registerPipeline(PIPELINE);
    }
}
