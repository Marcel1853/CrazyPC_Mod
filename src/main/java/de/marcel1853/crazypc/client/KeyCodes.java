package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.platform.InputConstants;

/** Tasten für die Computer (GLFW-Codes wie keys.* in Lua); 1.21.1 liefert sie schon so. */
public final class KeyCodes {
    private KeyCodes() {
    }

    /** GLFW-Code für eine Minecraft-Taste, -1 wenn unbekannt. */
    public static int toComputer(int key) {
        return key;
    }

    /** Maustaste im CC-Stil: 1 = links, 2 = rechts, 3 = Mitte. */
    public static int mouseButton(int button) {
        return switch (button) {
            case InputConstants.MOUSE_BUTTON_LEFT -> 1;
            case InputConstants.MOUSE_BUTTON_RIGHT -> 2;
            case InputConstants.MOUSE_BUTTON_MIDDLE -> 3;
            default -> button;
        };
    }
}
