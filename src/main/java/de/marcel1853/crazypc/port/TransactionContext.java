package de.marcel1853.crazypc.port;


/** Läuft gerade eine Übertragung? Änderungen darin gelten erst, wenn sie bestätigt ist. */
public interface TransactionContext {
    int depth();
}
