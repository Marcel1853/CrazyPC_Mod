package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.core.init.ModEntities;
import de.marcel1853.crazypc.print.PrintText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Zeichnet den Text eines Ausdrucks über die Karte – in der Hand, im Rahmen und an der Wand. */
final class PrintRenderer {
    private PrintRenderer() {
    }

    private static final int MARGIN = 4, LINE = 9;

    /** Hängt sich als „Kartensymbol“ an, das statt eines Bildes die Zeilen zeichnet. */
    private static final class TextState extends MapRenderState.MapDecorationRenderState {
        private final PrintText print;

        TextState(PrintText print) {
            this.print = print;
            type = ModEntities.PRINT_TEXT;
            renderOnFrame = true;
        }
    }

    static void register(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(ModEntities.POSTER.get(), ItemFrameRenderer::new));
        bus.addListener((RegisterRenderStateModifiersEvent e) -> e.registerMapModifier((data, state) -> {
            PrintText text = PrintText.of(data);
            if (text != null) state.decorations.add(new TextState(text));
        }));
        bus.addListener((net.neoforged.neoforge.client.gui.map.RegisterMapDecorationRenderersEvent e) ->
                e.register(ModEntities.PRINT_TEXT.get(), (state, pose, out, map, sprites, frame, light, index) -> {
                    if (!(state instanceof TextState t)) return true;
                    Font font = Minecraft.getInstance().font;
                    pose.pushPose();
                    pose.translate(MARGIN, MARGIN, -0.1f);
                    pose.scale(t.print.size(), t.print.size(), 1);
                    int y = 1;
                    for (String line : t.print.lines()) {
                        if (!line.isBlank()) out.order(1).submitText(pose, 0, y, Component.literal(line).getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET, light, t.print.color(), 0, 0);
                        y += LINE;
                    }
                    pose.popPose();
                    return true;
                }));
    }
}
