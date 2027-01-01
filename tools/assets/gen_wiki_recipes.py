"""Schreibt die Wiki-Seite „Maschinenrezepte“ (deutsch und englisch) aus den Rezepten.

Aufruf: python3 gen_wiki_recipes.py <src/main/resources>  (nach gen_recipes.py)
"""
import glob
import json
import os
import sys

A = os.path.join(sys.argv[1], "assets/crazypc")
TAGS = {"#c:raw_materials/iron": ("Roheisen", "Raw Iron"), "#c:raw_materials/copper": ("Rohkupfer", "Raw Copper"), "#c:raw_materials/gold": ("Rohgold", "Raw Gold"),
        "#c:raw_materials/tin": "raw_tin", "#c:raw_materials/silver": "raw_silver", "#c:ingots/tin": "tin_ingot", "#c:ingots/silver": "silver_ingot", "#c:raw_materials/nickel": "raw_nickel", "#c:ingots/nickel": "nickel_ingot",
        "#c:raw_materials/titanium": "raw_titanium", "#c:ingots/titanium": "titanium_ingot", "#c:plates/titanium": "titanium_plate",
        "#c:plates/iron": "iron_plate", "#c:wires/copper": "copper_wire", "#c:silicon": "silicon", "#minecraft:sand": ("Sand", "Sand"),
        "minecraft:coal": ("Kohle", "Coal"), "minecraft:charcoal": ("Holzkohle", "Charcoal"), "minecraft:quartz": ("Netherquarz", "Nether Quartz"),
        "minecraft:iron_ingot": ("Eisenbarren", "Iron Ingot"), "minecraft:copper_ingot": ("Kupferbarren", "Copper Ingot"), "minecraft:gold_ingot": ("Goldbarren", "Gold Ingot"),
        "minecraft:gold_nugget": ("Goldklumpen", "Gold Nugget"), "minecraft:diamond": ("Diamant", "Diamond"), "minecraft:redstone": ("Redstone-Staub", "Redstone Dust"),
        "#crazypc:rubber_logs": ("Gummibaumstamm (jede Art)", "Rubberwood Log (any kind)"), "minecraft:note_block": ("Notenblock", "Note Block"), "minecraft:hopper": ("Trichter", "Hopper"), "minecraft:brick": ("Ziegel", "Brick"),
        "minecraft:iron_bars": ("Eisengitter", "Iron Bars"), "#minecraft:wool": ("Wolle (jede Farbe)", "Wool (any color)")}
recipes = {}
for p in sorted(glob.glob(os.path.join(sys.argv[1], "data/crazypc/recipe/*.json"))):
    r = json.load(open(p, encoding="utf-8"))
    if r["type"].startswith("crazypc:"):
        recipes.setdefault(r["type"][8:], []).append(r)
for i, (sub, lang, title, intro, head) in enumerate((
        ("", "de_de", "Maschinenrezepte", "Alles, was die [Maschinen](maschinen) herstellen. Die Reihenfolge der Zutaten ist egal.", "| Ergebnis | Zutaten | Dauer |\n|---|---|---|"),
        ("en/", "en_us", "Machine Recipes", "Everything the [machines](maschinen) make. The order of the ingredients doesn't matter.", "| Result | Ingredients | Time |\n|---|---|---|"))):
    names = json.load(open(f"{A}/lang/{lang}.json", encoding="utf-8"))

    def label(item):
        t = TAGS.get(item, item[8:] if item.startswith("crazypc:") else None)
        return t[i] if isinstance(t, tuple) else names.get("item.crazypc." + t) or names["block.crazypc." + t]

    out = [f"# {title}", intro]
    for kind in ("crusher", "press", "extractor", "assembler"):
        out += ["", "## " + names["block.crazypc." + kind], head]
        for r in recipes[kind]:
            n = r["result"]["count"]
            time = f"{r['time'] / 20:g} s"
            out.append("| " + (f"{n} × " if n > 1 else "") + label(r["result"]["id"]) + " | " + ", ".join(
                (f"{x['count']} × " if x["count"] > 1 else "") + label(x["ingredient"]) for x in r["ingredients"]) + " | " + (time if i else time.replace(".", ",")) + " |")
    with open(f"{A}/wiki/{sub}maschinenrezepte.md", "w", encoding="utf-8") as f:
        f.write("\n".join(out) + "\n")
print("Wiki-Seite Maschinenrezepte geschrieben:", sum(map(len, recipes.values())), "Rezepte")
