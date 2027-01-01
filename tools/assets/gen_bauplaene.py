"""Baut die mitgelieferten Baupläne: Scherze für die Truhen des Datenbunkers und den Brunnen für die Ausstellung.

Aufruf: python3 gen_bauplaene.py <src/main/resources>
Erzeugt data/crazypc/bauplaene/<Kennung>.schem (Inhalt im Format des Konstruktionsblocks, das liest PlanReader auch).
gen_bunker.py holt sich hier die Angaben für die Beutetabellen. Nur Blöcke, die es in allen unterstützten Versionen gibt.
"""
import hashlib
import os
import sys

import nbt

DATA_VERSION = 3955   # Minecraft 1.21.1; neuere Versionen rechnen selbst um


def villa():
    """„Traumvilla mit Pool“: eine Erdhütte, der Pool ist ein leerer Kessel."""
    b = {}
    for x in range(5):
        for z in range(5):
            for y in range(3):
                if x in (0, 4) or z in (0, 4):
                    b[x, y, z] = "dirt"
            b[x, 3, z] = "oak_slab[type=bottom,waterlogged=false]"
    door = "oak_door[facing=south,half=%s,hinge=left,open=false,powered=false]"
    b[2, 0, 0], b[2, 1, 0] = door % "lower", door % "upper"
    b[7, 0, 1] = "cauldron"
    b[2, 0, 3] = "torch"
    return b


def tresor():
    """„Einbruchsicherer Tresor“: vorne eine Eisentür, hinten fehlt die Wand."""
    b = {(x, y, 0): "stone_bricks" for x in range(7) for y in range(5)}
    b.update({(x, y, 1): "stone_bricks" for x in (0, 6) for y in range(5)})
    door = "iron_door[facing=south,half=%s,hinge=left,open=false,powered=false]"
    b[3, 0, 0], b[3, 1, 0] = door % "lower", door % "upper"
    b[3, 0, 3] = "chest[facing=south,type=single,waterlogged=false]"
    return b


def bild(rows, colors):
    """Senkrechtes Bild, die erste Zeile ist oben."""
    return {(x, len(rows) - 1 - i, 0): colors[c] for i, row in enumerate(rows) for x, c in enumerate(row) if c != "."}


def farm():
    """„Automatische Diamantenfarm“: ein Gesicht, das die Zunge herausstreckt."""
    return bild(["...yyyyy...", ".yyyyyyyyy.", ".yyyyyyyyy.", "yyykyyykyyy", "yyykyyykyyy", "yyyyyyyyyyy", "ykyyyyyyyky",
                 "yykkkkkkkyy", ".yyyrrryyy.", ".yyyrrryyy.", "....rrr...."],
                {"y": "yellow_concrete", "k": "black_concrete", "r": "red_concrete"})


def treppe():
    """„Treppe zum Mond“: hört nach zwölf Stufen auf."""
    b = {}
    for i in range(12):
        b[0, i, i] = "oak_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]"
        if i:
            b[0, i - 1, i] = "cobblestone"
    b[0, 11, 12] = "cobblestone"
    b[0, 12, 12] = "torch"
    return b


def computer():
    """„Supercomputer 9000“: ein riesiger Bildschirm mit Absturzmeldung."""
    b = bild(["ggggggggggg", "gbbbbbbbbbg", "gbbwbbbwbbg", "gbbbbbbbbbg", "gbbwwwwwbbg", "gbwbbbbbwbg", "gbbbbbbbbbg", "ggggggggggg",
              ".....g.....", "...ggggg..."], {"g": "gray_concrete", "b": "blue_concrete", "w": "white_concrete"})
    return b


def brunnen():
    """„Brunnen“: baut der Roboter in der Ausstellung."""
    b = {(x, 0, z): "cobblestone" for x in range(3) for z in range(3) if (x, z) != (1, 1)}
    b.update({(x, y, z): "oak_fence" for x in (0, 2) for z in (0, 2) for y in (1, 2)})
    b.update({(x, 3, z): "oak_slab[type=bottom,waterlogged=false]" for x in range(3) for z in range(3)})
    b[1, 3, 1] = "oak_planks"
    b[1, 4, 1] = "lantern[hanging=false,waterlogged=false]"
    return b


# Name auf dem Blatt (Englisch steht in lang/en_us.json unter crazypc.plan.<Kennung>)
PLANS = {"Traumvilla mit Pool": villa, "Einbruchsicherer Tresor": tresor, "Automatische Diamantenfarm": farm,
         "Treppe zum Mond": treppe, "Supercomputer 9000": computer}
AUSSTELLUNG = {"Brunnen": brunnen}


def kennung(name):
    return hashlib.md5(("crazypc:" + name).encode()).hexdigest()


def size(b):
    return [max(p[i] for p in b) + 1 for i in range(3)]


def infos(plans=PLANS):
    """Baustein crazypc:plan für jeden Plan."""
    out = []
    for name, make in plans.items():
        b = make()
        w, h, l = size(b)
        out.append({"id": kennung(name), "name": name, "width": w, "height": h, "length": l, "blocks": len(b)})
    return out


def state(text):
    name, _, props = text.rstrip("]").partition("[")
    s = {"Name": "minecraft:" + name}
    if props:
        s["Properties"] = dict(p.split("=") for p in props.split(","))
    return s


def main(res):
    folder = os.path.join(res, "data", "crazypc", "bauplaene")
    os.makedirs(folder, exist_ok=True)
    for name, make in {**PLANS, **AUSSTELLUNG}.items():
        b = make()
        names = sorted(set(b.values()))
        nbt.save(os.path.join(folder, kennung(name) + ".schem"), {
            "DataVersion": DATA_VERSION, "size": size(b), "palette": [state(n) for n in names],
            "blocks": [{"pos": list(p), "state": names.index(n)} for p, n in sorted(b.items())], "entities": []})
        print(kennung(name), name, size(b), len(b))


if __name__ == "__main__":
    main(sys.argv[1])
