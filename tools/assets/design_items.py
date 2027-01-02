"""Neues Design: alle Item-Texturen in 32 × 32 (Entwürfe unter textures/item/v2/).

Aufruf: python3 design_items.py <src/main/resources>
Bauteile kommen aus items_parts.py, hier: Medien, Leitungen, Material, Handbuch, Standfuß, defektes Teil.
"""
import math
import os
import random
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


def wrench():
    """Schraubenschlüssel: Stahlgriff mit Loch, offenes Maul oben rechts."""
    img = new()
    thick_line(img, 6, 26, 21, 11, 2.3, lambda q, s: ALU[4] if q < -0.3 else ALU[1] if q > 0.5 else ALU[3])
    disc(img, 6.5, 25.5, 3.6, lambda d, a: ALU[2])
    disc(img, 22, 10, 6.4, lambda d, a: ALU[4] if d < 5.4 else ALU[2])
    for y in range(32):                                                     # Maul und Loch ausschneiden
        for x in range(32):
            u, v = (x + 0.5 - 22) - (y + 0.5 - 10), (x + 0.5 - 22) + (y + 0.5 - 10)
            if abs(v) < 3.6 and u > -1.5 or math.hypot(x + 0.5 - 6.5, y + 0.5 - 25.5) < 1.5:
                px(img, x, y, (0, 0, 0), 0)
    return outline(img)


def conduit_upgrade(tier):
    """Upgrade-Karte: Leiterplatte mit so vielen Pfeilen nach oben wie Stufen."""
    t = TIER[tier]
    img = new()
    rect(img, 7, 3, 24, 28, GRAPHITE[3]); bevel(img, 7, 3, 24, 28, GRAPHITE)
    rect(img, 10, 6, 21, 25, GRAPHITE[1])
    top = 16 - tier * 3
    for i in range(tier):
        for k in range(6):
            for x in (15 - k, 16 + k):
                for d in range(3):
                    px(img, x, top + i * 6 + k // 2 + d, t[4] if d == 0 else t[3])
    for x in range(10, 22, 3):                                              # Kontakte
        rect(img, x, 26, x + 1, 28, (220, 176, 60))
    return outline(img)


def machine_upgrade(ramp):
    """Einschub für Maschinen: Stahlrahmen mit Griff, dunkles Feld, farbiger Streifen und Kontakte; das Zeichen kommt dazu."""
    img = new()
    rect(img, 10, 1, 21, 2, ALU[4]); rect(img, 10, 3, 11, 5, ALU[2]); rect(img, 20, 3, 21, 5, ALU[1])
    rect(img, 4, 5, 27, 27, ALU[2]); bevel(img, 4, 5, 27, 27, ALU)
    rect(img, 7, 8, 24, 22, GRAPHITE[0]); bevel(img, 7, 8, 24, 22, GRAPHITE, inset=True)
    rect(img, 7, 24, 24, 24, ramp[4]); rect(img, 7, 25, 24, 25, ramp[3])
    for x in range(8, 24, 3):                                               # Kontakte
        rect(img, x, 28, x + 1, 29, (220, 176, 60))
    return img


def upgrade_speed():
    """Zwei Pfeile nach rechts."""
    img = machine_upgrade(ORANGE)
    for left in (9, 16):
        for k in range(6):
            for y in (15 - k, 15 + k):
                for d in range(3):
                    px(img, left + 5 - k + d, y, ORANGE[4] if d == 2 else ORANGE[3])
    return outline(img)


def upgrade_factory():
    """Drei Werkstücke hintereinander."""
    img = machine_upgrade(BLUE)
    for n, (x, y) in enumerate(((9, 10), (12, 12), (15, 14))):
        rect(img, x, y, x + 7, y + 6, BLUE[1 + n]); rect(img, x, y, x + 7, y, BLUE[2 + n]); rect(img, x, y, x, y + 6, BLUE[2 + n])
    return outline(img)


def upgrade_eco():
    """Grüner Blitz."""
    img = machine_upgrade(GREEN)
    for y, (a, b) in enumerate(((4, 8), (3, 7), (3, 6), (2, 6), (2, 8), (1, 7), (4, 6), (3, 5), (3, 4), (2, 3), (2, 2))):
        for x in range(a, b + 1):
            px(img, 11 + x, 10 + y, GREEN[4] if y < 5 and x < 6 else GREEN[3])
    return outline(img)


def upgrade_fuel():
    """Flamme für den Schmelzofen."""
    img = machine_upgrade(ORANGE)
    for y, (a, b) in enumerate(((6, 7), (5, 7), (5, 8), (4, 8), (3, 9), (2, 10), (2, 11), (1, 11), (1, 11), (2, 11), (3, 10), (4, 9))):
        for x in range(a, b + 1):
            core = y > 5 and abs(x - 6.5) < (y - 3) / 2.6
            px(img, 9 + x, 9 + y, (255, 236, 150) if core else ORANGE[4] if y > 2 and a < x < b else ORANGE[3])
    return outline(img)


def upgrade_insulation():
    """Dämmung: drei Lagen Steine hinter einer Kachelwand, in der Mitte die Glut."""
    brick = [(108, 50, 38), (150, 74, 54), (190, 104, 76), (224, 140, 104)]
    img = machine_upgrade([brick[0], brick[1], brick[1], brick[2], brick[3]])
    for row in range(4):
        y = 9 + row * 3 + (row > 3)
        for x in range(8, 24):
            gap = (x + (3 if row % 2 else 0)) % 6 == 0
            px(img, x, y, brick[0] if gap else brick[3]); px(img, x, y + 1, brick[0] if gap else brick[2]); px(img, x, y + 2, brick[0])
    rect(img, 13, 12, 18, 17, (255, 176, 40)); rect(img, 14, 13, 17, 16, (255, 236, 150))
    return outline(img)


def pipe_computer():
    """Mini-PC: kleine Platine mit Bildschirm, darauf ein Pfeil von Kiste zu Kiste."""
    img = new()
    rect(img, 4, 5, 27, 26, GRAPHITE[3]); bevel(img, 4, 5, 27, 26, GRAPHITE)
    glass(img, 7, 8, 24, 19)
    for x in (8, 19):
        rect(img, x, 11, x + 4, 16, (150, 104, 24)); rect(img, x, 11, x + 4, 11, (255, 214, 140)); px(img, x + 2, 13, ALU[5])
    rect(img, 14, 13, 16, 14, BLUE[4]); rect(img, 16, 12, 16, 15, BLUE[4]); px(img, 17, 13, BLUE[5]); px(img, 17, 14, BLUE[5])
    accent(img, 7, 18, 22); px(img, 23, 22, GREEN[4]); px(img, 24, 22, GREEN[4])
    for x in range(8, 24, 3):                                               # Kontakte
        rect(img, x, 27, x + 1, 28, (220, 176, 60))
    return outline(img)


def keycard():
    """Keycard: weiße Karte mit blauem Streifen, Chip und Funkzeichen."""
    img = new()
    rect(img, 3, 8, 28, 24, ALU[5]); bevel(img, 3, 8, 28, 24, ALU)
    for x in range(4, 28):
        c = mix(BLUE[3], VIOLET[3], (x - 4) / 23)
        rect(img, x, 10, x, 13, c); px(img, x, 10, mix(c, (255, 255, 255), 0.35))
    rect(img, 6, 16, 11, 20, (220, 176, 60)); rect(img, 6, 16, 11, 16, (255, 214, 140))
    for x, y in ((8, 17), (8, 19), (9, 18), (6, 18), (11, 18)):
        px(img, x, y, (150, 104, 24))
    for r, xs in ((0, 18), (1, 21), (2, 24)):                               # Funkwellen
        rect(img, xs, 18 - r, xs, 19 + r, BLUE[2]); px(img, xs - 1, 17 - r, BLUE[2]); px(img, xs - 1, 20 + r, BLUE[2])
    rect(img, 6, 22, 13, 22, ALU[2])
    return outline(img)


def security_card():
    """Sicherheitskarte: dunkle Karte mit Schild, Namensfeld und Lichtstreifen."""
    img = new()
    rect(img, 3, 8, 28, 24, GRAPHITE[3]); bevel(img, 3, 8, 28, 24, GRAPHITE)
    for y, half in enumerate((4, 4, 4, 4, 4, 4, 3, 3, 2, 1, 0)):            # Schild
        for x in range(-half, half + 1):
            px(img, 10 + x, 11 + y, GREEN[5] if y == 0 or x == -half else GREEN[4] if x < 1 else GREEN[3])
    for x, y in ((8, 15), (9, 16), (10, 17), (11, 16), (12, 15), (13, 14)): # Haken
        px(img, x, y, ALU[5])
    rect(img, 17, 11, 26, 14, ALU[4]); rect(img, 17, 14, 26, 14, ALU[2])      # Namensfeld
    rect(img, 17, 17, 25, 17, GRAPHITE[5]); rect(img, 17, 19, 22, 19, GRAPHITE[5])
    rect(img, 4, 23, 27, 23, GREEN[3])
    return outline(img)


def dimension_shard():
    """Weltensplitter: violetter Kristall, in der Mitte schimmert eine andere Welt durch."""
    img = new()
    top, bottom = (19, 3), (12, 28)
    for y in range(3, 29):
        t = (y - 3) / 25
        mid = top[0] + (bottom[0] - top[0]) * t
        half = 7.2 * min(1, t / 0.32) if t < 0.32 else 7.2 * (1 - (t - 0.32) / 0.68) ** 0.8
        for x in range(32):
            q = (x + 0.5 - mid) / max(half, 0.6)
            if abs(q) > 1:
                continue
            c = VIOLET[5] if q < -0.45 else VIOLET[4] if q < 0.1 else VIOLET[3] if q < 0.6 else VIOLET[2]   # Facetten
            d = math.hypot((x - mid) / 3.2, (y - 13) / 5.5)
            if d < 1:
                c = mix((190, 255, 240), (24, 150, 140), d)
            px(img, x, y, c)
    for x, y in ((16, 9), (15, 11), (17, 5)):                               # Glanz
        px(img, x, y, (255, 255, 255))
    for x, y in ((5, 9), (26, 20), (24, 25), (7, 20)):                      # Funken
        px(img, x, y, (120, 230, 215)); px(img, x, y - 1, VIOLET[4])
    return outline(img)


def facade():
    """Fassade: Verkleidung aus Platten, an einer Ecke offen – dahinter laufen drei Leitungen."""
    img = new()
    rect(img, 4, 4, 27, 27, GRAPHITE[1])
    for i, c in enumerate(((255, 184, 77), BLUE[3], GREEN[3])):             # Leitungen
        y = 16 + i * 4
        rect(img, 4, y, 27, y + 1, c); rect(img, 4, y, 27, y, mix(c, (255, 255, 255), 0.4))
    for y in range(4, 28):                                                  # Verkleidung, schräg abgeschnitten
        for x in range(4, 28):
            if x + y < 38:
                row = (y - 4) // 6
                seam = (y - 4) % 6 == 5 or (x - 4 + row % 2 * 4) % 8 == 7
                px(img, x, y, ALU[1] if seam else ALU[4] if (y - 4) % 6 == 0 else ALU[3])
            elif x + y < 40:
                px(img, x, y, GRAPHITE[0])
    for x in range(4, 28):
        px(img, x, 4, ALU[5] if x < 28 else ALU[3])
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


def screen_stick():
    """Gehäuse der Oberflächen- und App-Sticks mit leerem Bildschirm."""
    img = new()
    rect(img, 12, 2, 19, 7, ALU[3]); bevel(img, 12, 2, 19, 7, ALU)                      # Stecker
    rect(img, 14, 4, 14, 5, GRAPHITE[0]); rect(img, 17, 4, 17, 5, GRAPHITE[0])
    rect(img, 7, 8, 24, 28, GRAPHITE[3]); bevel(img, 7, 8, 24, 28, GRAPHITE)
    rect(img, 9, 11, 22, 22, GRAPHITE[0])                                              # Bildschirm
    return img


def plan_stick():
    """App-Stick „Baupläne“: Auf dem Bildschirm steht eine Blaupause mit dem Grundriss eines Hauses."""
    img, line = screen_stick(), (226, 240, 255)
    rect(img, 9, 11, 22, 22, BLUE[2]); bevel(img, 9, 11, 22, 22, BLUE)
    for box in ((11, 13, 20, 13), (11, 13, 11, 20), (20, 13, 20, 20), (11, 20, 13, 20), (17, 20, 20, 20), (16, 13, 16, 16), (13, 16, 16, 16)):
        rect(img, *box, line)
    rect(img, 11, 25, 20, 26, BLUE[4])
    return outline(img)


def interface_stick(tier):
    """Oberflächen-Stick: breiter USB-Stick mit kleinem Bildschirm, der die Oberfläche zeigt."""
    ramp = (GREEN, BLUE, VIOLET)[tier - 1]
    img = screen_stick()
    if tier == 1:                                                                      # Kacheln
        for i in range(6):
            x, y = 10 + i % 3 * 4, 12 + i // 3 * 5
            rect(img, x, y, x + 3 - (i % 3 == 2), y + 3, ramp[4 if i in (0, 4) else 2])
    elif tier == 2:                                                                    # zwei Fenster und Leiste
        rect(img, 10, 12, 17, 17, ramp[1]); rect(img, 10, 12, 17, 12, ramp[4])
        rect(img, 14, 14, 21, 19, ramp[2]); rect(img, 14, 14, 21, 14, ramp[5]); rect(img, 12, 21, 19, 21, ramp[3])
    else:                                                                              # vier Bereiche mit Verlauf
        for x0, y0, x1, y1 in ((10, 12, 17, 17), (19, 12, 21, 17), (10, 19, 17, 21), (19, 19, 21, 21)):
            rect(img, x0, y0, x1, y1, ramp[1]); rect(img, x0, y0, x1, y0, ramp[4])
        for x, y in ((11, 16), (12, 15), (13, 16), (14, 14), (15, 15), (16, 14)):
            px(img, x, y, ramp[5])
    for i in range(3):                                                                 # Stufe
        rect(img, 11 + i * 4, 25, 12 + i * 4, 26, ramp[4] if i < tier else GRAPHITE[1])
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


def burnt(part, seed):
    """Verkohltes Bauteil: rußig, mit gezacktem Riss, Brandloch und Glutpunkten."""
    img = part.copy()
    rnd = random.Random(seed)
    solid = lambda x, y: 0 <= x < 32 and 0 <= y < 32 and img.getpixel((x, y))[3] > 200
    inner = [(x, y) for y in range(32) for x in range(32) if solid(x, y) and all(solid(x + d, y + e) for d, e in ((2, 0), (-2, 0), (0, 2), (0, -2)))]
    hx, hy = rnd.choice(sorted(inner, key=lambda p: math.hypot(p[0] - 15.5, p[1] - 15.5))[:40])
    for y in range(32):
        for x in range(32):
            r, g, b, a = img.getpixel((x, y))
            if a:
                gray = (r + g + b) // 3
                near = max(0, 1 - math.hypot(x - hx, y - hy) / 9)                # um das Brandloch am dunkelsten
                px(img, x, y, mix(mix((r, g, b), (gray, gray, gray), 0.6), (28, 22, 18), min(0.9, 0.38 + 0.5 * near)))
    for way in (-1, 1):                                                           # Riss läuft vom Brandloch nach oben und unten
        x, y = hx, hy
        while solid(x, y):
            px(img, x, y, (0, 0, 0))
            if solid(x + 1, y):
                px(img, x + 1, y, (60, 40, 30))
            y += way
            x += rnd.choice((-1, 0, 1, 1) if way > 0 else (1, 0, -1, -1))
    for dx, dy in ((0, 0), (1, 0), (0, 1), (-1, 0), (0, -1), (1, 1)):
        if solid(hx + dx, hy + dy):
            px(img, hx + dx, hy + dy, (6, 4, 4))
    for dx, dy, c in ((2, -1, 3), (-2, 1, 2), (1, 2, 4), (3, -3, 2), (-1, -2, 3)):
        if solid(hx + dx, hy + dy):
            px(img, hx + dx, hy + dy, ORANGE[c])                                  # Glutpunkte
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


def tablet():
    """Tablet: heller Rahmen, darauf der Desktop mit Fenster und Leiste, oben die Funkwellen."""
    img = new()
    rect(img, 4, 3, 27, 28, ALU[3]); bevel(img, 4, 3, 27, 28, ALU)
    glass(img, 6, 5, 25, 25)
    rect(img, 8, 11, 19, 20, GRAPHITE[2]); rect(img, 8, 11, 19, 12, BLUE[3])
    for i, n in enumerate((16, 13, 17)):
        rect(img, 10, 14 + i * 2, n, 14 + i * 2, GREEN[4] if i == 0 else ALU[4])
    accent(img, 6, 25, 24); accent(img, 6, 25, 25)
    for r in range(3):
        rect(img, 20 + r * 2, 9 - r, 20 + r * 2, 9, BLUE[5])
    rect(img, 14, 27, 17, 27, GRAPHITE[1])
    return outline(img)


def printout():
    """Ausdruck: Blatt mit Eselsohr, Bild und Textzeilen."""
    img = new()
    white = [(150, 154, 160), (190, 194, 200), (222, 225, 229), (240, 242, 244), (250, 251, 252)]
    for y in range(3, 29):
        for x in range(6, 26):
            if x - y < 17:
                px(img, x, y, white[4] if x < 25 else white[2])
    rect(img, 20, 4, 21, 8, white[1]); rect(img, 20, 8, 25, 8, white[1])
    rect(img, 9, 6, 17, 7, BLUE[2])
    rect(img, 9, 11, 22, 18, BLUE[4]); rect(img, 9, 16, 22, 18, GREEN[2]); rect(img, 18, 12, 20, 14, (255, 214, 90))
    for i, n in enumerate((22, 20, 21)):
        rect(img, 9, 21 + i * 2, n, 21 + i * 2, white[0])
    return outline(img)


def plan_paper():
    """Blaupausenpapier: zwei leere blaue Blätter versetzt übereinander, das obere mit Millimeterraster."""
    img = new()
    paper = [(22, 52, 104), (30, 70, 138), (40, 90, 170), (58, 112, 196), (92, 146, 222)]
    rect(img, 8, 3, 27, 25, paper[1]); rect(img, 8, 3, 27, 3, paper[2])
    rect(img, 4, 6, 23, 28, paper[2]); rect(img, 4, 6, 23, 6, paper[4]); rect(img, 4, 6, 4, 28, paper[3])
    rect(img, 23, 7, 23, 28, paper[0]); rect(img, 24, 7, 24, 25, paper[0])
    for x in range(7, 22, 4):
        for y in range(9, 27, 2): px(img, x, y, paper[3])
    for y in range(10, 27, 4):
        for x in range(7, 22, 2): px(img, x, y, paper[3])
    return outline(img)


def building_plan():
    """Bauplan: blaues Blatt mit Eselsohr, darauf ein Grundriss in weißen Linien und Maßpfeile."""
    img = new()
    paper = [(22, 52, 104), (30, 70, 138), (40, 90, 170), (58, 112, 196), (92, 146, 222)]
    line, soft = (232, 241, 252), (120, 166, 226)
    for y in range(3, 29):
        for x in range(4, 28):
            if x - y < 19:
                px(img, x, y, paper[2] if x < 27 and y < 28 else paper[1])
    rect(img, 22, 4, 23, 8, paper[4]); rect(img, 22, 8, 27, 8, paper[4])
    for i in range(6, 27, 4):                                                       # Millimeterpapier
        for y in range(10, 28, 2): px(img, i, y, paper[3])
    rect(img, 7, 9, 21, 9, line); rect(img, 7, 9, 7, 22, line); rect(img, 7, 22, 12, 22, line); rect(img, 17, 22, 21, 22, line)
    rect(img, 21, 9, 21, 22, line); rect(img, 14, 9, 14, 14, line); rect(img, 7, 16, 11, 16, line)
    for i in range(4): px(img, 13 + i, 21 - i, soft)                                # Türbogen
    rect(img, 7, 25, 21, 25, soft)
    for x in (7, 21): rect(img, x, 24, x, 26, soft)
    rect(img, 7, 5, 16, 6, soft)
    return outline(img)


def save(img, name):
    os.makedirs(OUT, exist_ok=True)
    img.save(os.path.join(OUT, name + ".png"))


ITEMS = {"hdd": hdd(), "ssd": ssd(), "nvme": nvme(), "fan": fan(), "heatsink": heatsink(),
         "water_block": water_block(), "server_blade": server_blade(), "floppy_disk": floppy(),
         "wrench": wrench(),
         "manual": manual(), "monitor_stand": monitor_stand(), "broken_part": burnt(cpu(1), 1),
         "coolant": coolant(), "pipe_computer": pipe_computer(), "keycard": keycard(), "security_card": security_card(), "dimension_shard": dimension_shard(), "facade": facade(), "tablet": tablet(), "printout": printout(), "building_plan": building_plan()}
for i, (n, f) in enumerate((("ram", ram(1)), ("hdd", hdd()), ("ssd", ssd()), ("nvme", nvme()), ("gpu", gpu(1)), ("sound_card", sound_card(1)),
                            ("fan", fan()), ("heatsink", heatsink()), ("water_block", water_block()))):
    ITEMS["broken_" + n] = burnt(f, i + 2)
for t in (1, 2, 3):
    ITEMS[f"conduit_upgrade_{t}"] = conduit_upgrade(t)
    ITEMS[f"cpu_{t}"], ITEMS[f"gpu_{t}"], ITEMS[f"ram_{t}"], ITEMS[f"usb_stick_{t}"] = cpu(t), gpu(t), ram(t), usb(t)
    ITEMS[f"sound_card_{t}"] = sound_card(t)
    ITEMS[f"interface_stick_{t}"] = interface_stick(t)
ITEMS["machine_upgrade_speed"], ITEMS["machine_upgrade_factory"], ITEMS["machine_upgrade_eco"] = upgrade_speed(), upgrade_factory(), upgrade_eco()
ITEMS["smelter_upgrade_fuel"], ITEMS["smelter_upgrade_insulation"] = upgrade_fuel(), upgrade_insulation()
ITEMS["plan_stick"], ITEMS["plan_paper"] = plan_stick(), plan_paper()
for name, img in ITEMS.items():
    save(img, name)
print(len(ITEMS), "Item-Entwürfe fertig")
