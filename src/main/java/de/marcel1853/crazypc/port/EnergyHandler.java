package de.marcel1853.crazypc.port;


public interface EnergyHandler {
    long getAmountAsLong();

    long getCapacityAsLong();

    default int getAmountAsInt() {
        return (int) Math.min(Integer.MAX_VALUE, getAmountAsLong());
    }

    default int getCapacityAsInt() {
        return (int) Math.min(Integer.MAX_VALUE, getCapacityAsLong());
    }

    int insert(int amount, TransactionContext tx);

    int extract(int amount, TransactionContext tx);
}
