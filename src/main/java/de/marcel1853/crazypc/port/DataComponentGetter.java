package de.marcel1853.crazypc.port;

import net.minecraft.core.component.DataComponentType;
import org.jspecify.annotations.Nullable;

/** Etwas, aus dem man Komponenten lesen kann (Item oder Block beim Setzen). */
public interface DataComponentGetter {
    <T> @Nullable T get(DataComponentType<? extends T> type);
}
