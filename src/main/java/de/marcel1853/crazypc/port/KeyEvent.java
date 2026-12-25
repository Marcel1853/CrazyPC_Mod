package de.marcel1853.crazypc.port;

import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

public record KeyEvent(int key, int scancode, int modifiers) implements InputModifiers {
    /** Taste ohne Rücksicht auf die Belegung. */
    public int keycode() {
        return key;
    }

    public boolean isEscape() {
        return key == GLFW.GLFW_KEY_ESCAPE;
    }

    public boolean isCopy() {
        return Screen.isCopy(key);
    }

    public boolean isPaste() {
        return Screen.isPaste(key);
    }

    public boolean isCut() {
        return Screen.isCut(key);
    }

    public boolean isSelectAll() {
        return Screen.isSelectAll(key);
    }
}
