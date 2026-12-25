package de.marcel1853.crazypc.port;


/** Merkt sich den Stand vor einer Übertragung, damit er sich wiederherstellen lässt. T darf nicht null sein. */
public abstract class SnapshotJournal<T> {
    protected abstract T createSnapshot();

    protected abstract void revertToSnapshot(T snapshot);

    protected void onRootCommit(T original) {
    }

    /** Vor jeder Änderung aufrufen. */
    public void updateSnapshots(TransactionContext tx) {
        ((Transaction) tx).remember(this);
    }
}
