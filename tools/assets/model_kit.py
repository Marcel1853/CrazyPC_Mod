"""Bausteine für Blockmodelle (Java-Blockmodell-JSON) im neuen Stil.

Koordinaten 0–16, Vorderseite = Norden (z = 0). Aus Sicht des Betrachters ist links = großes x.
"""
import json
import os

SIDES = ("north", "south", "east", "west", "up", "down")


def box(frm, to, tex, uv=None, only=None, glow=False):
    """Quader. tex: eine Textur für alle Seiten oder dict Seite → Textur ("*" = Rest)."""
    faces = {}
    for s in only or SIDES:
        t = tex if isinstance(tex, str) else tex.get(s, tex.get("*"))
        if t is None:
            continue
        faces[s] = {"texture": t}
        if uv:
            faces[s]["uv"] = uv
    e = {"from": list(frm), "to": list(to), "faces": faces}
    if glow:
        e["light_emission"] = 15
        e["shade"] = False
    return e


def with_face(e, side, tex, uv=(0, 0, 16, 16)):
    """Eine Seite mit eigener Textur über die ganze Fläche (oder den angegebenen UV-Bereich)."""
    e["faces"][side] = {"texture": tex, "uv": list(uv)}
    return e


def write_model(res, name, textures, elements, particle=None):
    """Schreibt assets/crazypc/models/block/<name>.json (name darf Unterordner enthalten)."""
    path = os.path.join(res, "assets/crazypc/models/block", name + ".json")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    tex = dict(textures)
    tex["particle"] = particle or next(iter(textures.values()))
    for e in elements:
        assert all(-16 <= v <= 32 for v in e["from"] + e["to"]), f"{name}: Quader außerhalb von -16 bis 32, Minecraft lädt das Modell nicht: {e['from']} {e['to']}"
        clamp_uv(e)
    elements = untangle(elements)
    with open(path, "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:block/block", "textures": tex, "elements": elements}, f, indent=2)


def auto_uv(side, f, t):
    """Texturbereich, den Minecraft ohne "uv" aus der Lage berechnet."""
    return {"north": [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]], "south": [f[0], 16 - t[1], t[0], 16 - f[1]],
            "east": [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]], "west": [f[2], 16 - t[1], t[2], 16 - f[1]],
            "up": [f[0], f[2], t[0], t[2]], "down": [f[0], 16 - t[2], t[0], 16 - f[2]]}[side]


def clamp_uv(e):
    """Ragt ein Quader über den Block hinaus (z. B. 16,02), läge der berechnete Texturbereich außerhalb der Textur –
    Minecraft kann das Modell dann nicht backen. Solche Seiten bekommen einen festen, auf 0–16 begrenzten Bereich."""
    f, t = e["from"], e["to"]
    if all(0 <= v <= 16 for v in f + t):
        return
    for side, face in e["faces"].items():
        uv = face.get("uv") or auto_uv(side, f, t)
        face["uv"] = [round(min(16, max(0, v)), 4) for v in uv]


PLANE = {"west": (0, 0, 2, 1), "east": (0, 1, 2, 1), "down": (1, 0, 0, 2), "up": (1, 1, 0, 2), "north": (2, 0, 0, 1), "south": (2, 1, 0, 1)}


def _turned(e):
    r = e.get("rotation")
    return bool(r) and any(r.get(k) for k in ("angle", "x", "y", "z"))


def untangle(elements):
    """Liegen gleich gerichtete Flächen in derselben Ebene übereinander, flackern sie im Spiel. Jede Stelle bekommt hier
    genau eine Fläche: Die kleinere (das Detail) gewinnt, die größere wird darum herum zerschnitten."""
    planes, extra = {}, []
    for i, e in enumerate(elements):
        if _turned(e):
            continue
        for side, face in e["faces"].items():
            ax, hi, a, b = PLANE[side]
            f, t = e["from"], e["to"]
            if not face.get("rotation") and t[a] > f[a] and t[b] > f[b]:
                planes.setdefault((side, round((t if hi else f)[ax], 3)), []).append((round((t[a] - f[a]) * (t[b] - f[b]), 3), -i, side))
    for group in planes.values():
        taken = []
        for _, i, side in sorted(group):
            e = elements[-i]
            ax, hi, a, b = PLANE[side]
            f, t, face = e["from"], e["to"], e["faces"][side]
            whole = (f[a], f[b], t[a], t[b])
            free = [whole]
            for q in taken:
                free = [r for p in free for r in _cut(p, q)]
            taken.append(whole)
            if free == [whole]:
                continue
            uv = face.get("uv") or auto_uv(side, f, t)
            del e["faces"][side]
            for r in free:
                lo, up = list(f), list(t)
                lo[ax] = up[ax] = (t if hi else f)[ax]
                lo[a], lo[b], up[a], up[b] = r
                piece = {k: v for k, v in e.items() if k not in ("from", "to", "faces", "name")}
                extra.append({"from": lo, "to": up, **piece, "faces": {side: {**face, "uv": _part_uv(side, uv, whole, r)}}})
    return [e for e in elements if e["faces"]] + extra


def _cut(p, q):
    """Rechteck p ohne q: bis zu vier Reste (x0, y0, x1, y1)."""
    x0, y0, x1, y1 = max(p[0], q[0]), max(p[1], q[1]), min(p[2], q[2]), min(p[3], q[3])
    if x1 - x0 < 1e-3 or y1 - y0 < 1e-3:
        return [p]
    out = [(p[0], p[1], p[2], y0), (p[0], y1, p[2], p[3]), (p[0], y0, x0, y1), (x1, y0, p[2], y1)]
    return [r for r in out if r[2] - r[0] > 1e-3 and r[3] - r[1] > 1e-3]


def _part_uv(side, uv, whole, r):
    """Der zum Teilstück gehörende Ausschnitt der Textur."""
    u0, u1 = (r[0] - whole[0]) / (whole[2] - whole[0]), (r[2] - whole[0]) / (whole[2] - whole[0])
    v0, v1 = (r[1] - whole[1]) / (whole[3] - whole[1]), (r[3] - whole[1]) / (whole[3] - whole[1])
    if side in ("north", "east"):       # Textur läuft gegen die Achse
        u0, u1 = 1 - u1, 1 - u0
    if side != "up":                    # senkrecht: oben in der Textur = große Koordinate
        v0, v1 = 1 - v1, 1 - v0
    du, dv = uv[2] - uv[0], uv[3] - uv[1]
    return [round(uv[0] + du * u0, 4), round(uv[1] + dv * v0, 4), round(uv[0] + du * u1, 4), round(uv[1] + dv * v1, 4)]


def save_tex(res, img, name):
    img.save(os.path.join(res, "assets/crazypc/textures/block", name + ".png"))
