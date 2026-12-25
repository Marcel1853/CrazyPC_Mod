package de.marcel1853.crazypc.port;


/** Unendlich viel Strom. */
public final class InfiniteEnergyHandler implements EnergyHandler {
    public static final InfiniteEnergyHandler INSTANCE = new InfiniteEnergyHandler();

    private InfiniteEnergyHandler() {
    }

    @Override
    public long getAmountAsLong() {
        return Long.MAX_VALUE;
    }

    @Override
    public long getCapacityAsLong() {
        return Long.MAX_VALUE;
    }

    @Override
    public int insert(int amount, TransactionContext tx) {
        return amount;
    }

    @Override
    public int extract(int amount, TransactionContext tx) {
        return amount;
    }
}
