package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import org.jspecify.annotations.Nullable;

import static de.marcel1853.crazypc.Lang.tr;

/** Pause im Tippmodus: Alt gibt die Figur kurz frei, ein zweites Alt tippt weiter. Die Verbindung bleibt solange bestehen. */
final class TypingPause {
    static final int KEY = InputConstants.KEY_LALT;
    private static @Nullable KeyboardScreen paused;
    /** Erst nach dem Loslassen zählt der nächste Druck. */
    private static boolean armed;

    private TypingPause() {
    }

    static void register(IEventBus bus) {
        bus.addListener((InputEvent.Key e) -> key(e.getKey(), e.getAction()));
        bus.addListener((ClientTickEvent.Post e) -> tick());
    }

    static void start(KeyboardScreen screen) {
        paused = screen;
        armed = false;
        Minecraft.getInstance().gui.setScreen(null);
    }

    static boolean is(KeyboardScreen screen) {
        return paused == screen;
    }

    static void end() {
        paused = null;
    }

    private static void key(int key, int action) {
        if (paused == null || key != KEY) return;
        if (action == InputConstants.RELEASE) armed = true;
        Minecraft mc = Minecraft.getInstance();
        if (action != InputConstants.PRESS || !armed || mc.gui.screen() != null) return;
        KeyboardScreen screen = paused;
        paused = null;
        mc.gui.hud.setOverlayMessage(Component.empty(), false);
        mc.gui.setScreen(screen);
    }

    private static void tick() {
        if (paused == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) paused = null;
        else if (ClientComputer.current() != paused.computer) {   // inzwischen einen anderen Computer geöffnet
            KeyboardScreen old = paused;
            paused = null;
            old.close();
        } else if (mc.gui.screen() == null) mc.gui.hud.setOverlayMessage(Component.literal(tr("Tippmodus pausiert · Alt: weiter tippen")), false);
    }
}
