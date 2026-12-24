"""Logo der Mod: Computer mit CrazyOS-Fenstern vor dunklem Verlauf, 64 × 64 Pixel, gerastert vergrößert.

Aufruf: python3 design_logo.py <src/main/resources> <ordner für das große Bild>
Schreibt crazypc_logo.png (256 × 256, für die Mod-Liste) und logo_400.png (CurseForge verlangt 400 × 400).
"""
import os
import sys

from PIL import Image

from pixel import *

N = 64
img = Image.new("RGBA", (N, N), (0, 0, 0, 255))
for y in range(N):
    for x in range(N):
        t = (x + y) / (2 * N - 2)
        px(img, x, y, mix((24, 32, 66), (62, 34, 104), t))
for y in range(4, N, 8):                                     # feines Raster im Hintergrund
    for x in range(4, N, 8):
        px(img, x, y, (84, 92, 160))
# Bildschirm
rect(img, 7, 9, 56, 45, (6, 8, 12))
rect(img, 8, 10, 55, 44, ALU[3]); bevel(img, 8, 10, 55, 44, ALU)
rect(img, 10, 12, 53, 41, (6, 8, 12))
for y in range(13, 41):
    rect(img, 11, y, 52, y, mix((20, 30, 58), (30, 22, 60), (y - 13) / 27))
rect(img, 50, 43, 52, 43, GREEN[3])                          # Lämpchen
# hinteres Fenster mit Blueprint-Knoten
rect(img, 30, 15, 50, 29, (22, 26, 38)); rect(img, 30, 15, 50, 16, VIOLET[3])
rect(img, 32, 19, 37, 22, BLUE[3]); rect(img, 43, 23, 48, 26, GREEN[3])
for x, y in ((38, 21), (39, 21), (40, 22), (40, 23), (41, 24), (42, 24)):
    px(img, x, y, (235, 240, 255))
# vorderes Fenster mit >_
rect(img, 13, 19, 38, 38, (6, 8, 12)); rect(img, 14, 20, 37, 37, (14, 18, 27)); rect(img, 14, 20, 37, 22, BLUE[3])
for i, c in enumerate(((255, 95, 87), (255, 189, 46), (40, 200, 64))):
    px(img, 15 + 2 * i, 21, c)
for i in range(4):                                            # Pfeil
    rect(img, 17 + i, 25 + i, 18 + i, 25 + i, GREEN[4]); rect(img, 17 + i, 32 - i, 18 + i, 32 - i, GREEN[4])
rect(img, 21, 28, 22, 29, GREEN[4]); rect(img, 25, 32, 31, 33, GREEN[4])
# Fuß
rect(img, 27, 46, 36, 50, (6, 8, 12)); rect(img, 28, 45, 35, 50, ALU[1]); rect(img, 28, 45, 29, 50, ALU[3])
rect(img, 19, 50, 44, 54, (6, 8, 12)); rect(img, 20, 51, 43, 53, ALU[3]); rect(img, 20, 51, 43, 51, ALU[5]); rect(img, 20, 53, 43, 53, ALU[1])
img.convert("RGB").resize((256, 256), Image.NEAREST).save(os.path.join(sys.argv[1], "crazypc_logo.png"), optimize=True)
img.convert("RGB").resize((384, 384), Image.NEAREST).resize((400, 400), Image.LANCZOS).save(os.path.join(sys.argv[2], "logo_400.png"), optimize=True)
print("Logo fertig")
