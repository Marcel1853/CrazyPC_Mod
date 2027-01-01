"""Übersetzt die Dateien unter src/main/resources (Format von 26.3) in das Format von 1.21.1. Läuft beim Bauen von selbst.
Aufruf: python3 tools/port/daten.py QUELLE ZIEL MINECRAFT_JAR"""
import json, os, re, shutil, sys, zipfile
from functools import lru_cache
from PIL import Image
import nbt

SRC, OUT, JAR = sys.argv[1:4]
MOD = "crazypc"
GONE = {"crazypc:rubber_shelf"}   # Regale gibt es in 1.21.1 nicht
MC = zipfile.ZipFile(JAR)
NAMES = set(MC.namelist())


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def write(rel, data):
    path = os.path.join(OUT, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)


def split(rid):
    return rid.split(":", 1) if ":" in rid else ("minecraft", rid)


def walk(o, f):
    """Alle Objekte von innen nach außen umbauen."""
    if isinstance(o, dict):
        return f({k: walk(v, f) for k, v in o.items()})
    return [walk(v, f) for v in o] if isinstance(o, list) else o


# ---------------------------------------------------------------- Rezepte
def ingredient(i):
    if isinstance(i, str):
        i = NEWER.get(i, i)
        return {"tag": i[1:]} if i[0] == "#" else {"item": i}
    if isinstance(i, list):
        return [ingredient(x) for x in i]
    if "neoforge:ingredient_type" in i:
        return {"type": i["neoforge:ingredient_type"], **{k: ingredient(v) for k, v in i.items() if k != "neoforge:ingredient_type"}}
    return i


def recipe(j):
    if j["type"].startswith(MOD) and j["type"] != MOD + ":upgrade":
        j["ingredients"] = [{**x, "ingredient": ingredient(x["ingredient"])} for x in j["ingredients"]]
    elif "ingredients" in j:
        j["ingredients"] = [ingredient(x) for x in j["ingredients"]]
    if "ingredient" in j:
        j["ingredient"] = ingredient(j["ingredient"])
    if "key" in j:
        j["key"] = {k: ingredient(v) for k, v in j["key"].items()}
    return j


# ---------------------------------------------------------------- Beute
SILK = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
SHEAR = {"condition": "neoforge:can_item_perform_ability", "ability": "shears_dig"}


def condition(c):
    if isinstance(c, str):
        return {"minecraft:tool/can_silk_touch": SILK, "minecraft:tool/can_shear": SHEAR}[c]
    c = dict(c)
    c["condition"] = c.pop("type")
    if "terms" in c:
        c["terms"] = [condition(t) for t in c["terms"]]
    if "term" in c:
        c["term"] = condition(c["term"])
    if c["condition"] == "minecraft:match_block":
        c = {"condition": "minecraft:block_state_property", "block": c["blocks"], "properties": c["state"]}
    return c


def loot(o):
    if isinstance(o, list):
        return [loot(x) for x in o]
    if not isinstance(o, dict):
        return o
    out = {}
    for k, v in o.items():
        if k == "condition":
            out["conditions"] = [condition(x) for x in (v if isinstance(v, list) else [v])]
        elif k == "modifier":
            out["functions"] = []
            for m in v if isinstance(v, list) else [v]:
                m = loot(m)
                m = {"function": m.pop("type"), **m}
                out["functions"].append(m)
        else:
            out[k] = loot(v)
    return out


# ---------------------------------------------------------------- Weltgenerierung
def state(s):
    if isinstance(s, str):
        return {"Name": s}
    return {"Name": s["id"], **({"Properties": s["properties"]} if s.get("properties") else {})}


def provider(p):
    if p.get("type") == "minecraft:weighted":
        return {"type": "minecraft:weighted_state_provider", "entries": [{"data": state(e["data"]), "weight": e["weight"]} for e in p["entries"]]}
    return {"type": "minecraft:simple_state_provider", "state": state(p)}


def feature(j):
    kind = j.pop("type")
    if kind == "minecraft:tree":
        j.pop("below_trunk_provider")
        j.update(trunk_provider=provider(j["trunk_provider"]), foliage_provider=provider(j["foliage_provider"]), dirt_provider=provider({"id": "minecraft:dirt"}), force_dirt=False)
        j["minimum_size"] = {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 1}
    elif kind == "minecraft:ore":
        for t in j["targets"]:
            t["state"] = state(t["state"])
            deep = "deepslate" in t["state"]["Name"]
            t["target"] = {"predicate_type": "minecraft:tag_match", "tag": "minecraft:%s_ore_replaceables" % ("deepslate" if deep else "stone")}
    elif kind != "minecraft:random_selector":
        raise SystemExit("Unbekannte Weltgenerierung: " + kind)
    return {"type": kind, "config": j}


def placed(o):
    if o.get("type") == "minecraft:would_survive":
        o["state"] = state(o["state"])
    return o


# ---------------------------------------------------------------- Tags: Einträge weglassen, die 1.21.1 nicht kennt
def exists(kind, rid):
    ns, p = split(rid.lstrip("#"))
    if ns == MOD:
        return rid not in GONE
    if ns != "minecraft":
        return True
    if rid[0] == "#":
        return f"data/minecraft/tags/{kind}/{p}.json" in NAMES
    return {"item": f"assets/minecraft/models/item/{p}.json", "block": f"assets/minecraft/blockstates/{p}.json",
            "worldgen/biome": f"data/minecraft/worldgen/biome/{p}.json"}.get(kind, JAR) in NAMES | {JAR}


def tag(rel, j):
    kind = re.search(r"/tags/(worldgen/biome|\w+)/", rel)[1]
    j["values"] = [v for v in j["values"] if not isinstance(v, str) or exists(kind, v)]
    return j


# ---------------------------------------------------------------- Modelle
@lru_cache(None)
def model(rid):
    ns, p = split(rid)
    if ns == MOD:
        f = f"{SRC}/assets/{MOD}/models/{p}.json"
        return load(f) if os.path.exists(f) else {}
    f = f"assets/{ns}/models/{p}.json"
    return json.loads(MC.read(f)) if f in NAMES else {}


RANK = ["minecraft:solid", "minecraft:cutout_mipped", "minecraft:cutout", "minecraft:translucent"]


@lru_cache(None)
def see_through(tex):
    """Welche Zeichenart braucht die Textur?"""
    ns, p = split(tex)
    if ns == MOD:
        f = open(f"{SRC}/assets/{MOD}/textures/{p}.png", "rb")
    else:
        f = MC.open(f"assets/{ns}/textures/{p}.png")
    with f:
        alpha = Image.open(f).convert("RGBA").getchannel("A").histogram()
    return 3 if sum(alpha[8:248]) else 2 if sum(alpha[:8]) else 0


def render_type(j):
    tex, elements, m = {}, None, j
    while m:
        tex = {**m.get("textures", {}), **tex}
        elements = elements or m.get("elements")
        m = model(m["parent"]) if "parent" in m else None
    used = {f["texture"] for e in elements or [] for f in e["faces"].values()}
    best = 0
    for t in used:
        seen = 0
        while t and t[0] == "#" and seen < 9:
            t, seen = tex.get(t[1:]), seen + 1
        if t and t[0] != "#":
            best = max(best, see_through(t))
    return RANK[best]


def block_model(j):
    if re.search(r"template_\w*sign", j.get("parent", "")):   # Schilder zeichnet 1.21.1 selbst, das Modell liefert nur die Splitter
        return {"textures": {"particle": j["textures"]["particle"]}}
    for e in j.get("elements", []):
        light = e.pop("light_emission", 0)
        if light:
            e["neoforge_data"] = {"block_light": light, "sky_light": light}
    return j


def blockstate(name, j):
    def one(o):
        if str(o.get("type", "")).startswith(MOD + ":"):
            kind = split(o.pop("type"))[1]
            file = f"block/dyn/{name}" + (f"_{o['y']}" if "y" in o else "")
            write(f"assets/{MOD}/models/{file}.json", {"loader": f"{MOD}:{kind}", **o})
            return {"model": f"{MOD}:{file}"}
        return o
    return walk(j, one)


# ---------------------------------------------------------------- Baupläne der Ausstellung (Befehle)
NEWER = {"minecraft:iron_chain": "minecraft:chain"}   # umbenannt seit 1.21.1


def text(m):
    """Texte stehen in 1.21.1 als JSON in Anführungszeichen."""
    body = re.sub(r"([{,])(\w+):", r'\1"\2":', m[2])
    return m[1] + "'" + body + "'"


def commands(s):
    s = re.sub(r"block_pos:\[I;%P ([^%]*)%\]", r"%T \1%", s)
    s = re.sub(r'((?:line_width:\d+,text|CustomName|"minecraft:custom_name")[:=]|\[custom_name=)(\{[^{}]*\})', text, s)
    s = s.replace('Facade:{id:', 'Facade:{Name:')
    s = re.sub(r'equipment:\{head:(\{[^{}]*\}),chest:(\{[^{}]*\}),legs:(\{[^{}]*\}),feet:(\{[^{}]*\})\}', r'ArmorItems:[\4,\3,\2,\1]', s)
    s = s.replace('billboard:"center"', 'billboard:"center",alignment:"center"')   # sonst eine Fehlermeldung im Protokoll
    s = re.sub(r"messages:\[([^\]]*)\]", lambda m: "messages:[" + re.sub(r"()(\{[^{}]*\})", text, m[1]) + "]", s)
    return "".join(l for l in s.splitlines(True) if not any(g in l for g in GONE))


def wiki(rel, s):
    """Nimmt das Regal aus der Seite über Gummibaumholz."""
    satz = (" signs, shelves and", " signs and") if "/en/" in rel else (" Schilder, Regale und", " Schilder und")
    for old, new in ((" crazypc:rubber_shelf", ""), satz):
        if old not in s:
            raise SystemExit(f"{rel}: „{old}“ nicht gefunden, bitte wiki() in daten.py anpassen")
        s = s.replace(old, new)
    return s


def main():
    shutil.rmtree(OUT, ignore_errors=True)
    shutil.copytree(SRC, OUT)
    D, A = f"{SRC}/data/{MOD}", f"{SRC}/assets/{MOD}"
    for base, _, files in os.walk(SRC):
        for f in files:
            path = os.path.join(base, f)
            rel = os.path.relpath(path, SRC)
            if f.endswith(".nbt"):
                nbt.convert(path, os.path.join(OUT, rel))
            if f.startswith("showcase") and f.endswith(".txt"):
                with open(path, encoding="utf-8") as i, open(os.path.join(OUT, rel), "w", encoding="utf-8") as o:
                    o.write(commands(i.read()))
            if f == "rohstoffe.md":
                with open(path, encoding="utf-8") as i, open(os.path.join(OUT, rel), "w", encoding="utf-8") as o:
                    o.write(wiki(rel, i.read()))
            if not f.endswith(".json"):
                continue
            stem = f[:-5]
            drop = lambda: os.remove(os.path.join(OUT, rel))
            if "rubber_shelf" in f:
                drop()
            elif rel.startswith(f"data/{MOD}/recipe/"):
                write(rel, recipe(load(path)))
            elif "/advancement/" in rel:
                j = load(path)
                if "background" in j.get("display", {}):   # 1.21.1 will den ganzen Dateinamen
                    j["display"]["background"] = "{}:textures/{}.png".format(*split(j["display"]["background"]))
                write(rel, j)
            elif "/loot_table/" in rel:
                write(rel, loot(load(path)))
            elif "/worldgen/feature/" in rel:
                drop()
                write(rel.replace("/feature/", "/configured_feature/"), feature(load(path)))
            elif "/worldgen/placed_feature/" in rel:
                write(rel, walk(load(path), placed))
            elif "/tags/" in rel:
                t = tag(rel, load(path))
                write(rel, t) if t["values"] else drop()
            elif rel.startswith("data/neoforge/data_maps/block/"):
                drop()   # Brennbarkeit und Abrinden stehen in 1.21.1 im Code (ModWood)
            elif rel.startswith(f"assets/{MOD}/models/"):
                j = load(path)
                j = block_model(j)
                write(rel, {**j, "render_type": render_type(j)} if "/models/block/" in rel else j)
            elif rel.startswith(f"assets/{MOD}/blockstates/"):
                write(rel, blockstate(stem, load(path)))
            elif rel.startswith(f"assets/{MOD}/items/"):
                m = load(path)["model"]
                m = m.get("model") or m["fallback"]["model"]   # Auswahl nach Komponente: hier übernehmen das „overrides“ im Modell
                if m != f"{MOD}:item/{stem}":
                    write(f"assets/{MOD}/models/item/{stem}.json", {"parent": m})
                drop()
    shutil.rmtree(f"{OUT}/assets/{MOD}/items", ignore_errors=True)
    shutil.rmtree(f"{OUT}/data/{MOD}/worldgen/feature", ignore_errors=True)


if __name__ == "__main__":
    main()
