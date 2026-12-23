"""Neues Design: alle Item-Texturen in 32 × 32 (Entwürfe unter textures/item/v2/).

Aufruf: python3 design_items.py <src/main/resources>
Bauteile kommen aus items_parts.py, hier: Medien, Leitungen, Material, Handbuch, Standfuß, defektes Teil.
"""
import math
import os
import sys

from pixel import *
from items_parts import (ORANGE, TIER, GOLD, outline, pips, disc, cpu, gpu, sound_card, ram, hdd, ssd, nvme, fan,
                         heatsink, water_block, server_blade)

RES = sys.argv[1]
OUT = os.path.join(RES, "assets/crazypc/textures/item/v2")


def thick_line(img, x0, y0, x1, y1, w, f):
    """Diagonale Röhre: f(t quer −1…1, s längs 0…1) → Farbe oder None."""
    dx, dy = x1 - x0, y1 - y0
    n = math.hypot(dx, dy)
    for y in range(32):
        for x in range(32):
            s = ((x + 0.5 - x0) * dx + (y + 0.5 - y0) * dy) / (n * n)
            q = ((x + 0.5 - x0) * -dy + (y + 0.5 - y0) * dx) / n
            if 0 <= s <= 1 and abs(q) <= w:
                c = f(q / w, s)
                if c:
                    px(img, x, y, c[:3], c[3] if len(c) > 3 else 255)


def tube_item(core):
    """Glasröhre schräg mit Inhalt und zwei Stahlringen (Wasserrohr, Stromkabel)."""
    img = new()
    def f(q, s):
        if abs(s - 0.12) < 0.05 or abs(s - 0.88) < 0.05:
            return GRAPHITE[4] if q < 0 else GRAPHITE[2]
        if q < -0.75:
            return (225, 240, 255)
        if q > 0.8:
            return (110, 140, 175)
        return core(q, s) or (175, 205, 235)
    thick_line(img, 5, 27, 27, 5, 4.2, f)
    return outline(img)


def water_pipe():
    return tube_item(lambda q, s: mix(BLUE[4], BLUE[2], (q + 1) / 2) if abs(q) < 0.6 else None)


def power_cable():
    return tube_item(lambda q, s: mix((255, 245, 200), ORANGE[3], abs(q) / 0.4) if abs(q) < 0.4 else None)


def network_cable():
    """Glasfaser-Rolle (grau/weiß gezeichnet – wird im Spiel in der Kabelfarbe eingefärbt)."""
    img = new()
    disc(img, 16, 16, 12, lambda d, a: (235, 235, 235) if 9 <= d <= 12 and int(d * 2) % 2 == 0 else (
        (170, 170, 170) if 9 <= d <= 12 else None))
    disc(img, 16, 16, 9, lambda d, a: (120, 120, 120) if d > 7.5 else None)
    thick_line(img, 22, 20, 29, 27, 1.4, lambda q, s: (250, 250, 250) if q < 0 else (190, 190, 190))
    rect(img, 27, 26, 30, 29, ALU[3])                                    # Stecker
    return outline(img)


def floppy():
    img = new()
    rect(img, 4, 4, 27, 27, (30, 34, 44)); bevel(img, 4, 4, 27, 27, GRAPHITE)
    rect(img, 9, 4, 21, 12, ALU[3]); bevel(img, 9, 4, 21, 12, ALU); rect(img, 17, 6, 19, 10, GRAPHITE[0])
    rect(img, 7, 16, 24, 27, (232, 234, 240)); rect(img, 9, 18, 21, 18, BLUE[3]); rect(img, 9, 21, 19, 21, GRAPHITE[4])
    rect(img, 9, 23, 16, 23, GRAPHITE[4])
    return outline(img)


def usb(tier):
    t = TIER[tier]
    img = new()
    thick_line(img, 9, 23, 22, 10, 4.5, lambda q, s: t[4] if q < -0.6 else (t[1] if q > 0.6 else t[2]))
    thick_line(img, 21, 11, 27, 5, 2.8, lambda q, s: ALU[4] if q < -0.3 else ALU[2])
    disc(img, 9, 23, 1.3, lambda d, a: (0, 0, 0))
    px(img, 15, 17, t[5]); px(img, 16, 16, t[5])
    img2 = outline(img)
    for i in range(tier):
        px(img2, 12 + i * 2, 21 - i * 2, (255, 255, 255))
    return img2


def silver():
    img = new()
    for y in range(11, 23):
        inset = (22 - y) // 3
        for x in range(4 + inset, 28 - inset):
            c = mix(ALU[5], ALU[2], (y - 11) / 12)
            if y == 11 or x == 4 + inset:
                c = (245, 248, 255)
            px(img, x, y, c)
    for x, y in ((9, 13), (10, 13), (11, 14)):
        px(img, x, y, (255, 255, 255))
    return outline(img)


def manual():
    img = new()
    rect(img, 6, 3, 26, 28, (40, 30, 90))
    for y in range(3, 29):
        rect(img, 7, y, 25, y, mix(BLUE[2], VIOLET[2], (y - 3) / 25))
    rect(img, 6, 3, 7, 28, GRAPHITE[1])                                  # Buchrücken
    rect(img, 24, 4, 26, 27, (235, 235, 240))                            # Seiten
    rect(img, 11, 9, 21, 15, GRAPHITE[1]); rect(img, 12, 10, 20, 14, BLUE[4])   # kleiner Bildschirm
    rect(img, 15, 15, 17, 17, GRAPHITE[1]); rect(img, 13, 18, 19, 18, GRAPHITE[1])
    rect(img, 10, 22, 22, 22, (240, 240, 250)); rect(img, 12, 24, 20, 24, (200, 200, 220))
    return outline(img)


def monitor_stand():
    img = new()
    rect(img, 6, 23, 25, 26, GRAPHITE[3]); bevel(img, 6, 23, 25, 26, GRAPHITE)
    rect(img, 14, 8, 17, 22, GRAPHITE[2]); bevel(img, 14, 8, 17, 22, GRAPHITE)
    rect(img, 11, 5, 20, 8, ALU[3]); bevel(img, 11, 5, 20, 8, ALU)
    rect(img, 8, 26, 23, 26, BLUE[3])
    return outline(img)


def broken_part():
    img = cpu(1).copy()
    for y in range(32):
        for x in range(32):
            r, g, b, a = img.getpixel((x, y))
            if a:
                gray = (r + g + b) // 3
                px(img, x, y, mix((gray, gray, gray), (40, 30, 20), 0.45))
    for x, y in ((9, 7), (10, 8), (11, 10), (12, 11), (13, 13), (12, 14), (14, 15), (15, 17), (17, 18), (18, 20)):
        px(img, x, y, (0, 0, 0)); px(img, x + 1, y, (60, 40, 30))
    for x, y in ((20, 8), (21, 9), (22, 7)):
        px(img, x, y, ORANGE[3])                                         # Glutpunkte
    return img


def coolant():
    """Kanister mit türkiser Kühlflüssigkeit und Schneeflocke."""
    teal = [(6, 48, 52), (10, 92, 96), (18, 140, 140), (47, 211, 192), (130, 240, 225), (215, 255, 248)]
    img = new()
    rect(img, 8, 9, 24, 28, GRAPHITE[2]); bevel(img, 8, 9, 24, 28, GRAPHITE)   # Kanister
    rect(img, 10, 11, 22, 26, ALU[2])
    for y in range(15, 26):
        rect(img, 10, y, 22, y, mix(teal[4], teal[2], (y - 15) / 11))        # Füllung im Sichtfenster
    rect(img, 10, 14, 22, 14, teal[5])
    rect(img, 13, 4, 19, 8, GRAPHITE[3]); bevel(img, 13, 4, 19, 8, GRAPHITE)   # Griff
    for x in range(15, 18):
        for y in range(5, 8):
            px(img, x, y, (0, 0, 0), 0)                                     # Griffloch
    rect(img, 19, 6, 22, 8, ALU[3])                                           # Ausguss
    for dx, dy in ((0, 0), (-2, 0), (2, 0), (0, -2), (0, 2), (-1, -1), (1, 1), (-1, 1), (1, -1)):
        px(img, 16 + dx, 20 + dy, teal[5])                                    # Schneeflocke
    return outline(img)


def save(img, name):
    os.makedirs(OUT, exist_ok=True)
    img.save(os.path.join(OUT, name + ".png"))


ITEMS = {"hdd": hdd(), "ssd": ssd(), "nvme": nvme(), "fan": fan(), "heatsink": heatsink(),
         "water_block": water_block(), "server_blade": server_blade(), "floppy_disk": floppy(),
         "water_pipe": water_pipe(), "power_cable": power_cable(), "network_cable": network_cable(),
         "silber": silver(), "manual": manual(), "monitor_stand": monitor_stand(), "broken_part": broken_part(),
         "coolant": coolant()}
for t in (1, 2, 3):
    ITEMS[f"cpu_{t}"], ITEMS[f"gpu_{t}"], ITEMS[f"ram_{t}"], ITEMS[f"usb_stick_{t}"] = cpu(t), gpu(t), ram(t), usb(t)
    ITEMS[f"sound_card_{t}"] = sound_card(t)
for name, img in ITEMS.items():
    save(img, name)
print(len(ITEMS), "Item-Entwürfe fertig")
