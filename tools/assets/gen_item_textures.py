"""Erzeugt die Itemtexturen (16×16) von CrazyPC. Aufruf: python3 gen_item_textures.py <ausgabeordner>"""
import math, os, sys
from texlib import *

OUT = sys.argv[1]
os.makedirs(OUT, exist_ok=True)


def save(img, name):
    outline_item(img)
    img.save(os.path.join(OUT, name + ".png"))


# ---------------- CPU (Stufe 1–3) ----------------
for tier, color in TIERS.items():
    img = new(16)
    for i in range(3, 13, 2):                                  # Pins rundherum
        for x, y in ((i, 1), (i, 14), (1, i), (14, i)):
            px(img, x, y, GOLD)
    rounded_panel(img, 2, 2, 13, 13, CASE, EDGE_HI, 1)
    rounded_panel(img, 5, 5, 10, 10, mix(color, CASE_D, 0.55), color, 1)   # Chip-Kern
    for i in range(tier):                                      # Stufenpunkte
        px(img, 4 + i * 2, 12, color)
    px(img, 6, 6, mix(color, (255, 255, 255), 0.5))
    save(img, f"cpu_{tier}")

# ---------------- RAM (Stufe 1–3) ----------------
for tier, color in TIERS.items():
    img = new(16)
    rect(img, 1, 4, 14, 11, CASE_D)
    rect(img, 1, 4, 14, 4, EDGE_HI)
    rect(img, 1, 5, 14, 8, mix(color, CASE, 0.35))             # Kühlblech in Stufenfarbe
    accent_line(img, 2, 13, 5, mix(color, (255, 255, 255), 0.3), color)
    for x in range(2, 14, 3):
        rect(img, x, 9, x + 1, 10, CASE_L)                     # Speicherchips
    for x in range(2, 14):
        if x != 8:
            px(img, x, 12, GOLD if x % 2 else GOLD_D)          # Kontakte mit Kerbe
    for i in range(tier):
        px(img, 12 - i * 2, 7, (240, 245, 255))
    save(img, f"ram_{tier}")

# ---------------- HDD ----------------
img = new(16)
rounded_panel(img, 2, 1, 13, 14, (120, 128, 140), (170, 176, 188), 1)
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 6.5)
        if d < 4.6:
            px(img, x, y, mix((210, 216, 226), (140, 148, 160), d / 4.6))
px(img, 7, 6, CASE_D); px(img, 8, 7, CASE_D)
for i in range(4):                                             # Schreib-/Lesearm
    px(img, 11 - i, 11 - i, CASE_D)
rect(img, 4, 12, 11, 12, CASE_D)
save(img, "hdd")

# ---------------- SSD ----------------
img = new(16)
rounded_panel(img, 2, 3, 13, 12, CASE, EDGE_HI, 1)
rect(img, 4, 5, 11, 7, mix(OK, CASE, 0.25))
accent_line(img, 4, 11, 5, OK, ACCENT)
rect(img, 4, 9, 7, 10, CASE_L)
led(img, 11, 10, OK, glow=False)
save(img, "ssd")

# ---------------- NVMe (M.2) ----------------
img = new(16)
rect(img, 0, 6, 15, 9, (24, 40, 36))
rect(img, 0, 6, 15, 6, (50, 80, 70))
rect(img, 3, 7, 5, 8, CASE_D); rect(img, 7, 7, 10, 8, CASE_D)
accent_line(img, 7, 10, 7, ACCENT, VIOLET)
for y in range(6, 10):
    px(img, 0, y, GOLD if y % 2 else GOLD_D)
px(img, 15, 7, (0, 0, 0), 0); px(img, 15, 8, (0, 0, 0), 0)    # Schraubkerbe
save(img, "nvme")

# ---------------- Lüfter ----------------
img = new(16)
rounded_panel(img, 1, 1, 14, 14, CASE, EDGE_HI, 1)
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        if d < 6:
            a = math.atan2(y - 7.5, x - 7.5) + d * 0.35
            blade = (math.sin(a * 5) > 0.1)
            px(img, x, y, mix((90, 200, 230), CASE_D, 0.2 + d / 10) if blade else CASE_D)
rounded_panel(img, 6, 6, 9, 9, ACCENT, None, 1)
save(img, "fan")

# ---------------- Kühlkörper ----------------
img = new(16)
rect(img, 1, 11, 14, 13, (150, 158, 170))
rect(img, 1, 11, 14, 11, (200, 206, 216))
for x in range(2, 14, 2):
    rect(img, x, 2, x, 10, mix((210, 216, 226), (120, 128, 140), (x % 4) / 4))
save(img, "heatsink")

# ---------------- Grafikkarte (Stufe 1–3): Platine mit Lüfter, Slotblech links ----------------
for tier, color in TIERS.items():
    img = new(16)
    rect(img, 1, 3, 1, 12, (170, 178, 190))                    # Slotblech
    rounded_panel(img, 2, 3, 14, 11, CASE, EDGE_HI, 1)         # Kühlerabdeckung
    for x in range(4, 14, 2):                                  # Kontaktleiste unten
        px(img, x, 12, GOLD)
    for y in range(4, 11):                                     # Lüfter
        for x in range(5, 12):
            d = math.hypot(x - 8, y - 7)
            if d <= 3.2:
                px(img, x, y, mix(color, CASE_D, 0.15 + d / 6))
    px(img, 8, 7, mix(color, (255, 255, 255), 0.5))
    accent_line(img, 3, 13, 4, color, mix(color, (255, 255, 255), 0.3))
    for i in range(tier):                                      # Stufenpunkte
        px(img, 12, 6 + i * 2, color)
    save(img, f"gpu_{tier}")

# ---------------- Diskette ----------------
img = new(16)
rounded_panel(img, 1, 1, 14, 14, CASE, EDGE_HI, 1)
rect(img, 4, 1, 11, 5, (150, 158, 170))                        # Metallschieber
rect(img, 8, 2, 9, 4, CASE_D)
rect(img, 3, 8, 12, 13, (225, 230, 238))                       # Etikett
accent_line(img, 3, 12, 8)
rect(img, 4, 10, 10, 10, (150, 158, 170)); rect(img, 4, 12, 8, 12, (150, 158, 170))
save(img, "floppy_disk")

# ---------------- USB-Stick (Stufe 1–3: 512 KB, 2 MB, 8 MB) ----------------
for tier, color in TIERS.items():
    img = new(16)
    for i in range(9):                                         # schräger Stick: Gehäuse unten links → oben rechts
        x, y = 3 + i, 12 - i
        rect(img, x - 2, y - 2, x + 1, y + 1, mix(color, CASE_D, 0.25))
    for i in range(9):
        x, y = 3 + i, 12 - i
        px(img, x - 2, y - 2, mix(color, (255, 255, 255), 0.35))   # Glanzkante
    for i in range(3):                                         # Metallstecker oben rechts
        x, y = 12 + i, 3 - i
        rect(img, x - 1, y - 1, x + 1, y + 1, (190, 198, 210))
    px(img, 13, 2, (90, 96, 108)); px(img, 14, 1, (90, 96, 108))
    for i in range(tier):                                      # Stufenpunkte
        px(img, 5 + i * 2, 11 - i * 2, (240, 244, 250))
    save(img, f"usb_stick_{tier}")

# ---------------- Handbuch (Ingame-Wiki) ----------------
img = new(16)
rect(img, 3, 2, 13, 14, (225, 230, 238))                       # Seiten (rechts sichtbar)
rect(img, 3, 13, 13, 13, (180, 186, 198))
rounded_panel(img, 2, 1, 12, 13, mix(ACCENT, CASE_D, 0.45), ACCENT, 1)   # Einband
rect(img, 2, 1, 3, 13, mix(ACCENT, CASE_D, 0.7))              # Buchrücken
rect(img, 5, 4, 10, 8, GLASS)                                 # kleiner Bildschirm auf dem Einband
rect(img, 6, 5, 7, 5, OK); rect(img, 6, 6, 9, 6, ACCENT)
rect(img, 7, 9, 8, 9, EDGE_HI)                                # Standfuß
accent_line(img, 5, 10, 11)
save(img, "manual")

# ---------------- Kaputtes Teil ----------------
img = new(16)
for i in range(3, 13, 2):
    for x, y in ((i, 1), (i, 14), (1, i), (14, i)):
        px(img, x, y, GOLD_D)
rounded_panel(img, 2, 2, 13, 13, (36, 30, 28), (70, 60, 56), 1)
for x, y in ((5, 3), (6, 4), (6, 5), (7, 6), (8, 7), (8, 8), (9, 9), (10, 10), (10, 11), (7, 7), (6, 8)):
    px(img, x, y, (8, 6, 6))                                   # Riss
for x, y, c in ((7, 8, BAD), (9, 8, WARN), (5, 9, BAD), (10, 6, WARN)):
    px(img, x, y, c)                                           # Glut
for x, y in ((11, 4), (4, 11), (12, 12)):
    px(img, x, y, (20, 18, 18))
save(img, "broken_part")

print("Itemtexturen fertig:", len(os.listdir(OUT)))
