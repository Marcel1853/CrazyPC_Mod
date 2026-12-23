"""Dritte Entwurfsrunde Leitungen: dünn und ruhig wie v4, aber vierkantig mit klaren Ecken (v4 war Marcel zu rund).

Aufruf: python3 design_conduit_v5.py <vorschau.png> <ordner für .bbmodel> [<bild von heute>]
  a  Kantig   Vierkant in der Leitungsfarbe, scharfe Ecken
  b  Schräge  wie a, Ecken einmal schräg geschnitten (45°)
  c  Hülsen   wie a, feine helle Hülse an jeder Blockkante
"""
import design_conduit_v4 as v4
from design_conduit_v4 import add, axis_vec, cross, dot, unit

CUT = 1.8                                     # Länge der Schräge ab dem Platz


def tube(out, path, w, color, caps=True):
    """Vierkantrohr: je Abschnitt vier ebene Flächen, an Knicken auf Gehrung geschnitten."""
    color = color(1) if callable(color) else color                              # Farbstreifen gibt es hier nicht
    last = len(path) - 2
    for i, ((p, tp), (q, tq)) in enumerate(zip(path, path[1:])):
        s = unit(add(q, p, -1))
        flat = min(range(3), key=lambda k: abs(s[k]))
        u = tuple(1.0 if k == flat else 0.0 for k in range(3))
        v = cross(s, u)
        ends = []
        for point, t in ((p, tp), (q, tq)):
            ring = []
            for a, b in ((1, 1), (-1, 1), (-1, -1), (1, -1)):
                o = add(tuple(x * a * w for x in u), v, b * w)
                ring.append(add(add(point, o), s, -dot(o, t) / dot(s, t)))
            ends.append(ring)
        for k, n in enumerate((v, tuple(-x for x in u), tuple(-x for x in v), u)):
            j = (k + 1) % 4
            out.append(([ends[0][k], ends[0][j], ends[1][j], ends[1][k]], [n] * 4, color))
        if i == 0:
            out.append((ends[0], [tuple(-x for x in s)] * 4, color))
        if i == last:
            out.append((ends[1], [s] * 4, color))


def bend(p, d1, d2, style):
    e1, e2 = axis_vec(d1), axis_vec(d2)
    back = tuple(-x for x in e1)
    diag = unit(add(e2, e1, -1))
    if style == "b":
        middle = [(add(p, e1, CUT), unit(add(back, diag))), (add(p, e2, CUT), unit(add(diag, e2)))]
    else:
        middle = [(p, diag)]
    return [(add(p, e1, 3), back), *middle, (add(p, e2, 3), e2)]


v4.tube, v4.bend, v4.VERSION, v4.PLATE = tube, bend, "v5", 1.95
v4.NAMES = {"a": "A  Kantig: Vierkant, scharfe Ecken", "b": "B  Schräge: Vierkant, Ecken schräg geschnitten",
            "c": "C  Hülsen: Vierkant, scharfe Ecken, feine helle Hülsen"}
if __name__ == "__main__":
    v4.main()
