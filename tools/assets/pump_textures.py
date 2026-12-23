"""Texturen der Industriepumpe (für design_pump.py) – detailreich: Guss-Struktur, Kantenlicht, Schrauben,
Abplatzer, Typenschild, Spiralgehäuse mit Rippe und Fließpfeil, gebürsteter Stahl, Warnstreifen."""
import math
import random

from pixel import *

PAINT = [(14, 40, 70), (22, 62, 108), (34, 92, 150), (52, 122, 190), (96, 160, 220), (170, 210, 240)]
YELLOW = [(90, 66, 8), (160, 120, 16), (220, 170, 30), (250, 204, 60), (255, 226, 130), (255, 244, 200)]
RED = (200, 40, 48)


def hexbolt(img, x, y, ramp=ALU):
    """3 × 3-Sechskantschraube mit Schatten unten rechts."""
    px(img, x, y, ramp[4]); px(img, x + 1, y, ramp[3]); px(img, x + 2, y, ramp[2])
    px(img, x, y + 1, ramp[3]); px(img, x + 1, y + 1, ramp[2]); px(img, x + 2, y + 1, ramp[1])
    px(img, x, y + 2, ramp[2]); px(img, x + 1, y + 2, ramp[1]); px(img, x + 2, y + 2, ramp[0])
    shade(img, x + 3, y + 1, -0.35); shade(img, x + 1, y + 3, -0.35); shade(img, x + 3, y + 3, -0.3)


def cast(img, ramp, seed, x0=0, y0=0, x1=31, y1=31):
    """Guss-Oberfläche: Licht von oben, feine Körnung, ein paar dunklere Flecken."""
    rnd = random.Random(seed)
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            t = (y - y0) / max(1, y1 - y0)
            c = mix(ramp[3], ramp[1], t * 0.9)
            c = mix(c, ramp[2] if rnd.random() < 0.5 else ramp[3], rnd.choice((0, 0, 0.15, 0.25)))
            px(img, x, y, c)
    for _ in range(6):                                                  # Gussnarben
        x, y = rnd.randint(x0 + 2, x1 - 3), rnd.randint(y0 + 2, y1 - 3)
        shade(img, x, y, -0.25); shade(img, x + 1, y, -0.15)


def chips(img, seed, n=5):
    """Abgeplatzter Lack: kleines Stück blankes Metall mit dunklem Rand unten."""
    rnd = random.Random(seed)
    for _ in range(n):
        x, y = rnd.randint(3, 27), rnd.randint(3, 27)
        px(img, x, y, ALU[3]); px(img, x + 1, y, ALU[2])
        shade(img, x, y + 1, -0.3); shade(img, x + 1, y + 1, -0.3)


def tex_paint():
    img = new()
    cast(img, PAINT, 91)
    bevel(img, 0, 0, 31, 31, PAINT)
    chips(img, 92)
    for x, y in ((2, 2), (27, 2), (2, 27), (27, 27)):
        hexbolt(img, x, y)
    return img


def tex_tbox():
    """Klemmenkasten: Lackdeckel mit Rand, vier Schrauben, Kabelverschraubung, Warnaufkleber."""
    img = tex_paint()
    rect(img, 4, 4, 27, 4, PAINT[4]); rect(img, 4, 27, 27, 27, PAINT[0])     # Deckelkante
    rect(img, 4, 4, 4, 27, PAINT[4]); rect(img, 27, 4, 27, 27, PAINT[0])
    for y in range(9, 21):                                                    # Warndreieck
        half = (y - 9) // 2
        for x in range(16 - half, 17 + half):
            px(img, x, y, YELLOW[3] if y < 20 and abs(x - 16) < half else GRAPHITE[0])
    for x, y in ((16, 12), (15, 14), (16, 15), (17, 15), (16, 17)):           # Blitz
        px(img, x, y, GRAPHITE[0])
    return img


def tex_ribs():
    """Motor: Kühlrippen mit Licht/Schatten je Rippe, oben heller, leichter Staub."""
    img = new()
    rnd = random.Random(93)
    for y in range(32):
        k = y % 4
        base = (GRAPHITE[4], GRAPHITE[3], GRAPHITE[2], GRAPHITE[0])[k]
        for x in range(32):
            c = mix(base, GRAPHITE[5] if k == 0 else base, 0.25 if x < 16 else 0)
            if rnd.random() < 0.06:
                c = mix(c, (90, 86, 80), 0.3)
            px(img, x, y, c)
    return img


def tex_nameplate():
    """Motor-Vorderseite: Rippen mit genietetem Typenschild (Logo, Textzeilen, Leistungsfeld)."""
    img = tex_ribs()
    rect(img, 5, 8, 26, 23, ALU[3])
    bevel(img, 5, 8, 26, 23, ALU)
    for x, y in ((6, 9), (25, 9), (6, 22), (25, 22)):
        px(img, x, y, ALU[0])                                                 # Nieten
    rect(img, 8, 11, 13, 14, PAINT[3]); rect(img, 9, 12, 12, 13, PAINT[5])    # Logo
    for y, w in ((11, 9), (13, 7), (16, 15), (18, 12), (20, 14)):
        rect(img, 15 if y < 15 else 8, y, (15 if y < 15 else 8) + w - 1, y, GRAPHITE[2])
    rect(img, 20, 19, 24, 21, YELLOW[3])                                      # Leistungsfeld
    return img


def tex_volute():
    """Spiralgehäuse von der Seite: Guss, Spiralrippe, Schraubenkranz, Nabe, Fließpfeil."""
    img = new()
    cast(img, PAINT, 94)
    for i in range(300):                                                      # Spiralrippe
        a = i / 300 * 2 * math.pi
        r = 6 + a * 1.25
        x, y = int(16 + r * math.cos(a)), int(16 + r * math.sin(a))
        px(img, x, y, PAINT[4]); shade(img, x + 1, y + 1, -0.35)
    for i in range(8):                                                        # Schraubenkranz
        a = i * math.pi / 4
        hexbolt(img, int(15 + 12.5 * math.cos(a)) - 1, int(15 + 12.5 * math.sin(a)) - 1)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            if d < 4.5:
                px(img, x, y, mix(ALU[4], ALU[1], (x + y - 22) / 10))         # Nabe
    for i, (x, y) in enumerate(((22, 6), (23, 6), (24, 7), (25, 8), (25, 9))):  # Fließpfeil
        px(img, x, y, (240, 240, 240))
    px(img, 24, 9, (240, 240, 240)); px(img, 26, 9, (240, 240, 240)); px(img, 25, 10, (240, 240, 240))
    return img


def tex_steel():
    img = new()
    material(img, 0, 0, 31, 31, ALU, base=2, seed=95)
    for y in range(0, 32, 5):
        rect(img, 0, y, 31, y, mix(ALU[2], ALU[4], 0.4))
    bevel(img, 0, 0, 31, 31, ALU)
    return img


def tex_endshield():
    """Lagerschild: Stahl mit vier Schrauben und Lagerdeckel in der Mitte."""
    img = tex_steel()
    for x, y in ((6, 6), (23, 6), (6, 23), (23, 23)):
        hexbolt(img, x, y)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            if d < 6:
                px(img, x, y, ALU[1] if d > 5 else mix(ALU[3], ALU[2], d / 5))
    return img


def tex_flange():
    img = tex_steel()
    for y in range(32):
        for x in range(32):
            d = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            if d < 7:
                px(img, x, y, GRAPHITE[0] if d < 6 else GRAPHITE[2])
            elif d < 8:
                px(img, x, y, ALU[4])
    for i in range(8):
        a = i * math.pi / 4 + math.pi / 8
        hexbolt(img, int(15 + 11 * math.cos(a)) - 1, int(15 + 11 * math.sin(a)) - 1)
    return img


def tex_skid():
    """Grundrahmen: Warnstreifen, dunkle Kanten, Bodenschrauben an den Enden."""
    img = new()
    for y in range(32):
        for x in range(32):
            on = (x + y) // 5 % 2
            px(img, x, y, mix(YELLOW[3], YELLOW[2], y / 40) if on else GRAPHITE[1])
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    for x in (2, 27):
        hexbolt(img, x, 14)
    return img


def tex_grill():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=96)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            if d < 14 and int(d) % 3 == 0:
                px(img, x, y, GRAPHITE[0])
            elif d < 14 and int(d) % 3 == 1:
                shade(img, x, y, 0.15)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    return img


def tex_gauge(on):
    img = new()
    for y in range(32):
        for x in range(32):
            d = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            ang = math.degrees(math.atan2(x + 0.5 - 16, -(y + 0.5 - 16)))
            if d > 15:
                c = GRAPHITE[0]
            elif d > 13:
                c = mix(ALU[5], ALU[2], (y + x) / 60)                         # Chromring
            elif d > 10 and -120 <= ang <= 120:
                c = GREEN[3] if ang < 20 else YELLOW[3] if ang < 70 else RED
            else:
                c = (236, 238, 242)
            px(img, x, y, c)
    for i in range(-120, 121, 30):                                            # Skalenstriche
        a = math.radians(i)
        px(img, int(16 + 9 * math.sin(a)), int(16 - 9 * math.cos(a)), GRAPHITE[1])
    a = math.radians(-10 if on else -115)
    for r in range(0, 12):
        px(img, int(16 + r * math.sin(a)), int(16 - r * math.cos(a)), (200, 30, 40))
    rect(img, 15, 15, 16, 16, GRAPHITE[1])
    for x, y in ((9, 8), (10, 7)):                                            # Glasglanz
        px(img, x, y, (255, 255, 255))
    return img


def tex_lamp(on):
    img = new()
    material(img, 0, 0, 31, 31, GREEN if on else GRAPHITE, base=4 if on else 3, seed=97)
    if on:
        rect(img, 8, 8, 14, 14, GREEN[5])
    return img
