package de.marcel1853.crazypc.port;

import net.minecraft.util.StringUtil;

public record CharacterEvent(int codepoint) {
    public String codepointAsString() {
        return Character.toString(codepoint);
    }

    public boolean isAllowedChatCharacter() {
        return codepoint > 0xFFFF || StringUtil.isAllowedChatCharacter((char) codepoint);
    }
}
