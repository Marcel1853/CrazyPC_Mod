"""Gummibaumholz: Texturen aus Blockbench, dazu Modelle, Beute, Tags und Datenkarten für alle Holzbauteile.

Aufruf: python3 design_wood.py <src/main/resources>
Gezeichnet wird in docs/blockbench/gummibaumholz.bbmodel; die Texturen werden von dort übernommen. Texturnamen im Projekt enthalten
den Ordner mit (z. B. „block/rubber_planks“). Aufbau und Beute folgen der Schwarzeiche von Minecraft, nur die JSON-Struktur wird gelesen.
"""
import base64
import glob
import json
import os
import re
import sys
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..", "..")
PROJECT = os.path.join(ROOT, "docs/blockbench/gummibaumholz.bbmodel")
JARS = glob.glob(os.path.join(ROOT, "build/moddev/artifacts/minecraft-patched-*-merged.jar"))
JARS += glob.glob(os.path.expanduser("~/.gradle/caches/modules-2/files-2.1/net.neoforged/neoforge/*/*/neoforge-*-universal.jar"))
OAK = re.compile(r"minecraft:((?:block|item|blocks)/)?(stripped_)?dark_oak(?=_)")
PARTS = ["wood", "planks", "stairs", "slab", "fence", "fence_gate", "door", "trapdoor", "pressure_plate", "button", "sign", "hanging_sign", "shelf"]
BLOCKS = ["stripped_rubber_log", "stripped_rubber_wood"] + ["rubber_" + p for p in PARTS]


def rubber(text):
    """Schwarzeiche → Gummibaum in Verweisen und Namen."""
    return OAK.sub(lambda m: f"crazypc:{m[1] or ''}{m[2] or ''}rubber", text)


def vanilla(pattern):
    """Alle passenden JSON-Dateien aus Minecraft und NeoForge."""
    for jar in JARS:
        with zipfile.ZipFile(jar) as z:
            for n in z.namelist():
                if re.fullmatch(pattern, n):
                    yield n, z.read(n).decode()


def recipes():
    """Name → Rezept für alle Holzbauteile (für gen_recipes.py)."""
    out = {}
    for n, text in vanilla(r"data/minecraft/recipe/(stripped_)?dark_oak_\w+\.json"):
        out[os.path.basename(n)[:-5].replace("dark_oak", "rubber")] = json.loads(rubber(text))
    return out


def main(res):
    assets, data = os.path.join(res, "assets/crazypc"), os.path.join(res, "data")

    def dump(path, obj):
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as f:
            json.dump(obj, f, indent=2, ensure_ascii=False)
            f.write("\n")

    if os.path.exists(PROJECT):
        for t in json.load(open(PROJECT, encoding="utf-8"))["textures"]:
            path = os.path.join(assets, "textures", t["name"].removesuffix(".png") + ".png")
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, "wb") as f:
                f.write(base64.b64decode(t["source"].split(",", 1)[1]))

    # Modelle, Blockzustände und Gegenstände; der Stamm mit Harzstelle und das Laub kommen aus design_resources.py
    own = r"(?!dark_oak_(log|leaves|sapling)(\.|_horizontal))"
    for n, text in vanilla(r"assets/minecraft/(blockstates|items|models/(block|item))/" + own + r"(stripped_)?dark_oak_\w+\.json"):
        dump(os.path.join(assets, n.split("/", 2)[2].replace("dark_oak", "rubber")), json.loads(rubber(text)))
    for n, text in vanilla(r"data/minecraft/loot_table/blocks/" + own + r"(stripped_)?dark_oak_\w+\.json"):
        dump(os.path.join(data, "crazypc/loot_table/blocks", os.path.basename(n).replace("dark_oak", "rubber")), json.loads(rubber(text)))

    # Tags: überall, wo die Schwarzeiche steht, auch das Gummibaumholz eintragen
    for n, text in vanilla(r"data/(minecraft|c|neoforge)/tags/(block|item|entity_type)/.+\.json"):
        values = [v if isinstance(v, str) else v["id"] for v in json.loads(text)["values"]]
        mine = [rubber(v) for v in values if OAK.match(v.lstrip("#"))]
        if not mine:
            continue
        name = n.split("/", 1)[1]
        if name.endswith("dark_oak_logs.json"):
            name = name.replace("minecraft/", "crazypc/").replace("dark_oak", "rubber")
        path = os.path.join(data, name)
        have = json.load(open(path, encoding="utf-8"))["values"] if os.path.exists(path) else []
        if name.endswith("logs_that_burn.json"):
            have = [v for v in have if v != "crazypc:rubber_log"]          # steckt schon in #crazypc:rubber_logs
        dump(path, {"values": have + [v for v in mine if v not in have]})

    # Brennbarkeit und Entrinden mit der Axt
    burn = {}
    for _, text in vanilla(r"data/neoforge/data_maps/block/flammable\.json"):
        burn = {rubber(k): v for k, v in json.loads(text)["values"].items() if OAK.match(k)}
    dump(os.path.join(data, "neoforge/data_maps/block/flammable.json"), {"values": burn})
    strip = {}
    for kind in ("log", "wood"):
        strip[f"crazypc:rubber_{kind}"] = {"transformer": "minecraft:axe", "transform_data": {
            "block_state_provider": {"type": "minecraft:rule_based", "rules": [{
                "if_true": {"type": "minecraft:matching_blocks", "blocks": f"crazypc:rubber_{kind}"},
                "then": {"type": "minecraft:copy_properties", "source": {"id": f"crazypc:stripped_rubber_{kind}", "properties": {"axis": "y"}}}}]},
            "item_damage_per_use": 1, "sound": "minecraft:item.axe.strip"}}
    dump(os.path.join(data, "neoforge/data_maps/block/transformables.json"), {"values": strip})
    print("Gummibaumholz fertig:", len(BLOCKS), "Bauteile,", len(burn), "brennbar")


if __name__ == "__main__":
    main(sys.argv[1])
