package de.marcel1853.crazypc.port;

import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

public record MouseButtonEvent(double x, double y, int button, int modifiers) implements InputModifiers {
    /** 1.21.1 meldet beim Klicken keine Umschalttasten, sie werden hier abgefragt. */
    public static MouseButtonEvent now(double x, double y, int button) {
        return new MouseButtonEvent(x, y, button, (Screen.hasShiftDown() ? GLFW.GLFW_MOD_SHIFT : 0) | (Screen.hasAltDown() ? GLFW.GLFW_MOD_ALT : 0)
                | (Screen.hasControlDown() ? net.minecraft.client.Minecraft.ON_OSX ? GLFW.GLFW_MOD_SUPER : GLFW.GLFW_MOD_CONTROL : 0));
    }
}
