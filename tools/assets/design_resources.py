"""Rohstoffe: Erze, Gummibaum und Zwischenteile – Texturen, Modelle, Beute, Tags und Weltgenerierung.

Aufruf: python3 design_resources.py <src/main/resources>
Erze sind eine durchsichtige Schicht über dem normalen Stein von Minecraft und passen so zu jedem Texturpaket.
"""
import json
import math
import os
import random
import sys

from PIL import Image

from bb_textures import textures_from
from items_parts import COPPER, GOLD, PCB, TIER, outline, pips
from pixel import *

RES = sys.argv[1]
A, D, NS = "assets/crazypc/", "data/crazypc/", "crazypc:"
TIN = [(63, 83, 88), (93, 117, 123), (127, 153, 158), (165, 189, 193), (203, 223, 224), (242, 251, 250)]
NICKEL = [(74, 66, 44), (112, 101, 70), (150, 138, 100), (188, 176, 134), (222, 212, 172), (250, 244, 214)]
TITANIUM = [(34, 40, 56), (56, 66, 88), (86, 100, 128), (122, 140, 172), (170, 188, 216), (226, 238, 252)]
SILVER = [(84, 84, 124), (122, 122, 164), (163, 163, 203), (201, 201, 230), (228, 228, 246), (255, 255, 255)]


def dump(path, data):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def save(img, path):
    path = os.path.join(RES, A + "textures", path + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


# ---------------- Item-Texturen (32 × 32, Elektronik) ----------------
def microchip():
    img = new()
    for k in range(8, 25, 4):
        for a, b in ((k, 4), (k, 26), (4, k), (26, k)):
            rect(img, a, b, a + (1 if a == k else 2), b + (1 if a != k else 2), GOLD[3])
    rect(img, 6, 6, 26, 26, GRAPHITE[1]); bevel(img, 6, 6, 26, 26, GRAPHITE, hi=5)
    rect(img, 11, 11, 21, 21, mix(VIOLET[1], BLUE[1], 0.4)); bevel(img, 11, 11, 21, 21, VIOLET, hi=4, lo=1)
    rect(img, 13, 14, 19, 14, GREEN[3]); rect(img, 13, 17, 17, 17, GREEN[3]); rect(img, 9, 9, 9, 9, ALU[5])
    return outline(img)


def board(tier):
    """Platine: Stufe 1 grün, 2 blau, 3 violett-schwarz mit Gold."""
    t = TIER[tier]
    base = {1: PCB, 2: [(8, 22, 48), (12, 34, 74), (18, 50, 106), (28, 72, 146), (54, 108, 190), (120, 170, 232)],
            3: [(12, 8, 22), (22, 16, 38), (34, 26, 58), (52, 42, 84), (84, 70, 124), (140, 124, 184)]}[tier]
    line = GOLD[3] if tier == 3 else COPPER[3] if tier == 1 else SILVER[3]
    img = new()
    rect(img, 4, 6, 27, 25, base[2]); bevel(img, 4, 6, 27, 25, base, hi=4)
    for y in (9, 12, 19, 22):
        rect(img, 6, y, 25, y, mix(line, base[2], 0.25))
    for x in (8, 23):
        rect(img, x, 8, x, 23, mix(line, base[2], 0.35))
    rect(img, 12, 11, 19, 18, GRAPHITE[0]); bevel(img, 12, 11, 19, 18, GRAPHITE, hi=4)
    if tier > 1:
        rect(img, 6, 14, 9, 17, GRAPHITE[1]); rect(img, 22, 14, 25, 17, GRAPHITE[1])
    if tier > 2:
        rect(img, 14, 13, 17, 16, GOLD[3])
    for x, y in ((5, 7), (25, 7), (5, 23), (25, 23)):
        px(img, x, y, line); px(img, x + 1, y, line)
    rect(img, 7, 26, 24, 27, GOLD[3])
    for x in range(9, 25, 3):
        rect(img, x, 26, x, 27, GOLD[1])
    pips(img, 11, 21, tier, t)
    return outline(img)


ITEMS = {"microchip": microchip(), "circuit_board_1": board(1), "circuit_board_2": board(2), "circuit_board_3": board(3)}
# Alle Rohstoffe sind wie bei Minecraft 16 × 16 und werden in Blockbench gezeichnet (docs/blockbench/barren.bbmodel, teile.bbmodel)
DRAWN = [n.split("/")[-1] for n in textures_from("barren", RES) + textures_from("teile", RES)]
for name in [*ITEMS, *DRAWN]:
    if name in ITEMS:
        save(ITEMS[name], "item/v2/" + name)
    parent = "minecraft:item/handheld" if name == "resin_knife" else "minecraft:item/generated"
    dump(A + f"models/item/{name}.json", {"parent": parent, "textures": {"layer0": NS + "item/v2/" + name}})
    dump(A + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": NS + "item/" + name}})


def tinted(name, ramp):
    """Eigene Zinn-Textur in den Farben eines anderen Metalls."""
    img = Image.open(os.path.join(RES, A + "textures/item/v2", name + ".png")).convert("RGBA")
    out = new(16)
    for y in range(16):
        for x in range(16):
            r, g, b, a = img.getpixel((x, y))
            if a:
                t = min(4.999, max(0, ((r + g + b) / 3 - 50) / 197 * 5))
                px(out, x, y, mix(ramp[int(t)], ramp[int(t) + 1], t % 1), a)
    return out


for metal, ramp in (("nickel", NICKEL), ("titanium", TITANIUM)):
    for form in ("raw_{}", "{}_ingot", "{}_nugget", "{}_dust"):
        name = form.format(metal)
        save(tinted(form.format("tin"), ramp), "item/v2/" + name)
        dump(A + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": NS + "item/v2/" + name}})
        dump(A + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": NS + "item/" + name}})


# ---------------- Block-Texturen (16 × 16, wie Minecraft) ----------------
def ore(ramp, seed):
    """Erzadern auf durchsichtigem Grund, mit dunklem Schatten unten rechts."""
    rnd = random.Random(seed)
    img = new(16)
    for cx, cy in ((3, 3), (10, 2), (6, 8), (13, 8), (2, 12), (10, 13)):
        cells, size = {(cx, cy)}, rnd.choice((6, 7, 8))
        while len(cells) < size:
            x, y = rnd.choice(sorted(cells))
            dx, dy = rnd.choice(((1, 0), (-1, 0), (0, 1), (0, -1)))
            if 0 < x + dx < 15 and 0 < y + dy < 15:
                cells.add((x + dx, y + dy))
        for x, y in cells:
            if (x + 1, y + 1) not in cells:
                px(img, x + 1, y + 1, ramp[0], 150)
        for x, y in cells:
            px(img, x, y, ramp[5] if (x - 1, y) not in cells and (x, y - 1) not in cells else ramp[4] if (x, y - 1) not in cells else ramp[2])
    return img


# Stamm, Laub und Setzling werden in Blockbench gezeichnet (design_wood.py)
for name, img in {"tin_ore_overlay": ore(TIN, 4), "silver_ore_overlay": ore(SILVER, 9), "nickel_ore_overlay": ore(NICKEL, 17),
                  "titanium_ore_overlay": ore(TITANIUM, 23)}.items():
    save(img, "block/" + name)


def loot(name, pools):
    dump(D + f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": pools, "random_sequence": f"crazypc:blocks/{name}"})


def self_pool(name):
    return {"rolls": 1, "condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": NS + name}]}


def block_item(name, model=None):
    dump(A + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": model or NS + "block/" + name}})


FULL = {s: {"texture": "#%s", "cullface": s} for s in ("north", "south", "east", "west", "up", "down")}
for metal in ("tin", "silver", "nickel", "titanium"):
    for prefix, stone in (("", {"*": "stone"}), ("deepslate_", {"*": "deepslate", "up": "deepslate_top", "down": "deepslate_top"})):
        name = f"{prefix}{metal}_ore"
        base = {s: {"texture": "#top" if s in ("up", "down") else "#stone", "cullface": s} for s in FULL}
        over = {s: {"texture": "#ore", "cullface": s} for s in FULL}
        dump(A + f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {
            "stone": "minecraft:block/" + stone["*"], "top": "minecraft:block/" + stone.get("up", stone["*"]), "ore": f"crazypc:block/{metal}_ore_overlay",
            "particle": "minecraft:block/" + stone["*"]}, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": base},
                                                                       {"from": [0, 0, 0], "to": [16, 16, 16], "faces": over}]})
        dump(A + f"blockstates/{name}.json", {"variants": {"": {"model": NS + "block/" + name}}})
        block_item(name)
        loot(name, [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "condition": "minecraft:tool/can_silk_touch", "name": NS + name},
            {"type": "minecraft:item", "name": f"crazypc:raw_{metal}", "modifier": [
                {"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
                {"type": "minecraft:explosion_decay"}]}]}]}])

# Stamm: senkrecht mit Harzstelle in vier Richtungen, liegend ohne sichtbare Harzstelle
log = {"side": NS + "block/rubber_log", "end": NS + "block/rubber_log_top"}
dump(A + "models/block/rubber_log.json", {"parent": "minecraft:block/cube_column", "textures": log})
dump(A + "models/block/rubber_log_horizontal.json", {"parent": "minecraft:block/cube_column_horizontal", "textures": log})
for state in ("empty", "full"):
    dump(A + f"models/block/rubber_log_{state}.json", {"parent": "minecraft:block/cube", "textures": {
        "north": f"crazypc:block/rubber_log_{state}", "south": log["side"], "east": log["side"], "west": log["side"], "up": log["end"], "down": log["end"],
        "particle": log["side"]}})
var = {}
for resin in ("none", "empty", "full"):
    for facing, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for axis in "xyz":
            v = {"model": NS + "block/rubber_log"}
            if axis != "y":
                v = {"model": NS + "block/rubber_log_horizontal", "x": 90, **({"y": 90} if axis == "x" else {})}
            elif resin != "none":
                v = {"model": f"crazypc:block/rubber_log_{resin}", **({"y": rot} if rot else {})}
            var[f"axis={axis},facing={facing},resin={resin}"] = v
dump(A + "blockstates/rubber_log.json", {"variants": var})
block_item("rubber_log")
loot("rubber_log", [self_pool("rubber_log"), {"rolls": 1, "condition": {"type": "minecraft:match_block", "blocks": "crazypc:rubber_log", "state": {"resin": "full"}},
                                              "entries": [{"type": "minecraft:item", "name": "crazypc:rubber_resin"}]}])
dump(A + "models/block/rubber_leaves.json", {"parent": "minecraft:block/cube_all", "textures": {"all": NS + "block/rubber_leaves"}})
dump(A + "blockstates/rubber_leaves.json", {"variants": {"": {"model": NS + "block/rubber_leaves"}}})
block_item("rubber_leaves")
SHEARS = {"type": "minecraft:any_of", "terms": ["minecraft:tool/can_shear", "minecraft:tool/can_silk_touch"]}
loot("rubber_leaves", [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
    {"type": "minecraft:item", "condition": SHEARS, "name": "crazypc:rubber_leaves"},
    {"type": "minecraft:item", "name": "crazypc:rubber_sapling", "condition": {"type": "minecraft:all_of", "terms": [
        {"type": "minecraft:survives_explosion"},
        {"type": "minecraft:table_bonus", "chances": [0.06, 0.075, 0.1, 0.12], "enchantment": "minecraft:fortune"}]}}]}]},
    {"rolls": 1, "condition": {"type": "minecraft:inverted", "term": SHEARS}, "entries": [{"type": "minecraft:item", "name": "minecraft:stick", "condition": {
        "type": "minecraft:table_bonus", "chances": [0.02, 0.022, 0.025, 0.033, 0.1], "enchantment": "minecraft:fortune"}}]}])
dump(A + "models/block/rubber_sapling.json", {"parent": "minecraft:block/cross", "textures": {"cross": NS + "block/rubber_sapling"}})
dump(A + "blockstates/rubber_sapling.json", {"variants": {"": {"model": NS + "block/rubber_sapling"}}})
dump(A + "models/item/rubber_sapling.json", {"parent": "minecraft:item/generated", "textures": {"layer0": NS + "block/rubber_sapling"}})
block_item("rubber_sapling", NS + "item/rubber_sapling")
loot("rubber_sapling", [self_pool("rubber_sapling")])


# ---------------- Tags ----------------
def tag(path, *values):
    """Fügt Einträge hinzu und lässt vorhandene stehen."""
    full = os.path.join(RES, "data", path + ".json")
    have = json.load(open(full, encoding="utf-8"))["values"] if os.path.exists(full) else []
    dump("data/" + path + ".json", {"values": have + [v for v in values if v not in have]})


ORES = [f"crazypc:{p}{m}_ore" for m in ("tin", "silver", "nickel", "titanium") for p in ("", "deepslate_")]
tag("minecraft/tags/block/mineable/pickaxe", *ORES)
tag("minecraft/tags/block/needs_stone_tool", *ORES[:2])
tag("minecraft/tags/block/needs_iron_tool", *ORES[2:6])
tag("minecraft/tags/block/needs_diamond_tool", *ORES[6:])          # Titan steht über Diamant
for kind in ("block", "item"):
    tag(f"minecraft/tags/{kind}/logs_that_burn", "#crazypc:rubber_logs")
    tag(f"minecraft/tags/{kind}/leaves", "crazypc:rubber_leaves")
    tag(f"minecraft/tags/{kind}/saplings", "crazypc:rubber_sapling")
    for metal in ("tin", "silver", "nickel", "titanium"):
        tag(f"c/tags/{kind}/ores/{metal}", *[o for o in ORES if metal in o])
    tag(f"c/tags/{kind}/ores", "#c:ores/tin", "#c:ores/silver", "#c:ores/nickel", "#c:ores/titanium")
tag("minecraft/tags/block/overworld_natural_logs", "crazypc:rubber_log")
tag("minecraft/tags/block/mineable/hoe", "crazypc:rubber_leaves")
for metal in ("tin", "silver", "nickel", "titanium"):
    tag(f"c/tags/item/ingots/{metal}", f"crazypc:{metal}_ingot")
    tag(f"c/tags/item/nuggets/{metal}", f"crazypc:{metal}_nugget")
    tag(f"c/tags/item/raw_materials/{metal}", f"crazypc:raw_{metal}")
tag("c/tags/item/ingots", "#c:ingots/tin", "#c:ingots/silver", "#c:ingots/nickel", "#c:ingots/titanium")
tag("c/tags/item/nuggets", "#c:nuggets/tin", "#c:nuggets/silver", "#c:nuggets/nickel", "#c:nuggets/titanium")
tag("c/tags/item/raw_materials", "#c:raw_materials/tin", "#c:raw_materials/silver", "#c:raw_materials/nickel", "#c:raw_materials/titanium")
for d in ("iron", "copper", "gold", "tin", "silver", "nickel", "titanium", "coal", "quartz"):
    tag(f"c/tags/item/dusts/{d}", f"crazypc:{d}_dust")
    tag("c/tags/item/dusts", f"#c:dusts/{d}")
tag("c/tags/item/plates/iron", "crazypc:iron_plate")
tag("c/tags/item/plates/titanium", "crazypc:titanium_plate")
tag("c/tags/item/wires/copper", "crazypc:copper_wire")
tag("c/tags/item/silicon", "crazypc:silicon")


# ---------------- Weltgenerierung (nur in neu erzeugten Chunks) ----------------
def height_rule(low, high, tagname):
    """Wie bei den Erzen von Minecraft: welche Steine durch welches Erz ersetzt werden."""
    h = {"predicate_type": "minecraft:tag_match", "tag": "minecraft:height_specific_ore_replaceables"}
    return {"predicate_type": "minecraft:any_of", "rules": [
        {"predicate_type": "minecraft:all_of", "rules": [h, {"predicate_type": "minecraft:height_match", "min_inclusive": low, "max_inclusive": high}]},
        {"predicate_type": "minecraft:all_of", "rules": [{"predicate_type": "minecraft:not", "rule": h},
                                                         {"predicate_type": "minecraft:tag_match", "tag": "minecraft:" + tagname}]}]}


def vein(metal, size, count, low, high, air=0.0, base="absolute"):
    """air: Anteil der Erze, die an der Luft wegfallen; base: Höhe absolut oder ab dem Weltboden ("above_bottom")."""
    dump(D + f"worldgen/feature/{metal}_ore.json", {"type": "minecraft:ore", "discard_chance_on_air_exposure": air, "size": size, "targets": [
        {"state": f"crazypc:{metal}_ore", "target": height_rule(0, 2031, "stone_ore_replaceables")},
        {"state": f"crazypc:deepslate_{metal}_ore", "target": height_rule(-2032, 8, "deepslate_ore_replaceables")}]})
    dump(D + f"worldgen/placed_feature/{metal}_ore.json", {"feature": f"crazypc:{metal}_ore", "placement": [
        {"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {"type": "minecraft:trapezoid", "min_inclusive": {base: low}, "max_inclusive": {base: high}}},
        {"type": "minecraft:biome"}]})


vein("tin", 8, 12, -16, 96)
vein("silver", 6, 6, -64, 32)
vein("nickel", 6, 7, -48, 48)
vein("titanium", 4, 4, -80, 80, 0.5, "above_bottom")          # verteilt wie Diamanten in Minecraft, aber rund siebenmal seltener


def rubber_tree(name, resin):
    """Gummibaum; resin = Gewicht je Himmelsrichtung für eine Harzstelle (gegen 12 ohne)."""
    def log(facing, state, weight):
        return {"data": {"id": "crazypc:rubber_log", "properties": {"axis": "y", "facing": facing, "resin": state}}, "weight": weight}
    trunk = [log("north", "none", 12)] + [log(f, "full", resin) for f in ("north", "east", "south", "west") if resin]
    dump(D + f"worldgen/feature/{name}.json", {
        "type": "minecraft:tree", "below_trunk_provider": "minecraft:soil_beneath_tree", "decorators": [],
        "foliage_placer": {"type": "minecraft:blob_foliage_placer", "height": 4, "offset": 0, "radius": 2},
        "foliage_provider": {"id": "crazypc:rubber_leaves", "properties": {"distance": "7", "persistent": "false", "waterlogged": "false"}},
        "ignore_vines": True, "minimum_size": {"type": "minecraft:two_layers_feature_size"},
        "trunk_placer": {"type": "minecraft:straight_trunk_placer", "base_height": 6, "height_rand_a": 2, "height_rand_b": 1},
        "trunk_provider": {"type": "minecraft:weighted", "entries": trunk}})


# Der Zufall entscheidet je Baum: Nur etwa jeder dritte hat Harz, dann meist an ein bis drei Stellen
rubber_tree("rubber_tree_plain", 0)
rubber_tree("rubber_tree_resin", 1)
dump(D + "worldgen/feature/rubber_tree.json", {"type": "minecraft:random_selector", "default": {"feature": "crazypc:rubber_tree_plain", "placement": []},
                                               "features": [{"chance": 0.35, "feature": {"feature": "crazypc:rubber_tree_resin", "placement": []}}]})
# Im dichten Wald finden nur wenige Versuche Platz, deshalb dort viel mehr als in offener Landschaft
for name, chance, count, biomes in (("rubber_trees", 2, 5, ["#minecraft:is_forest", "minecraft:swamp", "minecraft:mangrove_swamp"]),
                                    ("rubber_trees_jungle", 1, 16, ["#minecraft:is_jungle"]),
                                    ("rubber_trees_sparse", 12, 3, ["minecraft:plains", "minecraft:savanna"])):
    dump(D + f"worldgen/placed_feature/{name}.json", {"feature": "crazypc:rubber_tree", "placement": [
        {"type": "minecraft:rarity_filter", "chance": chance}, {"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
        {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0}, {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"},
        {"type": "minecraft:biome"}, {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:would_survive", "state": "crazypc:rubber_sapling"}}]})
    dump(D + f"tags/worldgen/biome/has_{name}.json", {"values": biomes})
    dump(D + f"neoforge/biome_modifier/{name}.json", {"type": "neoforge:add_features", "biomes": f"#crazypc:has_{name}", "features": "crazypc:" + name,
                                                      "step": "vegetal_decoration"})
dump(D + "neoforge/biome_modifier/ores.json", {"type": "neoforge:add_features", "biomes": "#minecraft:is_overworld",
                                               "features": ["crazypc:tin_ore", "crazypc:silver_ore", "crazypc:nickel_ore", "crazypc:titanium_ore"], "step": "underground_ores"})
print("Rohstoffe fertig:", len(ITEMS) + len(DRAWN), "Items")
