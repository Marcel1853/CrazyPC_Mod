"""GPS-Bodenstation: Modelle, Bilder, Blockzustände, Beute aus docs/blockbench/gps_station.bbmodel (dort ändern;
gezeichnet wird der Entwurf mit tools/blockbench/gps_station.js in Blockbench).

Aufruf: python3 design_gps.py <src/main/resources>
Vorderseite = Norden. Die große Schüssel steht im Modell gerade und auf ein Drittel verkleinert, GpsDishRenderer neigt und vergrößert sie.
"""
import base64
import io
import itertools
import json
import os
import sys

from PIL import Image

from model_kit import write_model, save_tex

RES = sys.argv[1]
B = "crazypc:block/"
bb = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../docs/blockbench/gps_station.bbmodel"), encoding="utf-8"))
TEX = [t["name"].split(".")[0] for t in bb["textures"]]
IMG = {n: Image.open(io.BytesIO(base64.b64decode(t["source"].split(",")[1]))).convert("RGBA") for n, t in zip(TEX, bb["textures"])}
GROUPS = {g["uuid"]: g for g in bb["groups"]}
ELEMENTS = {e["uuid"]: e for e in bb["elements"]}


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def parts(node):
    return [ELEMENTS[node]] if isinstance(node, str) else [e for c in node["children"] for e in parts(c)]


def find(name, nodes=None):
    for n in bb["outliner"] if nodes is None else nodes:
        if not isinstance(n, str):
            if GROUPS[n["uuid"]]["name"] == name:
                return parts(n)
            if hit := find(name, n["children"]):
                return hit
    return None


def element(e, move, scale=1, upright=False):
    m = lambda p: [round(move(i, v), 4) for i, v in enumerate(p)]
    o = {"from": m(e["from"]), "to": m(e["to"]), "faces": {}}
    for side, f in e["faces"].items():
        if f.get("texture") is None:
            continue
        w = bb["textures"][f["texture"]]["uv_width"] / 16
        o["faces"][side] = {"texture": "#" + TEX[f["texture"]], "uv": [round(v / w, 4) for v in f["uv"]], **({"rotation": f["rotation"]} if f.get("rotation") else {})}
    for axis, angle in zip("xyz", e.get("rotation", (0, 0, 0))):
        if angle and not upright:
            o["rotation"] = {"origin": m(e["origin"]), "axis": axis, "angle": angle}
    if any(f["texture"] == "#gps_glow" for f in o["faces"].values()):
        o["light_emission"], o["shade"] = 15, False
    return o


def model(name, elements, particle="gps_case"):
    used = sorted({f["texture"][1:] for e in elements for f in e["faces"].values()})
    for n in used:
        save_tex(RES, IMG[n], n)
    save_tex(RES, IMG[particle], particle)
    write_model(RES, "gps_v1/" + name, {n: B + n for n in used}, elements, particle=B + particle)


def block(group):
    x = next(GROUPS[n["uuid"]]["origin"][0] for n in bb["outliner"] if GROUPS[n["uuid"]]["name"] == group) - 8
    return [element(e, lambda i, v: v - (x if i == 0 else 0)) for e in find(group)]


for name, group in (("clock", "atomuhr"), ("amplifier", "verstaerker"), ("mast", "mast"), ("rail", "stromschiene"), ("console", "steuerpult"),
                    ("head", "drehkopf"), ("segment", "segment"), ("port", "anschluss")):
    model(name, block(group + "_block"))
dish = find("schuessel")
o = dish[0]["origin"]
assert all(e["origin"] == o for e in dish), "Schüssel: Drehpunkte verschieden"
model("dish", [element(e, lambda i, v: 8 + (v - o[i]) / 3, upright=True) for e in dish])
dump("assets/crazypc/models/block/gps_v1/hidden.json", {"textures": {"particle": B + "gps_case"}, "elements": []})

# Fundament: 16 Fassungen, je nach freien Seiten (N1 O2 S4 W8); jedes Viertel der Oberseite kommt aus der passenden Ecke
var = {}
for mask in range(16):
    top = Image.new("RGBA", (32, 32))
    for q, keep in (((16, 0, 32, 16), 3), ((16, 16, 32, 32), 6), ((0, 16, 16, 32), 12), ((0, 0, 16, 16), 9)):
        top.paste(IMG[f"gps_fund_oben_{mask & keep}"].crop(q), q[:2])
    save_tex(RES, top, f"gps_fund_oben_{mask}")
    n, e, s, w = (mask >> i & 1 for i in range(4))
    side = lambda left, right: f"gps_fund_seite_{left}{right}"
    use = {"up": f"gps_fund_oben_{mask}", "down": "gps_concrete", "north": side(e, w), "east": side(s, n), "south": side(w, e), "west": side(n, s)}
    for t in set(use.values()) - {use["up"]}:
        save_tex(RES, IMG[t], t)
    write_model(RES, f"gps_v1/foundation_{mask}", {k: B + t for k, t in use.items()}, [{"from": [0, 0, 0], "to": [16, 16, 16],
                "faces": {k: {"texture": "#" + k, "uv": [0, 0, 16, 16], "cullface": k} for k in use}}], particle=B + "gps_concrete")
for n, e, s, w in itertools.product((0, 1), repeat=4):
    word = lambda free: "false" if free else "true"
    var[f"east={word(e)},north={word(n)},south={word(s)},west={word(w)}"] = {"model": f"{B}gps_v1/foundation_{n + 2 * e + 4 * s + 8 * w}"}

TURN = (("north", 0), ("east", 90), ("south", 180), ("west", 270))
facing = lambda m, extra="": {f"facing={f}{extra}": {"model": f"{B}gps_v1/{m}", **({"y": r} if r else {})} for f, r in TURN}
STATES = {"foundation": var, "port": {"": {"model": B + "gps_v1/port"}}, "clock": facing("clock"), "amplifier": facing("amplifier"), "rail": facing("rail"),
          "console": {**facing("console", ",on=false"), **facing("console", ",on=true")},
          "mast": {"axis=y": {"model": B + "gps_v1/mast"}, "axis=z": {"model": B + "gps_v1/mast", "x": 90}, "axis=x": {"model": B + "gps_v1/mast", "x": 90, "y": 90}},
          "head": {"": {"model": B + "gps_v1/head"}}, "segment": {"formed=false": {"model": B + "gps_v1/segment"}, "formed=true": {"model": B + "gps_v1/hidden"}}}
tag = "data/minecraft/tags/block/mineable/pickaxe.json"
pick = json.load(open(os.path.join(RES, tag), encoding="utf-8"))
for name, states in STATES.items():
    name_ = "gps_" + name
    dump(f"assets/crazypc/blockstates/{name_}.json", {"variants": states})
    dump(f"assets/crazypc/items/{name_}.json", {"model": {"type": "minecraft:model", "model": B + "gps_v1/" + ("foundation_15" if name == "foundation" else name)}})
    dump(f"data/crazypc/loot_table/blocks/{name_}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
        "entries": [{"type": "minecraft:item", "name": "crazypc:" + name_}]}], "random_sequence": "crazypc:blocks/" + name_})
    if "crazypc:" + name_ not in pick["values"]:
        pick["values"].append("crazypc:" + name_)
dump(tag, pick)
# Drehkopf und Steuerpult sind größer als ein Block: in Inventar und Hand kleiner zeigen
for name, size, drop in (("head", 0.42, -1), ("console", 0.8, -1.5)):
    path = "assets/crazypc/models/block/gps_v1/" + name + ".json"
    data = json.load(open(os.path.join(RES, path), encoding="utf-8"))
    r = lambda k: [round(k * size, 3)] * 3
    data["display"] = {"gui": {"rotation": [30, 225, 0], "translation": [0, drop, 0], "scale": r(0.625)},
                       "ground": {"translation": [0, 3, 0], "scale": r(0.25)}, "fixed": {"scale": r(0.5)},
                       "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": r(0.375)},
                       "firstperson_righthand": {"rotation": [0, 45, 0], "scale": r(0.4)},
                       "firstperson_lefthand": {"rotation": [0, 225, 0], "scale": r(0.4)}}
    dump(path, data)
print("GPS-Station fertig")
