package de.marcel1853.crazypc.lua;

import java.util.Arrays;

/**
 * Lua-Tabelle mit Array-Teil (Index 1..n) und eigenem Hash-Teil.
 * Der Hash-Teil ist selbst implementiert, damit next() in O(1) weiterlaufen kann.
 */
public final class LuaTable {
    private static final Object[] EMPTY = new Object[0];

    private Object[] array = EMPTY;
    private int arraySize;

    private Object[] keys = EMPTY;
    private Object[] values = EMPTY;
    private int hashUsed;   // belegte Slots (inkl. Einträge mit Wert nil)
    private int hashCount;  // Einträge mit Wert != nil

    public LuaTable metatable;

    public LuaTable() {
    }

    public LuaTable(int arrayCap, int hashCap) {
        if (arrayCap > 0) array = new Object[arrayCap];
        if (hashCap > 0) {
            int cap = 4;
            while (cap < hashCap * 2) cap <<= 1;
            keys = new Object[cap];
            values = new Object[cap];
        }
    }

    /** Wandelt Schlüssel in ihre kanonische Form (Zahlen immer Double, -0.0 → 0.0). */
    static Object normKey(Object key) {
        if (key instanceof Double d) {
            if (d == 0.0) return 0.0;
            return d;
        }
        if (key instanceof Number n) return n.doubleValue();
        return key;
    }

    private static int arrayIndex(Object key) {
        if (key instanceof Double d) {
            double v = d;
            int i = (int) v;
            if (i == v && i >= 1) return i;
        }
        return -1;
    }

    public Object get(Object key) {
        if (key == null) return null;
        int ai = arrayIndex(key);
        if (ai >= 1 && ai <= arraySize) return array[ai - 1];
        if (keys.length == 0) return null;
        int slot = findSlot(normKey(key));
        return slot >= 0 ? values[slot] : null;
    }

    public Object get(int index) {
        if (index >= 1 && index <= arraySize) return array[index - 1];
        if (keys.length == 0) return null;
        int slot = findSlot((double) index);
        return slot >= 0 ? values[slot] : null;
    }

    public Object get(String key) {
        if (keys.length == 0) return null;
        int slot = findSlot(key);
        return slot >= 0 ? values[slot] : null;
    }

    public void put(String key, Object value) {
        set(key, value);
    }

    public void set(int index, Object value) {
        set((double) index, value);
    }

    public void set(Object key, Object value) {
        if (key == null) throw new LuaError("table index is nil");
        if (key instanceof Double d && d.isNaN()) throw new LuaError("table index is NaN");
        key = normKey(key);
        int ai = arrayIndex(key);
        if (ai >= 1) {
            if (ai <= arraySize) {
                array[ai - 1] = value; // nil-Löcher bleiben stehen, damit next() stabil bleibt
                return;
            }
            if (ai == arraySize + 1 && value != null) {
                if (arraySize == array.length) {
                    if (arraySize >= 64 && sparse()) {
                        spill();
                        hashSet(key, value);
                        return;
                    }
                    array = Arrays.copyOf(array, Math.max(4, arraySize * 2));
                }
                array[arraySize++] = value;
                // Eventuell aus dem Hash-Teil nachziehen
                if (hashCount > 0) {
                    removeHash(key);
                    migrate();
                }
                return;
            }
        }
        hashSet(key, value);
    }

    /** Fast leer? So sieht der Array-Teil einer Warteschlange aus, die vorn geleert und hinten gefüllt wird. */
    private boolean sparse() {
        int used = 0;
        for (int i = 0; i < arraySize; i++) if (array[i] != null && ++used > arraySize / 4) return false;
        return true;
    }

    /** Verschiebt den Array-Teil in den Hash-Teil, damit die Lücken keinen Platz mehr belegen. */
    private void spill() {
        Object[] old = array;
        int n = arraySize;
        array = EMPTY;
        arraySize = 0;
        for (int i = 0; i < n; i++) if (old[i] != null) hashSet((double) (i + 1), old[i]);
    }

    private void migrate() {
        while (hashCount > 0) {
            Double next = (double) (arraySize + 1);
            int slot = findSlot(next);
            if (slot < 0 || values[slot] == null) return;
            Object v = values[slot];
            values[slot] = null;
            hashCount--;
            if (arraySize == array.length) array = Arrays.copyOf(array, Math.max(4, arraySize * 2));
            array[arraySize++] = v;
        }
    }

    private void removeHash(Object key) {
        if (keys.length == 0) return;
        int slot = findSlot(key);
        if (slot >= 0 && values[slot] != null) {
            values[slot] = null;
            hashCount--;
        }
    }

    private int findSlot(Object key) {
        int mask = keys.length - 1;
        int i = hash(key) & mask;
        while (true) {
            Object k = keys[i];
            if (k == null) return -1;
            if (k == key || k.equals(key)) return i;
            i = (i + 1) & mask;
        }
    }

    private static int hash(Object key) {
        int h = key.hashCode();
        return h ^ (h >>> 16);
    }

    private void hashSet(Object key, Object value) {
        if (keys.length > 0) {
            int slot = findSlot(key);
            if (slot >= 0) {
                Object old = values[slot];
                values[slot] = value;
                if (old == null && value != null) hashCount++;
                else if (old != null && value == null) hashCount--;
                return;
            }
        }
        if (value == null) return;
        if ((hashUsed + 1) * 4 >= keys.length * 3) rehash();
        int mask = keys.length - 1;
        int i = hash(key) & mask;
        while (keys[i] != null) i = (i + 1) & mask;
        keys[i] = key;
        values[i] = value;
        hashUsed++;
        hashCount++;
    }

    private void rehash() {
        Object[] oldK = keys, oldV = values;
        int cap = 4;
        while (cap < (hashCount + 1) * 2) cap <<= 1;
        keys = new Object[cap];
        values = new Object[cap];
        hashUsed = 0;
        hashCount = 0;
        int mask = cap - 1;
        for (int j = 0; j < oldK.length; j++) {
            if (oldK[j] != null && oldV[j] != null) {
                int i = hash(oldK[j]) & mask;
                while (keys[i] != null) i = (i + 1) & mask;
                keys[i] = oldK[j];
                values[i] = oldV[j];
                hashUsed++;
                hashCount++;
            }
        }
    }

    /** Länge nach Lua-Regeln (eine „Grenze“). */
    public int length() {
        if (arraySize > 0) {
            if (array[arraySize - 1] != null) return arraySize;
            // Grenze per Binärsuche im Array-Teil finden
            int lo = 0, hi = arraySize; // array[lo-1] != null (oder lo == 0), array[hi-1] == null
            while (hi - lo > 1) {
                int mid = (lo + hi) >>> 1;
                if (array[mid - 1] == null) hi = mid; else lo = mid;
            }
            return lo;
        }
        if (hashCount == 0) return 0;
        int n = 0;
        while (get(n + 1) != null) n++;
        return n;
    }

    /** Schnelle Obergrenze der Eintragszahl (für Speicherbegrenzung). */
    public int approxSize() {
        return arraySize + hashCount;
    }

    /** Anzahl aller Einträge. */
    public int size() {
        int n = hashCount;
        for (int i = 0; i < arraySize; i++) if (array[i] != null) n++;
        return n;
    }

    /**
     * Liefert den nächsten Schlüssel nach key (null = Anfang) als {key, value}, oder null am Ende.
     */
    public Object[] next(Object key) {
        int i = 0;
        if (key != null) {
            key = normKey(key);
            int ai = arrayIndex(key);
            if (ai >= 1 && ai <= arraySize) {
                i = ai;
            } else {
                int slot = keys.length == 0 ? -1 : findSlot(key);
                if (slot >= 0) i = arraySize + slot + 1;
                else if (ai >= 1 && ai <= array.length) i = arraySize;   // während pairs mit table.remove gelöscht
                else throw new LuaError("invalid key to 'next'");
            }
        }
        for (; i < arraySize; i++) {
            if (array[i] != null) return new Object[]{(double) (i + 1), array[i]};
        }
        for (int j = i - arraySize; j < keys.length; j++) {
            if (keys[j] != null && values[j] != null) return new Object[]{keys[j], values[j]};
        }
        return null;
    }

    // ---- Hilfen für table.insert / table.remove ----

    public void insert(int pos, Object value) {
        int n = length();
        if (pos == n + 1) {
            set(pos, value);
            return;
        }
        if (n == arraySize && pos >= 1 && pos <= n) {
            if (arraySize == array.length) array = Arrays.copyOf(array, Math.max(4, arraySize * 2));
            System.arraycopy(array, pos - 1, array, pos, arraySize - (pos - 1));
            array[pos - 1] = value;
            arraySize++;
            migrate();
            return;
        }
        for (int i = n; i >= pos; i--) set(i + 1, get(i));
        set(pos, value);
    }

    public Object remove(int pos) {
        int n = length();
        Object v = get(pos);
        if (n == arraySize && pos >= 1 && pos <= n) {
            System.arraycopy(array, pos, array, pos - 1, arraySize - pos);
            array[--arraySize] = null;
            return v;
        }
        for (int i = pos; i < n; i++) set(i, get(i + 1));
        if (pos <= n) set(n, null);
        return v;
    }
}
