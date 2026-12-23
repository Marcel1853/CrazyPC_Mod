package de.marcel1853.crazypc.api;

/** Fehlermeldung an das Lua-Programm (mit pcall abfangbar). */
public class LuaApiException extends RuntimeException {
    public LuaApiException(String message) {
        super(message, null, false, false);
    }
}
