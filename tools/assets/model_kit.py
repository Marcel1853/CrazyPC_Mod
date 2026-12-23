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
        clamp_uv(e)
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


def save_tex(res, img, name):
    img.save(os.path.join(res, "assets/crazypc/textures/block", name + ".png"))
