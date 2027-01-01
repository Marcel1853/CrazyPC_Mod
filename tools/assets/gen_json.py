"""Erzeugt Blockzustände, Modelle, Item-Definitionen, Loot-Tabellen und Tags.
Aufruf: python3 gen_json.py <src/main/resources>"""
import json, os, sys

RES = sys.argv[1]
NS = "crazypc"
A = os.path.join(RES, "assets", NS)
D = os.path.join(RES, "data", NS)


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def b(name):
    return f"{NS}:block/{name}"


ROT = {"north": 0, "east": 90, "south": 180, "west": 270}


def facing_variants(model_for):
    """model_for(extra) -> Modell; liefert Varianten für alle vier Richtungen."""
    out = {}
    for facing, y in ROT.items():
        for key, model in model_for():
            v = {"model": model}
            if y:
                v["y"] = y
            out[f"facing={facing}{key}"] = v
    return {"variants": out}


def orientable(name, front, side, top):
    write(f"{A}/models/block/{name}.json", {
        "parent": "minecraft:block/orientable",
        "textures": {"front": b(front), "side": b(side), "top": b(top)}})


# ---------------- 3D-Modelle (Computer, Monitore, Laufwerk, Lautsprecher, Kreativ-Energie) ----------------
import models3d
for name, m in models3d.all_models().items():
    write(f"{A}/models/block/{name}.json", m)
# Neues Design (Entwürfe aus tools/assets/design_*.py, Modelle unter models/block/<name>_v2/)
write(f"{A}/blockstates/computer.json", facing_variants(
    lambda: [(",on=false", b("computer_v2/off")), (",on=true", b("computer_v2/on"))]))
write(f"{A}/blockstates/advanced_computer.json", facing_variants(
    lambda: [(",on=false", b("computer_v2/advanced_off")), (",on=true", b("computer_v2/advanced_on"))]))
for k in ("heat", "void"):
    write(f"{A}/blockstates/{k}_generator.json", facing_variants(
        lambda: [(",on=false", b(f"ambient_v1/{k}_off")), (",on=true", b(f"ambient_v1/{k}_on"))]))
write(f"{A}/blockstates/creative_computer.json", facing_variants(
    lambda: [(",on=false", b("computer_v2/creative_off")), (",on=true", b("computer_v2/creative_on"))]))
write(f"{A}/blockstates/tower.json", facing_variants(
    lambda: [(",on=false", b("computer_v2/tower_off")), (",on=true", b("computer_v2/tower_on"))]))
# Monitore: eigenes Modell in Java (MonitorModel) – setzt Rahmen, Glas und Rückseite je nach Lage im Verbund zusammen
# erweiterbare Monitore nutzen dieselben Teile wie die einfachen gleicher Stufe
for name, prefix in (("monitor", "monitor_v2"), ("advanced_monitor", "advanced_monitor_v2"),
                     ("expandable_monitor", "monitor_v2"), ("advanced_expandable_monitor", "advanced_monitor_v2")):
    out = {}
    for facing, y in ROT.items():
        v = {"type": f"{NS}:monitor", "prefix": prefix}
        if y:
            v["y"] = y
        out[f"facing={facing}"] = v
    write(f"{A}/blockstates/{name}.json", {"variants": out})
# Boxen: Modelle und Blockzustände schreibt design_boxes.py
write(f"{A}/blockstates/server_console.json", facing_variants(lambda: [("", b("console_v2/kvm"))]))
write(f"{A}/blockstates/holo_console.json", facing_variants(lambda: [("", b("console_v2/holo"))]))
write(f"{A}/blockstates/radio.json", facing_variants(lambda: [(",lit=false", b("music_radio/off")), (",lit=true", b("music_radio/on"))]))
write(f"{A}/blockstates/disk_drive.json", models3d.drive_blockstate(ROT, "disk_drive_v2/"))
# Disketten-Array und USB-Hub: eigenes Modell in Java (MultiDriveModel) – Gehäuse + Medium und LED je Schacht
for name, prefix, slots in (("floppy_array", "floppy_array_v2", 5), ("usb_hub", "usb_hub_v2", 4)):
    out = {}
    for facing, y in ROT.items():
        v = {"type": f"{NS}:multi_drive", "prefix": prefix, "slots": slots}
        if y:
            v["y"] = y
        out[f"facing={facing}"] = v
    write(f"{A}/blockstates/{name}.json", {"variants": out})

# ---------------- Tastatur mit Maus ----------------
write(f"{A}/blockstates/keyboard.json", facing_variants(lambda: [("", b("keyboard_v2/off"))]))

write(f"{A}/blockstates/creative_energy.json", {"variants": {"": {"model": b("creative_energy_v2")}}})
# Tank und Powercell: eigenes Modell in Java (StorageModel) – Wände nur außen, Inhalt je Block
write(f"{A}/blockstates/tank.json", {"variants": {"": {"type": f"{NS}:storage", "prefix": "tank_v2", "tank": True}}})
write(f"{A}/blockstates/power_cell.json", {"variants": {"": {"type": f"{NS}:storage", "prefix": "powercell_v2"}}})
write(f"{A}/blockstates/solar_panel.json", {"variants": {"": {"type": f"{NS}:storage", "prefix": "solar_v1"}}})
# Einzelblock für die Item-Ansicht: alle Wände und Kanten
for name, prefix, on in (("tank", "tank_v2", ""), ("power_cell", "powercell_v2", "_on"), ("solar_panel", "solar_v1", "_on")):
    parts = []
    for side in ("north", "south", "west", "east", "down", "up"):
        suffix = on if side not in ("down", "up") else ""
        parts.append(json.load(open(f"{A}/models/block/{prefix}/face_{side}{suffix}.json"))["elements"])
    for e in ("north_west", "north_east", "south_west", "south_east", "north_down", "north_up", "south_down",
              "south_up", "west_down", "west_up", "east_down", "east_up"):
        parts.append(json.load(open(f"{A}/models/block/{prefix}/edge_{e}.json"))["elements"])
    if name == "tank":
        parts.append(json.load(open(f"{A}/models/block/{prefix}/water_item.json"))["elements"])
    tex = {}
    for f in ("face_north" + on, "face_up", "edge_north_west") + (("water_item",) if name == "tank" else ()):
        tex.update(json.load(open(f"{A}/models/block/{prefix}/{f}.json"))["textures"])
    write(f"{A}/models/block/{prefix}/item.json", {"parent": "minecraft:block/block", "textures": tex,
                                                   "elements": [el for p in parts for el in p]})

# ---------------- Netzwerk, Server, Wasserkühlung ----------------
import models_net
for name, m in models_net.all_models().items():
    write(f"{A}/models/block/{name}.json", m)
write(f"{A}/blockstates/server_rack.json", models_net.rack_blockstate(ROT))
write(f"{A}/blockstates/pump.json", facing_variants(
    lambda: [(",running=false", b("pump_v2/off")), (",running=true", b("pump_v2/on"))]))
write(f"{A}/blockstates/radiator.json", {"variants": {   # bis zu drei in einer Reihe, axis = Längsrichtung
    f"axis={axis},next={str(n).lower()},prev={str(p).lower()}": {
        "model": b("radiator_v2/off" + {(0, 0): "", (1, 0): "_prev", (0, 1): "_next", (1, 1): "_both"}[p, n]), **rot}
    for axis, rot in (("x", {}), ("z", {"y": 90})) for p in (False, True) for n in (False, True)}})
# Leitungsbündel: eigenes Modell in Java (ConduitModel), setzt sich aus dem Inhalt zusammen
write(f"{A}/blockstates/conduit.json", {"variants": {"": {"type": f"{NS}:conduit"}}})

DYES = {"white": 0xF9FFFE, "orange": 0xF9801D, "magenta": 0xC74EBD, "light_blue": 0x3AB3DA, "yellow": 0xFED83D,
        "lime": 0x80C71F, "pink": 0xF38BAA, "gray": 0x474F52, "light_gray": 0x9D9D97, "cyan": 0x169C9C,
        "purple": 0x8932B8, "blue": 0x3C44AA, "brown": 0x835432, "green": 0x5E7C16, "red": 0xB02E26, "black": 0x1D1D21}
# Ender-Netz: Funkmodul, Funkantenne, Ender-Sender (an/aus), Sendemast aus Sockel, Gitterteilen (rot/weiß) und Spitze
for name, model in (("radio_modem", "modem"), ("radio_antenna", "antenna"), ("ender_transmitter", "ender")):
    write(f"{A}/blockstates/{name}.json", facing_variants(
        lambda model=model: [(",on=false", b(f"radio_v2/{model}")), (",on=true", b(f"radio_v2/{model}_on"))]))
write(f"{A}/blockstates/radio_mast.json", facing_variants(
    lambda: [(",on=false", b("radio_v2/mast_base")), (",on=true", b("radio_v2/mast_base"))]))
write(f"{A}/blockstates/chunk_anchor.json", facing_variants(
    lambda: [(",on=false", b("chunkloader_v2/anchor")), (",on=true", b("chunkloader_v2/anchor_on"))]))
write(f"{A}/blockstates/generator.json", facing_variants(
    lambda: [(",on=false", b("generator_v2/off")), (",on=true", b("generator_v2/on"))]))
write(f"{A}/blockstates/radio_mast_segment.json", {"variants": {
    "red=false": {"model": b("radio_v2/mast_segment")}, "red=true": {"model": b("radio_v2/mast_segment_red")}}})
write(f"{A}/blockstates/radio_mast_top.json", {"variants": {
    "red=false": {"model": b("radio_v2/mast_top")}, "red=true": {"model": b("radio_v2/mast_top")}}})

# Leitungen als Item: ein 3D-Stück wie im Spiel (Rohr mit Würfel), Texturen aus design_conduit_v6.py
def line_faces(uv, end):
    return {f: {"uv": end if f in ("west", "east") else uv, "texture": "#line"} for f in ("north", "south", "up", "down", "west", "east")}


CUBE_UV, DOT_UV, DASH_UV = [0, 4, 6, 10], [6, 10, 12, 16], [4, 0, 12, 4]
write(f"{A}/models/item/conduit.json", {
    "parent": "minecraft:block/block",
    "display": {"gui": {"rotation": [30, 225, 0], "scale": [0.8, 0.8, 0.8]}},
    "elements": [
        {"from": [-2, 5, 5], "to": [4, 11, 11], "faces": line_faces(DASH_UV, DOT_UV)},
        {"from": [12, 5, 5], "to": [18, 11, 11], "faces": line_faces(DASH_UV, DOT_UV)},
        {"from": [3.5, 3.5, 3.5], "to": [12.5, 12.5, 12.5], "faces": line_faces(CUBE_UV, CUBE_UV)}]})
for name in ["water_pipe", "power_cable", "item_pipe", "redstone_conduit"] + [f"network_cable_{dye}" for dye in DYES]:
    write(f"{A}/models/item/{name}.json", {"parent": f"{NS}:item/conduit", "textures": {
        "line": f"{NS}:block/conduit_v3/{name}", "particle": f"{NS}:block/conduit_v3/{name}"}})
    write(f"{A}/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{name}"}})

# Farbadapter: rotes und blaues Kabelende, dazwischen das dunkle Stück
def adapter_part(x0, x1, y0, y1, tex, uv, end):
    return {"from": [x0, y0, y0], "to": [x1, y1, y1], "faces": {
        f: {"uv": end if f in ("west", "east") else uv, "texture": tex} for f in ("north", "south", "up", "down", "west", "east")}}


write(f"{A}/models/item/cable_adapter.json", {
    "parent": "minecraft:block/block",
    "display": {"gui": {"rotation": [30, 225, 0], "scale": [0.8, 0.8, 0.8]}},
    "textures": {"a": f"{NS}:block/conduit_v3/network_cable_red", "b": f"{NS}:block/conduit_v3/network_cable_blue",
                 "case": f"{NS}:block/conduit_v3/case", "particle": f"{NS}:block/conduit_v3/case"},
    "elements": [
        adapter_part(-2, 2, 5, 11, "#a", DASH_UV, DOT_UV), adapter_part(2, 6.5, 4, 12, "#a", DOT_UV, DOT_UV),
        adapter_part(6.5, 9.5, 2.5, 13.5, "#case", [0, 0, 5.5, 5.5], [0, 0, 5.5, 5.5]),
        adapter_part(9.5, 14, 4, 12, "#b", DOT_UV, DOT_UV), adapter_part(14, 18, 5, 11, "#b", DASH_UV, DOT_UV)]})
write(f"{A}/items/cable_adapter.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/cable_adapter"}})

BLOCKS = ["computer", "advanced_computer", "tower", "creative_computer", "monitor", "advanced_monitor", "expandable_monitor", "advanced_expandable_monitor", "keyboard", "disk_drive", "floppy_array", "usb_hub", "speaker", "subwoofer", "creative_energy",
          "shelf_speaker", "studio_monitor", "panel_speaker", "soundbar", "guitar_amp", "horn_speaker", "tower_speaker", "line_array", "stage_speaker", "stage_subwoofer",
          "server_rack", "pump", "radiator", "tank", "power_cell", "solar_panel",
          "radio_modem", "radio_antenna", "radio_mast", "radio_mast_segment", "radio_mast_top", "ender_transmitter", "chunk_anchor", "generator", "heat_generator", "void_generator", "server_console", "holo_console", "radio"]
ITEMS = ["creative_cpu", "creative_ram", "creative_storage", "creative_gpu", "creative_sound_card", "creative_cooler", "cpu_1", "cpu_2", "cpu_3", "gpu_1", "gpu_2", "gpu_3", "sound_card_1", "sound_card_2", "sound_card_3", "ram_1", "ram_2", "ram_3", "hdd", "ssd", "nvme", "fan", "heatsink",
         "floppy_disk", "manual", "usb_stick_1", "usb_stick_2", "usb_stick_3", "broken_part", "broken_ram", "broken_hdd", "broken_ssd", "broken_nvme", "broken_gpu", "broken_sound_card", "broken_fan", "broken_heatsink", "broken_water_block",
         "server_blade", "water_block", "monitor_stand", "wrench", "conduit_upgrade_1", "conduit_upgrade_2", "conduit_upgrade_3", "machine_upgrade_speed", "machine_upgrade_factory", "machine_upgrade_eco", "smelter_upgrade_fuel", "smelter_upgrade_insulation", "pipe_computer", "keycard", "security_card", "dimension_shard", "facade", "tablet", "printout", "building_plan",
         "interface_stick_1", "interface_stick_2", "interface_stick_3", "plan_stick", "plan_paper"]

# ---------------- Item-Definitionen ----------------
BLOCK_ITEM_MODEL = {"computer": "computer_v2/off", "advanced_computer": "computer_v2/advanced_off",
                    "tower": "computer_v2/tower_off", "creative_computer": "computer_v2/creative_off", "monitor": "monitor_v2/single",
                    "advanced_monitor": "advanced_monitor_v2/single",
                    "expandable_monitor": "monitor_v2/single", "advanced_expandable_monitor": "advanced_monitor_v2/single",
                    "keyboard": "keyboard_v2/off",
                    "disk_drive": "disk_drive_v2/base", "floppy_array": "floppy_array_v2/base",
                    "usb_hub": "usb_hub_v2/base", "speaker": "boxen/lautsprecher", "subwoofer": "boxen/subwoofer", "shelf_speaker": "boxen/regalbox", "studio_monitor": "boxen/studiomonitor", "panel_speaker": "boxen/einbau", "soundbar": "boxen/soundbar_ganz", "guitar_amp": "boxen/verstaerker", "horn_speaker": "boxen/horn", "tower_speaker": "boxen/standbox_einzeln", "line_array": "boxen/array_ganz", "stage_speaker": "boxen/buehnenbox_ganz", "stage_subwoofer": "boxen/buehnensub_ganz",
                    "creative_energy": "creative_energy_v2",
                    "server_rack": "server_rack_v2/single", "pump": "pump_v2/off", "radiator": "radiator_v2/off",
                    "tank": "tank_v2/item", "power_cell": "powercell_v2/item", "solar_panel": "solar_v1/item",
                    "radio_modem": "radio_v2/modem", "radio_antenna": "radio_v2/antenna", "radio_mast": "radio_v2/mast_base",
                    "radio_mast_segment": "radio_v2/mast_segment_red", "radio_mast_top": "radio_v2/mast_top",
                    "ender_transmitter": "radio_v2/ender_on", "chunk_anchor": "chunkloader_v2/anchor_on",
                    "generator": "generator_v2/off", "heat_generator": "ambient_v1/heat_on", "void_generator": "ambient_v1/void_on", "server_console": "console_v2/kvm", "holo_console": "console_v2/holo", "radio": "music_radio/off"}
for name in BLOCKS:
    tint = {"tints": [{"type": "minecraft:constant", "value": 0x3F76E4}]} if name == "tank" else {}   # Wasserfarbe von Minecraft
    write(f"{A}/items/{name}.json", {"model": {"type": "minecraft:model", "model": b(BLOCK_ITEM_MODEL[name]), **tint}})
for name in ITEMS:
    write(f"{A}/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/v2/{name}"}})
    write(f"{A}/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{name}"}})

# ---------------- Loot-Tabellen (Kreativ-Energie hat keine) ----------------
for name in BLOCKS:
    if name.startswith("creative_"):
        continue
    write(f"{D}/loot_table/blocks/{name}.json", {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "condition": {"type": "minecraft:survives_explosion"},
            "entries": [{
                "type": "minecraft:item", "name": f"{NS}:{name}",
                "modifier": {"type": "minecraft:copy_components", "include": ["minecraft:custom_name"], "source": "block_entity"}}]}],
        "random_sequence": f"{NS}:blocks/{name}"})

# ---------------- Tags ----------------
# Andere Skripte (design_netdev.py, design_security.py …) tragen ihre Blöcke selbst ein – die bleiben stehen
PICK = os.path.join(RES, "data", "minecraft", "tags", "block", "mineable", "pickaxe.json")
have = json.load(open(PICK, encoding="utf-8"))["values"] if os.path.exists(PICK) else []
write(PICK, {"values": have + [v for v in [f"{NS}:{n}" for n in BLOCKS if not n.startswith("creative_")] + [f"{NS}:conduit"] if v not in have]})

print("JSON fertig")

# ---------------- Texturbereiche begrenzen ----------------
# Teile, die über den Block hinausragen, bekämen sonst Texturbereiche außerhalb der Textur (Modell lässt sich nicht backen)
import glob as _glob
from model_kit import clamp_uv
for _path in _glob.glob(f"{A}/models/block/**/*.json", recursive=True):
    with open(_path, encoding="utf-8") as _f:
        _m = json.load(_f)
    if not _m.get("elements"):
        continue
    _before = json.dumps(_m["elements"])
    for _e in _m["elements"]:
        clamp_uv(_e)
    if json.dumps(_m["elements"]) != _before:
        with open(_path, "w", encoding="utf-8") as _f:
            json.dump(_m, _f, indent=2)
