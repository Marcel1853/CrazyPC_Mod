package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModEntities;
import de.marcel1853.crazypc.print.PrintText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.world.item.MapItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderItemInFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Zeichnet den Text eines Ausdrucks über die Karte – in der Hand, im Rahmen und an der Wand. */
final class PrintRenderer {
    private PrintRenderer() {
    }

    private static final int MARGIN = 4, LINE = 9;

    static void register(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(ModEntities.POSTER.get(), ItemFrameRenderer::new));
        // Im Rahmen fragt Minecraft nur nach der Kartennummer, der Text gehört aber zum Item
        NeoForge.EVENT_BUS.addListener((RenderItemInFrameEvent e) -> {
            if (e.getItemStack().has(ModComponents.PRINT_TEXT.get())) MapItem.getSavedData(e.getItemStack(), Minecraft.getInstance().level);
        });
        // Der Text hängt als „Kartensymbol“ an der Karte (PrintText.bind), statt eines Bildes werden die Zeilen gezeichnet
        bus.addListener((net.neoforged.neoforge.client.gui.map.RegisterMapDecorationRenderersEvent e) ->
                e.register(ModEntities.PRINT_TEXT.get(), (mark, pose, out, map, sprites, frame, light, index) -> {
                    PrintText print = PrintText.of(map);
                    if (print == null) return true;
                    Font font = Minecraft.getInstance().font;
                    pose.pushPose();
                    pose.translate(MARGIN, MARGIN, -0.1f);
                    pose.scale(print.size(), print.size(), 1);
                    int y = 1;
                    for (String line : print.lines()) {
                        if (!line.isBlank()) font.drawInBatch(line, 0, y, print.color(), false, pose.last().pose(), out, Font.DisplayMode.NORMAL, 0, light);
                        y += LINE;
                    }
                    pose.popPose();
                    return true;
                }));
    }
}
