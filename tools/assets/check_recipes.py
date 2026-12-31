"""Prüft die Rezepte: Lässt sich alles von Null an herstellen? Aufruf: python3 check_recipes.py <src/main/resources>

Beginnt mit Minecraft-Gegenständen und den Funden aus der Welt und rechnet weiter, bis nichts Neues mehr dazukommt.
Maschinenrezepte zählen erst, wenn die Maschine selbst und eine Stromquelle hergestellt werden können.
"""
import glob
import json
import os
import re
import sys

RES = sys.argv[1]
D = os.path.join(RES, "data")
FOUND = {"rubber_log", "stripped_rubber_log", "rubber_leaves", "rubber_sapling", "tin_ore", "deepslate_tin_ore", "silver_ore", "deepslate_silver_ore", "raw_tin", "raw_silver", "nickel_ore", "deepslate_nickel_ore", "raw_nickel",
         "titanium_ore", "deepslate_titanium_ore", "raw_titanium"}
NO_RECIPE = {"chunk_anchor", "creative_energy", "creative_computer", "broken_part", "printout", "building_plan", "ticket_single", "ticket_day"} | {"broken_" + k for k in ("ram", "hdd", "ssd", "nvme", "gpu", "sound_card", "fan", "heatsink", "water_block")} | {"creative_" + k for k in ("cpu", "ram", "storage", "gpu", "sound_card", "cooler")}                  # Beute, Kreativmodus, kaputtes Teil
items = {os.path.basename(p)[:-5] for p in glob.glob(f"{RES}/assets/crazypc/items/*.json")}


def tag(name):
    ns, path = name.split(":")
    out, p = set(), f"{D}/{ns}/tags/item/{path}.json"
    if not os.path.exists(p):
        return None
    for v in json.load(open(p, encoding="utf-8"))["values"]:
        out |= (tag(v[1:]) or set()) if v.startswith("#") else {v}
    return out


def ok(ing, have):
    if ing.startswith("#"):
        t = tag(ing[1:])
        if ing.startswith("#c:") and re.search(r"/(iron|copper|gold)$", ing) and "raw_materials" in ing:
            return True                                                        # Tag von NeoForge
        return ing.startswith(("#minecraft:", "#c:rods/wooden", "#c:chests/")) if t is None else any(ok(v, have) for v in t)
    return not ing.startswith("crazypc:") or ing[8:] in have


recipes, bad = [], []
for p in sorted(glob.glob(f"{D}/crazypc/recipe/*.json")):
    r = json.load(open(p, encoding="utf-8"))
    ings = list(r["key"].values()) if "key" in r else [i.get("ingredient", i.get("base")) if isinstance(i, dict) else i for i in r["ingredients"]] if "ingredients" in r else [r["ingredient"]]
    if "pattern" in r and (len({len(x) for x in r["pattern"]}) > 1 or set("".join(r["pattern"])) - {" "} != set(r["key"])):
        bad.append(f"{os.path.basename(p)}: Muster passt nicht zu den Zutaten")
    for i in ings + [r["result"]["id"]]:
        if i.startswith("crazypc:") and i[8:] not in items:
            bad.append(f"{os.path.basename(p)}: {i} gibt es nicht")
    kind = r["type"].split(":")[1]
    recipes.append((p, set(ings), r["result"]["id"], kind if r["type"].startswith("crazypc:") and kind != "upgrade" else None))

have = set(FOUND) | {"rubber_resin"}
order, step = [], 0
while True:
    new = {out[8:] for _, ings, out, kind in recipes if out.startswith("crazypc:") and out[8:] not in have
           and (kind is None or {kind, "generator"} <= have) and all(ok(i, have) for i in ings)}
    if not new:
        break
    step += 1
    order.append(sorted(new))
    have |= new
missing = items - have - NO_RECIPE - {"conduit"}
if missing:
    bad.append("nicht herstellbar: " + ", ".join(sorted(missing)))
if "-v" in sys.argv:
    for i, names in enumerate(order, 1):
        print(i, ", ".join(names))
print("\n".join(bad) or f"Rezepte in Ordnung: {len(recipes)} Rezepte, alles in {step} Schritten herstellbar")
sys.exit(bool(bad))
