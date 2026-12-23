package de.marcel1853.crazypc.blueprint;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ein ganzer Blueprint: Bausteine und Verbindungen; speichert sich als einfaches Textformat (.bp).
 * <pre>
 * crazypc-blueprint 1
 * node 3 ac_print 120 40
 * value 3 in.text Hallo
 * link 1 then 3 in 96,40 96,120   (Knickpunkte sind freiwillig)
 * </pre>
 */
public final class Graph {
    /** Verbindung; bends = Knickpunkte {x, y} vom Ausgang zum Eingang, nur für die Darstellung. */
    public record Link(int fromNode, String fromPin, int toNode, String toPin, List<int[]> bends) {
        public Link(int fromNode, String fromPin, int toNode, String toPin) {
            this(fromNode, fromPin, toNode, toPin, new ArrayList<>());
        }
    }

    private final Map<Integer, Node> nodes = new LinkedHashMap<>();
    public final List<Link> links = new ArrayList<>();
    private int nextId = 1;

    public Collection<Node> nodes() {
        return nodes.values();
    }

    public Node node(int id) {
        return nodes.get(id);
    }

    public Node add(NodeDef def, int x, int y) {
        Node n = new Node(nextId++, def, x, y);
        nodes.put(n.id, n);
        return n;
    }

    public void remove(Node n) {
        nodes.remove(n.id);
        links.removeIf(l -> l.fromNode() == n.id || l.toNode() == n.id);
    }

    /** Verbindet zwei Anschlüsse; ersetzt eine bestehende Verbindung, wo nur eine erlaubt ist. */
    public boolean connect(Node from, String fromPin, Node to, String toPin) {
        if (from == to) return false;
        NodeDef.Pin out = from.def.output(from, fromPin), in = to.def.input(to, toPin);
        if (out == null || in == null || out.type().isExec() != in.type().isExec()) return false;
        if (out.type().isExec()) links.removeIf(l -> l.fromNode() == from.id && l.fromPin().equals(fromPin));
        else links.removeIf(l -> l.toNode() == to.id && l.toPin().equals(toPin));
        links.add(new Link(from.id, fromPin, to.id, toPin));
        return true;
    }

    /** Die eine Verbindung, die in einen Werteingang führt (oder null). */
    public Link linkInto(Node n, String pin) {
        for (Link l : links) if (l.toNode() == n.id && l.toPin().equals(pin)) return l;
        return null;
    }

    /** Alle Verbindungen in einen Anschluss (Ablauf-Eingänge können mehrere haben). */
    public List<Link> linksInto(Node n, String pin) {
        List<Link> out = new ArrayList<>();
        for (Link l : links) if (l.toNode() == n.id && l.toPin().equals(pin)) out.add(l);
        return out;
    }

    /** Ziel eines Ablauf-Ausgangs (oder null). */
    public Node next(Node n, String pin) {
        for (Link l : links) if (l.fromNode() == n.id && l.fromPin().equals(pin)) return nodes.get(l.toNode());
        return null;
    }

    public boolean hasLinkFrom(Node n, String pin) {
        for (Link l : links) if (l.fromNode() == n.id && l.fromPin().equals(pin)) return true;
        return false;
    }

    /** Entfernt Verbindungen, deren Anschlüsse nicht mehr existieren (z. B. nach Änderung der Parameter). */
    public void cleanLinks() {
        links.removeIf(l -> {
            Node a = nodes.get(l.fromNode()), b = nodes.get(l.toNode());
            return a == null || b == null || a.def.output(a, l.fromPin()) == null || b.def.input(b, l.toPin()) == null;
        });
    }

    // ==================================================================
    // Speichern / Laden
    // ==================================================================

    public String save() {
        StringBuilder sb = new StringBuilder("crazypc-blueprint 1\n");
        for (Node n : nodes.values()) {
            sb.append("node ").append(n.id).append(' ').append(n.def.id).append(' ').append(n.x).append(' ').append(n.y).append('\n');
            for (Map.Entry<String, String> e : n.values.entrySet()) {
                sb.append("value ").append(n.id).append(' ').append(e.getKey()).append(' ').append(escape(e.getValue())).append('\n');
            }
        }
        for (Link l : links) {
            sb.append("link ").append(l.fromNode()).append(' ').append(l.fromPin()).append(' ')
                    .append(l.toNode()).append(' ').append(l.toPin());
            for (int[] p : l.bends()) sb.append(' ').append(p[0]).append(',').append(p[1]);
            sb.append('\n');
        }
        return sb.toString();
    }

    /** Lädt einen Blueprint; unbekannte Bausteine werden als Platzhalter behalten. */
    public static Graph load(String text, NodeLibrary lib) {
        Graph g = new Graph();
        for (String line : text.split("\n")) {
            String[] p = line.split(" ", 5);
            try {
                switch (p[0]) {
                    case "node" -> {
                        int id = Integer.parseInt(p[1]);
                        Node n = new Node(id, lib.getOrMissing(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4].trim()));
                        g.nodes.put(id, n);
                        g.nextId = Math.max(g.nextId, id + 1);
                    }
                    case "value" -> {
                        String[] v = line.split(" ", 4);
                        Node n = g.nodes.get(Integer.parseInt(v[1]));
                        if (n != null) n.values.put(v[2], v.length > 3 ? unescape(v[3]) : "");
                    }
                    case "link" -> {
                        String[] rest = p[4].trim().split(" ");
                        Link l = new Link(Integer.parseInt(p[1]), p[2], Integer.parseInt(p[3]), rest[0]);
                        g.links.add(l);
                        for (int i = 1; i < rest.length; i++) {
                            String[] xy = rest[i].split(",");
                            l.bends().add(new int[]{Integer.parseInt(xy[0]), Integer.parseInt(xy[1])});
                        }
                    }
                    default -> {
                    }
                }
            } catch (RuntimeException ignored) {
                // kaputte Zeile überspringen
            }
        }
        return g;
    }

    static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "");
    }

    static String unescape(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char d = s.charAt(++i);
                sb.append(d == 'n' ? '\n' : d);
            } else sb.append(c);
        }
        return sb.toString();
    }
}
