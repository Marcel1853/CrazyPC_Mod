package de.marcel1853.crazypc.computer;

/** Maus- und Touch-Ereignisse: (name, erstes, x, y, px, py, spieler). x/y = Zeichenfeld, px/py = Pixel der Grafikkarte. */
public final class Pointer {
    /** Auflösung innerhalb eines Zeichenfelds beim Übertragen vom Client. */
    public static final int STEPS = 64;

    private Pointer() {
    }

    /**
     * @param cx,cy Position in Zeichenfeldern ab 0, mit Nachkommastellen; wird auf den Bildschirm begrenzt
     * @param lead  Werte vor der Position (Taste, Seite, Scrollrichtung)
     */
    public static Object[] event(String name, double cx, double cy, Terminal t, String player, Object... lead) {
        double x = clamp(cx, t.getWidth()), y = clamp(cy, t.getHeight());
        Object[] ev = new Object[lead.length + 6];
        ev[0] = name;
        System.arraycopy(lead, 0, ev, 1, lead.length);
        int i = lead.length + 1;
        ev[i] = Math.floor(x) + 1;
        ev[i + 1] = Math.floor(y) + 1;
        PixelBuffer p = t.getPixels();
        if (p != null) {
            ev[i + 2] = Math.floor(x * p.cellW()) + 1;
            ev[i + 3] = Math.floor(y * p.cellH()) + 1;
        }
        ev[i + 4] = player;
        return ev;
    }

    private static double clamp(double v, int size) {
        return Math.max(0, Math.min(size - 1e-6, v));
    }
}
