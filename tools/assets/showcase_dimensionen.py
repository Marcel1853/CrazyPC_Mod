"""Gegenstationen der Ausstellung im Nether und im End (showcase_nether.txt, showcase_end.txt). Wird von gen_showcase.py aufgerufen.
Nether: gezählt vom Portalblock unten links (Portal quer, Raum nach Süden). End: gezählt von der Mitte der Ankunftsplattform."""

TAG = 'Tags:["crazypc_showcase"]'


def schild(x, y, z, key, s, c="white"):
    return f'summon text_display ~{x} ~{y} ~{z} {{{TAG},billboard:"center",line_width:260,text:{{translate:"{key}",color:"{c}"}},transformation:{{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[{s}f,{s}f,{s}f]}}}}'


def sender(x, y, z):
    return [f"setblock ~{x} ~{y - 1} ~{z} crazypc:creative_energy",
            f'setblock ~{x} ~{y} ~{z} crazypc:ender_transmitter{{Fuel:"minecraft:ender_pearl=64=0;minecraft:blaze_rod=64=0;"}}']


def rechner(x, y, z, seite, nbt):
    return [f"setblock ~{x} ~{y - 1} ~{z} crazypc:creative_energy", f"setblock ~{x} ~{y} ~{z} crazypc:computer[facing={seite}]{nbt}"]


def anker(x, y, z):
    """Der Chunk-Anker neben dem Computer hält die Station geladen, auch wenn niemand da ist."""
    return [f"setblock ~{x} ~{y - 1} ~{z} crazypc:creative_energy", f"setblock ~{x} ~{y} ~{z} crazypc:chunk_anchor"]


def bauen(tr, pc_nbt, ziel):
    o = ["fill ~-5 ~-1 ~-3 ~6 ~6 ~9 minecraft:polished_blackstone_bricks hollow",
         "fill ~-1 ~-1 ~ ~2 ~3 ~ minecraft:obsidian",
         "fill ~ ~ ~ ~1 ~2 ~ minecraft:nether_portal[axis=x] strict"]
    o += [f"setblock ~{x} ~6 ~{z} minecraft:sea_lantern" for x in (-2, 3) for z in (3, 7)]
    o += sender(0, 0, 7) + rechner(1, 0, 7, "north", pc_nbt("ender Nether", 2)) + anker(2, 0, 7)
    o += [f"setblock ~{x} ~{y} ~7 crazypc:advanced_expandable_monitor[facing=north]" for x in range(3) for y in (1, 2)]
    o += [schild(1.5, 3.8, 6.9, tr("Gegenstation im Nether"), 1.3, "gold")]
    open(ziel + "showcase_nether.txt", "w", encoding="utf-8").write("\n".join(o) + "\n")

    o = ["fill ~3 ~ ~-3 ~8 ~5 ~8 minecraft:air", "fill ~3 ~-1 ~-3 ~8 ~-1 ~8 minecraft:purpur_block",
         "fill ~8 ~ ~-3 ~8 ~ ~8 minecraft:purpur_slab", "fill ~3 ~ ~8 ~8 ~ ~8 minecraft:purpur_slab", "fill ~3 ~ ~-3 ~8 ~ ~-3 minecraft:purpur_slab"]
    o += [f"setblock ~{x} ~-1 ~{z} minecraft:sea_lantern" for x, z in ((4, -2), (4, 2), (3, 6))]
    o += sender(7, 0, 1) + rechner(7, 0, 0, "west", pc_nbt("ender End", 2)) + anker(7, 0, -1)
    o += [f"setblock ~7 ~{y} ~{z} crazypc:advanced_expandable_monitor[facing=west]" for z in (-1, 0, 1) for y in (1, 2)]
    for a, b, f in ((0, 0, "south"), (1, 0, "south"), (2, 0, "south"), (0, 1, "east"), (2, 1, "west"), (0, 2, "north"), (1, 2, "north"), (2, 2, "north")):
        o.append(f"setblock ~{4 + a} ~ ~{4 + b} minecraft:end_portal_frame[facing={f},eye=true]")
    o += ["setblock ~5 ~ ~5 minecraft:end_portal", schild(6.9, 3.8, .5, tr("Gegenstation im End"), 1.3, "gold"), schild(5.5, 1.9, 5.5, tr("Zurück zum Spawnpunkt"), .9)]
    open(ziel + "showcase_end.txt", "w", encoding="utf-8").write("\n".join(o) + "\n")
