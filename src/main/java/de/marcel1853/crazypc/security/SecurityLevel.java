package de.marcel1853.crazypc.security;

/** Was ein Spieler in einem geschützten Netz darf; jede Stufe schließt die vorigen ein. */
public enum SecurityLevel {
    /** nichts */
    BLOCKED,
    /** öffentliche Sendungen (Musik und Daten auf einer Frequenz) mit dem eigenen Radio oder Computer empfangen */
    LISTEN,
    /** Bildschirme und Dateien lesen; eigene Computer lesen Geräte nur aus */
    VIEW,
    /** alles benutzen */
    USE;

    public static SecurityLevel of(int i) {
        return values()[Math.clamp(i, 0, values().length - 1)];
    }

    static SecurityLevel of(String name, SecurityLevel other) {
        for (SecurityLevel l : values()) if (l.name().equalsIgnoreCase(name)) return l;
        return other;
    }

    public boolean atLeast(SecurityLevel o) {
        return compareTo(o) >= 0;
    }
}
