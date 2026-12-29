"""Die sechs Waggons, je einer passend zu jedem Aussehen der Loks. Benutzt von design_train.py.

Alle sind so lang wie die Loks und stehen auf demselben Fahrgestell; vorn ist Norden.
"""
import random

from train_parts import *

WHITE = (206, 212, 220)


def bogie():
    """Fahrgestell der Loks ohne die kupfernen Stromabnehmer."""
    return [e for e in k.chassis() if all(f["texture"] != "#copper" for f in e["faces"].values())]


def platform(x0=0.75):
    """Stahlboden mit violetter Kante."""
    e = [box((x0, 5.5, -4.25), (16 - x0, 6.5, 20.25), "#steel", uv=[0, 0, 15, 16])]
    for x in (x0 - 0.1, 16 - x0):
        e.append(box((x, 5.75, -4.25), (x + 0.1, 6.25, 20.25), "#purple"))
    return e


def rails(z0, z1, y=6.5, h=4.5):
    """Geländer an beiden Seiten."""
    e = []
    for x in (0.85, 14.65):
        e.append(box((x, y + h, z0), (x + 0.5, y + h + 0.5, z1), "#purple"))
        for z in (z0, z1 - 0.5):
            e.append(box((x, y, z), (x + 0.5, y + h, z + 0.5), "#steel", uv=[0, 0, 1, 4]))
    return e


def covered():
    """Kastenwagen (zum Kasten): geschlossen, Schiebetür auf beiden Seiten."""
    def wall(i, w, h):
        k.bay(i, 4, 3, 10, h - 8); k.bay(i, w - 11, 3, w - 5, h - 8); stripe(i, w, h)
    def door(i, w, h):
        k.rect(i, 2, 2, w - 3, h - 3, WHITE); k.line(i, 2, w - 3, h // 2); k.rect(i, w // 2 - 1, 5, w // 2, 9, k.VENT)
    e = bogie() + [part((1.5, 5.5, -3.75), (14.5, 16.5, 19.75), sides=wall, north=k_ends, south=k_ends), part((1, 16.5, -4.25), (15, 17.5, 20.25)), part((3, 17.5, -3.5), (13, 18.25, 19.5), up=stripe)]
    for x in (0.9, 14.5):
        e.append(part((x, 6.25, 3.5), (x + 0.6, 15.5, 12.5), sides=door))
        e.append(box((x + 0.1, 15.5, 1), (x + 0.5, 16, 15), "#steel", uv=[0, 0, 14, 1]))
    return e


def k_ends(i, w, h):
    for x in (3, w - 9):
        for n in range(0, 6, 2):
            k.rect(i, x + n, 3, x + n, h - 7, k.VENT)
    stripe(i, w, h)


def containers():
    """Containerwagen (zur Güterlok): zwei Container auf flachem Boden."""
    def ribs(color):
        def draw(i, w, h):
            for x in range(2, w - 2, 2):
                k.rect(i, x, 2, x, h - 3, color if x % 4 else tuple(c * 4 // 5 for c in color))
        return draw
    e = bogie() + platform()
    for z, c in ((-3.75, WHITE), (8.5, (104, 84, 190))):
        r = ribs(c)
        e.append(part((1.75, 6.5, z), (14.25, 17, z + 11.25), sides=r, north=r, south=r, up=r))
        for x in (1.5, 13.75):
            for q in (z - 0.1, z + 10.6):
                e.append(box((x, 6.5, q), (x + 0.75, 17.1, q + 0.75), "#dark", uv=[0, 0, 1, 10]))
    return e


def flatbed():
    """Flachwagen (zum Kopf mit Pritsche): festgezurrte Kisten zwischen Rungen."""
    e = bogie() + platform()
    for x0, x1, y, z0, z1 in ((2, 14, 12.5, -3, 4), (2, 8.5, 11, 5, 12), (9, 14, 13.5, 5, 12), (2, 14, 14.5, 13, 19)):
        e += [box((x0, 6.5, z0), (x1, y, z1), "#module"), box((x0 - 0.1, 6.5, (z0 + z1) / 2 - 0.5), (x1 + 0.1, y + 0.1, (z0 + z1) / 2 + 0.5), "#purple")]
    e.append(box((4, 12.5, -2), (11, 16, 3), "#dark", uv=[0, 0, 7, 5]))
    for x in (0.85, 14.4):
        for z in (-3.5, 4.1, 12.1, 19):
            e.append(box((x, 6.5, z), (x + 0.75, 12, z + 0.75), "#steel", uv=[0, 0, 1, 6]))
    return e


def coal():
    """Kohlewagen (zur Dampflok): offener Tender mit einem Haufen Kohle auf großen Rädern."""
    noise = random.Random(7)
    img = Image.new("RGBA", (64, 64))
    for y in range(24):
        for x in range(24):
            img.putpixel((x, y), (*noise.choice(((22, 23, 28), (30, 31, 38), (38, 40, 48), (52, 55, 66))), 255))
    lump = tex(img)
    e = [box((3, 3, -4.25), (13, 6, 20.25), "#dark", uv=[0, 0, 10, 3]), box((5.5, 2.5, -5), (10.5, 5, -4.25), "#steel", uv=[0, 0, 5, 3]), box((5.5, 2.5, 20.25), (10.5, 5, 21), "#steel", uv=[0, 0, 5, 3])]
    for z in (-2.5, 4.75, 12):
        for x in (1.75, 13.25):
            e.append(box((x, 0, z), (x + 1, 7, z + 7), {"west": "#wheel", "east": "#wheel"}, uv=[0, 0, 16, 16]))
    side = lambda i, w, h: ([k.rect(i, x, 1, x, h - 6, k.SHADE) for x in range(8, w - 4, 9)], stripe(i, w, h))
    e += [part((1.25, 6, -4), (2.25, 14.5, 20), sides=side), part((13.75, 6, -4), (14.75, 14.5, 20), sides=side), part((2.25, 6, -4), (13.75, 14.5, -3), north=stripe), part((2.25, 6, 19), (13.75, 14.5, 20), south=stripe),
          box((2.25, 6, -3), (13.75, 12.75, 19), lump, uv=[0, 0, 6, 6])]
    for i in range(4):
        for j in range(7):
            x, z = 2.4 + i * 2.8, -2.8 + j * 3.05
            top = 13.2 + (1.6 if i in (1, 2) else 0) + (1.2 if 1 < j < 5 else 0) + noise.random() * 1.3
            u = noise.randint(0, 3)
            e.append(box((x, 12.5, z), (x + 2.6 + noise.random() * 0.2, top, z + 2.8), lump, uv=[u, u, u + 2, u + 2]))
    return e


def coach():
    """Personenwagen (zum Retro-Diesel): offen, zwei Bänke. Wo die Leute sitzen, steht in Wagon.java."""
    side = lambda i, w, h: (k.line(i, 0, w - 1, h - 6), stripe(i, w, h))
    e = bogie() + [part((1.25, 5.5, -3.75), (2.25, 12.5, 19.75), sides=side), part((13.75, 5.5, -3.75), (14.75, 12.5, 19.75), sides=side), part((2.25, 5.5, -3.75), (13.75, 12.5, -2.75), north=side), part((2.25, 5.5, 18.75), (13.75, 12.5, 19.75), south=side),
                   box((2.25, 5.5, -2.75), (13.75, 6, 18.75), "#dark", uv=[0, 0, 11, 16])]
    for z in (4, 13):
        e += [box((3, 6, z), (13, 8.25, z + 4), "#seat"), box((3, 8.25, z + 3.5), (13, 15, z + 4.75), "#seat")]
    for z in (-3.75, 18.75):
        for x in (1.25, 13.75):
            e += [box((x + 0.25, 12.5, z + 0.25), (x + 0.75, 15.5, z + 0.75), "#steel", uv=[0, 0, 1, 3]), box((x, 15.5, z), (x + 1, 16.5, z + 1), "#glow", uv=[0, 0, 2, 2], glow=True)]
    return e


def service():
    """Dienstwagen (zum Schneepflug): Aufbau mit Ausguck, an beiden Enden eine kleine Plattform."""
    cab = lambda i, w, h: (window(i, 3, 2, w - 4, h - 5), stripe(i, w, h))
    door = lambda i, w, h: (k.rect(i, w // 2 - 4, 2, w // 2 + 3, h - 6, k.VENT), window(i, w // 2 - 3, 3, w // 2 + 2, 9), stripe(i, w, h))
    e = bogie() + platform() + [part((1.75, 6.5, -1), (14.25, 15.5, 17), sides=louvres, north=door, south=door), part((1.25, 15.5, -1.75), (14.75, 16.25, 17.75)),
                                part((3, 16.25, 4), (13, 21, 12), north=cab, south=cab, sides=cab), part((2.5, 21, 3.5), (13.5, 21.75, 12.5), up=stripe), box((7, 21.75, 7), (9, 23, 9), "#glow", uv=[0, 0, 4, 4], glow=True),
                                part((4, 16.25, -0.5), (8, 17.5, 2.5))]
    e += rails(-4.2, -1) + rails(17, 20.2)
    for z in (-4.2, 19.7):
        e.append(box((1.35, 11, z), (14.65, 11.5, z + 0.5), "#purple"))
    return e


WAGONS = {"box": covered, "freight": containers, "head": flatbed, "steam": coal, "retro": coach, "plough": service}
