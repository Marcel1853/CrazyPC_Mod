"""Erzeugt die Blocktexturen (32×32) von CrazyPC. Aufruf: python3 gen_block_textures.py <ausgabeordner>"""
import math, os, sys
from texlib import *

OUT = sys.argv[1]
os.makedirs(OUT, exist_ok=True)


def save(img, name):
    img.save(os.path.join(OUT, name + ".png"))


# ---------------- Computer ----------------
side = casing(seed=1)
vents(side, 4, 6, 4, 10)
accent_line(side, 0, 31, 27)
save(side, "computer_side")

top = casing(seed=2)
for y in range(10, 22, 3):
    for x in range(10, 22, 3):
        px(top, x, y, EDGE_LO)
        px(top, x + 1, y + 1, mix(EDGE_HI, CASE, 0.5))
save(top, "computer_top")

front = casing(seed=3)
# Bildschirmfläche passt zum vertieften Bildschirm im 3D-Modell (x 1,5–14,5 / y 4,5–13,5)
glass(front, 4, 6, 27, 21)
accent_line(front, 3, 16, 27)
vents(front, 4, 24, 2, 10)
rounded_panel(front, 23, 25, 26, 27, CASE_D, EDGE_HI, 1)      # Einschaltknopf
led(front, 24, 26, (70, 78, 92), glow=False)
save(front, "computer_front")

# Leuchtender Bildschirm (wird als eigenes, leuchtendes Element über die Front gelegt)
screen = new(32)
vgrad(screen, 3, 5, 28, 22, (14, 30, 52), (8, 14, 26))
for i, (length, color) in enumerate(((10, ACCENT), (16, (180, 200, 230)), (7, (180, 200, 230)), (12, OK))):
    y = 7 + i * 3
    for x in range(5, 5 + length):
        px(screen, x, y, mix(color, (14, 30, 52), 0.15 if x % 4 else 0.35))
px(screen, 5, 20, ACCENT)                                      # Eingabezeile mit Cursor
px(screen, 7, 20, (220, 230, 245)); px(screen, 8, 20, (220, 230, 245))
for x in range(3, 29):
    blend(screen, x, 5, (120, 190, 255), 0.25)
rect(screen, 23, 25, 26, 27, mix(OK, (255, 255, 255), 0.2))   # Knopf leuchtet grün
led(screen, 24, 26, OK)
save(screen, "computer_screen_on")

# ---------------- Monitore ----------------
def monitor_front(accent0, accent1, seed):
    img = casing(seed=seed)
    rect(img, 1, 1, 30, 30, EDGE_LO)
    vgrad(img, 2, 2, 29, 29, (16, 19, 26), GLASS)
    for x in range(2, 30):                                      # Akzentkante unten
        t = (x - 2) / 27
        px(img, x, 30, mix(accent0, accent1, t))
    return img


save(monitor_front((120, 128, 140), (170, 176, 188), 4), "monitor_front")
save(monitor_front(ACCENT, VIOLET, 5), "advanced_monitor_front")

mside = casing(seed=6)
accent_line(mside, 0, 31, 30, (110, 118, 130), (150, 156, 168))
save(mside, "monitor_side")
aside = casing(seed=7)
accent_line(aside, 0, 31, 30)
save(aside, "advanced_monitor_side")

# ---------------- Laufwerk ----------------
drive = casing(seed=8)
# Passend zum 3D-Modell: Diskettenschacht Mitte links, USB-Buchse rechts, LED-Fassung links
rounded_panel(drive, 5, 12, 23, 17, CASE_D, EDGE_HI, 1)       # Schachtblende
rect(drive, 7, 14, 21, 15, (4, 5, 8))                          # Schacht
rect(drive, 7, 13, 21, 13, mix(EDGE_HI, CASE, 0.4))
rounded_panel(drive, 22, 22, 27, 26, CASE_D, EDGE_HI, 1)      # USB-Buchse
rect(drive, 23, 23, 26, 25, (4, 5, 8))
rect(drive, 23, 24, 26, 24, (150, 158, 170))
rounded_panel(drive, 3, 23, 6, 26, CASE_D, EDGE_HI, 1)        # LED-Fassung
accent_line(drive, 3, 18, 29)
save(drive, "disk_drive_front")

# Atlas für die Teile am Laufwerk: Diskette, USB-Sticks (3 Stufen), Stecker, LEDs
parts = new(32)
rect(parts, 0, 0, 15, 7, CASE)                                 # Diskette (Kante)
rect(parts, 0, 0, 15, 0, EDGE_HI)
rect(parts, 2, 2, 10, 5, (225, 230, 238))                      # Etikett
accent_line(parts, 2, 10, 2)
rect(parts, 11, 1, 14, 6, (150, 158, 170))                     # Metallschieber
for tier, color in TIERS.items():
    y0 = 8 + (tier - 1) * 4
    rect(parts, 0, y0, 15, y0 + 3, mix(color, CASE_D, 0.25))
    rect(parts, 0, y0, 15, y0, mix(color, (255, 255, 255), 0.35))
    for i in range(tier):
        px(parts, 3 + i * 3, y0 + 2, (240, 244, 250))
rect(parts, 16, 8, 23, 11, (190, 198, 210))                    # Stecker
rect(parts, 18, 9, 21, 10, (90, 96, 108))
rect(parts, 24, 0, 25, 1, (40, 44, 52))                        # LED aus
rect(parts, 26, 0, 27, 1, mix(OK, (255, 255, 255), 0.3))       # LED an (grün)
rect(parts, 28, 0, 29, 1, mix(WARN, (255, 255, 255), 0.3))     # LED Zugriff (gelb)
save(parts, "drive_parts")

# ---------------- Lautsprecher ----------------
spk = casing(seed=9)
for y in range(32):
    for x in range(32):
        d = math.hypot(x - 15.5, y - 15.5)
        if 11.5 <= d < 12.5:
            px(spk, x, y, mix(ACCENT, VIOLET, (x + y) / 62))
        elif d < 11 and x % 3 == 1 and y % 3 == 1:
            px(spk, x, y, EDGE_LO)
            px(spk, x + 1, y + 1, mix(EDGE_HI, CASE, 0.6)) if d < 10 else None
rounded_panel(spk, 13, 13, 18, 18, CASE_L, EDGE_HI, 1)
save(spk, "speaker_front")

# ---------------- Tastatur ----------------
kb = casing(seed=10)
rounded_panel(kb, 2, 6, 29, 25, CASE_D, EDGE_HI, 1)
for row in range(4):
    y = 8 + row * 4
    x = 4 + (row % 2)
    while x + 2 <= 27:
        cap = CASE_L if row < 3 else CASE_L
        rect(kb, x, y, x + 1, y + 2, cap)
        px(kb, x, y, mix(EDGE_HI, CASE_L, 0.3))
        x += 3
rect(kb, 4, 24 - 1, 27, 23, CASE_D)
rect(kb, 9, 22, 22, 23, CASE_L)                               # Leertaste
rect(kb, 9, 22, 22, 22, mix(EDGE_HI, CASE_L, 0.3))
accent_line(kb, 3, 28, 7)
save(kb, "keyboard_top")
save(casing(seed=11), "keyboard_side")

# ---------------- Kreativ-Energie ----------------
ce = casing(seed=12)
for y in range(32):
    for x in range(32):
        d = abs(x - 15.5) + abs(y - 15.5)
        if d < 11:
            t = d / 11
            px(ce, x, y, mix((255, 120, 255), (60, 30, 110), t))
        elif d < 12:
            px(ce, x, y, VIOLET)
for i in range(4, 28):
    px(ce, i, 3, mix(VIOLET, (255, 120, 255), (i - 4) / 24))
    px(ce, i, 28, mix((255, 120, 255), VIOLET, (i - 4) / 24))
led(ce, 15, 15, (255, 255, 255))
save(ce, "creative_energy")

print("Blocktexturen fertig:", len(os.listdir(OUT)))
