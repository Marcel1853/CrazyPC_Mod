package de.marcel1853.crazypc.netdev;

/** Die vier Netzwerkgeräte. Jedes gibt es als Block; dasselbe Item passt auch als Einschub ins Server-Rack. */
public enum NetDeviceKind {
    SWITCH("network_switch", "switch"), ROUTER("network_router", "router"),
    BRIDGE("network_bridge", "bridge"), STORAGE("network_storage", "nas");

    /** Blockname und Peripherie-Typ. */
    public final String type;
    /** Anfang des Netzwerknamens, z. B. "switch_0"; beim Netzwerkspeicher zugleich der Ordner ("/nas_0"). */
    public final String prefix;

    NetDeviceKind(String type, String prefix) {
        this.type = type;
        this.prefix = prefix;
    }
}
