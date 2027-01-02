"""Erzeugt alle Rezepte von CrazyPC. Aufruf: python3 gen_recipes.py <src/main/resources>

Weg vom Rohstoff zum Computer: Erze und Harz → Mahlwerk, Ofen, Presse → Kleinteile und Platinen → Montageautomat → Chips und Bauteile.
Bis zum Montageautomaten reicht die Werkbank. Ob sich alles herstellen lässt, prüft check_recipes.py.
Die Holzrezepte (rubber_*) stammen aus Minecrafts Schwarzeiche und bleiben hier unangetastet, siehe design_wood.py.
"""
import glob
import json
import os
import sys

OUT = os.path.join(sys.argv[1], "data", "crazypc", "recipe")
os.makedirs(OUT, exist_ok=True)

M, X = "minecraft:", "crazypc:"
KEY = {  # Buchstaben in den Mustern unten
    "I": M + "iron_ingot", "G": M + "gold_ingot", "R": M + "redstone", "D": M + "diamond", "C": M + "copper_ingot", "g": M + "glass_pane",
    "N": M + "note_block", "O": M + "ender_pearl", "L": M + "lightning_rod", "b": M + "iron_bars", "X": M + "redstone_block", "p": M + "piston",
    "S": "#c:ingots/silver", "P": "#c:plates/iron", "W": "#c:wires/copper", "U": X + "rubber", "E": X + "plastic_sheet", "K": X + "small_parts",
    "H": X + "microchip", "1": X + "circuit_board_1", "2": X + "circuit_board_2", "3": X + "circuit_board_3", "Z": X + "solder"}
names = set()
extra = {}   # kommt in jedes Rezept, z. B. Bedingungen


def write(name, obj):
    assert name not in names, name
    names.add(name)
    with open(os.path.join(OUT, name + ".json"), "w", encoding="utf-8") as f:
        json.dump({**extra, **obj}, f, indent=2)
        f.write("\n")


def res(name, count):
    r = {"id": name if ":" in name else X + name}
    if count > 1:
        r["count"] = count
    return r


def full(i):
    return i if ":" in i else KEY[i] if i in KEY else X + i


def shaped(name, pattern, count=1, result=None, category="redstone", **extra):
    """Muster mit den Buchstaben aus KEY; weitere Buchstaben über extra (z. B. Q="tower")."""
    key = {c: full(extra[c]) if c in extra else KEY[c] for c in sorted(set("".join(pattern)) - {" "})}
    write(name, {"type": M + "crafting_shaped", "category": category, "key": key, "pattern": pattern, "result": res(result or name, count)})


def shapeless(name, items, count=1, result=None, category="misc"):
    write(name, {"type": M + "crafting_shapeless", "category": category, "ingredients": [full(i) for i in items], "result": res(result or name, count)})


def smelt(name, src, out, xp=0.5, blast=True):
    base = {"category": "misc", "experience": xp, "ingredient": full(src), "result": res(out, 1)}
    write(name + "_smelting", {"type": M + "smelting", "cookingtime": 200, **base})
    if blast:
        write(name + "_blasting", {"type": M + "blasting", "cookingtime": 100, **base})


def machine(kind, name, items, count=1, time=100, result=None):
    """items: Liste aus (Zutat, Anzahl)."""
    write(name + "_" + kind, {"type": X + kind, "ingredients": [{"ingredient": full(i), "count": n} for i, n in items],
                              "result": {"id": res(result or name, 1)["id"], "count": count}, "time": time})


# ================ Rohstoffe ================
for src, xp in (("raw_materials", 1.0), ("ores", 1.0), ("dusts", 0.7)):                          # Titan schmilzt nur im Schmelzofen
    kind = {"raw_materials": "raw", "ores": "ore", "dusts": "dust"}[src]
    write(f"titanium_ingot_from_{kind}_blasting", {"type": M + "blasting", "cookingtime": 200, "category": "misc", "experience": xp,
                                                   "ingredient": f"#c:{src}/titanium", "result": res("titanium_ingot", 1)})
for m in ("tin", "silver", "nickel"):
    smelt(f"{m}_ingot_from_raw", f"#c:raw_materials/{m}", f"{m}_ingot", 0.7)
    smelt(f"{m}_ingot_from_ore", f"#c:ores/{m}", f"{m}_ingot", 0.7)
    smelt(f"{m}_ingot_from_dust", f"#c:dusts/{m}", f"{m}_ingot")
for m in ("tin", "silver", "nickel", "titanium"):                                              # Nuggets wie bei Eisen und Gold
    shaped(f"{m}_ingot_from_nuggets", ["QQQ", "QQQ", "QQQ"], result=f"{m}_ingot", category="misc", Q=f"#c:nuggets/{m}")
    shapeless(f"{m}_nugget", [f"#c:ingots/{m}"], 9)
for m in ("iron", "copper", "gold"):
    smelt(f"{m}_ingot_from_dust", f"#c:dusts/{m}", M + f"{m}_ingot")
smelt("silicon", "#c:dusts/quartz", "silicon")
smelt("rubber", "rubber_resin", "rubber", 0.2, blast=False)

# ---- Mahlwerk: verdoppelt Erze
for m in ("iron", "copper", "gold", "tin", "silver", "nickel", "titanium"):
    machine("crusher", f"{m}_dust", [(f"#c:raw_materials/{m}", 1)], 2, 160)
machine("crusher", "coal_dust", [(M + "coal", 1)], 2, 80)
machine("crusher", "coal_dust_from_charcoal", [(M + "charcoal", 1)], 2, 80, "coal_dust")
machine("crusher", "quartz_dust", [(M + "quartz", 1)], 2, 100)
machine("crusher", "quartz_dust_from_sand", [("#minecraft:sand", 4)], 1, 160, "quartz_dust")
# Durchgebrannte Teile verwerten: etwa ein Viertel bis ein Drittel des wichtigsten Materials kommt zurück
for part, back, n in (("part", "microchip", 1), ("ram", M + "gold_nugget", 2), ("hdd", "iron_dust", 2), ("ssd", "silicon_wafer", 1), ("nvme", "silicon_wafer", 2),
                      ("gpu", "small_parts", 2), ("sound_card", "copper_wire", 2), ("fan", "plastic_granulate", 1), ("heatsink", "copper_dust", 2),
                      ("water_block", "copper_dust", 3)):
    machine("crusher", "recycle_" + part, [("broken_" + part, 1)], n, 200, back)

# ---- Presse
machine("press", "iron_plate", [(M + "iron_ingot", 1)], 1, 80)
machine("press", "titanium_plate", [("#c:ingots/titanium", 1)], 1, 160)
machine("press", "copper_wire", [(M + "copper_ingot", 1)], 3, 80)
machine("press", "solder", [("#c:ingots/tin", 1)], 4, 80)
machine("press", "plastic_sheet", [("plastic_granulate", 1)], 1, 60)
machine("press", "silicon_wafer", [("#c:silicon", 1)], 2, 120)

# ---- Harzpresse: Harz auch ohne Harzstelle am Baum
machine("extractor", "rubber_resin", [("#crazypc:rubber_logs", 1)], 1, 160)

# ---- Zwischenteile von Hand
shaped("resin_knife", [" I", "T "], T=M + "stick", category="equipment")
shapeless("plastic_granulate", ["rubber_resin", "#c:dusts/coal"], 2)
shapeless("small_parts", ["W", "W", "E", "R"], 4)
shaped("circuit_board_1", ["KZK", "WWW", "EEE"], category="misc")

# ---- Montageautomat: Platinen (Stufe 1 hier günstiger) und Chips
machine("assembler", "circuit_board_1", [("K", 2), ("W", 2), ("Z", 1), ("E", 2)], 2, 100)
machine("assembler", "circuit_board_2", [("1", 1), ("H", 1), ("S", 1), ("K", 2), ("Z", 1)], 1, 160)
machine("assembler", "circuit_board_3", [("2", 1), ("H", 2), ("G", 2), ("D", 1), ("Z", 2)], 1, 240)
machine("assembler", "microchip", [("silicon_wafer", 1), ("Z", 1), ("R", 1), ("W", 1)], 1, 100)

# ================ Maschinen und Strom ================
shaped("generator", ["III", "CFC", "IRI"], F=M + "furnace")
shaped("heat_generator", ["PYP", "V1V", "PWP"], Y=M + "blaze_rod", V=M + "magma_block")
shaped("void_generator", ["PYP", "V2V", "PTP"], Y=M + "ender_eye", V=M + "purpur_block", T=M + "end_rod")
shaped("solar_panel", ["ggg", "QQQ", "PWP"], 2, Q="silicon_wafer")
shaped("crusher", ["FpF", "IRI", "III"], F=M + "flint")
shaped("press", ["IpI", "ITI", "IRI"], T=M + "smooth_stone")
shaped("extractor", ["IpI", "gBg", "IRI"], B=M + "bucket")
shaped("assembler", ["P1P", "WTW", "UpU"], T=M + "crafting_table")
# Schmelzofen: 1 Kern, 1 Anschluss, 6 Wände; die Blöcke jeder Stufe entstehen aus denen der vorigen
shaped("smelter_wall_1", ["PQP", "QTQ", "PQP"], 2, Q=M + "cobblestone", T=M + "smooth_stone", category="building")
shaped("smelter_core_1", ["PgP", "1FK", "PTP"], F=M + "furnace", T=M + "smooth_stone")
shaped("smelter_port_1", ["WKW", "KQK", "WRW"], Q="smelter_wall_1")
shaped("smelter_wall_2", ["QTQ", "PNP", "QTQ"], 4, Q="smelter_wall_1", T=M + "smooth_stone", N="#c:ingots/nickel", category="building")
shaped("smelter_core_2", ["PTP", "2QH", "PTP"], Q="smelter_core_1", T="electromagnet")
shaped("smelter_port_2", ["PWP", "1QU", "PWP"], Q="smelter_port_1")
shaped("smelter_wall_3", ["QEQ", "SKS", "QEQ"], 4, Q="smelter_wall_2", category="building")
shaped("smelter_core_3", ["TYT", "3QH", "TYT"], Q="smelter_core_2", T="#c:plates/titanium", Y="electromagnet")
shaped("smelter_port_3", ["EWE", "2QH", "EWE"], Q="smelter_port_2")
shaped("power_cell", ["PXP", "S1S", "PXP"])
shaped("wrench", ["P P", " U ", " P "], category="equipment")

# ================ Bauteile (Montageautomat, jede Stufe baut auf der vorigen auf) ================
machine("assembler", "cpu_1", [("H", 2), ("1", 1), ("Z", 1)], 1, 160)
machine("assembler", "cpu_2", [("cpu_1", 1), ("H", 3), ("2", 1), ("S", 1)], 1, 240)
machine("assembler", "cpu_3", [("cpu_2", 1), ("H", 4), ("3", 1), ("D", 1)], 1, 400)
machine("assembler", "ram_1", [("H", 1), ("1", 1), (M + "gold_nugget", 3)], 1, 120)
machine("assembler", "ram_2", [("ram_1", 1), ("H", 2), ("S", 1), ("Z", 1)], 1, 200)
machine("assembler", "ram_3", [("ram_2", 1), ("H", 4), ("G", 2), ("D", 1)], 1, 320)
machine("assembler", "gpu_1", [("H", 2), ("1", 1), ("fan", 1), ("K", 2)], 1, 160)
machine("assembler", "gpu_2", [("gpu_1", 1), ("H", 3), ("2", 1), ("heatsink", 1)], 1, 240)
machine("assembler", "gpu_3", [("gpu_2", 1), ("H", 4), ("3", 1), ("D", 1)], 1, 400)
machine("assembler", "sound_card_1", [("H", 1), ("1", 1), (M + "note_block", 1)], 1, 120)
machine("assembler", "sound_card_2", [("sound_card_1", 1), ("H", 2), ("S", 1), ("K", 2)], 1, 200)
machine("assembler", "sound_card_3", [("sound_card_2", 1), ("H", 2), ("2", 1), ("G", 2)], 1, 320)
machine("assembler", "ssd", [("H", 2), ("1", 1), ("E", 1)], 1, 160)
machine("assembler", "nvme", [("ssd", 1), ("H", 3), ("2", 1), ("D", 1)], 1, 320)
machine("assembler", "server_blade", [("2", 1), ("P", 3), ("K", 2)], 1, 200)
machine("assembler", "conduit_upgrade_1", [("1", 1), ("P", 1), ("U", 1)], 1, 100)
machine("assembler", "conduit_upgrade_2", [("conduit_upgrade_1", 1), ("H", 1), ("S", 2)], 1, 160)
machine("assembler", "conduit_upgrade_3", [("conduit_upgrade_2", 1), ("H", 2), ("D", 1)], 1, 240)
machine("assembler", "machine_upgrade_speed", [("1", 1), ("P", 2), ("electric_motor", 1), ("R", 4)], 1, 160)
machine("assembler", "machine_upgrade_factory", [("1", 1), ("P", 2), ("H", 1), ("K", 4)], 1, 200)
machine("assembler", "machine_upgrade_eco", [("1", 1), ("P", 2), ("H", 1), ("S", 2)], 1, 160)
machine("assembler", "smelter_upgrade_fuel", [("K", 1), ("P", 2), (M + "brick", 4), ("b", 2)], 1, 160)
machine("assembler", "smelter_upgrade_insulation", [("K", 2), ("P", 2), ("#minecraft:wool", 4), ("E", 2)], 1, 160)
machine("assembler", "pipe_computer", [("H", 1), ("1", 1), ("P", 1), (M + "hopper", 1)], 1, 160)
shaped("hdd", ["PPP", "K1K", "PPP"])
shaped("fan", ["E E", " K ", "E E"])
shaped("heatsink", ["C C", "CCC"])

# ================ Medien und Oberflächen ================
shapeless("manual", [M + "book", "R"])
shapeless("floppy_disk", ["E", "R", M + "iron_nugget"])
shaped("usb_stick_1", ["K", "H", "E"], category="misc")
shaped("usb_stick_2", ["SHS", " Q "], Q="usb_stick_1", category="misc")
shaped("usb_stick_3", ["DHD", " Q "], Q="usb_stick_2", category="misc")
for t in (1, 2, 3):
    machine("assembler", f"interface_stick_{t}", [(f"usb_stick_{t}", 1), ("H", t), (str(t), 1)], 1, 120 + 80 * t)
machine("assembler", "plan_stick", [("usb_stick_3", 1), ("3", 2), ("H", 8), ("D", 4)], 1, 600)

# ================ Computer und Zubehör ================
shaped("computer", ["EEE", "EgE", "P1P"])
shaped("advanced_computer", ["GgG", "PQP", "P2P"], Q="computer")
shaped("tower", ["PEP", "P1P", "PKP"])
shaped("monitor", ["EEE", "EgE", "KEK"])
shaped("advanced_monitor", ["EGE", "GQG", "K1K"], Q="monitor")
shaped("expandable_monitor", ["WKW", "KQK", "WKW"], Q="monitor")
shaped("advanced_expandable_monitor", ["WKW", "KQK", "WKW"], Q="advanced_monitor")
shaped("monitor_stand", [" P ", " P ", "PPP"], category="misc")
shaped("keyboard", ["BBB", "EKE"], B=M + "stone_button")
shaped("wireless_keyboard", [" L ", "HKH", "EkE"], k="keyboard")
shaped("disk_drive", ["PPP", "PKP", "P1P"])
shaped("floppy_array", ["PQP", "K1K", "PQP"], Q="disk_drive")
shaped("usb_hub", ["KQK", "E1E"], Q="disk_drive")
shaped("speaker", ["EEE", "ENE", "WKW"])
shaped("subwoofer", ["PQP", "PNP", "PKP"], Q="speaker")
shaped("shelf_speaker", ["LNL", "LKL"], L="#minecraft:planks")
shaped("studio_monitor", ["EKE", "EQE", "EGE"], Q="speaker")
shaped("panel_speaker", ["PbP", "ENE", "PWP"], 2)
shaped("soundbar", ["EEE", "NWN", "PPP"])
shaped("guitar_amp", ["KWK", "LQL", "LLL"], Q="speaker", L=M + "leather")
shaped("horn_speaker", ["II ", "INW", "II "])
shaped("tower_speaker", ["LKL", "LQL", "LCL"], Q="speaker", L="#minecraft:planks")
shaped("line_array", ["PIP", "QWQ", "PIP"], Q="speaker")
shaped("stage_speaker", ["PQP", "QbQ", "PQP"], 2, Q="speaker")
shaped("stage_subwoofer", ["PPP", "PQP", "PbP"], Q="subwoofer")
shaped("radio", ["WEE", "KQK", "E1E"], Q="speaker")
shaped("microphone", [" b ", "KNK", "P1P"])
shaped("microphone_stand", ["Q", "I", "P"], Q="microphone")
shaped("adapter", ["KWK", "P1P", "KWK"])
shaped("chat_station", ["EgE", "KHK", "P1P"])
shaped("sensor_station", [" L ", "gHg", "P1P"])
shaped("power_meter", ["PgP", "WHW", "P1P"])
shaped("holo_projector", [" g ", "GHG", "P2P"])
shaped("holo_table", ["ggg", "GHG", "P2P"])
shaped("player_locker", ["PTP", "g1g", "PHP"], T=M + "chest")

shaped("expansion_unit", ["PEP", "121", "PWP"])

shaped("card_reader", ["EgE", "WHW", "P1P"])
shaped("keypad", ["BBB", "BgB", "P1P"], B=M + "stone_button")
shaped("keycard", ["EEE", "WHW"], 4)
shaped("security_card", ["EHE", "EWE"], 4)
shapeless("dimension_shard", ["O", M + "amethyst_shard", M + "amethyst_shard", M + "amethyst_shard"], 4)

shaped("printer", ["EgE", "KpK", "P1P"])
shaped("plan_paper", ["QQQ", "QBQ", "QQQ"], 8, category="misc", Q=M + "paper", B=M + "blue_dye")
shaped("phone", ["ENE", "KHK", "E1E"])
shaped("accelerator", ["HDH", "W2W", "PKP"])
shaped("tablet", ["EgE", "WHW", "EQE"], Q="radio_modem")

shaped("rail_switch", ["KpK", "TRT", "P1P"], T=M + "rail")
shaped("rail_sensor", ["WgW", "KTK", "P1P"], T=M + "rail")
shaped("rail_stop", ["PpP", "KTK", "P1P"], T=M + "rail")
shaped("rail_signal", ["PgP", "WHW", " I "])
shaped("rail_crossing", ["g I", "HpI", "P1P"])
shaped("ticket_machine", ["EgE", "HTK", "P1P"], T=M + "chest")
shaped("ticket_gate", ["H E", "gpg", "P1P"])

# ---- Elektrische Züge: brauchen Nickel; in den Einstellungen abschaltbar
extra = {"neoforge:conditions": [{"type": "crazypc:trains_enabled"}]}
machine("assembler", "electromagnet", [("#c:ingots/nickel", 1), ("W", 4)], 1, 120)
machine("assembler", "electric_motor", [("electromagnet", 2), ("P", 2), ("K", 2), ("1", 1)], 1, 200)
machine("assembler", "current_collector", [("#c:ingots/nickel", 1), (M + "copper_ingot", 2), ("U", 1)], 1, 100)
shaped("locomotive", ["PHP", "BFB", "ACA"], B="power_cell", F=M + "furnace_minecart", A="electric_motor", C="current_collector")
shaped("auto_locomotive", ["PQP", "BFB", "ACA"], Q="computer", B="power_cell", F=M + "furnace_minecart", A="electric_motor", C="current_collector")
shaped("wagon", ["PTP", "PTP", "KFK"], T="#c:chests/wooden", F=M + "minecart")
shaped("coupler", ["  P", " I ", "P  "], category="equipment")
shaped("electric_rail", ["TTT", "WNW", "TTT"], 6, T=M + "rail", N="#c:ingots/nickel")
shaped("fast_rail", ["TNT", "TMT", "TNT"], 4, T="electric_rail", N="#c:ingots/nickel", M="electromagnet")
shaped("station_rail", ["PNP", "KTK", "P1P"], T="electric_rail", N="#c:ingots/nickel")
shaped("train_control", ["PgP", "2H2", "PNP"], N="#c:ingots/nickel")
shaped("cart_loader", ["PoP", "KMK", "P1P"], o=M + "hopper", M="electromagnet")
shaped("cart_unloader", ["P1P", "KMK", "PoP"], o=M + "hopper", M="electromagnet")
extra = {}

# ================ Leitungen ================
shaped("network_cable_white", ["UUU", "WWW", "UUU"], 8)
shaped("power_cable", ["UUU", "CRC", "UUU"], 8)
shaped("redstone_conduit", ["UUU", "RWR", "UUU"], 8)
shaped("water_pipe", ["CUC", "ggg", "CUC"], 8)
shaped("item_pipe", ["PUP", "gTg", "PUP"], 8, T=M + "hopper")
shaped("cable_adapter", ["UKU"], 2)
shaped("facade", ["PUP", "U U", "PUP"], 8, category="building")
DYES = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan",
        "purple", "blue", "brown", "green", "red", "black"]
for dye in DYES:
    cable = f"network_cable_{dye}"
    shapeless(f"{cable}_dyed", ["#crazypc:network_cables", M + f"{dye}_dye"], result=cable)
    shaped(f"{cable}_dyed_8", ["QQQ", "QTQ", "QQQ"], 8, cable, "misc", Q="#crazypc:network_cables", T=M + f"{dye}_dye")

# ================ Netzwerk, Server und Sicherheit ================
shaped("network_switch", ["PPP", "W1W", "KHK"])
shaped("network_router", ["PKP", "W2W", "HHH"])
shaped("network_bridge", ["PQP", "W1W", "KHK"], Q="radio_modem")
shaped("network_storage", ["PQP", "Q2Q", "PHP"], Q="hdd")
shaped("security_block", ["PTP", "H2H", "PDP"], T=M + "shield")
shaped("server_rack", ["PPP", "b1b", "PXP"])
shaped("server_console", ["PQP", "K1K", "PPP"], Q="monitor")
shaped("holo_console", ["gHg", "DQD", "G3G"], Q="server_console")

# ================ Wasserkühlung ================
shaped("pump", ["CTC", "CpC", "CKC"], T=M + "bucket")
shaped("radiator", ["PbP", "bTb", "PbP"], T=M + "copper_block")
shaped("water_block", ["CgC", "CQC"], Q="heatsink")
shaped("tank", ["IgI", "gTg", "IgI"], 2, T=M + "bucket")
shapeless("coolant", [M + "water_bucket", M + "snowball", M + "snowball", M + "lapis_lazuli", "E"], 2)

# ================ Ender-Netz (Funk) ================
shaped("radio_modem", [" L ", "KOK", "P1P"])
shaped("radio_antenna", ["CLC", "CQC", "PGP"], Q="radio_modem")
shaped("radio_mast", ["PQP", "TXT", "TTT"], Q="radio_antenna", T=M + "white_concrete")
shaped("radio_mast_segment", ["b b", "bTb", "b b"], 4, T=M + "ladder")
shaped("radio_mast_top", ["LTL", "bQb", "b b"], T=M + "ender_eye", Q="radio_antenna")
shaped("ender_transmitter", ["TYT", "VQV", "B3B"], T=M + "end_rod", Y=M + "ender_eye", V=M + "purpur_block", Q="radio_antenna", B=M + "obsidian")

# ================ GPS-Bodenstation ================
shaped("gps_foundation", ["QQQ", "QPQ", "QQQ"], 16, category="building", Q=M + "gray_concrete")
shaped("gps_port", ["CWC", "KQK", "CWC"], Q="gps_foundation")
shaped("gps_console", ["gHg", "K2K", "PWP"])
shaped("gps_clock", ["S3S", "HTH", "SXS"], T=M + "clock")
shaped("gps_amplifier", ["CHC", "L3L", "CXC"])
shaped("gps_rail", ["bCb", "bWb", "bCb"], 4)
shaped("gps_mast", ["b b", " I ", "b b"], 8)
shaped("gps_head", ["P3P", "pXp", "PGP"])
shaped("gps_segment", ["PPP", "CWC"], 8)

# ================ Roboter ================
shaped("robot", ["PQP", "WTW", "S2S"], S=M + "piston", Q="computer", T=M + "chest")
shaped("robot_battery", ["ESE", "X1X", "ESE"])
shaped("robot_radio", ["ELE", "H1H", "ESE"])
shaped("robot_chunks", ["EYE", "H3H", "ESE"], Y=M + "ender_eye")
shaped("robot_sensor", ["EQE", "H1H", "ESE"], Q=M + "spyglass")

# ================ Rüstung: aus Netherit-Rüstung aufgewertet, dazu 17 Panzerplatten, also 34 Titan und 17 Diamanten ================
def upgrade(name, items):
    """Formlos; Verzauberungen und Name des Rüstungsteils bleiben. Buchstaben aus KEY oder Item-Namen."""
    write(name, {"type": X + "upgrade", "category": "equipment", "ingredients": [full(KEY.get(i, i)) for i in items], "result": res(name, 1)})


machine("assembler", "armor_plate", [("#c:plates/titanium", 2), ("#c:ingots/nickel", 1), ("E", 2), ("D", 1)], 1, 300)
upgrade("visor_helmet", [M + "netherite_helmet"] + ["armor_plate"] * 3 + ["H", "g", "2", "K", "K"])
upgrade("suit_chestplate", [M + "netherite_chestplate"] + ["armor_plate"] * 5 + ["3", "power_cell", "cpu_2"])
upgrade("suit_leggings", [M + "netherite_leggings"] + ["armor_plate"] * 5 + ["2", "K", "K"])
upgrade("suit_boots", [M + "netherite_boots"] + ["armor_plate"] * 4 + ["1", "p", "K", "K"])
shaped("helmet_screen", ["PHP", "WQW", "ESE"], Q="advanced_monitor")
upgrade("screen_helmet", ["visor_helmet", "helmet_screen"])
for name, a, b in (("night", M + "golden_carrot", "g"), ("warner", M + "bell", "H"), ("scanner", M + "spyglass", "O"), ("magnet", M + "lodestone", "X"),
                   ("shield", M + "shield", "D"), ("speed", M + "sugar", "p"), ("jump", M + "rabbit_foot", "p"), ("locker", M + "ender_chest", "H")):
    shaped("suit_" + name, ["TAT", "B2B", "ESE"], T="titanium_plate", A=a, B=full(b))
shaped("suit_charger", ["EWE", "XQX", "P2P"], Q="power_cell")

# Rezepte, die es hier nicht mehr gibt, verschwinden; Holz bleibt
for old in glob.glob(os.path.join(OUT, "*.json")):
    name = os.path.basename(old)[:-5]
    if name not in names and not name.startswith(("rubber_", "stripped_rubber_")):
        os.remove(old)
        print("entfernt:", name)
print("Rezepte fertig:", len(names))
