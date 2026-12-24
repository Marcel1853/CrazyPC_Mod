"""Sucht in allen Blockmodellen Flächen, die in derselben Ebene übereinanderliegen (Flackern), und zerschneidet sie.

Aufruf: python3 fix_flicker.py <src/main/resources> [--nur-pruefen]
Neue Modelle bekommen das schon beim Schreiben (model_kit.write_model); hier für alle vorhandenen.
"""
import copy
import glob
import json
import os
import sys

from model_kit import untangle

root = os.path.join(sys.argv[1], "assets/crazypc/models/block")
found = 0
for path in sorted(glob.glob(root + "/**/*.json", recursive=True)):
    model = json.load(open(path, encoding="utf-8"))
    if not model.get("elements") or path.endswith("_ore.json"):   # Erze: durchsichtige Schicht genau auf dem Stein, gewollt
        continue
    new = untangle(copy.deepcopy(model["elements"]))
    if new == model["elements"]:
        continue
    found += 1
    print(os.path.relpath(path, root), len(model["elements"]), "→", len(new), "Teile")
    if "--nur-pruefen" not in sys.argv:
        model["elements"] = new
        with open(path, "w", encoding="utf-8") as f:
            json.dump(model, f, indent=2, ensure_ascii=False)
print("Flackern:", found, "Modelle betroffen" if found else "nichts gefunden")
sys.exit(1 if found and "--nur-pruefen" in sys.argv else 0)
