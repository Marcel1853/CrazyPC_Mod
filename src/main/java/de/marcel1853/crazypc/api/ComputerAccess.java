package de.marcel1853.crazypc.api;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Der Computer, der gerade aufruft oder angeschlossen ist. */
public interface ComputerAccess {
    /** Nummer des Computers ({@code os.getComputerID()}). */
    int id();

    /** Name, unter dem das Gerät am Computer hängt ("left", "chest_0"); bei Bibliotheken leer. */
    String attachedName();

    @Nullable Level level();

    BlockPos pos();

    /** Ereignis für {@code os.pullEvent}. Erlaubte Werte wie bei {@link LuaMethods.Method}. Von jedem Thread aus. */
    void queueEvent(String name, Object... values);
}
