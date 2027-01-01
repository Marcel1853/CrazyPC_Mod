"""Entwurf der Rüstung: Quader und Texturatlas als JSON, Blockbench setzt daraus das Modell zusammen.
Aufruf: python3 entwurf_ruestung.py <ziel.json>. Maße in Figur-Einheiten, vorn ist Norden, die rechte Körperseite liegt bei +x."""
import base64
import io
import json
import sys

from pixel import *

P, SIZE = 4, 512                                     # Pixel je Einheit, Kantenlänge des Atlas
PLATE = GRAPHITE[2:] + [ALU[1], ALU[2]]              # helle Platten
DARK = GRAPHITE[:5] + [GRAPHITE[5]]                  # Unteranzug und tiefe Teile
parts = []


def add(group, name, a, b, mat="plate", deco=None, mirror=False, **kw):
    """Quader von a nach b; deco = {Seite: Verzierung}; mirror legt ihn auch auf die linke Körperseite."""
    parts.append(dict(group=group, name=name, a=list(a), b=list(b), mat=mat, deco=deco or {}, **kw))
    if mirror:
        swap = {"east": "west", "west": "east"}
        kw = dict(kw)
        if "rot" in kw:
            kw["rot"] = [kw["rot"][0], -kw["rot"][1], -kw["rot"][2]]
            kw["pivot"] = [-kw["pivot"][0], *kw["pivot"][1:]]
        parts.append(dict(group=group.replace("rechts", "links"), name=name, a=[-b[0], a[1], a[2]], b=[-a[0], b[1], b[2]], mat=mat,
                          deco={swap.get(k, k): v for k, v in (deco or {}).items()}, **kw))


def schale(g):
    """Was beide Helme gemeinsam haben."""
    add(g, "oben", (-4.8, 32, -4.7), (4.8, 33, 4.8), deco={"up": "vents"})
    for s in (1, -1):
        x = sorted((4.1 * s, 5 * s))
        add(g, "seite", (x[0], 24.3, -4.4), (x[1], 32.2, 4.6), deco={"east" if s > 0 else "west": "panel"})
        x = sorted((5 * s, 5.9 * s))
        add(g, "ohr", (x[0], 26.6, -1.4), (x[1], 30.4, 2.4), "dark", {"east" if s > 0 else "west": "ring"})
    add(g, "hinten", (-4.7, 24.1, 4.1), (4.7, 32.1, 5.1), deco={"south": "panel"})
    add(g, "kamm", (-1.1, 32.9, -4.3), (1.1, 33.8, 4.3), "dark", {"up": "line_v", "north": "glow"})
    add(g, "antennenfuss", (5, 28.4, 2.7), (5.9, 30.4, 3.8), "dark")      # hinter dem Ohr, dort klappt nichts vorbei
    add(g, "antenne", (5.2, 30.4, 3), (5.7, 35, 3.5), "alu")
    add(g, "antennenlicht", (5.1, 35, 2.9), (5.8, 35.7, 3.6), "glow")


def helm():
    g = "helm"
    schale(g)
    for s in (1, -1):
        x = sorted((2.5 * s, 5.1 * s))
        add(g, "wange", (x[0], 24, -5.1), (x[1], 26.4, -2.5), deco={"north": "slots"})
    add(g, "stirn", (-4.7, 30, -5), (4.7, 32.3, -4.1), deco={"north": "accent"})
    add(g, "kinn", (-2.5, 23.8, -5.4), (2.5, 26.4, -4.1), "dark", {"north": "slots"})
    v = "visier"                                      # klappt um die Ohren nach oben
    add(v, "glas", (-4.8, 26.3, -5.7), (4.8, 30.1, -4.9), "glass", {"north": "hud"})
    for s in (1, -1):
        x = sorted((4.8 * s, 5.5 * s))
        add(v, "buegel", (x[0], 27.2, -5.6), (x[1], 29.4, -1.2), "glass")


def helm_bildschirm():
    """Zweiter Helm: Die ganze Front ist ein Bildschirm und klappt um die Ohren nach oben."""
    schale("helm2")
    v = "front2"
    add(v, "rahmen", (-5, 23.9, -5.7), (5, 32.2, -4.7), deco={"north": "seam"})
    add(v, "bild", (-4.5, 24.5, -5.95), (4.5, 31.5, -5.7), "dark", {"north": "gesicht_normal"})
    for s in (1, -1):
        x = sorted((5 * s, 5.7 * s))
        add(v, "buegel", (x[0], 27.4, -5.6), (x[1], 29.6, -1.2), "alu")
    for i, n in enumerate(("froh", "boese", "herz", "text")):               # weitere Gesichter nur zum Zeigen
        x, y = 7.5 + (i % 2) * 10.5, 26 - (i // 2) * 9
        add("gesichter2", "rahmen_" + n, (x, y - .6, -5.7), (x + 10, y + 7.6, -4.7), deco={"north": "seam"})
        add("gesichter2", n, (x + .5, y, -5.95), (x + 9.5, y + 7, -5.7), "dark", {"north": "gesicht_" + n})


# Gesichter: 18 × 14 Punkte, je 2 × 2 Pixel. Beispiele, im Spiel macht man sie selbst
GESICHTER = {
    "normal": (None, ["", "", "", "...##........##...", "..####......####..", "..####......####..", "..####......####..", "...##........##...", "", "",
                      "......#....#......", ".......####......."]),
    "froh": (GREEN[3], ["", "", "", "...##........##...", "..#..#......#..#..", ".#....#....#....#.", "", "", "...############...", "....##########....",
                        ".....########.....", ".......####......."]),
    "boese": ((255, 72, 88), ["", "", ".##............##.", "..###........###..", "...###......###...", "...###......###...", "....##......##....", "", "",
                              ".....########.....", "....#.#.##.#.#....", "...##.......##...."]),
    "herz": ((255, 104, 176), ["", "", ".##.##.....##.##..", "#######...#######.", "#######...#######.", ".#####.....#####..", "..###.......###...",
                               "...#.........#....", "", "......#....#......", ".......####......."]),
    "text": (None, ["", "", "", "..#..#..###..#....", "..#..#...#...#....", "..####...#...#....", "..#..#...#...#....", "..#..#...#........",
                    "..#..#..###..#....", "", "..##############.."]),
}


def gesicht(img, w, h, name):
    farbe, zeilen = GESICHTER[name]
    for y in range(h):
        for x in range(w):
            px(img, x, y, mix(GLASS[1], mix(BLUE[0], VIOLET[0], x / w), 0.25 + 0.45 * y / h) if y % 2 else GLASS[1])
    for y, z in enumerate(zeilen):
        for x, c in enumerate(z):
            if c == "#":
                f = farbe or grad(x / 17)
                rect(img, x * 2, y * 2, x * 2 + 1, y * 2 + 1, mix(f, (255, 255, 255), 0.25))


def brust():
    g = "brustplatte"
    add(g, "unteranzug", (-4.32, 12.1, -2.32), (4.32, 23.95, 2.32), "suit")
    add(g, "brust", (-4.6, 17.6, -3.3), (4.6, 23.8, -2.2), deco={"north": "panel"})
    add(g, "brustmuskel", (1.7, 18.8, -4), (4.4, 23.2, -3.3), deco={"north": "chest"}, mirror=True)
    add(g, "kern_rahmen", (-1.6, 19.3, -4.1), (1.6, 22.7, -3.3), "alu", {"north": "core"})
    for i, (y0, y1, w) in enumerate(((15.7, 17.4, 4), (14, 15.5, 3.8), (12.9, 13.8, 3.6))):
        add(g, f"bauch{i}", (-w, y0, -2.9), (w, y1, -2.2), deco={"north": "seam"})
    add(g, "ruecken", (-4.6, 14, 2.2), (4.6, 23.8, 3.2), deco={"south": "panel"})
    add(g, "akku", (-2.6, 15, 3.2), (2.6, 23.2, 5.8), "dark", {"south": "battery", "up": "vents"})
    for s in (1, -1):                                 # eingeklappte Elytra links und rechts am Akku
        x = sorted((2.7 * s, 4.5 * s))
        add(g, "fluegel", (x[0], 12.4, 3.3), (x[1], 23.4, 4.9), deco={"south": "wing", "east" if s > 0 else "west": "line_v"},
            rot=[0, 0, 5 * s], pivot=[3.6 * s, 23, 4])
        x = sorted((0.6 * s, 2.2 * s))
        add(g, "duese", (x[0], 13.7, 3.6), (x[1], 15, 5.4), "alu", {"down": "glow"})
    # Ausgeklappte Flügel, nur beim Gleiten zu sehen: drei Lamellen je Seite, unten kürzer
    for i, (y0, y1, x1, w) in enumerate(((20.6, 23.6, 22, 12), (17.4, 20.4, 18.5, 2), (14.4, 17.2, 14, -8))):
        add("schwinge_rechts", f"lamelle{i}", (2.6, y0, 3.7 + i * 0.25), (x1, y1, 4.5 + i * 0.25), deco={"south": "blade", "north": "blade", "up": "line_h" if i == 0 else None},
            rot=[0, 0, w], pivot=[3.6, 23, 4], mirror=True)
    a = "arm_rechts"
    add(a, "aermel", (3.68, 12.3, -2.32), (8.32, 24.32, 2.32), "suit", mirror=True)
    add(a, "schulter", (4.3, 21, -2.9), (9, 24.7, 2.9), deco={"east": "panel", "north": "seam", "south": "seam"}, mirror=True)
    add(a, "schulterkappe", (5, 24.7, -2.2), (8.6, 25.5, 2.2), deco={"up": "line_v"}, mirror=True)
    add(a, "schulterlicht", (9, 22.1, -1.9), (9.3, 22.7, 1.9), "glow", mirror=True)
    add(a, "oberarm", (7.9, 18, -1.8), (8.8, 20.6, 1.8), "dark", {"east": "slots"}, mirror=True)
    add(a, "stulpe", (3.7, 12.6, -2.7), (8.7, 17.2, 2.7), deco={"north": "seam", "south": "seam"}, mirror=True)
    add(a, "stulpenring", (3.6, 16.6, -2.9), (8.9, 17.5, 2.9), "alu", mirror=True)
    add("arm_links", "anzeige", (-9.3, 13.2, -2), (-8.7, 16.2, 2), "dark", {"west": "screen"})
    add("arm_rechts", "steckplatz", (8.7, 13.2, -2), (9.3, 16.2, 2), "dark", {"east": "slots"})


def hose():
    g = "hose"
    add(g, "guertel", (-4.6, 11.2, -2.7), (4.6, 12.8, 2.7), "dark", {"north": "seam", "south": "seam"})
    add(g, "schnalle", (-1.3, 10.9, -3.3), (1.3, 13, -2.7), "alu", {"north": "buckle"})
    add(g, "modultasche", (4.6, 9.3, -1.6), (5.6, 11.8, 1.6), "dark", {"east": "slots"}, mirror=True)
    b = "bein_rechts"
    add(b, "hosenbein", (0.02, 4.6, -2.32), (4.32, 11.4, 2.32), "suit", mirror=True)
    add(b, "oberschenkel", (0.4, 7.2, -2.9), (4.4, 10.8, -2.1), deco={"north": "chest"}, mirror=True)
    add(b, "beinschiene", (4.1, 6.4, -2.4), (4.8, 9.2, 2.4), deco={"east": "accent"}, mirror=True)
    add(b, "bein_hinten", (0.5, 6.6, 2.1), (4.1, 10.6, 2.8), deco={"south": "seam"}, mirror=True)
    add(b, "knie", (0.7, 4.8, -3.3), (3.9, 7, -2.1), "alu", {"north": "knee"}, mirror=True)


def stiefel():
    b = "stiefel_rechts"
    add(b, "schaft", (0.04, 1.7, -2.5), (4.4, 5, 2.5), deco={"east": "panel", "north": "seam"}, mirror=True)
    add(b, "schaftring", (0.03, 4.6, -2.7), (4.6, 5.3, 2.7), "alu", mirror=True)
    add(b, "fuss", (0.05, 0.5, -3.5), (4.6, 2, 2.8), deco={"north": "seam"}, mirror=True)
    add(b, "sohle", (0.02, -0.3, -3.8), (4.7, 0.5, 3), "dark", {k: "line_h" for k in ("north", "east", "south")}, mirror=True)
    add(b, "kappe", (0.7, 0.6, -4.1), (3.9, 1.8, -3.5), "alu", mirror=True)
    add(b, "daempfer", (1.1, 1.8, 2.5), (3.5, 4.4, 3.5), "dark", {"south": "accent"}, mirror=True)


def grad(t):
    return mix(BLUE[3], VIOLET[3], t)


def line(img, x0, y0, x1, y1):
    n = max(x1 - x0, y1 - y0, 1)
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px(img, x, y, grad((x - x0 + y - y0) / n if n else 0))


def face(mat, deco, w, h, seed):
    img = new(max(w, h))
    X, Y = w - 1, h - 1
    if deco and deco.startswith("gesicht_"):
        gesicht(img, w, h, deco[8:])
        return img
    if mat == "glow":
        line(img, 0, 0, X, Y)
        return img
    if mat == "glass":
        for y in range(h):
            for x in range(w):
                t = x / max(1, X)
                px(img, x, y, mix(mix(BLUE[1], VIOLET[1], t), BLUE[4], 0.35 if (x + y) % 23 < 3 else 0.12 * (1 - y / h)), 165)
        for x in range(w):
            px(img, x, 0, grad(x / max(1, X)), 235)
            px(img, x, Y, GRAPHITE[4], 235)
        if deco == "hud":                             # kleine Anzeigen im Glas
            for i in range(5):
                rect(img, 3, 4 + i * 2, 3 + (6, 4, 7, 3, 5)[i], 4 + i * 2, BLUE[4])
            rect(img, X - 9, 4, X - 3, 4, VIOLET[4])
            rect(img, X - 9, 6, X - 5, 6, VIOLET[4])
        return img
    ramp = {"plate": PLATE, "dark": DARK, "alu": ALU, "suit": DARK}[mat]
    material(img, 0, 0, X, Y, ramp, base=2 if mat != "suit" else 1, seed=seed)
    if mat == "suit":                                 # Gewebe
        for y in range(h):
            for x in range(w):
                if (x + y) % 4 == 0 or (x - y) % 4 == 0:
                    px(img, x, y, ramp[2])
        return img
    bevel(img, 0, 0, X, Y, ramp, hi=4, lo=0)
    cx, cy = w // 2, h // 2
    if deco == "panel" and w > 12 and h > 12:
        rect(img, 3, 3, X - 3, 3, ramp[0]); rect(img, 3, Y - 3, X - 3, Y - 3, ramp[4])
        rect(img, 3, 3, 3, Y - 3, ramp[0]); rect(img, X - 3, 3, X - 3, Y - 3, ramp[4])
        for x, y in ((1, 1), (X - 1, 1), (1, Y - 1), (X - 1, Y - 1)):
            px(img, x, y, ALU[4])
        line(img, 6, Y - 6, X - 6, Y - 6)
    elif deco in ("vents", "slots"):
        for y in range(3, Y - 1, 3):
            rect(img, 3, y, X - 3, y, GRAPHITE[0]); rect(img, 3, y + 1, X - 3, y + 1, ramp[4])
    elif deco == "seam":
        rect(img, 1, cy, X - 1, cy, ramp[0]); rect(img, 1, cy + 1, X - 1, cy + 1, ramp[3])
    elif deco == "accent":
        line(img, 3, cy, X - 3, cy)
    elif deco == "line_v":
        line(img, max(0, cx - 1), 2, cx, Y - 2)
    elif deco == "line_h":
        line(img, 0, cy, X, cy)
    elif deco == "glow":
        line(img, 1, 1, X - 1, Y - 1)
    elif deco == "chest":
        for i in range(3):
            rect(img, 2, 4 + i * 4, X - 2, 4 + i * 4, ramp[1])
        line(img, 2, Y - 2, X - 2, Y - 2)
    elif deco == "ring":
        for y in range(h):
            for x in range(w):
                d = ((x + .5 - w / 2) ** 2 + (y + .5 - h / 2) ** 2) ** .5
                if 4.2 < d < 6: px(img, x, y, grad(y / h))
                elif d < 3: px(img, x, y, ALU[3])
    elif deco == "core":                              # leuchtender Kern
        for y in range(h):
            for x in range(w):
                d = ((x + .5 - w / 2) ** 2 + (y + .5 - h / 2) ** 2) ** .5
                if d < 2: px(img, x, y, BLUE[5])
                elif d < 3.4: px(img, x, y, BLUE[4])
                elif d < 4.6: px(img, x, y, grad(y / h))
                elif d < 5.6: px(img, x, y, GRAPHITE[0])
    elif deco == "battery":
        rect(img, 2, 2, X - 2, Y - 2, GRAPHITE[0])
        n = (h - 5) // 4
        for i in range(n):
            y = 3 + i * 4
            c = grad(i / max(1, n - 1)) if i else GRAPHITE[3]    # oberstes Feld leer: 80 %
            rect(img, 4, y, X - 4, y + 2, c)
    elif deco == "wing":
        for y in range(3, Y, 5):
            rect(img, 1, y, X - 1, y, ramp[0])
        line(img, X // 2, 4, X // 2, Y - 4)
    elif deco == "blade":
        for x in range(6, X, 9):
            rect(img, x, 1, x, Y - 1, ramp[0])
        line(img, 3, Y - 2, X - 3, Y - 2)
    elif deco == "screen":
        rect(img, 1, 1, X - 1, Y - 1, GLASS[2])
        for i, n in enumerate((9, 6, 11)):
            rect(img, 3, 3 + i * 3, 3 + min(n, X - 6), 3 + i * 3, (BLUE[3], GREEN[3], VIOLET[3])[i])
    elif deco == "buckle":
        rect(img, 2, 2, X - 2, Y - 2, GRAPHITE[1]); line(img, 3, 3, X - 3, Y - 3)
    elif deco == "knee":
        rect(img, 3, 2, X - 3, 2, ALU[5]); line(img, 4, cy, X - 4, cy)
    return img


def build():
    """Alle Teile mit Platz im Atlas; liefert den Atlas."""
    helm(), helm_bildschirm(), brust(), hose(), stiefel()
    faces, atlas = [], new(SIZE)
    for n, p in enumerate(parts):
        dx, dy, dz = (p["b"][i] - p["a"][i] for i in range(3))
        p["uv"] = {}
        for side, (w, h) in {"north": (dx, dy), "south": (dx, dy), "east": (dz, dy), "west": (dz, dy), "up": (dx, dz), "down": (dx, dz)}.items():
            w, h = max(1, round(w * P)), max(1, round(h * P))
            faces.append((h, w, n, side))
    x = y = row = 0
    cache = {}
    for h, w, n, side in sorted(faces, reverse=True):
        p = parts[n]
        key = (p["mat"], p["deco"].get(side), w, h)
        if key not in cache:                          # gleiche Flächen teilen sich ein Stück Atlas
            if x + w > SIZE:
                x, y, row = 0, y + row + 1, 0
            assert y + h <= SIZE, "Atlas voll"
            atlas.paste(face(*key, seed=len(cache)).crop((0, 0, w, h)), (x, y))
            cache[key] = [x, y, x + w, y + h]
            x, row = x + w + 1, max(row, h)
        p["uv"][side] = cache[key]
    print(len(parts), "Quader,", len(cache), "Flächen, Atlas bis Zeile", y + row)
    return atlas


def main(out):
    atlas = build()
    buf = io.BytesIO()
    atlas.save(buf, "PNG")
    json.dump({"size": SIZE, "parts": parts, "atlas": "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()}, open(out, "w"))


if __name__ == "__main__":
    main(sys.argv[1])
