"""Zug-Entwürfe L bis U, gehören zu entwurf_zuege.py."""
import math

from PIL import Image

from train_parts import *

WHITE = (206, 212, 220)


def white(img, w, h):
    k.rect(img, 1, 1, w - 2, h - 2, WHITE)


def rivets(img, w, h):
    for x in range(3, w - 2, 5):
        for y in (2, h - 3):
            k.rect(img, x, y, x, y, k.LIGHT); k.rect(img, x, y + 1, x, y + 1, k.SHADE)


def windows(img, w, y0, y1, width=7, gap=3):
    n = (w - 4 + gap) // (width + gap)
    x = (w - n * (width + gap) + gap) // 2
    for i in range(n):
        window(img, x + i * (width + gap), y0, x + i * (width + gap) + width - 1, y1)


def double_deck():
    """Doppelstockzug: zwei Fensterreihen übereinander."""
    def wall(i, w, h):
        windows(i, w, 4, 13); windows(i, w, h - 19, h - 10); k.line(i, 0, w - 1, 16); stripe(i, w, h)
    end = lambda i, w, h: (window(i, 2, 3, w - 3, 13), k.line(i, 0, w - 1, 16), stripe(i, w, h))
    e = k.chassis() + k.lights(True) + [part((1, 5.5, -2.75), (15, 25, 18.75), sides=wall), part((2.25, 25, -1.5), (13.75, 26, 17.5), up=roof_arrow)]
    e += [part((1.75, 5.5, -3.75), (14.25, 24.25, -2.75), north=end), part((1.75, 5.5, 18.75), (14.25, 24.25, 19.75), south=end)]
    return e + [screen(-3.9, 3.5, 8.25, 9, 6), tail_bar(3.5, 12.5, 11, 19.75)]


def armoured():
    """Panzerzug: schwere, genietete Platten, schmale leuchtende Sehschlitze."""
    def slit(i, w, h):
        rivets(i, w, h); k.rect(i, 4, h // 2 - 1, w - 5, h // 2 + 1, k.RIM); k.rect(i, 5, h // 2, w - 6, h // 2, k.ARROW[1])
    e = k.chassis() + k.lights(True) + [part((0.6, 2.5, -3.5), (15.4, 8.5, 3), sides=rivets), part((0.6, 2.5, 5), (15.4, 8.5, 11), sides=rivets), part((0.6, 2.5, 13), (15.4, 8.5, 19.5), sides=rivets), part((1.25, 4, -3), (14.75, 8.5, 19)),
         part((1.5, 8.5, -3), (14.5, 12.5, 19), sides=slit, north=slit, south=slit, up=rivets), part((2.75, 12.5, -1), (13.25, 14.5, 17), sides=rivets), part((4.5, 14.5, 4), (11.5, 18.5, 12), sides=slit, north=slit, south=slit), part((4, 18.5, 3.5), (12, 19.25, 12.5))]
    for x in (0.5, 15.35):
        e.append(box((x, 8.2, -3.5), (x + 0.15, 8.6, 19.5), "#purple", glow=True))
    return e + k.antenna(11, 19.25, 11, 3, True)


def railbus():
    """Schienenbus: unten grau, oben hell, rundliche Enden, eine Lampe über der Scheibe."""
    e = k.chassis() + k.lights(True)
    up = lambda i, w, h: (white(i, w, h), windows(i, w, 2, h - 4, 7, 2))
    end = lambda i, w, h: (white(i, w, h), window(i, 2, 2, w // 2 - 1, h - 4), window(i, w // 2, 2, w - 3, h - 4))
    for a, b, r in ((-1.75, 17.75, 7), (-3, -1.75, 6.25), (17.75, 19, 6.25), (-3.9, -3, 5.25), (19, 19.9, 5.25)):
        mid = r == 7
        e += [part((8 - r, 5.5, a), (8 + r, 11.5, b), sides=stripe), part((8 - r, 11.5, a), (8 + r, 18 if r > 6 else 17.25, b), **({"sides": up} if mid else {"sides": white, "north" if a < 0 else "south": end}))]
    e += [part((2, 18, -2.5), (14, 19, 18.5)), part((3.5, 19, -1), (12.5, 19.75, 17), up=roof_arrow), part((6, 18, -3.75), (10, 20.25, -2.25)), glow((6.5, 18.4, -3.9), (9.5, 19.9, -3.75))]
    return e + [box((3.5, 10.9, -4), (12.5, 11.5, -3.9), "#purple", glow=True), tail_bar(4, 12, 9, 19.9)]


def trolley():
    """Draisine: offene Plattform mit Sitzbank, Geländer und Bildschirm auf einem Mast."""
    e = k.chassis() + k.lights(True) + [box((0.75, 5.5, -4.25), (15.25, 6.25, 20.25), "#steel", uv=[0, 0, 15, 16]), box((3, 6.25, 10), (13, 8.5, 15), "#seat"), box((3, 8.5, 14), (13, 14, 15.25), "#seat")]
    for x in (4.5, 10.5):
        e.append(box((x, 6.25, -2.75), (x + 1, 11, -1.75), "#steel", uv=[0, 0, 1, 5]))
    e += [part((1.75, 10, -3.25), (14.25, 18, -1.25), south=lambda i, w, h: (window(i, 2, 2, w - 3, h - 3), k.line(i, 6, w - 7, 6))), screen(-3.4, 2.5, 10.5, 11, 7)]
    e += [box((7.5, 6.25, 3.5), (8.5, 11, 4.5), "#steel", uv=[0, 0, 1, 5]), box((4.5, 11, 3.4), (11.5, 12, 4.6), "#purple")]
    for x in (0.9, 14.6):
        e.append(box((x, 10.5, 1), (x + 0.5, 11, 20), "#purple"))
        for z in (1, 10, 19.5):
            e.append(box((x, 6.25, z), (x + 0.5, 10.5, z + 0.5), "#steel", uv=[0, 0, 1, 4]))
    return e + [with_face(box((3, 6.25, 15.75), (13, 11, 19.75), "#module"), "south", "#battery")]


def miner():
    """Grubenlok: niedrig und breit, große Lampe, Überrollkäfig über dem Fahrerplatz."""
    e = k.chassis() + [box((x, 3.25, 20.25), (x + 3, 4.5, 20.5), "#tail", glow=True) for x in (2, 11)]
    e += [part((0.9, 4.5, -3.75), (15.1, 10.5, 9), sides=louvres), part((0.9, 4.5, 9), (2, 10.5, 19.5), sides=stripe), part((14, 4.5, 9), (15.1, 10.5, 19.5), sides=stripe), part((2, 4.5, 18.5), (14, 10.5, 19.5)),
          box((2, 6.25, 13.5), (14, 8, 18.5), "#seat"), box((0.8, 5, -4), (15.2, 7, -3.75), "#hazard", uv=[0, 0, 16, 2]), box((0.8, 5, 19.5), (15.2, 7, 19.75), "#hazard", uv=[0, 0, 16, 2]),
          part((4.5, 10.5, -3), (11.5, 16, 0.5)), glow((5.25, 11.25, -3.2), (10.75, 15.25, -3)), with_face(box((4, 10.5, 7), (12, 14, 8), "#dark"), "south", "#screen")]
    for x in (1, 14):
        for z in (7.5, 18.5):
            e.append(box((x, 10.5, z), (x + 1, 20, z + 1), "#steel", uv=[0, 0, 1, 9]))
        e.append(box((x, 20, 7.5), (x + 1, 21, 19.5), "#purple"))
    for z in (7.5, 10.25, 13, 15.75, 18.5):
        e.append(box((2, 20.1, z), (14, 20.9, z + 1), "#steel", uv=[0, 0, 12, 1]))
    return e


def drop():
    """Tropfen: rundherum gewölbt, Kanzel aus Glas, Leuchtring um den Bauch."""
    fill = lambda i, w, h: (k.rect(i, 0, 0, w - 1, h - 1, GLASS[0]), k.rect(i, 0, 0, w - 1, 0, GLASS[1]))
    e = k.chassis() + k.lights(True)
    n = 11
    for i in range(n):
        z = -3.9 + i * 2.18
        q = math.sqrt(max(0.05, 1 - ((i - 5.6) / 6.1) ** 2))
        r, t = 7 * q ** 0.8, 6.8 * q
        look = {s: fill for s in ("north", "east", "west", "up")} if 1 <= i <= 4 else {}
        e += [part((8 - r, 5.5, z), (8 + r, 5.5 + t * 1.25, z + 2.18)), part((8 - r * 0.8, 5.5 + t * 1.25, z), (8 + r * 0.8, 5.5 + t * 1.7, z + 2.18), **look), part((8 - r * 0.5, 5.5 + t * 1.7, z), (8 + r * 0.5, 5.5 + t * 1.95, z + 2.18), **look)]
        e += [box((8 - r - 0.12, 8.2, z), (8 + r + 0.12, 8.8, z + 2.18), "#purple", glow=True)]
    return e


def panorama():
    """Panoramazug: gläserne Kuppel mit Rippen, innen Sitze und Licht."""
    pane = Image.new("RGBA", (64, 64))
    for a in range(0, 64, 12):
        for i in range(6):
            for x in (a + i, a + i + 1):
                if x < 64:
                    pane.putpixel((x, 14 - i * 2), (*GLASS[2], 255))
    glass = tex(pane)
    e = k.chassis() + k.lights(True) + [part((1, 5.5, -3.75), (15, 9.5, 19.75), sides=stripe, south=stripe), screen(-3.9, 5, 5.75, 6, 3.5), box((2, 9.5, -2.5), (14, 9.65, 18.5), "#glow", uv=[0, 0, 12, 16], glow=True)]
    for z in (0, 5.5, 11):
        for x in (2.5, 9.5):
            e += [box((x, 9.65, z), (x + 4, 11, z + 3.5), "#seat"), box((x, 11, z + 2.75), (x + 4, 14.5, z + 3.5), "#seat")]
    for z in (-3.5, 1.9, 7.4, 12.9, 18.5):
        for x in (1.1, 13.9):
            e.append(box((x, 9.5, z), (x + 1, 17, z + 1), "#steel", uv=[0, 0, 1, 8]))
        for x in (1.9, 11.6):
            e.append(box((x, 17, z), (x + 2.5, 18.25, z + 1), "#steel", uv=[0, 0, 3, 1]))
        e.append(box((3.75, 18.25, z), (12.25, 19.25, z + 1), "#steel", uv=[0, 0, 9, 1]))
    for x in (1.2, 14.7):
        e.append(with_face(with_face(box((x, 9.5, -3.4), (x + 0.1, 17, 19.4), glass, only=("east", "west")), "east", glass, (0, 0, 11, 4)), "west", glass, (0, 0, 11, 4)))
    e.append(with_face(with_face(box((1.5, 9.5, -3.3), (14.5, 18, -3.2), glass, only=("north", "south")), "north", glass, (0, 0, 7, 4)), "south", glass, (0, 0, 7, 4)))
    return e + [box((7.25, 19.25, -3.5), (8.75, 19.75, 19.5), "#purple", glow=True)]


def caterpillar():
    """Gliederzug: vier gewölbte Segmente mit dunklen Faltenbälgen dazwischen."""
    e = k.chassis() + k.lights(True)
    e += [box((2.75, 5.5, -2), (13.25, 13.5, 18), "#dark", uv=[0, 0, 10, 8])]
    for i in range(4):
        a = -3.5 + i * 6.05
        flap = lambda im, w, h: (k.bay(im, 2, 3, w - 3, h - 7), stripe(im, w, h))
        e += [part((1.25, 5.5, a), (14.75, 13.5, a + 4.85), sides=flap), part((2.25, 13.5, a + 0.4), (13.75, 15, a + 4.45)), part((4.25, 15, a + 0.9), (11.75, 16, a + 3.95)), box((6.75, 16, a + 1.4), (9.25, 16.3, a + 3.4), "#glow", uv=[0, 0, 4, 3], glow=True)]
    return e + [screen(-3.65, 2.5, 6, 11, 7), tail_bar(3, 13, 10, 19.5)]


def models():
    return {"l_doppelstock": double_deck(), "m_panzerzug": armoured(), "n_schienenbus": railbus(), "o_draisine": trolley(), "p_grubenlok": miner(),
            "s_tropfen": drop(), "t_panorama": panorama(), "u_gliederzug": caterpillar()}
