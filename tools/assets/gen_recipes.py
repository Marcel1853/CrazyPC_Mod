"""Erzeugt die Rezepte von CrazyPC (nur Vanilla-Zutaten). Aufruf: python3 gen_recipes.py <src/main/resources>"""
import json, os, sys

OUT = os.path.join(sys.argv[1], "data", "crazypc", "recipe")
os.makedirs(OUT, exist_ok=True)

M = "minecraft:"
I, G, R, Q, D = M + "iron_ingot", M + "gold_ingot", M + "redstone", M + "quartz", M + "diamond"
P, C = M + "glass_pane", M + "copper_ingot"


def shaped(name, pattern, key, count=1, category="redstone", result_name=None):
    result = {"id": f"crazypc:{result_name or name}"}
    if count > 1:
        result["count"] = count
    write(name, {"type": M + "crafting_shaped", "category": category, "key": key, "pattern": pattern, "result": result})


def shapeless(name, ingredients, count=1, category="redstone", result_name=None):
    result = {"id": f"crazypc:{result_name or name}"}
    if count > 1:
        result["count"] = count
    write(name, {"type": M + "crafting_shapeless", "category": category, "ingredients": ingredients, "result": result})


def write(name, obj):
    with open(os.path.join(OUT, name + ".json"), "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


# ---- Blöcke
shaped("computer", ["III", "IPI", "IRI"], {"I": I, "P": P, "R": R})
# Advanced All-in-One: Computer mit Gold und Diamant aufgewertet (bessere Kühlung)
shaped("advanced_computer", ["GDG", "GCG", "GRG"], {"G": G, "D": D, "C": "crazypc:computer", "R": R})
# Tower: Gehäuse ohne Bildschirm, braucht einen Monitor
shaped("tower", ["III", "IRI", "ICI"], {"I": I, "R": R, "C": C})
shaped("monitor", ["III", "IPI", "III"], {"I": I, "P": P})
shaped("advanced_monitor", ["GGG", "GPG", "GRG"], {"G": G, "P": P, "R": R})
shaped("monitor_stand", [" I ", " I ", "III"], {"I": I}, category="misc")
shaped("keyboard", ["BBB", "IRI"], {"B": M + "stone_button", "I": I, "R": R})
shaped("disk_drive", ["III", "IRI", "IRI"], {"I": I, "R": R})
shaped("floppy_array", ["IDI", "GDG", "IDI"], {"I": I, "D": "crazypc:disk_drive", "G": G})
shaped("usb_hub", ["QDQ", "IRI"], {"Q": Q, "D": "crazypc:disk_drive", "I": I, "R": R})
shaped("speaker", ["III", "INI", "IRI"], {"I": I, "N": M + "note_block", "R": R})
shaped("subwoofer", ["ISI", "INI", "IRI"], {"I": I, "S": "crazypc:speaker", "N": M + "note_block", "R": R})
shapeless("floppy_disk", [M + "paper", R, M + "iron_nugget"], category="misc")

# ---- Handbuch: Buch + Redstone (billig, damit man es als Erstes bauen kann)
shapeless("manual", [M + "book", R], category="misc")

# ---- USB-Sticks: jede Stufe baut auf der vorigen auf
shaped("usb_stick_1", [" N ", "RQR", " R "], {"N": M + "iron_nugget", "R": R, "Q": Q}, category="misc")
shaped("usb_stick_2", [" N ", "GUG", " R "], {"N": M + "iron_nugget", "G": G, "U": "crazypc:usb_stick_1", "R": R}, category="misc")
shaped("usb_stick_3", [" N ", "DUD", " R "], {"N": M + "iron_nugget", "D": D, "U": "crazypc:usb_stick_2", "R": R}, category="misc")

# ---- CPU: jede Stufe baut auf der vorigen auf
shaped("cpu_1", ["RQR", "QIQ", "RQR"], {"R": R, "Q": Q, "I": I})
shaped("cpu_2", ["RQR", "QCQ", "RGR"], {"R": R, "Q": Q, "C": "crazypc:cpu_1", "G": G})
shaped("cpu_3", ["DQD", "QCQ", "DQD"], {"D": D, "Q": Q, "C": "crazypc:cpu_2"})

# ---- Grafikkarte: Glas (Bild) + Gold + Redstone; höhere Stufen bauen auf der vorigen auf
shaped("gpu_1", ["IPI", "RQR", "NNN"], {"I": I, "P": P, "R": R, "Q": Q, "N": M + "gold_nugget"})
shaped("gpu_2", ["GPG", "RCR", "GGG"], {"G": G, "P": P, "R": R, "C": "crazypc:gpu_1"})
shaped("gpu_3", ["DPD", "RCR", "GDG"], {"D": D, "P": P, "R": R, "C": "crazypc:gpu_2", "G": G})

# ---- RAM
shaped("ram_1", ["RRR", "NNN"], {"R": R, "N": M + "gold_nugget"})
shaped("ram_2", ["RMR", "GGG"], {"R": R, "M": "crazypc:ram_1", "G": G})
shaped("ram_3", ["DMD", "GGG"], {"D": D, "M": "crazypc:ram_2", "G": G})

# ---- Speicher: HDD (groß, langsam) → SSD (schnell) → NVMe (groß und sehr schnell)
shaped("hdd", ["III", "IRI", "ICI"], {"I": I, "R": R, "C": M + "comparator"})
shaped("ssd", ["NQN", "RRR", "NQN"], {"N": M + "iron_nugget", "Q": Q, "R": R})
shaped("nvme", ["GDG", "SRS"], {"G": G, "D": D, "S": "crazypc:ssd", "R": R})

# ---- Kühlung
shaped("fan", ["I I", " R ", "I I"], {"I": I, "R": R})
shaped("heatsink", ["C C", "CCC"], {"C": C})

# ---- Netzwerk: weißes Kabel aus Faden, Kupfer und Redstone; umfärben mit Farbstoff (1 oder 8 Stück)
DYES = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan",
        "purple", "blue", "brown", "green", "red", "black"]
shaped("network_cable_white", ["SSS", "CRC", "SSS"], {"S": M + "string", "C": C, "R": R}, count=8)
for dye in DYES:
    shapeless(f"network_cable_{dye}_dyed", ["#crazypc:network_cables", M + f"{dye}_dye"], category="misc",
              result_name=f"network_cable_{dye}")
    shaped(f"network_cable_{dye}_dyed_8", ["NNN", "NDN", "NNN"], {"N": "#crazypc:network_cables", "D": M + f"{dye}_dye"},
           count=8, category="misc", result_name=f"network_cable_{dye}")

# ---- Server
shaped("server_rack", ["III", "B B", "IXI"], {"I": I, "B": M + "iron_bars", "X": M + "redstone_block"})
shaped("server_blade", ["NNN", "RQR", "III"], {"N": M + "iron_nugget", "R": R, "Q": Q, "I": I})

# ---- Wasserkühlung
shaped("water_pipe", ["CCC", "PPP", "CCC"], {"C": C, "P": P}, count=8)
shaped("pump", ["CBC", "CXC", "CRC"], {"C": C, "B": M + "bucket", "X": M + "piston", "R": R})
shaped("radiator", ["IBI", "BKB", "IBI"], {"I": I, "B": M + "iron_bars", "K": M + "copper_block"})
shaped("water_block", ["CPC", "CHC"], {"C": C, "P": P, "H": "crazypc:heatsink"})

print("Rezepte fertig:", len(os.listdir(OUT)))

# Stromkabel: Kupfer + Redstone in Glas
shaped("generator", ["III", "CFC", "IRI"], {"I": I, "C": C, "F": M + "furnace", "R": R})
shaped("power_cable", ["PPP", "CRC", "PPP"], {"P": P, "C": C, "R": R}, count=8)
# Speicher (erweiterbar bis 10 × 10 × 10)
shaped("tank", ["IPI", "PBP", "IPI"], {"I": I, "P": M + "glass", "B": M + "bucket"}, count=2)
shaped("power_cell", ["IRI", "RGR", "IRI"], {"I": I, "R": M + "redstone_block", "G": G})

# ---- Ender-Netz (Funk)
# Funkmodul: kleines Gerät mit Antenne (Blitzableiter) und Enderperle
shaped("radio_modem", [" L ", "IEI", "IRI"], {"L": M + "lightning_rod", "I": I, "E": M + "ender_pearl", "R": R})
# Funkantenne: Funkmodul mit Yagi aus Kupfer
shaped("radio_antenna", ["CLC", "CMC", "IGI"], {"C": M + "copper_ingot", "L": M + "lightning_rod", "M": "crazypc:radio_modem",
                                                "I": I, "G": G})
# Sendemast: Sockel aus Beton mit Schaltschrank, Gitterteile aus Eisenstangen, Spitze mit Sektorantennen
shaped("radio_mast", ["IAI", "CRC", "CCC"], {"I": I, "A": "crazypc:radio_antenna", "R": M + "redstone_block",
                                             "C": M + "white_concrete"})
shaped("radio_mast_segment", ["B B", "BLB", "B B"], {"B": M + "iron_bars", "L": M + "ladder"}, count=4)
shaped("radio_mast_top", ["LEL", "BAB", "B B"], {"L": M + "lightning_rod", "E": M + "ender_eye", "A": "crazypc:radio_antenna",
                                                 "B": M + "iron_bars"})
# Ender-Sender: Obsidian, Purpur, Endstäbe und ein Enderauge
shaped("ender_transmitter", ["RER", "PAP", "OOO"], {"R": M + "end_rod", "E": M + "ender_eye", "P": M + "purpur_block",
                                                    "A": "crazypc:radio_antenna", "O": M + "obsidian"})
