"""3D-Modelle für Server-Rack, Einschübe, Pumpe und Radiator. Wird von gen_json.py aufgerufen."""
from models3d import box, model, base_and_body

B = "crazypc:block/"

# Einschübe von oben nach unten (y-Bereiche in 1/16 Block) – passend zu ServerRackBlock.bayAt
BAYS = [(15 - 3.5 * (i + 1), 15 - 3.5 * i) for i in range(4)]


def server_rack():
    side = {"*": "#side", "up": "#top", "down": "#top"}
    e = [
        box((0, 0, 1), (16, 1, 16), side),                      # Boden
        box((0, 15, 1), (16, 16, 16), side),                    # Deckel
        box((0, 1, 1), (1, 15, 16), side),                      # Seitenwand links
        box((15, 1, 1), (16, 15, 16), side),                    # Seitenwand rechts
        box((1, 1, 14), (15, 15, 16), {"*": "#side", "north": "#inner"}),   # Rückwand
        box((0, 0, 0), (1.5, 16, 1), {"*": "#side"}),           # Frontpfosten
        box((14.5, 0, 0), (16, 16, 1), {"*": "#side"}),
        box((1.5, 15, 0), (14.5, 16, 1), {"*": "#side"}),
        box((1.5, 0, 0), (14.5, 1, 1), {"*": "#side"}),
    ]
    for y0, _ in BAYS[:-1]:                                        # Trennbleche zwischen den Schächten
        e.append(box((1, y0 - 0.25, 1), (15, y0 + 0.25, 14), {"*": "#inner"}))
    tex = {"side": B + "server_rack_side", "top": B + "server_rack_top", "inner": B + "server_rack_inner"}
    return model(tex, e, B + "server_rack_side")


def blade(bay, on):
    """Einschub: Platine als Boden und zwei schmale Griffleisten vorne. Dazwischen ist er offen – die eingebauten
    Teile zeichnet das Rack-Modell (client/ServerRackModel) je nach Inhalt dazu."""
    y0, y1 = BAYS[bay]
    lo, hi = y0 + 0.25, y1 - 0.25
    e = [
        box((1.25, lo, 0.5), (14.75, y0 + 0.5, 13.5), {"*": "#case", "up": "#parts"}),            # Platine
        box((12.25, lo, 0.5), (14.75, hi, 1.5), {"*": "#case", "north": "#front"}),                # Leiste mit LEDs
        box((1.25, lo, 0.5), (3.75, hi, 1.5), {"*": "#case", "north": "#front"}),                  # Leiste mit Griff
    ]
    e[0]["faces"]["up"]["uv"] = [0, 10, 16, 16]
    e[1]["faces"]["north"]["uv"] = [0, 0, 2.5, 3]
    e[2]["faces"]["north"]["uv"] = [3, 0, 5.5, 3]
    tex = {"case": B + "server_rack_inner", "parts": B + "server_parts",
           "front": B + ("server_blade_on" if on else "server_blade")}
    if on:  # nur die LED-Spalte leuchtet (Nordseite: u = 16 − x, die Leiste beginnt bei x = 14,75)
        tex["glow"] = B + "server_blade_on"
        e.append(box((13.25, lo, 0.49), (13.75, hi, 0.5), {"north": "#glow"}, glow=True, only=("north",),
                     uv=[1, 0, 1.5, 3]))
    return model(tex, e, B + "server_rack_side")


def pump(on):
    e = base_and_body(16)
    e += [
        box((0, 1, 0), (16, 15, 2), {"north": "#front", "*": "#side"}),       # Frontplatte
        box((5, 15.99, 5), (11, 16.5, 11), {"*": "#top"}),                     # Wasseranschluss oben
    ]
    tex = {"front": B + ("pump_front_on" if on else "pump_front"), "side": B + "pump_side", "top": B + "pump_top"}
    if on:
        e.append(box((3, 3, -0.01), (13, 13, 0), {"north": "#front"}, glow=True, only=("north",), uv=[3, 3, 13, 13]))
    return model(tex, e, B + "pump_side")


def radiator():
    e = [
        box((0, 0, 0), (16, 1, 16), {"*": "#top"}),                             # Rahmen unten
        box((0, 15, 0), (16, 16, 16), {"*": "#top"}),                           # Rahmen oben
        box((0.5, 1, 0.5), (15.5, 15, 15.5), {"*": "#side", "up": "#top", "down": "#top"}),   # Lamellenblock
    ]
    for x in (0, 15):
        for z in (0, 15):
            e.append(box((x, 1, z), (x + 1, 15, z + 1), {"*": "#top"}))          # Eckstreben
    tex = {"side": B + "radiator_side", "top": B + "radiator_top"}
    return model(tex, e, B + "radiator_side")


def all_models():
    out = {"server_rack": server_rack(), "pump": pump(False), "pump_on": pump(True), "radiator": radiator()}
    for bay in range(4):
        out[f"server_blade_{bay}"] = blade(bay, False)
        out[f"server_blade_{bay}_on"] = blade(bay, True)
    return out


def rack_blockstate(rot):
    """Eigener Modelltyp (client/ServerRackModel): Rahmen, Einschübe und die sichtbaren Teile je nach Inhalt."""
    variants = {}
    for facing, y in rot.items():
        v = {"type": "crazypc:server_rack"}
        if y:
            v["y"] = y
        variants[f"facing={facing}"] = v
    return {"variants": variants}
