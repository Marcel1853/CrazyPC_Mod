"""Baut den Datenbunker als Struktur ein: NBT-Vorlage, Weltgenerierung und Beutetabellen.

Aufruf: python3 gen_bunker.py <src/main/resources>
Quelle ist der Grundriss aus design_bunker.py. Erzeugt:
- data/crazypc/structure/data_bunker.nbt (Vorlage; Innenräume als Luft, damit sie das Erdreich ausräumen)
- data/crazypc/worldgen/{structure,structure_set,template_pool}/… und den Biom-Tag has_structure/data_bunker
- data/crazypc/loot_table/chests/bunker_vault.json (Tresortruhe) und bunker_storage.json (Fässer)

Fundorte: Oberwelt – Ebenen, Wälder, Taigas, Wiesen; Abstand wie bei Wüstenpyramiden (alle 32 Chunks, mind. 8).
Beute nie ein vollständiger Satz: höchstens zwei Computerteile je Truhe, im Lager keine CPU.
"""
import json
import os
import subprocess
import sys
import tempfile

import gen_bauplaene
import nbt

RES = sys.argv[1]
D = os.path.join(RES, "data", "crazypc")
HERE = os.path.dirname(os.path.abspath(__file__))
DATA_VERSION = 5023          # Minecraft 26.3
GROUND = 13                  # Erdoberfläche in der Vorlage

SIMPLE = {"redstone_lamp_on": "sea_lantern", "husk": "smooth_basalt"}
# Blöcke, an die Eisengitter andocken (volle Blöcke)
NOT_SOLID = {"iron_bars", "cobweb", "ladder", "water", "chest", "barrel", "stone_button", "desk", "spawner",
             "iron_door_bottom", "iron_door_top"}
OPPOSITE = {"north": "south", "south": "north", "east": "west", "west": "east"}


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def layout():
    with tempfile.TemporaryDirectory() as tmp:
        out = os.path.join(tmp, "bunker.json")
        subprocess.run([sys.executable, os.path.join(HERE, "design_bunker.py"), out], check=True, stdout=subprocess.DEVNULL)
        return json.load(open(out))


def state(b, at):
    """Blockname aus dem Grundriss → (id, Eigenschaften, Blockentity-NBT)."""
    n, f = b["b"], b.get("f")
    if n.startswith("crazypc:"):
        model = n.split(":")[1]
        if model.startswith("server_rack"):
            return "crazypc:server_rack", {"facing": f}, None
        if model.startswith("computer"):
            return "crazypc:computer", {"facing": f, "on": "false"}, None
        if model.startswith("pump"):
            return "crazypc:pump", {"facing": f, "running": "false"}, None
        if model.startswith("radiator"):
            return "crazypc:radiator", {}, None
        if model.startswith("tank"):
            return "crazypc:tank", {}, None
        if model.startswith("radio_v2/mast_segment"):
            return "crazypc:radio_mast_segment", {"red": "true" if model.endswith("red") else "false"}, None
        raise ValueError(n)
    if n == "iron_bars":
        x, y, z = b["x"], b["y"], b["z"]
        p = {"waterlogged": "false"}
        for d, (dx, dz) in {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}.items():
            o = at.get((x + dx, y, z + dz))
            p[d] = "true" if o and (o["b"] == "iron_bars" or (o["b"] not in NOT_SOLID and not o["b"].startswith("crazypc:"))) else "false"
        return "minecraft:iron_bars", p, None
    if n == "ladder":
        return "minecraft:ladder", {"facing": f, "waterlogged": "false"}, None
    if n.startswith("iron_door"):
        return "minecraft:iron_door", {"facing": OPPOSITE[f], "half": "lower" if n.endswith("bottom") else "upper",
                                       "hinge": "left", "open": "false", "powered": "false"}, None
    if n == "stone_button":
        return "minecraft:stone_button", {"face": "wall", "facing": f, "powered": "false"}, None
    if n == "chest":
        return "minecraft:chest", {"facing": f, "type": "single", "waterlogged": "false"}, \
            {"id": "minecraft:chest", "LootTable": "crazypc:chests/bunker_vault"}
    if n == "barrel":
        return "minecraft:barrel", {"facing": "up", "open": "false"}, \
            {"id": "minecraft:barrel", "LootTable": "crazypc:chests/bunker_storage"}
    if n == "spawner":
        mob = "cave_spider" if b["y"] < 4 else "skeleton" if b["y"] < 8 else "zombie"
        return "minecraft:spawner", {}, {"id": "minecraft:mob_spawner", "SpawnData": {"entity": {"id": f"minecraft:{mob}"}}}
    if n == "desk":
        return "minecraft:polished_andesite_slab", {"type": "top", "waterlogged": "false"}, None
    if n == "water":
        return "minecraft:water", {"level": "0"}, None
    return "minecraft:" + SIMPLE.get(n, n), {}, None


def structure(blocks):
    at = {(b["x"], b["y"], b["z"]): b for b in blocks}
    # Innenräume als Luft, damit beim Platzieren das Erdreich verschwindet
    air = set()
    for x0, x1, z0, z1, y0, y1 in ((4, 12, 4, 10, 1, 3), (1, 15, 1, 13, 5, 7), (1, 15, 1, 13, 9, 11), (1, 5, 1, 5, 13, 15)):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    if (x, y, z) not in at:
                        air.add((x, y, z))
    xs = [p[0] for p in list(at) + list(air)]
    ys = [p[1] for p in list(at) + list(air)]
    zs = [p[2] for p in list(at) + list(air)]
    ox, oy, oz = min(xs), min(ys), min(zs)
    palette, index, out = [], {}, []

    def pal(bid, props):
        key = (bid, tuple(sorted(props.items())))
        if key not in index:
            index[key] = len(palette)
            palette.append({"id": bid, **({"properties": dict(sorted(props.items()))} if props else {})})
        return index[key]

    for (x, y, z), b in sorted(at.items()):
        bid, props, be = state(b, at)
        e = {"pos": [x - ox, y - oy, z - oz], "state": pal(bid, props)}
        if be:
            e["nbt"] = be
        out.append(e)
    for x, y, z in sorted(air):
        out.append({"pos": [x - ox, y - oy, z - oz], "state": pal("minecraft:air", {})})
    size = [max(xs) - ox + 1, max(ys) - oy + 1, max(zs) - oz + 1]
    os.makedirs(os.path.join(D, "structure"), exist_ok=True)
    nbt.save(os.path.join(D, "structure", "data_bunker.nbt"),
             {"DataVersion": DATA_VERSION, "size": size, "palette": palette, "blocks": out, "entities": []})
    return size, len(out), oy


def worldgen(oy):
    write(os.path.join(D, "worldgen", "structure", "data_bunker.json"), {
        "type": "minecraft:jigsaw",
        "biomes": "#crazypc:has_structure/data_bunker",
        "max_distance_from_center": 80,
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "size": 1,
        "spawn_overrides": {},
        "start_height": {"absolute": oy - GROUND},
        "start_pool": "crazypc:data_bunker",
        "step": "surface_structures",
        "terrain_adaptation": "beard_box",
        "use_expansion_hack": False})
    write(os.path.join(D, "worldgen", "template_pool", "data_bunker.json"), {
        "fallback": "minecraft:empty",
        "elements": [{"element": {"element_type": "minecraft:single_pool_element", "location": "crazypc:data_bunker",
                                  "processors": "minecraft:empty", "projection": "rigid"}, "weight": 1}]})
    write(os.path.join(D, "worldgen", "structure_set", "data_bunker.json"), {
        "placement": {"type": "minecraft:random_spread", "salt": 1853262612, "separation": 8, "spacing": 32},
        "structures": [{"structure": "crazypc:data_bunker", "weight": 1}]})
    write(os.path.join(D, "tags", "worldgen", "biome", "has_structure", "data_bunker.json"), {
        "values": ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow", "#minecraft:is_forest",
                   "#minecraft:is_taiga"]})


def item(name, weight, lo=1, hi=1):
    e = {"type": "minecraft:item", "name": name, "weight": weight}
    if hi > 1:
        e["modifier"] = {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}
    return e


def rolls(lo, hi):
    return {"type": "minecraft:uniform", "min": lo, "max": hi}


JUNK = [item("minecraft:iron_ingot", 20, 1, 5), item("minecraft:redstone", 20, 2, 8), item("minecraft:copper_ingot", 15, 1, 6),
        item("minecraft:gold_ingot", 8, 1, 3), item("crazypc:broken_part", 15, 1, 3), item("crazypc:floppy_disk", 8),
        item("minecraft:quartz", 10, 1, 4)]


# Programme, die es nur als Fund gibt (siehe ProgramMedia.java). Je besser, desto seltener (Marcel).
GOOD = ["radiosender"]
JOKES = ["turbo_cpu", "diamant_finder", "virenscanner", "gratis_strom", "bunker_code", "update"]
DEMOS = ["flatter", "viergewinnt", "wuerfel", "apfel", "klavier"]   # Vorführ-Programme, die auch allein laufen
MEDIA = {"crazypc:floppy_disk": 5, "crazypc:usb_stick_1": 3, "crazypc:hdd": 2}   # nie NVMe


def programs(percent, names):
    """Topf: mit percent % Wahrscheinlichkeit ein Medium mit einem der Programme."""
    e = [dict(item(m, w * percent), modifier={"type": "minecraft:set_components", "components": {"crazypc:program": p}})
         for p in names for m, w in MEDIA.items()]
    return {"rolls": 1, "entries": e + [{"type": "minecraft:empty", "weight": sum(MEDIA.values()) * len(names) * (100 - percent)}]}


def plans(percent):
    """Topf: mit percent % Wahrscheinlichkeit einer der Scherz-Baupläne aus gen_bauplaene.py."""
    e = [dict(item("crazypc:building_plan", percent), modifier={"type": "minecraft:set_components", "components": {"crazypc:plan": p}})
         for p in gen_bauplaene.infos()]
    return {"rolls": 1, "entries": e + [{"type": "minecraft:empty", "weight": len(e) * (100 - percent)}]}


def loot():
    write(os.path.join(D, "loot_table", "chests", "bunker_vault.json"), {
        "type": "minecraft:chest",
        "pools": [
            # Chunk-Anker: 15 %
            {"rolls": 1, "entries": [item("crazypc:chunk_anchor", 15), {"type": "minecraft:empty", "weight": 85}]},
            # höchstens zwei Computerteile – nie ein vollständiger Satz
            {"rolls": rolls(1, 2), "entries": [
                item("crazypc:cpu_1", 10), item("crazypc:cpu_2", 4), item("crazypc:ram_1", 10), item("crazypc:ram_2", 4),
                item("crazypc:hdd", 8), item("crazypc:ssd", 5), item("crazypc:nvme", 2), item("crazypc:gpu_1", 4),
                item("crazypc:fan", 6), item("crazypc:heatsink", 6)]},
            {"rolls": rolls(2, 4), "entries": JUNK + [item("minecraft:ender_pearl", 6, 1, 2), item("crazypc:usb_stick_1", 5)]},
            programs(1, GOOD),
            programs(25, JOKES),
            programs(10, DEMOS),
            plans(20)],
        "random_sequence": "crazypc:chests/bunker_vault"})
    write(os.path.join(D, "loot_table", "chests", "bunker_storage.json"), {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": rolls(0, 1), "entries": [item("crazypc:ram_1", 10), item("crazypc:hdd", 8), item("crazypc:fan", 8),
                                               item("crazypc:heatsink", 8)]},
            {"rolls": rolls(2, 5), "entries": JUNK},
            programs(5, JOKES),
            programs(4, DEMOS),
            plans(4)],
        "random_sequence": "crazypc:chests/bunker_storage"})


size, count, oy = structure(layout())
worldgen(oy)
loot()
print(f"Datenbunker: Vorlage {size[0]} × {size[1]} × {size[2]}, {count} Einträge")
