"""Schreibt Blockmodelle als Blockbench-Projekt (.bbmodel) – ohne Blockbench selbst.

Aufruf: python3 to_bbmodel.py <src/main/resources> <ziel.bbmodel> <modell> [<modell> …]
Jedes Modell wird eine eigene Gruppe; Modelle ab dem zweiten stehen 20 Einheiten weiter rechts (−x), damit sie
nebeneinander zu sehen sind. Texturen werden eingebettet; mit BB_PFAD=1 behalten sie den Ordner im Namen (block/…).
"""
import base64
import glob
import json
import os
import sys
import uuid
import zipfile

RES, OUT, NAMES = sys.argv[1], sys.argv[2], sys.argv[3:]
DEFAULT_UV = {
    "north": lambda f, t: [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]],
    "south": lambda f, t: [f[0], 16 - t[1], t[0], 16 - f[1]],
    "east": lambda f, t: [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]],
    "west": lambda f, t: [f[2], 16 - t[1], t[2], 16 - f[1]],
    "up": lambda f, t: [f[0], f[2], t[0], t[2]],
    "down": lambda f, t: [f[0], 16 - t[2], t[0], 16 - f[2]],
}


def uid():
    return str(uuid.uuid4())


def load(name, ns="crazypc"):
    path = f"assets/{ns}/models/block/{name}.json"
    if ns == "minecraft":                                    # Vorlagen von Minecraft (Treppe, Zaun, Tür …)
        jar = glob.glob(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../build/moddev/artifacts/minecraft-patched-*-merged.jar"))[0]
        m = json.loads(zipfile.ZipFile(jar).read(path))
    else:
        m = json.load(open(os.path.join(RES, path)))
    if "parent" in m and "elements" not in m and m["parent"] != "minecraft:block/block":
        parent = m["parent"]
        p = load(parent.split("block/", 1)[1], parent.split(":")[0] if ":" in parent else "minecraft")
        p["textures"] = {**p.get("textures", {}), **m.get("textures", {})}
        return p
    return m


textures, tex_index, elements, groups, outliner = [], {}, [], [], []


def tex(ref):
    if ref not in tex_index:
        ns, p = ref.split(":", 1)
        path = os.path.join(RES, f"assets/{ns}/textures/{p}.png")
        from PIL import Image
        w, h = Image.open(path).size
        tex_index[ref] = len(textures)
        textures.append({"name": p if os.environ.get("BB_PFAD") else p.split("/")[-1], "id": str(len(textures)), "width": w, "height": h,
                         "uv_width": 16, "uv_height": 16, "particle": False, "render_mode": "default",
                         "render_sides": "auto", "internal": True, "saved": False, "uuid": uid(),
                         "source": "data:image/png;base64," + base64.b64encode(open(path, "rb").read()).decode()})
    return tex_index[ref]


for n, name in enumerate(NAMES):
    m = load(name)
    tx = m.get("textures", {})
    shift = -int(os.environ.get("BB_SHIFT", "20")) * n
    gid = uid()
    children = []
    for el in m["elements"]:
        f, t = el["from"], el["to"]
        faces = {s: {"uv": [0, 0, 0, 0], "texture": None} for s in DEFAULT_UV}          # ohne Eintrag lädt Blockbench nicht
        for side, face in el["faces"].items():
            ref = face["texture"]
            while ref.startswith("#"):
                ref = tx[ref[1:]]
            faces[side] = {"uv": face.get("uv", DEFAULT_UV[side](f, t)), "texture": tex(ref)}
        rot = el.get("rotation") or {"origin": [8, 8, 8], "axis": "y", "angle": 0}
        eid = uid()
        children.append(eid)
        elements.append({"name": "teil", "box_uv": False, "from": [f[0] + shift, f[1], f[2]], "to": [t[0] + shift, t[1], t[2]],
                         "autouv": 0, "color": n % 8, "origin": [rot["origin"][0] + shift, *rot["origin"][1:]], "type": "cube", "uuid": eid,
                         "rotation": [rot["angle"] if rot["axis"] == ax else 0 for ax in "xyz"],
                         "shade": el.get("shade", True), "light_emission": el.get("light_emission", 0), "faces": faces})
    groups.append({"name": name.replace("/", "_"), "uuid": gid, "export": True, "origin": [8 + shift, 8, 8],
                   "rotation": [0, 0, 0], "color": 0, "children": [], "visibility": True, "isOpen": False})
    outliner.append({"uuid": gid, "isOpen": False, "children": children})

json.dump({"meta": {"format_version": "5.0", "model_format": "free", "box_uv": False}, "name": os.path.basename(OUT)[:-8],
           "model_identifier": "", "visible_box": [1, 1, 0], "resolution": {"width": 16, "height": 16},
           "elements": elements, "groups": groups, "outliner": outliner, "textures": textures},
          open(OUT, "w"), ensure_ascii=False)
print("Blockbench-Datei:", OUT)
