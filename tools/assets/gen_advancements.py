"""Erzeugt die Erfolge (data/crazypc/advancement) und ihre Texte in beiden lang-Dateien.
Aufruf: python3 tools/assets/gen_advancements.py (im Projektordner)"""
import glob, json, os

RES = "src/main/resources/"
OUT = RES + "data/crazypc/advancement/"


def items(*groups):
    """Alle Gruppen müssen im Inventar sein; aus einer Gruppe (Liste) reicht eins."""
    ids = [["crazypc:" + i for i in g] if isinstance(g, list) else "#crazypc:" + g[1:] if g[0] == "#" else "crazypc:" + g for g in groups]
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": i} for i in ids]}}


def action(name):
    """Eigener Auslöser, siehe ModTriggers."""
    return {"trigger": "crazypc:action", "conditions": {"action": name}}


T, G, C = "task", "goal", "challenge"
# Name: (davor, Symbol, Art, Titel de, Text de, Titel en, Text en, Bedingung)
LIST = {
    "root": (None, "computer", T, "CrazyPC", "Vom ersten Erz bis zum eigenen Rechenzentrum", "CrazyPC", "From the first ore to your own data center",
             items(["manual", "raw_tin", "raw_silver", "tin_ingot", "silver_ingot", "rubber_resin", "computer", "advanced_computer", "tower"])),
    # Rohstoffe und Maschinen
    "tin": ("root", "raw_tin", T, "Kein Dosenfutter", "Baue Zinnerz ab", "Not Canned Food", "Mine tin ore", items("raw_tin")),
    "silver": ("tin", "raw_silver", T, "Silberblick", "Baue Silbererz ab", "Silver Lining", "Mine silver ore", items("raw_silver")),
    "nickel": ("tin", "raw_nickel", T, "Mit Nickel und Nagel", "Baue Nickelerz ab", "Nickel for Your Thoughts", "Mine nickel ore", items("raw_nickel")),
    "train": ("nickel", "locomotive", G, "Volle Fahrt voraus", "Stelle eine elektrische Lok her", "Full Speed Ahead", "Craft an electric locomotive", items(["locomotive", "auto_locomotive"])),
    "titanium": ("nickel", "raw_titanium", T, "Härter als Diamant", "Baue mit einer Diamantspitzhacke Titanerz ab", "Harder Than Diamond", "Mine titanium ore with a diamond pickaxe", items("raw_titanium")),
    "suit": ("titanium", "suit_chestplate", G, "Kleider machen Leute", "Werte eine Netherit-Brustplatte zur Technik-Brustplatte auf", "Dressed for Success", "Upgrade a netherite chestplate to a tech chestplate", items("suit_chestplate")),
    "suit_full": ("suit", "screen_helmet", C, "Selbst zum Computer geworden", "Trage die ganze Technik-Rüstung bei dir", "Be the Computer", "Carry the complete tech armor", items(["visor_helmet", "screen_helmet"], "suit_chestplate", "suit_leggings", "suit_boots")),
    "resin": ("root", "rubber_resin", T, "Klebrige Sache", "Zapfe mit dem Zapfmesser Harz aus einem Gummibaum", "Sticky Business", "Tap resin from a rubber tree with the resin knife", items("rubber_resin")),
    "crusher": ("tin", "crusher", T, "Aus dem Staub gemacht", "Stelle ein Mahlwerk her", "Biting the Dust", "Craft a crusher", items("crusher")),
    "press": ("crusher", "press", T, "Unter Druck", "Stelle eine Presse her", "Under Pressure", "Craft a press", items("press")),
    "assembler": ("press", "assembler", T, "Fließbandarbeit", "Stelle einen Montageautomaten her", "Assembly Line", "Craft an assembler", items("assembler")),
    "microchip": ("assembler", "microchip", T, "Kleines Wunder", "Fertige einen Mikrochip", "Tiny Miracle", "Make a microchip", items("microchip")),
    "circuit_board": ("microchip", "circuit_board_3", G, "Meisterhaft verlötet", "Fertige eine Platine der Stufe 3", "Master of Solder", "Make a tier 3 circuit board", items("circuit_board_3")),
    # Strom
    "generator": ("root", "generator", T, "Unter Strom", "Stelle einen Kohlegenerator her", "Power Up", "Craft a coal generator", items("generator")),
    "solar": ("generator", "solar_panel", T, "Sonnenanbeter", "Stelle ein Solarpanel her", "Sun Worshipper", "Craft a solar panel", items("solar_panel")),
    # Computer
    "computer": ("root", "tower", T, "Marke Eigenbau", "Stelle ein Computergehäuse her", "Homemade", "Craft a computer case", items(["computer", "advanced_computer", "tower"])),
    "boot": ("computer", "advanced_computer", T, "Hallo Welt!", "Schalte einen Computer ein", "Hello World!", "Switch on a computer", action("boot")),
    "program": ("boot", "keyboard", T, "Unter die Programmierer gegangen", "Speichere ein Lua-Programm auf einem Computer", "Now You Are a Programmer", "Save a Lua program on a computer", action("program")),
    "blueprint": ("program", "redstone_conduit", T, "Strippenzieher", "Speichere ein Blueprint", "Pulling the Strings", "Save a blueprint", action("blueprint")),
    "high_end": ("boot", "gpu_3", C, "Läuft flüssig", "Trage CPU, RAM, Grafikkarte der Stufe 3 und eine NVMe-SSD bei dir", "Runs Smoothly", "Carry a tier 3 CPU, RAM and graphics card and an NVMe SSD", items("cpu_3", "ram_3", "gpu_3", "nvme")),
    "burnt": ("boot", "broken_part", T, "Das riecht verbrannt", "Hole ein durchgebranntes Bauteil aus einem Computer", "Something Smells Burnt", "Take a burnt-out part out of a computer", items("#broken_parts")),
    "crash": ("boot", "hdd", C, "Blau machen", "Steh daneben, wenn ein Computer mit HDD abstürzt", "Feeling Blue", "Stand nearby when a computer with an HDD crashes", action("crash")),
    "water_cooling": ("boot", "water_block", T, "Bleib cool", "Stelle einen Wasserkühler her", "Stay Cool", "Craft a water block", items("water_block")),
    "coolant": ("water_cooling", "coolant", G, "Eiskalt berechnet", "Stelle Kühlflüssigkeit her", "Ice-Cold Calculation", "Craft coolant", items("coolant")),
    "monitor": ("boot", "advanced_expandable_monitor", T, "Großes Kino", "Stelle einen erweiterten Wandmonitor her", "Big Screen", "Craft an advanced wall monitor", items("advanced_expandable_monitor")),
    "sound": ("boot", "speaker", T, "Voll aufgedreht", "Trage eine Soundkarte und einen Lautsprecher bei dir", "Turned Up to Eleven", "Carry a sound card and a speaker", items(["sound_card_1", "sound_card_2", "sound_card_3"], "speaker")),
    "tablet": ("boot", "tablet", T, "Vom Sofa aus", "Stelle ein Tablet her", "From the Couch", "Craft a tablet", items("tablet")),
    "printer": ("boot", "printer", T, "Kein Papierstau", "Stelle einen Drucker her", "No Paper Jam", "Craft a printer", items("printer")),
    # Netzwerk, Server, Funk
    "network": ("boot", "network_switch", T, "Gut vernetzt", "Stelle einen Switch oder Router her", "Well Connected", "Craft a switch or router", items(["network_switch", "network_router"])),
    "server": ("network", "server_rack", G, "Schrank voller Rechner", "Trage ein Server-Rack und einen Server-Einschub bei dir", "A Rack of One's Own", "Carry a server rack and a server blade", items("server_rack", "server_blade")),
    "command_center": ("server", "holo_console", C, "Kommandobrücke", "Stelle einen Holo-Steuertisch her", "The Bridge", "Craft a holo console", items("holo_console")),
    "keycard": ("network", "keycard", T, "Zutritt nur mit Karte", "Stelle eine Keycard her", "Card Holders Only", "Craft a keycard", items("keycard")),
    "railroad": ("network", "rail_signal", T, "Fahrdienstleiter", "Stelle ein Signal für deine Eisenbahn her", "Dispatcher", "Craft a signal for your railroad", items("rail_signal")),
    "radio": ("network", "radio_modem", T, "Auf Sendung", "Stelle ein Funkmodul her", "On the Air", "Craft a radio modem", items("radio_modem")),
    "call": ("radio", "phone", T, "Hallo, wer ist da?", "Telefoniere mit einem anderen Spieler", "Hello, Who Is This?", "Talk to another player on the phone", action("call")),
    "ender": ("radio", "ender_transmitter", G, "Grenzenloser Empfang", "Stelle einen Ender-Sender her", "Boundless Reception", "Craft an ender transmitter", items("ender_transmitter")),
    "bunker": ("root", "chunk_anchor", C, "Schatz im Datenbunker", "Finde einen Chunk-Anker im Tresor eines Datenbunkers", "Treasure in the Data Bunker", "Find a chunk anchor in the vault of a data bunker", items("chunk_anchor")),
}


def write(path, data):
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(data, ensure_ascii=False, indent=2) + "\n")


def main():
    os.makedirs(OUT, exist_ok=True)
    for old in glob.glob(OUT + "*.json"):
        if os.path.basename(old)[:-5] not in LIST:
            os.remove(old)
    texts = ({}, {})
    for name, (parent, icon, frame, title_de, text_de, title_en, text_en, criterion) in LIST.items():
        key = "advancements.crazypc." + name
        display = {"icon": {"id": "crazypc:" + icon}, "title": {"translate": key + ".title"}, "description": {"translate": key + ".description"}}
        if frame != T:
            display["frame"] = frame
        data = {"criteria": {"done": criterion}, "display": display, "requirements": [["done"]]}
        if parent:
            assert parent in LIST, parent
            data = {"parent": "crazypc:" + parent, **data}
        else:
            display.update(background="crazypc:block/computer_v2_pcb", show_toast=False, announce_to_chat=False)
        if name == "train":   # in den Einstellungen abschaltbar
            data = {"neoforge:conditions": [{"type": "crazypc:trains_enabled"}], **data}
        write(OUT + name + ".json", data)
        for t, title, text in ((texts[0], title_de, text_de), (texts[1], title_en, text_en)):
            t[key + ".title"], t[key + ".description"] = title, text
    for lang, new in zip(("de_de", "en_us"), texts):
        path = RES + f"assets/crazypc/lang/{lang}.json"
        old = json.load(open(path, encoding="utf-8"))
        write(path, {k: v for k, v in old.items() if not k.startswith("advancements.crazypc.")} | new)
    print(len(LIST), "Erfolge")


main()
