"""Texturen für die Funk-Geräte (Funkmodul, Funkantenne, Sendemast). Wird von design_radio.py benutzt."""
import math

from pixel import *
from pump_textures import YELLOW, hexbolt

RED = [(60, 8, 10), (120, 18, 22), (180, 32, 36), (222, 52, 52), (250, 120, 110), (255, 210, 200)]
WHITE = [(118, 124, 132), (158, 164, 172), (194, 198, 205), (218, 222, 227), (235, 237, 240), (250, 251, 252)]
CONCRETE = [(70, 72, 74), (96, 98, 100), (122, 124, 126), (146, 148, 150), (170, 172, 174), (196, 198, 200)]


def ellipse(img, cx, cy, rx, ry, fn):
    for y in range(32):
        for x in range(32):
            d = math.hypot((x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry)
            if d <= 1:
                fn(x, y, d)


# ---------------- Funkmodul ----------------
def case():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=81)
    vent_slots(img, 5, 8, 26, 22, GRAPHITE, step=3)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    rect(img, 0, 29, 31, 29, VIOLET[2])                      # Zierlinie unten
    accent(img, 1, 30, 30, BLUE[3], VIOLET[3])
    return img


def lid():
    """Deckel von oben: glatter Kunststoff, Logo-Raute und Zierstreifen."""
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=3, seed=82, streak=False)
    bevel(img, 0, 0, 31, 31, GRAPHITE, hi=5)
    for i in range(5):                                       # Raute (Logo)
        rect(img, 15 - i, 12 + i, 16 + i, 12 + i, VIOLET[3] if i < 4 else BLUE[3])
        rect(img, 15 - i, 20 - i, 16 + i, 20 - i, VIOLET[3] if i < 4 else BLUE[3])
    rect(img, 13, 15, 18, 17, BLUE[4])
    accent(img, 3, 28, 3, BLUE[3], VIOLET[3])
    return img


def modem_front(on):
    """Vorderseite: Glasblende mit vier Signalbalken, Netz-LED, Aktivitäts-LED."""
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=83)
    glass(img, 3, 6, 28, 25)
    for i in range(4):
        x, h = 6 + i * 4, 4 + i * 4
        for y in range(23 - h, 24):
            c = mix(BLUE[3], VIOLET[4], (23 - y) / 16) if on else GLASS[4]
            rect(img, x, y, x + 2, y, c)
        if on:
            rect(img, x, 23 - h, x + 2, 23 - h, (255, 255, 255))
    led(img, 24, 10, GREEN, True)
    led(img, 24, 15, BLUE, on)
    led(img, 24, 20, VIOLET, on)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    return img


def modem_back():
    """Rückseite: zwei Netzwerkbuchsen (gelb), Strombuchse, Reset-Loch."""
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=84)
    for x in (4, 12):
        rect(img, x, 10, x + 6, 20, YELLOW[2])
        rect(img, x + 1, 12, x + 5, 19, GRAPHITE[0])
        rect(img, x + 2, 19, x + 4, 20, GRAPHITE[0])
        led(img, x + 1, 9, GREEN, True)
    ellipse(img, 24.5, 15.5, 3.5, 3.5, lambda x, y, d: px(img, x, y, GRAPHITE[0] if d < 0.45 else ALU[2]))
    px(img, 29, 25, GRAPHITE[0])
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    return img


def antenna():
    """Gummiantenne: schwarz geriffelt, blauer Ring."""
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=1, seed=85)
    for y in range(0, 32, 3):
        rect(img, 0, y, 31, y, GRAPHITE[0])
    rect(img, 0, 24, 31, 26, BLUE[3])
    rect(img, 0, 24, 31, 24, BLUE[5])
    return img


# ---------------- Funkantenne ----------------
def junction_box(on):
    """Wetterfester Anschlusskasten: hellgrau, Deckelschrauben, Kabelverschraubung, Status-LED."""
    img = new()
    material(img, 0, 0, 31, 31, WHITE, base=3, seed=86, streak=False)
    bevel(img, 0, 0, 31, 31, WHITE, hi=5, lo=0)
    bevel(img, 3, 3, 28, 28, WHITE, hi=5, lo=1, inset=True)
    for (x, y) in ((4, 4), (27, 4), (4, 27), (27, 27)):
        screw(img, x, y)
    rect(img, 8, 9, 23, 14, BLUE[1])                          # Typenschild
    rect(img, 9, 10, 22, 10, BLUE[4])
    rect(img, 9, 12, 18, 12, BLUE[3])
    led(img, 15, 21, GREEN if on else GRAPHITE, on)
    accent(img, 6, 25, 25, BLUE[3], VIOLET[3])
    return img


def alu_tube():
    img = new()
    material(img, 0, 0, 31, 31, ALU, base=3, seed=87)
    for x in range(32):
        shade(img, x, 0, 0.2); shade(img, x, 31, -0.2)
    return img


# ---------------- Sendemast ----------------
def steel(paint=None):
    """Mastprofil: verzinkt, rot oder weiß lackiert (Flugsicherungs-Anstrich), mit Kanten und Rost-Pünktchen."""
    ramp = {"red": RED, "white": WHITE}.get(paint, ALU)
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=3, seed=88 + len(paint or ""), streak=paint is None)
    for x in range(32):
        shade(img, x, 0, 0.15)
        shade(img, x, 31, -0.2)
    for (x, y) in ((5, 7), (20, 4), (12, 22), (26, 18)):
        px(img, x, y, (120, 70, 40) if paint else ALU[1], 160)
    return img


def plate():
    img = new()
    material(img, 0, 0, 31, 31, CONCRETE, base=3, seed=89, streak=False)
    for _ in range(40):
        x, y = (_ * 37) % 31, (_ * 53) % 31
        px(img, x, y, CONCRETE[1 + _ % 3])
    bevel(img, 0, 0, 31, 31, CONCRETE, hi=5, lo=0)
    for (x, y) in ((3, 3), (28, 3), (3, 28), (28, 28)):
        hexbolt(img, x, y)
    return img


def cabinet():
    """Technikschrank vorne: Tür mit Lamellen, Warnschild, Typenschild, LED-Leiste, Schloss."""
    img = new()
    material(img, 0, 0, 31, 31, WHITE, base=2, seed=90)
    bevel(img, 0, 0, 31, 31, WHITE, hi=5, lo=0)
    bevel(img, 2, 2, 29, 29, WHITE, hi=5, lo=1, inset=True)
    for y in range(19, 28, 2):                                  # Lamellen
        rect(img, 5, y, 26, y, WHITE[0])
        rect(img, 5, y + 1, 26, y + 1, WHITE[5])
    for y in range(4, 13):                                      # Warndreieck
        w = (y - 4) // 2
        rect(img, 8 - w, y, 8 + w, y, YELLOW[3])
    rect(img, 8, 7, 8, 9, GRAPHITE[0]); px(img, 8, 11, GRAPHITE[0])
    rect(img, 13, 4, 22, 9, BLUE[1])                            # Typenschild CrazyPC
    rect(img, 14, 5, 21, 5, BLUE[4]); rect(img, 14, 7, 19, 7, VIOLET[4])
    for i, c in enumerate((GREEN, GREEN, BLUE, VIOLET)):        # LED-Leiste
        led(img, 13 + i * 3, 12, c, True)
    rect(img, 25, 10, 26, 16, GRAPHITE[2]); px(img, 25, 13, ALU[4])   # Griff mit Schloss
    return img


def cabinet_side():
    img = new()
    material(img, 0, 0, 31, 31, WHITE, base=2, seed=91)
    bevel(img, 0, 0, 31, 31, WHITE, hi=5, lo=0)
    for y in range(5, 27, 3):
        rect(img, 6, y, 25, y, WHITE[0])
        rect(img, 6, y + 1, 25, y + 1, WHITE[5])
    return img


def panel():
    img = new()
    material(img, 0, 0, 31, 31, WHITE, base=4, seed=92, streak=False)
    for y in range(4, 29, 6):
        rect(img, 3, y, 28, y, WHITE[2])
    bevel(img, 0, 0, 31, 31, WHITE, hi=5, lo=0)
    rect(img, 12, 27, 19, 28, GRAPHITE[2])
    return img


def dish():
    img = new()
    ellipse(img, 16, 16, 16, 16, lambda x, y, d: px(img, x, y, WHITE[0] if d > 0.88 else mix(WHITE[5], WHITE[2], d)))
    return img


def light():
    img = new()
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5)
            px(img, x, y, mix(RED[5], RED[3], min(1, d / 16)))
    return img


def cable():
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=1, seed=93)
    for y in range(0, 32, 8):
        rect(img, 0, y, 31, y, GRAPHITE[3])
    return img


def tray():
    """Kabelpritsche: verzinkte Leiter mit Sprossen."""
    img = new(color=(0, 0, 0, 0))
    rect(img, 0, 0, 3, 31, ALU[3]); rect(img, 28, 0, 31, 31, ALU[3])
    for y in range(2, 32, 6):
        rect(img, 0, y, 31, y + 1, ALU[2])
    return img
