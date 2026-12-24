"""3D-Blockmodelle von CrazyPC (aus Quadern zusammengesetzt). Wird von gen_json.py aufgerufen.

Einheiten wie in Minecraft: 0–16 pro Block, Vorderseite = Norden (z = 0).
Ohne "uv" berechnet Minecraft die Texturkoordinaten aus der Lage des Quaders – so passen
Rahmenteile automatisch zu den 32×32-Fronttexturen.
Achtung: Auf der Nordseite ist u = 16 − x. Was der Betrachter rechts sieht, liegt bei kleinem x.
"""

FACES = ("north", "south", "west", "east", "up", "down")


def box(frm, to, tex, glow=False, uv=None, only=None, shade=True):
    """Quader. tex: eine Textur für alle Seiten oder dict Seite → Textur ("north" ...; "*" = Rest)."""
    faces = {}
    for f in only or FACES:
        t = tex if isinstance(tex, str) else tex.get(f, tex.get("*"))
        if t is None:
            continue
        face = {"texture": t}
        if uv is not None:
            face["uv"] = uv
        faces[f] = face
    e = {"from": list(frm), "to": list(to), "faces": faces}
    if glow:
        e["light_emission"] = 15
        e["shade"] = False
    elif not shade:
        e["shade"] = False
    return e


def model(textures, elements, particle):
    t = dict(textures)
    t["particle"] = particle
    return {"parent": "minecraft:block/block", "textures": t, "elements": elements}


SIDE = {"*": "#side", "up": "#top"}


def base_and_body(top_y):
    """Sockel, eingerückter Korpus und Deckel – die gemeinsame Form aller Geräte."""
    return [
        box((0, 0, 0), (16, 1, 16), {"*": "#side", "down": "#top"}),            # Sockel
        box((1, 1, 2), (15, top_y - 1, 15.5), SIDE),                              # Korpus (eingerückt)
        box((0, top_y - 1, 0.5), (16, top_y, 16), {"*": "#side", "up": "#top", "down": "#top"}),  # Deckel
    ]


# ---------------- Computer ----------------
def computer(on):
    e = base_and_body(16)
    front = {"north": "#front", "*": "#side"}
    e += [
        box((0, 1, 0), (1.5, 15, 2), front),                                     # Rahmen links
        box((14.5, 1, 0), (16, 15, 2), front),                                   # Rahmen rechts
        box((1.5, 13.5, 0), (14.5, 15, 2), front),                               # Rahmen oben
        box((1.5, 1, 0), (14.5, 4.5, 2), front),                                 # Bedienleiste unten
        box((1.5, 4.5, 1), (14.5, 13.5, 2), {"north": "#front"}, only=("north",)),  # Bildschirm (vertieft)
        box((2.5, 2, -0.5), (4.5, 3.5, 0), {"*": "#side", "north": "#front"}),      # Einschaltknopf (vom Betrachter aus rechts)
    ]
    tex = {"front": "crazypc:block/computer_front", "side": "crazypc:block/computer_side",
           "top": "crazypc:block/computer_top"}
    if on:
        tex["screen"] = "crazypc:block/computer_screen_on"
        e.append(box((1.5, 4.5, 0.98), (14.5, 13.5, 0.99), {"north": "#screen"}, glow=True, only=("north",)))
        e.append(box((2.5, 2, -0.51), (4.5, 3.5, -0.5), {"north": "#screen"}, glow=True, only=("north",)))
    return model(tex, e, "crazypc:block/computer_side")


# ---------------- Monitore ----------------
def monitor(prefix):
    side = {"*": "#side"}
    e = [
        box((0, 0, 0), (16, 16, 3), {"north": "#front", "*": "#side"}),          # Bildschirmplatte
        box((2, 2, 3), (14, 14, 10), side),                                       # Rückengehäuse
        box((5, 5, 10), (11, 11, 13), side),                                      # Halterung
    ]
    tex = {"front": f"crazypc:block/{prefix}_front", "side": f"crazypc:block/{prefix}_side"}
    return model(tex, e, f"crazypc:block/{prefix}_side")


# ---------------- Lautsprecher ----------------
def speaker():
    e = base_and_body(16)
    e += [
        box((0, 1, 0), (16, 15, 2), {"north": "#front", "*": "#side"}),          # Schallwand
        box((3, 2.5, -0.75), (13, 12.5, 0), {"north": "#front", "*": "#side"}),  # Membranring
        box((6.5, 6, -1.25), (9.5, 9, -0.75), {"*": "#front"}),                   # Kalotte
    ]
    tex = {"front": "crazypc:block/speaker_front", "side": "crazypc:block/computer_side",
           "top": "crazypc:block/computer_top"}
    return model(tex, e, "crazypc:block/computer_side")


# ---------------- Laufwerk (Diskette + USB) ----------------
DRIVE_TOP = 13


def drive_base():
    e = base_and_body(DRIVE_TOP)
    e.append(box((0, 1, 0), (16, DRIVE_TOP - 1, 2), {"north": "#front", "*": "#side"}))   # Frontplatte
    tex = {"front": "crazypc:block/disk_drive_front", "side": "crazypc:block/computer_side",
           "top": "crazypc:block/computer_top"}
    return model(tex, e, "crazypc:block/computer_side")


PARTS = "crazypc:block/drive_parts"
# Bereiche im 32×32-Atlas drive_parts (in Einheiten 0–16)
UV_FLOPPY = [0, 0, 8, 4]
UV_USB = {1: [0, 4, 8, 6], 2: [0, 6, 8, 8], 3: [0, 8, 8, 10]}
UV_PLUG = [8, 4, 12, 6]
UV_LED = {"off": [12, 0, 13, 1], "on": [13, 0, 14, 1], "busy": [14, 0, 15, 1]}


def drive_floppy():
    """Diskette, die ein Stück aus dem Schacht schaut."""
    return model({"parts": PARTS}, [box((5.5, 8.25, -1.5), (12.5, 9, 0.5), "#parts", uv=UV_FLOPPY)], PARTS)


def drive_usb(tier):
    """USB-Stick in der Buchse, Farbe nach Stufe."""
    return model({"parts": PARTS}, [
        box((2.5, 3, -4), (4.5, 4.75, -0.5), "#parts", uv=UV_USB[tier]),
        box((2.85, 3.3, -0.5), (4.15, 4.45, 0.5), "#parts", uv=UV_PLUG),
    ], PARTS)


def drive_led(state):
    return model({"parts": PARTS}, [
        box((13, 3.25, -0.25), (14, 4.25, 0), "#parts", uv=UV_LED[state], glow=state != "off")], PARTS)


def drive_blockstate(rot, prefix="disk_drive_"):
    """Multipart: Grundmodell + was steckt + LED, jeweils für alle vier Richtungen."""
    parts = []
    for facing, y in rot.items():
        def add(model_name, when):
            apply = {"model": f"crazypc:block/{model_name}"}
            if y:
                apply["y"] = y
            parts.append({"when": {"facing": facing, **when}, "apply": apply})
        add(prefix.rstrip("_/") if prefix.endswith("_") else prefix + "base", {})
        add(prefix + "floppy", {"media": "floppy"})
        for t in (1, 2, 3):
            add(f"{prefix}usb_{t}", {"media": f"usb_{t}"})
        add(prefix + "hdd", {"media": "hdd|ssd|nvme"})
        add(prefix + "led_off", {"media": "none"})
        add(prefix + "led_on", {"media": "floppy|usb_1|usb_2|usb_3|hdd|ssd|nvme", "busy": "false"})
        add(prefix + "led_busy", {"media": "floppy|usb_1|usb_2|usb_3|hdd|ssd|nvme", "busy": "true"})
    return {"multipart": parts}


# ---------------- Kreativ-Energie ----------------
def creative_energy():
    f = "#frame"
    e = [box((4, 4, 4), (12, 12, 12), "#core", glow=True)]                       # leuchtender Kern
    for x in (0, 14):
        for z in (0, 14):
            e.append(box((x, 0, z), (x + 2, 16, z + 2), f))                       # Eckpfosten
    for y in (0, 14):
        e += [box((2, y, 0), (14, y + 2, 2), f), box((2, y, 14), (14, y + 2, 16), f),
              box((0, y, 2), (2, y + 2, 14), f), box((14, y, 2), (16, y + 2, 14), f)]
    tex = {"core": "crazypc:block/creative_energy", "frame": "crazypc:block/advanced_monitor_side"}
    return model(tex, e, "crazypc:block/creative_energy")


def all_models():
    """Name → Modell für models/block/."""
    out = {
        "computer": computer(False),
        "computer_on": computer(True),
        "monitor": monitor("monitor"),
        "advanced_monitor": monitor("advanced_monitor"),
        "speaker": speaker(),
        "disk_drive": drive_base(),
        "disk_drive_floppy": drive_floppy(),
        "creative_energy": creative_energy(),
    }
    for t in (1, 2, 3):
        out[f"disk_drive_usb_{t}"] = drive_usb(t)
    for s in UV_LED:
        out[f"disk_drive_led_{s}"] = drive_led(s)
    return out
