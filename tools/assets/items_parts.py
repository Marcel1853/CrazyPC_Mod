"""Neue Item-Texturen (32 × 32) für Bauteile: CPU, GPU, RAM, Speicher, Kühlung, Server-Einschub.

Wird von design_items.py genutzt. Stil: Licht von oben links, dunkle Umrisslinie, Stufenfarbe als Akzent
(Stufe 1 blau, 2 violett, 3 orange) plus 1–3 Punkte.
"""
import math

from pixel import *

ORANGE = [(90, 30, 4), (160, 62, 10), (230, 110, 20), (255, 150, 40), (255, 200, 110), (255, 240, 200)]
TIER = {1: BLUE, 2: VIOLET, 3: ORANGE}
PCB = [(8, 30, 22), (14, 48, 34), (20, 70, 50), (30, 96, 68), (52, 130, 94), (90, 170, 130)]
GOLD = [(110, 80, 20), (170, 128, 36), (220, 176, 60), (245, 210, 100), (255, 236, 160), (255, 248, 220)]
COPPER = [(90, 40, 20), (150, 72, 36), (200, 104, 56), (230, 140, 84), (245, 180, 130), (255, 220, 190)]


def outline(img, c=(12, 14, 20)):
    """Dunkle Umrisslinie um alles, was nicht durchsichtig ist (macht Items im Inventar lesbar)."""
    w, h = img.size
    src = img.copy()
    for y in range(h):
        for x in range(w):
            if src.getpixel((x, y))[3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if 0 <= x + dx < w and 0 <= y + dy < h and src.getpixel((x + dx, y + dy))[3] > 200:
                    px(img, x, y, c)
                    break
    return img


def pips(img, x, y, tier, ramp):
    for i in range(tier):
        px(img, x + i * 3, y, ramp[5]); px(img, x + i * 3 + 1, y, ramp[4])


def disc(img, cx, cy, r, f):
    for y in range(32):
        for x in range(32):
            d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if d <= r:
                c = f(d, math.atan2(y + 0.5 - cy, x + 0.5 - cx))
                if c:
                    px(img, x, y, c)


def cpu(tier):
    t = TIER[tier]
    img = new()
    rect(img, 4, 4, 27, 27, PCB[2]); bevel(img, 4, 4, 27, 27, PCB)
    for i in range(6, 26, 3):                                            # goldene Kontakte am Rand
        for x, y in ((i, 4), (i, 27), (4, i), (27, i)):
            px(img, x, y, GOLD[3])
    rect(img, 8, 8, 23, 23, ALU[3]); material(img, 9, 9, 22, 22, ALU, base=3, seed=tier)
    bevel(img, 8, 8, 23, 23, ALU)
    rect(img, 11, 11, 20, 13, t[3]); rect(img, 11, 14, 16, 14, t[2])     # Logo-Streifen
    rect(img, 11, 17, 20, 17, ALU[1]); rect(img, 11, 19, 17, 19, ALU[1])
    pips(img, 11, 21, tier, t)
    return outline(img)


def gpu(tier):
    t = TIER[tier]
    img = new()
    rect(img, 3, 9, 28, 24, GRAPHITE[2]); bevel(img, 3, 9, 28, 24, GRAPHITE)
    rect(img, 1, 8, 3, 25, ALU[3]); rect(img, 1, 8, 1, 25, ALU[5])       # Slotblech
    for cx in (10, 21):                                                  # zwei Lüfter
        disc(img, cx, 16.5, 5.5, lambda d, a: GRAPHITE[0] if d > 4.8 else (
            t[3] if d < 1.5 else (GRAPHITE[4] if math.cos(a * 5 + d * 0.5) > 0.3 else GRAPHITE[1])))
    rect(img, 4, 10, 27, 10, t[3])                                       # Akzentlinie oben
    rect(img, 6, 25, 22, 27, PCB[2]); rect(img, 8, 27, 20, 27, GOLD[3])  # PCIe-Kontakte
    px(img, 14, 27, PCB[2])
    pips(img, 22, 22, tier, t)
    return outline(img)


def sound_card(tier):
    """Soundkarte: Platine mit Abschirmblech, Elkos und farbigen Klinkenbuchsen am Slotblech."""
    t = TIER[tier]
    img = new()
    rect(img, 4, 8, 28, 23, PCB[2]); bevel(img, 4, 8, 28, 23, PCB)
    rect(img, 1, 6, 4, 26, ALU[3]); rect(img, 1, 6, 1, 26, ALU[5])       # Slotblech
    for y, c in ((8, GREEN[4]), (13, (240, 120, 170)), (18, BLUE[4])):   # Klinkenbuchsen
        rect(img, 1, y, 3, y + 2, c); px(img, 2, y + 1, (12, 14, 20))
    rect(img, 7, 10, 18, 18, GRAPHITE[2]); bevel(img, 7, 10, 18, 18, GRAPHITE)
    rect(img, 7, 10, 18, 10, t[3])
    for x, a in ((9, 1), (11, 3), (13, 2), (15, 3), (17, 1)):            # Schallwelle auf dem Blech
        rect(img, x, 14 - a, x, 14 + a, t[4])
    for x in (21, 25):                                                   # Elkos
        rect(img, x, 10, x + 2, 15, GOLD[2]); rect(img, x, 10, x + 2, 10, GOLD[4]); px(img, x + 2, 13, GOLD[0])
    rect(img, 8, 24, 22, 26, PCB[2]); rect(img, 9, 26, 21, 26, GOLD[3])  # PCIe-Kontakte
    px(img, 13, 26, PCB[2])
    pips(img, 19, 19, tier, t)
    return outline(img)


def ram(tier):
    t = TIER[tier]
    img = new()
    rect(img, 2, 9, 29, 23, PCB[2]); bevel(img, 2, 9, 29, 23, PCB)
    rect(img, 2, 9, 29, 16, t[2]); bevel(img, 2, 9, 29, 16, t)           # Kühlblech in Stufenfarbe
    for x in range(4, 28, 4):
        rect(img, x, 11, x + 1, 14, t[1])
    for x in range(4, 28, 6):                                            # Speicherchips
        rect(img, x, 17, x + 4, 20, GRAPHITE[1])
    for x in range(3, 29, 2):
        px(img, x, 23, GOLD[3])                                          # Kontakte
    px(img, 15, 23, (0, 0, 0, 0)[:3]); px(img, 16, 23, PCB[0])           # Kerbe
    pips(img, 22, 21, tier, t)
    return outline(img)


def hdd():
    img = new()
    rect(img, 5, 3, 26, 28, ALU[3]); material(img, 6, 4, 25, 27, ALU, base=3, seed=11)
    bevel(img, 5, 3, 26, 28, ALU)
    disc(img, 15.5, 13, 8, lambda d, a: ALU[4] if d > 7 else (ALU[2] if d < 2 else None))
    for x, y in ((6, 4), (24, 4), (6, 26), (24, 26)):
        screw(img, x, y)
    rect(img, 8, 21, 23, 26, (232, 234, 240)); rect(img, 9, 22, 15, 22, BLUE[3])
    rect(img, 9, 24, 20, 24, GRAPHITE[4])
    return outline(img)


def ssd():
    img = new()
    rect(img, 4, 6, 27, 25, GRAPHITE[2]); material(img, 5, 7, 26, 24, GRAPHITE, base=2, seed=12)
    bevel(img, 4, 6, 27, 25, GRAPHITE)
    rect(img, 7, 10, 24, 20, VIOLET[2]); bevel(img, 7, 10, 24, 20, VIOLET)
    rect(img, 9, 13, 18, 14, (240, 240, 250)); rect(img, 9, 16, 15, 16, VIOLET[4])
    rect(img, 22, 22, 25, 23, GOLD[3])
    return outline(img)


def nvme():
    img = new()
    rect(img, 2, 12, 29, 19, GRAPHITE[1]); bevel(img, 2, 12, 29, 19, GRAPHITE)
    rect(img, 7, 13, 12, 18, GRAPHITE[3]); rect(img, 14, 13, 19, 18, GRAPHITE[3])
    rect(img, 21, 14, 24, 17, GRAPHITE[4])
    for y in range(13, 19, 2):
        px(img, 2, y, GOLD[3]); px(img, 3, y, GOLD[2])
    disc(img, 28, 15.5, 1.5, lambda d, a: GOLD[3])
    rect(img, 8, 15, 11, 15, BLUE[3])
    return outline(img)


def fan():
    img = new()
    rect(img, 3, 3, 28, 28, GRAPHITE[2]); bevel(img, 3, 3, 28, 28, GRAPHITE)
    disc(img, 16, 16, 11.5, lambda d, a: GRAPHITE[0] if d > 10.8 else (
        BLUE[3] if d < 2.5 else (GRAPHITE[4] if math.cos(a * 7 + d * 0.35) > 0.2 else GRAPHITE[1])))
    for x, y in ((4, 4), (26, 4), (4, 26), (26, 26)):
        px(img, x, y, ALU[4]); px(img, x + 1, y + 1, ALU[1])
    return outline(img)


def heatsink():
    img = new()
    rect(img, 4, 20, 27, 26, COPPER[2]); bevel(img, 4, 20, 27, 26, COPPER)
    for x in range(5, 27, 3):                                            # Lamellen
        rect(img, x, 4, x + 1, 19, ALU[3]); px(img, x, 4, ALU[5]); rect(img, x + 1, 5, x + 1, 19, ALU[1])
    for x in (9, 21):                                                    # Heatpipes
        rect(img, x, 6, x + 1, 22, COPPER[3]); px(img, x, 6, COPPER[5])
    return outline(img)


def water_block():
    """CPU-Wasserkühler: Alu-Sockel, rundes Acrylfenster mit blauem Wasserwirbel, Anschlüsse blau/rot."""
    img = new()
    rect(img, 4, 4, 27, 27, ALU[3]); bevel(img, 4, 4, 27, 27, ALU)
    for x, y in ((5, 5), (25, 5), (5, 25), (25, 25)):
        screw(img, x, y)
    disc(img, 16, 16, 9.5, lambda d, a: GRAPHITE[1] if d > 8.6 else (
        BLUE[4] if math.sin(a * 3 + d * 0.9) > 0.55 else mix(BLUE[3], BLUE[1], d / 9)))
    disc(img, 16, 16, 2.2, lambda d, a: ALU[4])
    for x, y in ((12, 10), (11, 11)):
        px(img, x, y, (235, 245, 255))
    rect(img, 7, 1, 10, 4, BLUE[3]); rect(img, 21, 1, 24, 4, (230, 72, 80))   # Anschlüsse oben
    rect(img, 7, 1, 10, 1, BLUE[5]); rect(img, 21, 1, 24, 1, (250, 140, 146))
    return outline(img)


def server_blade():
    img = new()
    rect(img, 3, 11, 28, 22, PCB[2]); bevel(img, 3, 11, 28, 22, PCB)
    rect(img, 1, 9, 4, 24, ALU[3]); bevel(img, 1, 9, 4, 24, ALU)        # Ohren
    rect(img, 27, 9, 30, 24, ALU[3]); bevel(img, 27, 9, 30, 24, ALU)
    for i, c in enumerate((GREEN[4], BLUE[4], VIOLET[4])):
        px(img, 28, 12 + i * 3, c); px(img, 29, 12 + i * 3, c)
    rect(img, 7, 13, 11, 17, ALU[3]); rect(img, 13, 13, 14, 20, BLUE[3]); rect(img, 16, 13, 17, 20, BLUE[3])
    rect(img, 19, 14, 24, 19, GRAPHITE[2]); rect(img, 20, 15, 23, 18, GRAPHITE[4])
    return outline(img)
