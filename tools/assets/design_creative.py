"""Kreativ-Computer und Kreativ-Bauteile: violett-goldenes Gehäuse, Zeichen ∞.

Aufruf: python3 design_creative.py <src/main/resources>
Baut auf den eigenen Modellen und Texturen auf: erst design_monitor.py, design_computer.py und design_items.py laufen lassen.
"""
import json
import math
import os
import sys

from PIL import Image

import items_parts as parts
from pixel import *

RES = sys.argv[1]
TEX = os.path.join(RES, "assets/crazypc/textures/")
MODELS = os.path.join(RES, "assets/crazypc/models/block/computer_v2/")
PURPLE = [(34, 12, 58), (62, 24, 104), (104, 42, 168), (150, 70, 226), (196, 126, 255), (238, 206, 255)]
GOLD = [(110, 80, 20), (170, 128, 36), (220, 176, 60), (245, 210, 100), (255, 236, 160), (255, 248, 220)]


def tint(img, ramp, power=0.8):
    """Helligkeit behalten, Farbe aus der Rampe nehmen."""
    out = img.convert("RGBA").copy()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = out.getpixel((x, y))
            if a:
                v = (r * 3 + g * 6 + b) / 2550 * (len(ramp) - 1)
                i = min(len(ramp) - 2, int(v))
                px(out, x, y, mix((r, g, b), mix(ramp[i], ramp[i + 1], v - i), power), a)
    return out


def infinity(img, cx, cy, size, width, color, shade=None):
    """Liegende Acht (Lemniskate)."""
    pts = [(cx + size * math.cos(t) / (1 + math.sin(t) ** 2), cy + size * 1.25 * math.sin(t) * math.cos(t) / (1 + math.sin(t) ** 2))
           for t in (i * math.pi / 180 for i in range(360))]
    for c, w, d in ((shade, width, 1), (color, width, 0)):
        if c:
            for y in range(img.height):
                for x in range(img.width):
                    if min(math.hypot(x + .5 - a - d, y + .5 - b - d) for a, b in pts) <= w:
                        px(img, x, y, c(x) if callable(c) else c)
    return img


def save(img, name):
    path = os.path.join(TEX, name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def case():
    for n in ("bezel", "plain", "hump", "back", "wall", "cable", "junction"):
        save(tint(Image.open(TEX + f"block/advanced_monitor_v2_{n}.png"), PURPLE), f"block/computer_creative_{n}")
    save(tint(Image.open(TEX + "block/computer_v2_vent.png"), PURPLE), "block/computer_creative_vent")
    glow = new()
    for x in range(32):
        rect(glow, x, 0, x, 31, mix(GOLD[3], PURPLE[4], abs(x - 15.5) / 15.5))
    save(glow, "block/computer_creative_glow")
    off = Image.open(TEX + "block/computer_v2_screen_off.png").convert("RGBA")
    save(infinity(off, 32, 32, 20, 2.4, PURPLE[1]), "block/computer_creative_screen_off")
    on = new(64)
    for y in range(64):
        for x in range(64):
            px(on, x, y, mix(PURPLE[0], PURPLE[2], (x + y) / 126))
    rect(on, 0, 0, 63, 4, (18, 8, 32))
    accent(on, 2, 10, 2, GOLD[4], PURPLE[4])
    rect(on, 54, 1, 61, 3, PURPLE[3])
    infinity(on, 32, 34, 23, 3, lambda x: mix(GOLD[4], (255, 140, 235), x / 63), (18, 8, 32))
    save(on, "block/computer_creative_screen_on")
    for state in ("off", "on"):
        m = json.load(open(MODELS + f"advanced_{state}.json", encoding="utf-8"))
        for k, v in m["textures"].items():
            n = v.rsplit("/", 1)[1]
            n = "screen_on" if n.endswith("desktop") else n.replace("advanced_monitor_v2_", "").replace("computer_v2_", "")
            if n != "led":
                m["textures"][k] = "crazypc:block/computer_creative_" + n
        with open(MODELS + f"creative_{state}.json", "w", encoding="utf-8") as f:
            json.dump(m, f, indent=2)


def items():
    parts.TIER[4] = PURPLE
    parts.pips = lambda *a: None      # statt der Stufenpunkte das ∞
    fan = tint(parts.fan(), PURPLE, 0.55)
    for name, img in (("cpu", parts.cpu(4)), ("ram", parts.ram(4)), ("gpu", parts.gpu(4)), ("sound_card", parts.sound_card(4)),
                      ("storage", tint(parts.ssd(), PURPLE, 0.7)), ("cooler", fan)):
        infinity(img, 22, 25, 7.5, 1.1, GOLD[4], (30, 10, 50))
        save(img, "item/v2/creative_" + name)


case()
items()
print("Kreativ-Computer und 6 Kreativ-Bauteile fertig")
