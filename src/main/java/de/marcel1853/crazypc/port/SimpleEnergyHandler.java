package de.marcel1853.crazypc.port;


/** Stromspeicher mit begrenztem Tempo je Vorgang. */
public class SimpleEnergyHandler implements EnergyHandler {
    protected int energy, capacity, maxInsert, maxExtract;
    private final SnapshotJournal<Integer> journal = new SnapshotJournal<>() {
        @Override
        protected Integer createSnapshot() {
            return energy;
        }

        @Override
        protected void revertToSnapshot(Integer e) {
            energy = e;
        }

        @Override
        protected void onRootCommit(Integer before) {
            if (energy != before) onEnergyChanged(before);
        }
    };

    public SimpleEnergyHandler(int capacity, int maxInsert, int maxExtract) {
        this.capacity = capacity;
        this.maxInsert = maxInsert;
        this.maxExtract = maxExtract;
    }

    public void serialize(ValueOutput out) {
        out.putInt("energy", energy);
    }

    public void deserialize(ValueInput in) {
        energy = Math.clamp(in.getIntOr("energy", 0), 0, capacity);
    }

    public void set(int amount) {
        int before = energy;
        energy = amount;
        if (before != amount) onEnergyChanged(before);
    }

    protected void onEnergyChanged(int previous) {
    }

    @Override
    public long getAmountAsLong() {
        return energy;
    }

    @Override
    public long getCapacityAsLong() {
        return capacity;
    }

    @Override
    public int insert(int amount, TransactionContext tx) {
        return change(Math.min(Math.min(amount, maxInsert), capacity - energy), 1, tx);
    }

    @Override
    public int extract(int amount, TransactionContext tx) {
        return change(Math.min(Math.min(amount, maxExtract), energy), -1, tx);
    }

    private int change(int n, int sign, TransactionContext tx) {
        if (n <= 0) return 0;
        journal.updateSnapshots(tx);
        energy += sign * n;
        return n;
    }
}
