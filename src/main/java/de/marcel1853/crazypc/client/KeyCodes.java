package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.platform.InputConstants;

/**
 * Minecraft 26.3 liefert Tasten als SDL-Scancodes. Die Computer arbeiten mit den bekannten
 * GLFW-Codes (wie keys.* in Lua und in CC-Programmen) – hier wird umgerechnet.
 */
public final class KeyCodes {
    private KeyCodes() {
    }

    private static final int[] TABLE = new int[256];

    static {
        java.util.Arrays.fill(TABLE, -1);
        for (int i = 0; i < 26; i++) TABLE[InputConstants.KEY_A + i] = 65 + i;      // A–Z
        for (int i = 0; i < 9; i++) TABLE[InputConstants.KEY_1 + i] = 49 + i;       // 1–9
        TABLE[InputConstants.KEY_0] = 48;
        for (int i = 0; i < 12; i++) TABLE[InputConstants.KEY_F1 + i] = 290 + i;    // F1–F12
        for (int i = 0; i < 12; i++) TABLE[InputConstants.KEY_F13 + i] = 302 + i;   // F13–F24
        for (int i = 0; i < 9; i++) TABLE[InputConstants.KEY_NUMPAD1 + i] = 321 + i;
        TABLE[InputConstants.KEY_NUMPAD0] = 320;
        put(InputConstants.KEY_RETURN, 257);
        put(InputConstants.KEY_ESCAPE, 256);
        put(InputConstants.KEY_BACKSPACE, 259);
        put(InputConstants.KEY_TAB, 258);
        put(InputConstants.KEY_SPACE, 32);
        put(InputConstants.KEY_MINUS, 45);
        put(InputConstants.KEY_EQUALS, 61);
        put(InputConstants.KEY_LBRACKET, 91);
        put(InputConstants.KEY_RBRACKET, 93);
        put(InputConstants.KEY_BACKSLASH, 92);
        put(InputConstants.KEY_SEMICOLON, 59);
        put(InputConstants.KEY_APOSTROPHE, 39);
        put(InputConstants.KEY_GRAVE, 96);
        put(InputConstants.KEY_COMMA, 44);
        put(InputConstants.KEY_PERIOD, 46);
        put(InputConstants.KEY_SLASH, 47);
        put(100, 162); // „<>“-Taste auf deutschen Tastaturen
        put(InputConstants.KEY_CAPSLOCK, 280);
        put(InputConstants.KEY_SCROLLLOCK, 281);
        put(InputConstants.KEY_NUMLOCK, 282);
        put(InputConstants.KEY_PRINTSCREEN, 283);
        put(InputConstants.KEY_PAUSE, 284);
        put(InputConstants.KEY_INSERT, 260);
        put(InputConstants.KEY_DELETE, 261);
        put(InputConstants.KEY_RIGHT, 262);
        put(InputConstants.KEY_LEFT, 263);
        put(InputConstants.KEY_DOWN, 264);
        put(InputConstants.KEY_UP, 265);
        put(InputConstants.KEY_PAGEUP, 266);
        put(InputConstants.KEY_PAGEDOWN, 267);
        put(InputConstants.KEY_HOME, 268);
        put(InputConstants.KEY_END, 269);
        put(84, 331); // Ziffernblock /
        put(InputConstants.KEY_MULTIPLY, 332);
        put(86, 333); // Ziffernblock -
        put(InputConstants.KEY_ADD, 334);
        put(InputConstants.KEY_NUMPADENTER, 335);
        put(99, 330); // Ziffernblock ,
        put(InputConstants.KEY_NUMPADEQUALS, 336);
        put(InputConstants.KEY_LSHIFT, 340);
        put(InputConstants.KEY_LCONTROL, 341);
        put(InputConstants.KEY_LALT, 342);
        put(InputConstants.KEY_LWIN, 343);
        put(InputConstants.KEY_RSHIFT, 344);
        put(InputConstants.KEY_RCONTROL, 345);
        put(InputConstants.KEY_RALT, 346);
        put(InputConstants.KEY_RWIN, 347);
    }

    private static void put(int sdl, int glfw) {
        TABLE[sdl] = glfw;
    }

    /** GLFW-Code für eine Minecraft-Taste, -1 wenn unbekannt. */
    public static int toComputer(int key) {
        return key >= 0 && key < TABLE.length ? TABLE[key] : -1;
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
