package de.marcel1853.crazypc.port;

import org.lwjgl.glfw.GLFW;

public interface InputModifiers {
    int modifiers();

    default boolean hasShiftDown() {
        return (modifiers() & GLFW.GLFW_MOD_SHIFT) != 0;
    }

    default boolean hasControlDown() {
        return (modifiers() & (net.minecraft.client.Minecraft.ON_OSX ? GLFW.GLFW_MOD_SUPER : GLFW.GLFW_MOD_CONTROL)) != 0;
    }

    default boolean hasAltDown() {
        return (modifiers() & GLFW.GLFW_MOD_ALT) != 0;
    }
}
