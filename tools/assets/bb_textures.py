"""Übernimmt Texturen aus einem Blockbench-Projekt. Die Texturnamen dort enthalten den Ordner (z. B. „block/rubber_planks“)."""
import base64
import json
import os

DOCS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../docs/blockbench")


def textures_from(project, res):
    """project ohne Endung; res = src/main/resources. Gibt die Namen der geschriebenen Texturen zurück."""
    names = []
    for t in json.load(open(os.path.join(DOCS, project + ".bbmodel"), encoding="utf-8"))["textures"]:
        name = t["name"].removesuffix(".png")
        path = os.path.join(res, "assets/crazypc/textures", name + ".png")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "wb") as f:
            f.write(base64.b64decode(t["source"].split(",", 1)[1]))
        names.append(name)
    return names
