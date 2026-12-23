"""Hilfsfunktionen für die CrazyPC-Texturen: dunkles Gehäuse, Glas, Akzentlinien (PIL)."""
import random
from PIL import Image

# Farben (RGB) – passend zum GUI-Design
CASE_D = (20, 23, 30)
CASE = (29, 33, 42)
CASE_L = (38, 43, 54)
EDGE_HI = (62, 70, 86)
EDGE_LO = (12, 14, 19)
GLASS = (10, 12, 16)
ACCENT = (61, 169, 252)
VIOLET = (139, 108, 255)
OK = (61, 220, 151)
WARN = (255, 184, 77)
BAD = (255, 92, 108)
GOLD = (214, 172, 74)
GOLD_D = (150, 116, 40)
TIERS = {1: ACCENT, 2: VIOLET, 3: WARN}


def new(size, color=(0, 0, 0, 0)):
    return Image.new("RGBA", (size, size), color)


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def px(img, x, y, c, a=255):
    w, h = img.size
    if 0 <= x < w and 0 <= y < h:
        img.putpixel((x, y), (*c[:3], a))


def rect(img, x0, y0, x1, y1, c, a=255):
    """Gefülltes Rechteck, x1/y1 einschließlich."""
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px(img, x, y, c, a)


def vgrad(img, x0, y0, x1, y1, top, bottom):
    for y in range(y0, y1 + 1):
        t = (y - y0) / max(1, y1 - y0)
        c = mix(top, bottom, t)
        for x in range(x0, x1 + 1):
            px(img, x, y, c)


def blend(img, x, y, c, alpha):
    """Farbe mit Deckkraft 0..1 über den vorhandenen Pixel legen."""
    w, h = img.size
    if not (0 <= x < w and 0 <= y < h):
        return
    old = img.getpixel((x, y))
    img.putpixel((x, y), (*mix(old[:3], c, alpha), 255 if old[3] or alpha > 0 else 0))


def casing(size=32, seed=0):
    """Glattes, dunkles Gehäuse mit feinem Verlauf, leichter Körnung und Kantenlicht."""
    rnd = random.Random(seed)
    img = new(size)
    vgrad(img, 0, 0, size - 1, size - 1, CASE_L, CASE_D)
    for y in range(size):
        for x in range(size):
            d = rnd.randint(-2, 2)
            r, g, b, _ = img.getpixel((x, y))
            img.putpixel((x, y), (r + d, g + d, b + d, 255))
    rect(img, 0, 0, size - 1, 0, EDGE_HI)
    rect(img, 0, 0, 0, size - 1, mix(EDGE_HI, CASE, 0.4))
    rect(img, 0, size - 1, size - 1, size - 1, EDGE_LO)
    rect(img, size - 1, 0, size - 1, size - 1, EDGE_LO)
    return img


def rounded_panel(img, x0, y0, x1, y1, fill, border=None, radius=1):
    """Rechteck mit abgeschnittenen Ecken (radius 1–2 Pixel)."""
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            dx = min(x - x0, x1 - x)
            dy = min(y - y0, y1 - y)
            if dx + dy < radius:
                continue
            edge = dx == 0 or dy == 0 or dx + dy == radius
            px(img, x, y, border if (edge and border) else fill)


def glass(img, x0, y0, x1, y1):
    """Dunkle Glasfläche mit dünnem Rahmen und schrägem Glanz."""
    rounded_panel(img, x0 - 1, y0 - 1, x1 + 1, y1 + 1, EDGE_LO, mix(EDGE_HI, CASE, 0.2), 1)
    vgrad(img, x0, y0, x1, y1, (16, 19, 26), GLASS)
    w = x1 - x0
    for i in range(w // 2):
        x = x0 + 2 + i
        y = y0 + 1 + i // 2
        if y <= y1:
            blend(img, x, y, (255, 255, 255), 0.05)


def accent_line(img, x0, x1, y, c0=ACCENT, c1=VIOLET):
    for x in range(x0, x1 + 1):
        t = (x - x0) / max(1, x1 - x0)
        px(img, x, y, mix(c0, c1, t))


def led(img, x, y, c, glow=True):
    px(img, x, y, mix(c, (255, 255, 255), 0.35))
    if glow:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            blend(img, x + dx, y + dy, c, 0.45)


def vents(img, x0, y0, rows, length, gap=2):
    for r in range(rows):
        y = y0 + r * gap
        rect(img, x0, y, x0 + length - 1, y, EDGE_LO)
        rect(img, x0, y + 1, x0 + length - 1, y + 1, mix(EDGE_HI, CASE, 0.5))


def outline_item(img, color=(8, 9, 12)):
    """Dunkle 1-px-Kontur um alle sichtbaren Pixel – Items wirken im Inventar sauberer."""
    w, h = img.size
    src = img.copy()
    for y in range(h):
        for x in range(w):
            if src.getpixel((x, y))[3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < w and 0 <= ny < h and src.getpixel((nx, ny))[3] > 200:
                    img.putpixel((x, y), (*color, 255))
                    break
