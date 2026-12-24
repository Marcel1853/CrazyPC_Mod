package de.marcel1853.crazypc.netdev;

/** Die vier Netzwerkgeräte. Jedes gibt es als Block; dasselbe Item passt auch als Einschub ins Server-Rack. */
public enum NetDeviceKind {
    SWITCH("network_switch", "switch", 5), ROUTER("network_router", "router", 10),
    BRIDGE("network_bridge", "bridge", 0), STORAGE("network_storage", "nas", 5);

    /** Blockname und Peripherie-Typ. */
    public final String type;
    /** Anfang des Netzwerknamens, z. B. "switch_0"; beim Netzwerkspeicher zugleich der Ordner ("/nas_0"). */
    public final String prefix;

    /** Grundverbrauch in FE/t; 0 = läuft ohne Strom. Beim Netzwerkspeicher kommen die Festplatten dazu ({@link NetDevice#usage}). */
    public final int usage;

    NetDeviceKind(String type, String prefix, int usage) {
        this.type = type;
        this.prefix = prefix;
        this.usage = usage;
    }
}
