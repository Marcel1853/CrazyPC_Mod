"""Neues Design: Laufwerke (Texturen + Blockmodell-Teile).

Stufe 1 – Laufwerk: je eine Diskette oder ein USB-Stick (disk_drive_v2/…).
Stufe 2 – Disketten-Array: 5 Diskettenschächte übereinander (floppy_array_v2/…, Teile je Schacht).
Stufe 2 – USB-Hub: 4 USB-Buchsen nebeneinander (usb_hub_v2/…, Teile je Buchse und Stick-Stufe).

Aufruf: python3 design_drive.py <src/main/resources>
Erzeugt models/block/disk_drive_v2/{base,floppy,usb_1,usb_2,usb_3,led_off,led_on,led_busy}.json – dieselben Teile
wie bisher, damit der Multipart-Blockzustand (Medium, beschäftigt) gleich bleibt.

Vorderseite (Textur drive_v2_front, Zeilen 0–15 = ganze Front 14 × 7 Pixel-Einheiten, UV 0,0–16,8):
Diskettenschacht oben mittig, USB-Buchse rechts unten, LED rechts oben, Akzentstreifen unten.
"""
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/drive_v2_"
YELLOW = [(90, 60, 10), (150, 104, 24), (204, 146, 40), (255, 184, 77), (255, 214, 140), (255, 240, 210)]
TIER = {1: BLUE, 2: VIOLET, 3: YELLOW}


def front():
    img = new()
    material(img, 0, 0, 31, 15, GRAPHITE, base=2, seed=41)
    bevel(img, 0, 0, 31, 15, GRAPHITE)
    rect(img, 5, 4, 22, 5, GRAPHITE[0])                   # Diskettenschacht
    rect(img, 5, 6, 22, 6, GRAPHITE[4])                   # Lichtkante unter dem Schacht
    rect(img, 12, 2, 15, 2, GRAPHITE[3])                  # Auswurftaste
    rect(img, 24, 8, 29, 12, GRAPHITE[1])                 # USB-Buchse (Rahmen)
    rect(img, 25, 9, 28, 11, GRAPHITE[0])
    rect(img, 25, 10, 28, 10, ALU[2])                     # Kontaktzunge
    rect(img, 27, 3, 29, 4, GRAPHITE[1])                  # LED-Fassung
    accent(img, 2, 29, 14, BLUE[3], VIOLET[3])
    vent_slots(img, 3, 9, 19, 12, GRAPHITE, step=2, vertical=True)
    # Rest der Textur: Gehäusematerial für Seiten und Deckel
    material(img, 0, 16, 31, 31, GRAPHITE, base=2, seed=42)
    return img


def parts():
    """Sammeltextur: Diskette (0,0–8,4), USB-Sticks je Stufe (0,4/6/8 – 8,+2), Stecker (8,4–12,6), LEDs (12–15,0–1)."""
    img = new()
    # Diskette von oben: dunkles Gehäuse, Metallschieber, Etikett
    rect(img, 0, 0, 15, 7, (30, 34, 44))
    rect(img, 1, 0, 6, 3, ALU[3]); rect(img, 3, 1, 4, 2, ALU[1])
    rect(img, 8, 2, 14, 6, (230, 232, 238)); rect(img, 9, 3, 13, 3, BLUE[3]); rect(img, 9, 5, 12, 5, (160, 166, 178))
    for tier, ramp in TIER.items():
        y = 8 + (tier - 1) * 4
        rect(img, 0, y, 15, y + 3, ramp[2])
        rect(img, 0, y, 15, y, ramp[4])
        rect(img, 0, y + 3, 15, y + 3, ramp[1])
        for i in range(tier):
            px(img, 12 - i * 2, y + 1, ramp[5])
    # Festplatte von oben: Metallgehäuse, runder Plattenbereich, Etikett, Schrauben
    rect(img, 0, 20, 15, 31, ALU[2]); rect(img, 0, 16, 15, 31, ALU[2]); bevel(img, 0, 16, 15, 31, ALU)
    rect(img, 4, 18, 11, 23, ALU[3]); rect(img, 3, 19, 12, 22, ALU[3]); rect(img, 6, 20, 9, 21, ALU[1])
    rect(img, 3, 25, 12, 29, (230, 232, 238)); rect(img, 4, 26, 10, 26, BLUE[3]); rect(img, 4, 28, 8, 28, (160, 166, 178))
    for x, y in ((1, 17), (13, 17), (1, 29), (13, 29)):
        screw(img, x, y)
    rect(img, 16, 8, 23, 11, ALU[3]); rect(img, 17, 9, 22, 10, ALU[1])       # Stecker
    px(img, 24, 0, GRAPHITE[3]); px(img, 25, 0, GRAPHITE[3])                # LED aus
    px(img, 26, 0, GREEN[4]); px(img, 27, 0, GREEN[4])                      # LED an
    px(img, 28, 0, (255, 184, 77)); px(img, 29, 0, (255, 184, 77))          # LED beschäftigt
    return img


def models():
    t = {"front": B + "front", "parts": B + "parts"}
    case = (0, 8, 16, 16)
    feet = [box((x, 0, z), (x + 1.5, 0.5, z + 1.5), "#front", uv=list(case)) for x in (2, 12.5) for z in (2, 12.5)]
    base = feet + [
        box((1, 0.5, 1), (15, 7.5, 15), "#front", uv=list(case)),                                  # Gehäuse
        with_face(box((1, 0.5, 0.5), (15, 7.5, 1), "#front", uv=list(case)), "north", "#front", (0, 0, 16, 8)),
        box((1, 7.5, 3), (15, 7.75, 13), "#front", uv=list(case)),                                 # Deckelplatte
    ]
    write_model(RES, "disk_drive_v2/base", t, base)
    write_model(RES, "disk_drive_v2/floppy", t, [box((5.5, 4.95, -1.5), (12.5, 5.6, 1), "#parts", uv=[0, 0, 8, 4])])
    for tier in (1, 2, 3):
        y = 4 + (tier - 1) * 2
        write_model(RES, f"disk_drive_v2/usb_{tier}", t, [
            box((2.25, 2.35, -3.5), (4.25, 3.65, -0.5), "#parts", uv=[0, y, 8, y + 2]),
            box((2.6, 2.6, -0.5), (3.9, 3.4, 0.6), "#parts", uv=[8, 4, 12, 6]),
        ])
    # Festplatte zum Umziehen: liegt in einer flachen Wanne auf dem Deckel, Kabel nach hinten
    write_model(RES, "disk_drive_v2/hdd", t, [
        box((3.5, 7.75, 3.5), (12.5, 8.25, 12.5), "#front", uv=list(case)), box((4, 8.25, 4), (12, 9.75, 12), "#parts", uv=[0, 8, 8, 16]),
        box((7, 8.5, 12), (9, 9.25, 13.5), "#front", uv=[0, 8, 2, 9]), box((7.25, 7.75, 13), (8.75, 8.5, 13.5), "#front", uv=[0, 8, 2, 9])])
    for i, state in enumerate(("off", "on", "busy")):
        u = 12 + i
        write_model(RES, f"disk_drive_v2/led_{state}", t, [
            box((2.1, 5.6, 0.45), (2.9, 6.3, 0.5), "#parts", uv=[u, 0, u + 1, 0.5], only=("north",), glow=state != "off")])


# ============================ Stufe 2 ============================
# Für die neuen Blöcke nutzen die Vorderseiten automatische UVs: Modell-x → Pixel-Spalte (16 − x) · 2,
# Modell-y → Pixel-Zeile (16 − y) · 2. So lassen sich Schächte und Buchsen pixelgenau einzeichnen.

def col(x):
    return int(round((16 - x) * 2))


def row(y):
    return int(round((16 - y) * 2))


SLOTS = 5
def slot_top(i):
    return 13.5 - i * 2.5            # Oberkante von Schacht i (oben = 0)


def array_front():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=43)
    for i in range(SLOTS):
        r = row(slot_top(i))
        rect(img, col(12.5), r, col(5.5) - 1, r + 1, GRAPHITE[0])           # Schacht
        rect(img, col(12.5), r + 2, col(5.5) - 1, r + 2, GRAPHITE[4])       # Lichtkante
        rect(img, col(4.5), r, col(4.5) + 1, r, GRAPHITE[3])                # Auswurftaste
        rect(img, col(3.5), r, col(2.75) - 1, r + 1, GRAPHITE[1])           # LED-Fassung
    rect(img, 0, row(15), 31, row(15), GRAPHITE[4])
    accent(img, col(14.5), col(1.5), row(1), BLUE[3], VIOLET[3])
    return img


def hub_front():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=44)
    for xc in HUB_PORTS:
        rect(img, col(xc + 0.8), row(2.2), col(xc - 0.8) - 1, row(1.0) - 1, GRAPHITE[0])     # Buchse
        rect(img, col(xc + 0.6), row(1.7), col(xc - 0.6) - 1, row(1.7), ALU[2])             # Kontaktzunge
        rect(img, col(xc + 0.4), row(3.0), col(xc - 0.4) - 1, row(2.6) - 1, GRAPHITE[1])    # LED-Fassung
    accent(img, col(13.5), col(2.5), row(0.5), BLUE[3], VIOLET[3])
    return img


HUB_PORTS = (11.5, 9.17, 6.83, 4.5)   # Mitte der Buchsen (x), von links nach rechts aus Sicht des Spielers


def stage2():
    t = {"front": B + "front", "parts": B + "parts", "array": B + "array", "hub": B + "hub"}
    case = [0, 8, 16, 16]
    # ---- Disketten-Array ----
    feet = [box((x, 0, z), (x + 1.5, 0.5, z + 1.5), "#front", uv=case) for x in (2, 12.5) for z in (2, 12.5)]
    write_model(RES, "floppy_array_v2/base", t, feet + [
        box((1, 0.5, 1), (15, 14.5, 15), "#front", uv=case),
        with_face(box((1, 0.5, 0.5), (15, 14.5, 1), "#front", uv=case), "north", "#array", (1, 1.5, 15, 15.5)),
        box((1, 14.5, 3), (15, 14.75, 13), "#front", uv=case),
    ])
    for i in range(SLOTS):
        y = slot_top(i)
        write_model(RES, f"floppy_array_v2/floppy_{i}", t,
                    [box((5.5, y - 0.75, -1.5), (12.5, y - 0.15, 1), "#parts", uv=[0, 0, 8, 4])])
        for j, state in enumerate(("off", "on", "busy")):
            u = 12 + j
            write_model(RES, f"floppy_array_v2/led_{i}_{state}", t, [
                box((2.75, y - 1, 0.45), (3.5, y, 0.5), "#parts", uv=[u, 0, u + 1, 0.5], only=("north",),
                    glow=state != "off")])
    # ---- USB-Hub ----
    write_model(RES, "usb_hub_v2/base", t, [
        with_face(box((2, 0, 4), (14, 3.5, 12), "#front", uv=case), "north", "#hub", (2, 12.5, 14, 16)),
        box((2.5, 3.5, 5), (13.5, 3.75, 11), "#front", uv=case),
        box((7.5, 0.25, 12), (8.5, 1.0, 16), "#front", uv=case),                     # Kabel zum Computer
    ])
    for i, xc in enumerate(HUB_PORTS):
        for tier in (1, 2, 3):
            v = 4 + (tier - 1) * 2
            write_model(RES, f"usb_hub_v2/usb_{i}_{tier}", t, [
                box((xc - 1, 0.95, 1), (xc + 1, 2.25, 4), "#parts", uv=[0, v, 8, v + 2]),
                box((xc - 0.65, 1.25, 3.9), (xc + 0.65, 1.95, 4.1), "#parts", uv=[8, 4, 12, 6]),
            ])
        for j, state in enumerate(("off", "on", "busy")):
            u = 12 + j
            write_model(RES, f"usb_hub_v2/led_{i}_{state}", t, [
                box((xc - 0.4, 2.6, 3.95), (xc + 0.4, 3.0, 4), "#parts", uv=[u, 0, u + 1, 0.5], only=("north",),
                    glow=state != "off")])


save_tex(RES, front(), "drive_v2_front")
save_tex(RES, array_front(), "drive_v2_array")
save_tex(RES, hub_front(), "drive_v2_hub")
stage2()
save_tex(RES, parts(), "drive_v2_parts")
models()
print("Laufwerk-Entwurf fertig")
