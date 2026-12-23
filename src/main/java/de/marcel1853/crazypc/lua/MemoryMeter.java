package de.marcel1853.crazypc.lua;

import java.util.ArrayDeque;
import java.util.IdentityHashMap;

/**
 * Schätzt den belegten Speicher einer Lua-Umgebung, indem alle von _G erreichbaren
 * Tabellen und Funktionen durchlaufen werden. Läuft im Lua-Thread und ist begrenzt.
 */
public final class MemoryMeter {
    private MemoryMeter() {
    }

    public static long estimate(LuaState L, int maxNodes) {
        IdentityHashMap<Object, Boolean> seen = new IdentityHashMap<>();
        ArrayDeque<Object> todo = new ArrayDeque<>();
        todo.add(L.globals);
        long bytes = 0;
        int nodes = 0;
        while (!todo.isEmpty() && nodes < maxNodes) {
            Object o = todo.poll();
            if (seen.put(o, Boolean.TRUE) != null) continue;
            nodes++;
            if (o instanceof LuaTable t) {
                bytes += 56;
                if (t.metatable != null) todo.add(t.metatable);
                Object[] e = t.next(null);
                while (e != null && nodes < maxNodes) {
                    bytes += 40;
                    bytes += valueSize(e[0], todo);
                    bytes += valueSize(e[1], todo);
                    e = t.next(e[0]);
                    nodes++;
                }
            } else if (o instanceof Ast.Closure c) {
                bytes += 64;
                for (Ast.Cell cell : c.upvals) bytes += 16 + valueSize(cell.v, todo);
            }
        }
        return bytes;
    }

    private static long valueSize(Object v, ArrayDeque<Object> todo) {
        if (v instanceof String s) return 40 + s.length();
        if (v instanceof LuaTable || v instanceof Ast.Closure) {
            todo.add(v);
            return 8;
        }
        return 16;
    }
}
