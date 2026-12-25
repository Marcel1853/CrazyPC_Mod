"""Prüft die übersetzten Dateien ohne Spiel: Gibt es alle Elternmodelle, Texturen und Modelle, hat jeder Gegenstand eines?
Aufruf: python3 tools/port/pruefen.py ORDNER QUELLE MINECRAFT_JAR"""
import json, os, sys, zipfile

OUT, SRC, JAR = sys.argv[1:4]
MC = zipfile.ZipFile(JAR)
NAMES, bad = set(MC.namelist()), set()
OWN = ["src/port/resources", OUT]


def find(rid, folder, ext):
    ns, p = rid.split(":", 1) if ":" in rid else ("minecraft", rid)
    rel = f"assets/{ns}/{folder}/{p}.{ext}"
    return next((f"{o}/{rel}" for o in OWN if os.path.exists(f"{o}/{rel}")), rel if rel in NAMES else None)


def read(path):
    return json.load(open(path, encoding="utf-8")) if os.path.exists(path) else json.loads(MC.read(path))


def check(rid, who):
    """Modell mit allen Eltern: Texturen auflösen."""
    tex, faces, j = {}, set(), None
    while rid and not rid.startswith(("builtin/", "minecraft:builtin/")):
        path = find(rid, "models", "json")
        if not path:
            bad.add(f"{who}: Modell {rid} fehlt")
            return
        j = read(path)
        tex = {**j.get("textures", {}), **tex}
        if not faces:
            faces = {f["texture"] for e in j.get("elements", []) for f in e["faces"].values()}
        rid = j.get("parent")
    for t in faces | set(tex.values()):
        n = 0
        while t and t[0] == "#" and n < 9:
            t, n = tex.get(t[1:]), n + 1
        if not t or t[0] == "#":
            bad.add(f"{who}: Texturname ohne Bild")
        elif not find(t, "textures", "png"):
            bad.add(f"{who}: Textur {t} fehlt")


def models(o):
    if isinstance(o, dict):
        for k, v in o.items():
            if k == "model" and isinstance(v, str):
                yield v
            else:
                yield from models(v)
    elif isinstance(o, list):
        for v in o:
            yield from models(v)


n = 0
A = f"{OUT}/assets/crazypc"
for base, _, files in os.walk(A + "/models"):
    for f in files:
        rid = os.path.relpath(os.path.join(base, f), A + "/models")[:-5]
        if "loader" not in read(os.path.join(base, f)) and rid != "item/conduit":   # reine Vorlage der Kabel
            check("crazypc:" + rid, rid)
            n += 1
for f in os.listdir(A + "/blockstates"):
    for m in models(read(f"{A}/blockstates/{f}")):
        if not find(m, "models", "json"):
            bad.add(f"Blockzustand {f}: Modell {m} fehlt")
for f in os.listdir(f"{SRC}/assets/crazypc/items"):
    if "rubber_shelf" not in f and not find("crazypc:item/" + f[:-5], "models", "json"):
        bad.add(f"Gegenstand {f} ohne Modell")
print(f"{n} Modelle geprüft, {len(bad)} Fehler")
print("\n".join(sorted(bad)[:60]))
sys.exit(bool(bad))
