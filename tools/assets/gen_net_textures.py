"""Texturen für Netzwerk, Server und Wasserkühlung (Leitungen, Server-Rack, Einschübe, Pumpe, Radiator).
Aufruf: python3 gen_net_textures.py <src/main/resources>"""
import math, os, random, sys
from texlib import *

RES = sys.argv[1]
BLOCK = os.path.join(RES, "assets", "crazypc", "textures", "block")
ITEM = os.path.join(RES, "assets", "crazypc", "textures", "item")
os.makedirs(BLOCK, exist_ok=True)
os.makedirs(ITEM, exist_ok=True)

WATER = (64, 156, 232)
WATER_L = (150, 214, 255)
COPPER = (196, 112, 72)
COPPER_L = (236, 160, 112)


def save_block(img, name):
    img.save(os.path.join(BLOCK, name + ".png"))


def save_item(img, name):
    outline_item(img)
    img.save(os.path.join(ITEM, name + ".png"))


def noise(img, amount, seed):
    rnd = random.Random(seed)
    w, h = img.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = img.getpixel((x, y))
            if a == 0:
                continue
            d = rnd.randint(-amount, amount)
            img.putpixel((x, y), (max(0, min(255, r + d)), max(0, min(255, g + d)), max(0, min(255, b + d)), a))


# ================= Leitungen =================
# Netzwerkkabel: fast weiß, wird im Modell in der Kabelfarbe eingefärbt. Feine Querrillen wie ein Kabelmantel.
cable = new(16, (226, 228, 232, 255))
for i in range(0, 16, 4):
    rect(cable, 0, i, 15, i, (196, 199, 206))
    rect(cable, i, 0, i, 15, (208, 211, 217))
noise(cable, 5, 21)
save_block(cable, "conduit_cable")

# Wasserleitung: blaues Rohr mit hellen Lichtreflexen und Kupferrand
water = new(16, (*WATER, 255))
for y in range(16):
    for x in range(16):
        t = (math.sin((x + y) * 0.7) + 1) / 2
        px(water, x, y, mix(WATER, WATER_L, 0.25 * t))
for i in range(0, 16, 5):
    px(water, i, (i * 3) % 16, WATER_L)
    px(water, (i + 2) % 16, (i * 7 + 4) % 16, WATER_L)
rect(water, 0, 0, 15, 0, COPPER_L)
rect(water, 0, 15, 15, 15, COPPER)
noise(water, 4, 22)
save_block(water, "conduit_water")

# Anschlussplatte: dunkles Gehäuse mit Akzentring
plate = casing(size=16, seed=23)
rounded_panel(plate, 3, 3, 12, 12, CASE_D, mix(ACCENT, VIOLET, 0.4), 1)
rounded_panel(plate, 6, 6, 9, 9, CASE_L, EDGE_HI, 1)
save_block(plate, "conduit_connector")

# ================= Server-Rack =================
rack_side = casing(seed=31)
for y in range(4, 28, 3):
    rect(rack_side, 5, y, 26, y, EDGE_LO)
    rect(rack_side, 5, y + 1, 26, y + 1, mix(EDGE_HI, CASE, 0.5))
accent_line(rack_side, 0, 31, 30)
save_block(rack_side, "server_rack_side")

rack_top = casing(seed=32)
for y in range(6, 27, 4):
    for x in range(6, 27, 4):
        rect(rack_top, x, y, x + 1, y + 1, EDGE_LO)
save_block(rack_top, "server_rack_top")

# Innenraum (Rückwand der leeren Schächte)
rack_inner = new(32, (*CASE_D, 255))
for y in range(0, 32, 7):
    rect(rack_inner, 0, y, 31, y, EDGE_LO)
for x in range(2, 32, 4):
    for y in range(2, 32, 7):
        px(rack_inner, x, y + 2, mix(EDGE_HI, CASE_D, 0.6))
save_block(rack_inner, "server_rack_inner")


def blade(on):
    """Vorderseite eines Einschubs: zwei schmale Griffleisten (je 5 × 6 Pixel) links und rechts, dazwischen offen.
    Links (0..4): Status-LEDs übereinander, rechts (6..10): Griff."""
    img = new(32, (*CASE_D, 255))
    off = (60, 66, 78)
    for x0 in (0, 6):
        vgrad(img, x0, 0, x0 + 4, 5, CASE_L, CASE)
        rect(img, x0, 0, x0 + 4, 0, EDGE_HI)
        rect(img, x0, 5, x0 + 4, 5, EDGE_LO)
        rect(img, x0 + 4, 0, x0 + 4, 5, EDGE_LO)
    for y, c in ((1, OK), (3, ACCENT)):                         # Status-LEDs (Spalte 2)
        px(img, 2, y, mix(c, (255, 255, 255), 0.3) if on else off)
    rect(img, 7, 1, 8, 4, CASE_D)                               # Griff
    rect(img, 7, 1, 7, 4, EDGE_HI)
    return img


save_block(blade(False), "server_blade")
save_block(blade(True), "server_blade_on")

# Teile im Einschub (eine Sammeltextur). Graue Teile werden im Modell in der Stufenfarbe eingefärbt.
parts = new(32, (0, 0, 0, 255))
# RAM (0,0)-(15,4): Kühlblech mit Rillen, oben hell
rect(parts, 0, 0, 15, 4, (200, 200, 200))
rect(parts, 0, 0, 15, 0, (255, 255, 255))
for x in range(1, 16, 3):
    rect(parts, x, 2, x, 3, (150, 150, 150))
rect(parts, 0, 4, 15, 4, (110, 110, 110))
# Grafikkarte vorne (0,6)-(15,9): dunkle Blende mit Lüftungsschlitzen, unten Leuchtstreifen
rect(parts, 0, 6, 15, 9, (70, 70, 70))
rect(parts, 0, 6, 15, 6, (120, 120, 120))
for x in range(1, 15, 2):
    rect(parts, x, 7, x, 8, (30, 30, 30))
rect(parts, 0, 9, 15, 9, (255, 255, 255))
# Grafikkarte Rest (0,10)-(15,13)
rect(parts, 0, 10, 15, 13, (75, 75, 75))
rect(parts, 0, 11, 15, 11, (255, 255, 255))
rect(parts, 0, 13, 15, 13, (45, 45, 45))
# CPU (16,0)-(21,5): Gehäuse mit hellem Deckel
rect(parts, 16, 0, 21, 5, (90, 90, 90))
rect(parts, 17, 1, 20, 4, (230, 230, 230))
# Kühlkörper (22,0)-(31,5): Aluminium-Lamellen (nicht eingefärbt)
for x in range(22, 32):
    rect(parts, x, 0, x, 5, (190, 196, 206) if x % 2 else (98, 104, 116))
# Lüfter (16,6)-(23,13)
rect(parts, 16, 6, 23, 13, CASE_D)
for y in range(6, 14):
    for x in range(16, 24):
        d = math.hypot(x - 19.5, y - 9.5)
        if d < 3.6:
            a = math.atan2(y - 9.5, x - 19.5)
            px(parts, x, y, mix((60, 66, 78), (150, 158, 172), (math.sin(a * 3 + d) + 1) / 2) if d > 1 else EDGE_HI)
# Wasserkühler (24,6)-(31,13): Kupferrahmen, Wasserfenster mit Bläschen
rect(parts, 24, 6, 31, 13, COPPER)
rect(parts, 24, 6, 31, 6, COPPER_L)
rect(parts, 25, 8, 30, 12, WATER)
for x, y in ((26, 9), (28, 11), (29, 9)):
    px(parts, x, y, WATER_L)
# HDD (0,14)-(7,19), SSD (8,14)-(15,19), NVMe (16,14)-(23,17), Weiß (24,14)-(31,19)
rect(parts, 0, 14, 7, 19, (150, 156, 166))
rect(parts, 2, 15, 5, 17, (210, 214, 222))
rect(parts, 8, 14, 15, 19, CASE)
rect(parts, 8, 18, 15, 18, ACCENT)
rect(parts, 16, 14, 23, 17, (24, 60, 44))
for x in range(17, 23, 2):
    rect(parts, x, 15, x, 16, (30, 32, 38))
rect(parts, 24, 14, 31, 19, (255, 255, 255))
# Platine als Boden (0,20)-(31,31)
rect(parts, 0, 20, 31, 31, (22, 46, 40))
for y in range(22, 32, 3):
    rect(parts, 0, y, 31, y, (34, 70, 58))
for x in range(3, 32, 5):
    rect(parts, x, 20, x, 31, (30, 62, 52))
    px(parts, x, 21 + x % 9, GOLD)
save_block(parts, "server_parts")

# ================= Pumpe =================
def pump_front(on):
    img = casing(seed=41)
    rounded_panel(img, 6, 5, 25, 24, EDGE_LO, mix(EDGE_HI, CASE, 0.2), 2)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 14.5)
            if d < 8.5:
                a = math.atan2(y - 14.5, x - 15.5)
                blade_ = (math.sin(a * 5 + d * 0.5) + 1) / 2
                base = mix((16, 40, 70), WATER, 0.6) if on else (22, 26, 34)
                hi = WATER_L if on else (70, 78, 92)
                px(img, x, y, mix(base, hi, blade_ * (0.7 if on else 0.4)))
    led(img, 15, 14, WATER_L if on else (80, 88, 100), glow=on)
    accent_line(img, 4, 27, 28, WATER if on else EDGE_HI, ACCENT if on else EDGE_HI)
    return img


save_block(pump_front(False), "pump_front")
save_block(pump_front(True), "pump_front_on")
pump_top = casing(seed=42)
for y in range(32):
    for x in range(32):
        d = math.hypot(x - 15.5, y - 15.5)
        if 6 <= d < 8:
            px(pump_top, x, y, mix(COPPER, COPPER_L, (x + y) / 62))
        elif d < 6:
            px(pump_top, x, y, (12, 30, 52))
save_block(pump_top, "pump_top")
pump_side = casing(seed=43)
rect(pump_side, 0, 14, 31, 17, mix(COPPER, CASE, 0.3))
rect(pump_side, 0, 14, 31, 14, COPPER_L)
vents(pump_side, 6, 4, 3, 20)
save_block(pump_side, "pump_side")

# ================= Radiator =================
rad = new(32, (*CASE_D, 255))
for x in range(32):
    for y in range(32):
        fin = x % 3
        c = (150, 160, 176) if fin == 0 else (96, 104, 118) if fin == 1 else (40, 44, 54)
        px(rad, x, y, c)
rect(rad, 0, 0, 31, 2, CASE_L)
rect(rad, 0, 29, 31, 31, CASE_L)
rect(rad, 0, 0, 31, 0, EDGE_HI)
rect(rad, 0, 31, 31, 31, EDGE_LO)
accent_line(rad, 2, 29, 30, WATER, ACCENT)
save_block(rad, "radiator_side")
rad_top = casing(seed=51)
for x in range(3, 29, 3):
    rect(rad_top, x, 3, x, 28, (120, 130, 146))
rect(rad_top, 3, 14, 28, 17, mix(COPPER, CASE, 0.2))
rect(rad_top, 3, 14, 28, 14, COPPER_L)
save_block(rad_top, "radiator_top")

# ================= Items =================
# Netzwerkkabel (wird je Farbe eingefärbt): aufgerollter Kabelring mit Stecker
img = new(16)
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        if 3.5 <= d < 6.5:
            ring = int(d) % 2
            px(img, x, y, (236, 238, 242) if ring else (188, 192, 200))
rect(img, 11, 11, 14, 13, (214, 218, 224))
rect(img, 13, 12, 14, 12, (140, 146, 156))
save_item(img, "network_cable")

# Wasserleitung: Rohrstück mit Kupfermuffen
img = new(16)
for i in range(2, 14):
    rect(img, i, 15 - i - 2, i + 1, 15 - i, WATER)
    px(img, i, 15 - i - 2, WATER_L)
rect(img, 1, 11, 4, 14, COPPER)
rect(img, 1, 11, 4, 11, COPPER_L)
rect(img, 11, 1, 14, 4, COPPER)
rect(img, 11, 1, 14, 1, COPPER_L)
save_item(img, "water_pipe")

# Server-Einschub: flaches Gehäuse mit Griff und LEDs
img = new(16)
rounded_panel(img, 1, 4, 14, 11, CASE, EDGE_HI, 1)
for x in range(3, 8):
    rect(img, x, 6, x, 9, EDGE_LO if x % 2 else CASE_L)
px(img, 9, 6, OK); px(img, 9, 8, ACCENT)
rect(img, 11, 5, 12, 10, CASE_D)
accent_line(img, 2, 13, 11)
save_item(img, "server_blade")

# Wasserkühler: Kupferplatte mit Wasserkanal und zwei Anschlüssen
img = new(16)
rounded_panel(img, 2, 3, 13, 13, COPPER, COPPER_L, 1)
rounded_panel(img, 4, 5, 11, 11, (18, 34, 56), WATER, 1)
for x in range(5, 11):
    px(img, x, 8, WATER_L if x % 2 else WATER)
rect(img, 4, 1, 5, 2, (180, 186, 196))
rect(img, 10, 1, 11, 2, (180, 186, 196))
save_item(img, "water_block")

print("Netz-/Server-/Kühltexturen fertig")
