package de.marcel1853.crazypc.port;


/** Behälter für Items oder Flüssigkeiten mit durchnummerierten Plätzen. */
public interface ResourceHandler<T> {
    int size();

    T getResource(int index);

    long getAmountAsLong(int index);

    long getCapacityAsLong(int index, T resource);

    boolean isValid(int index, T resource);

    int insert(int index, T resource, int amount, TransactionContext tx);

    int extract(int index, T resource, int amount, TransactionContext tx);

    default int getAmountAsInt(int index) {
        return (int) Math.min(Integer.MAX_VALUE, getAmountAsLong(index));
    }

    default int getCapacityAsInt(int index, T resource) {
        return (int) Math.min(Integer.MAX_VALUE, getCapacityAsLong(index, resource));
    }

    default int insert(T resource, int amount, TransactionContext tx) {
        int n = 0;
        for (int i = 0; i < size() && n < amount; i++) n += insert(i, resource, amount - n, tx);
        return n;
    }

    default int extract(T resource, int amount, TransactionContext tx) {
        int n = 0;
        for (int i = 0; i < size() && n < amount; i++) n += extract(i, resource, amount - n, tx);
        return n;
    }
}
