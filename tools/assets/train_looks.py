"""Die Aussehen der Loks zum Auswählen: Güterlok, Kopf mit Pritsche, Dampflok, Retro-Diesel und Schneepflug.

Das sechste, der „Kasten“, steht in train_kit.py. Mit seat=True entsteht die Lok mit Sitz: dieselbe Form, aber mit offenem
Fahrerplatz ohne Dach. Wie weit der Fahrer hinter der Mitte sitzt, steht in LocoLook.java. Benutzt von design_train.py.
"""
from train_parts import *


def cockpit(z0, z1, y0, top, x=1.5, bulk=None, desk=None, walls=True):
    """Offener Fahrerplatz: niedrige Wände, Sitz und Pult. bulk = Höhe der Wand vorn, desk = Oberkante der Anzeige."""
    e = [box((3.5, y0, z1 - 7), (12.5, 8.25, z1 - 1.5), "#seat"), box((3.5, 8.25, z1 - 2.5), (12.5, 15.5, z1 - 1.25), "#seat"),
         box((x + 1, y0 - 0.5, z0), (15 - x, y0, z1), "#dark", uv=[0, 0, 11, 10])]
    if walls:
        e += [part((x, y0 - 0.5, z0), (x + 1, top, z1), sides=stripe), part((15 - x, y0 - 0.5, z0), (16 - x, top, z1), sides=stripe), part((x, y0 - 0.5, z1 - 1), (16 - x, top, z1), south=stripe)]
    if bulk:
        e.append(part((x, y0 - 0.5, z0), (16 - x, bulk, z0 + 1)))
    if desk:
        e.append(with_face(box((4.5, desk - 3, z0 + 1), (11.5, desk, z0 + 1.6), "#dark", uv=[0, 0, 7, 3]), "south", "#screen"))
    return e


def freight(seat=False):
    """Güterlok: schmale Haube mit Akkus, Führerhaus hinten, Laufsteg mit Geländer."""
    def cab(img, w, h):
        window(img, 3, 3, w - 4, 12); stripe(img, w, h)
    e = k.chassis() + k.lights(True)
    e += [box((0.75, 5.5, -4.25), (15.25, 6.25, 20.25), "#steel", uv=[0, 0, 15, 16]),
          part((4, 6.25, -3), (12, 14, 10.5), up=roof_arrow, sides=stripe), part((3.5, 6.25, -3.5), (12.5, 14.5, -2.5)),
          with_face(box((3.75, 7.25, -3.65), (12.25, 12.7, -3.5), "#dark", glow=True), "north", "#display", (0, 0, 11, 7)),
          glow((6.5, 13.1, -3.65), (9.5, 14, -3.5))]
    e += cockpit(9.5, 19.5, 6.75, 12, bulk=14.5, desk=17) if seat else [part((1.5, 6.25, 10.5), (14.5, 19, 19), north=cab, south=cab, sides=cab), part((1, 19, 10), (15, 20, 19.5), up=roof_arrow)]
    for z in (-2, 3.75) if seat else (-1.5, 4.5):
        e.append(with_face(with_face(box((2.8, 7, z), (13.2, 12.5, z + 5.5), "#module"), "east", "#battery"), "west", "#battery"))
    end = 9.5 if seat else 10.5
    for x in (0.85, 14.65):
        e.append(box((x, 10, -4), (x + 0.5, 10.5, end), "#purple"))
        for z in (-4, 3, end - 0.6):
            e.append(box((x, 6.25, z), (x + 0.5, 10, z + 0.5), "#steel", uv=[0, 0, 1, 4]))
    return e + (k.antenna(13.5, 12, 19, 5, True) if seat else k.antenna(12.5, 20, 17.5, 2.5, True))


def head(seat=False):
    """Kopf und Pritsche: vorn der Roboterwürfel mit Bildschirm, hinten offene Akkupakete, beim Sitz nur eines."""
    e = k.chassis() + k.lights(True)
    flap = lambda img, w, h: (k.bay(img, 5, 4, w - 6, h - 8), stripe(img, w, h))
    end = 3.5 if seat else 6.5
    e += [part((2, 5.5, -3), (14, 17.5, end), sides=flap, up=stripe if seat else roof_arrow, south=stripe), part((1.75, 5.5, -4), (14.25, 18, -3), north=lambda i, w, h: k.line(i, 3, w - 4, h - 2)),
          with_face(box((2.5, 7, -4.15), (13.5, 17, -4), "#dark", glow=True), "north", "#display", (0, 0, 11, 7)),
          box((1.25, 5.5, end), (14.75, 7, 20), "#steel", uv=[0, 0, 13, 13]), box((1.15, 5.9, end), (1.25, 6.4, 20), "#purple", glow=True), box((14.75, 5.9, end), (14.85, 6.4, 20), "#purple", glow=True)]
    if seat:
        e += cockpit(end - 1, 14, 7, 0, desk=16, walls=False)
    for z in (13.75,) if seat else (7.25, 13.5):
        e.append(module(2.25, 13.75, 7, z))
    return e + k.antenna(12, 17.5, 2 if seat else 5, 3, True)


def steam(seat=False):
    """Dampflok von morgen: runder Kessel, drei große Räder mit Treibstange, der Schornstein leuchtet."""
    e = [box((3, 3, -4.25), (13, 6, 20.25), "#dark", uv=[0, 0, 10, 3]), box((1.25, 3, -4.75), (14.75, 5.5, -4), "#steel", uv=[0, 0, 14, 3]), box((5.5, 2.5, 20.25), (10.5, 5, 21), "#steel", uv=[0, 0, 5, 3])]
    for i in range(3):                                          # Räumer vorn
        e.append(box((2.5 + i, 2.25 - i * 0.75, -5.5 + i * 0.5), (13.5 - i, 3 - i * 0.75, -4), "#steel", uv=[0, 0, 11, 1]))
    for z in (-2.5, 4.75, 12):
        for x in (1.75, 13.25):
            e.append(box((x, 0, z), (x + 1, 7, z + 7), {"west": "#wheel", "east": "#wheel"}, uv=[0, 0, 16, 16]))
    for x in (1.25, 14.25):
        e += [box((x, 2.75, 0.5), (x + 0.5, 3.5, 15.75), "#purple"), box((x - 0.25, 2.5, -3.5), (x + 0.75, 4.75, 0), "#steel", uv=[0, 0, 4, 2])]
    end = 9.5 if seat else 11
    e += layers(-3, end, [(3.5, 6.5, 7.5), (5, 7.5, 14.5), (3.5, 14.5, 15.75)], sides=stripe) + layers(-3.75, -3, [(3.5, 7.5, 14.5), (4.5, 8.25, 13.75)])
    for z in (1.5, 6):                                          # Kesselringe
        e.append(box((2.85, 7.4, z), (13.15, 14.65, z + 0.6), "#purple"))
    cab = lambda i, w, h: (window(i, 3, 4, w - 4, 13), stripe(i, w, h))
    if seat:
        e += cockpit(end, 19.5, 6.5, 12.5, bulk=16.5, desk=16)
    else:
        e += [part((1.75, 6, 11), (14.25, 19, 19.5), sides=cab, south=cab, north=lambda i, w, h: (window(i, 1, 3, 6, 9), window(i, w - 7, 3, w - 2, 9))), part((1, 19, 10.25), (15, 20, 20.25))]
    return e + [screen(-3.9, 4, 8.5, 8, 5), part((6.25, 15.75, -1.5), (9.75, 19, 1.5)), box((5.75, 19, -2), (10.25, 20, 2), "#dark", uv=[0, 0, 4, 4]), box((6.5, 20, -1.25), (9.5, 20.2, 1.25), "#glow", uv=[0, 0, 4, 4], glow=True),
                part((6.5, 15.75, 4), (9.5, 17.25, 7)), glow((7, 15.9, -3.4), (9, 17.5, -2.6)), box((2.5, 7.5, 19.5), (4.5, 8.75, 19.65), "#tail", glow=True), box((11.5, 7.5, 19.5), (13.5, 8.75, 19.65), "#tail", glow=True)]


def retro_wall(i, w, h):
    """Bullaugen, so viele wie hinpassen."""
    for x in range(6, w - 6, 11):
        window(i, x, 5, x + 6, 11)
        for a, b in ((x, 5), (x + 6, 5), (x, 11), (x + 6, 11)):
            k.rect(i, a, b, a, b, k.HULL[1])
    k.line(i, 0, w - 1, h - 6); stripe(i, w, h)


def retro(seat=False):
    """Retro-Diesel: runde Bulldoggen-Nase, Bullaugen, violette Schwingen."""
    e = k.chassis() + k.lights(True)[1::2]
    if seat:
        e += cockpit(2.5, 15, 6, 12.5, x=1.25, desk=15.5) + [part((1.25, 5.5, 15), (14.75, 15, 19.75), sides=lambda i, w, h: (k.line(i, 0, w - 1, h - 6), stripe(i, w, h)), south=k_vents), part((2.5, 15, 15.5), (13.5, 16, 19.25))]
    else:
        e += [part((1.25, 5.5, 2.5), (14.75, 18, 19.75), sides=retro_wall, south=lambda i, w, h: (window(i, 9, 4, w - 10, h - 8), stripe(i, w, h))), part((2.5, 18, 1.5), (13.5, 19, 19.25), up=roof_arrow)]
    glass = lambda i, w, h: (window(i, 1, 2, w // 2 - 1, 9), window(i, w // 2, 2, w - 2, 9))
    e += [part((1.5, 5.5, 0.75), (14.5, 18, 2.5), north=glass, **({"south": glass} if seat else {}))]
    for i, (z, r, y) in enumerate(((-0.75, 6.4, 13.25), (-2, 6, 12.75), (-3.1, 5.2, 11.75), (-4, 4, 10.5))):
        e.append(part((8 - r, 5.5, z), (8 + r, y, z + 1.5)))
        for s in (-1, 1):
            x = 8 + s * r
            e.append(box((min(x, x + s * 0.12), 7.5 - i * 0.35, z), (max(x, x + s * 0.12), 8.5 - i * 0.35, z + 1.5), "#purple", glow=True))
    return e + [box((4, 6.45, -4.12), (12, 7.45, -4), "#purple", glow=True), part((6.25, 11.5, -3.75), (9.75, 14.5, 0.75)), glow((6.75, 12, -3.9), (9.25, 14, -3.75)), tail_bar(3, 13, 7.5, 19.75)]


def k_vents(img, w, h):
    k.bay(img, 5, 3, w - 6, h - 8); stripe(img, w, h)


def plough(seat=False):
    """Schneepflug: kräftige Lok mit großem Keil, hoher Kanzel und Rundumleuchte."""
    e = k.chassis() + k.lights(True)[1::2]
    for j in range(-4, 5):
        d = (4 - abs(j)) * 1.0
        x = 8 + j * 1.7
        e += [box((x - 0.85, 0.75, -5.25 - d), (x + 0.85, 6.5, -4.25), "#steel", uv=[0, 0, 2, 6]), box((x - 0.85, 6.5, -4.9 - d * 0.8), (x + 0.85, 8.5, -4.25), "#steel", uv=[0, 0, 2, 2]),
              box((x - 0.85, 8.5, -4.75 - d * 0.6), (x + 0.85, 9.25, -4.25), "#hazard", uv=[0, 0, 2, 1])]
    cab = lambda i, w, h: (window(i, 3, 3, w - 4, 11), stripe(i, w, h))
    if seat:
        e += [part((1.5, 5.5, -4.25), (14.5, 13, 1.5), sides=stripe), part((1.25, 13, 0.5), (14.75, 18, 1.5), north=lambda i, w, h: window(i, 1, 1, w - 2, h - 2), south=lambda i, w, h: window(i, 1, 1, w - 2, h - 2))]
        e += cockpit(1.5, 13, 6, 13, desk=13) + [part((1.5, 5.5, 13), (14.5, 14, 19.5), sides=louvres, south=stripe), part((3.5, 14, 14), (12.5, 15, 18.5), up=stripe), box((6.75, 15, 15), (9.25, 16.75, 17.5), "#glow", uv=[0, 0, 4, 4], glow=True)]
    else:
        e += [part((1.5, 5.5, -4.25), (14.5, 13, 19.5), sides=louvres, south=stripe), part((1.25, 13, 0), (14.75, 21, 10), north=cab, south=cab, sides=cab), part((0.75, 21, -1), (15.25, 22, 10.75), up=roof_arrow),
              part((3.5, 13, 11.5), (12.5, 14.5, 18)), box((6.75, 22, 7), (9.25, 23.75, 9.5), "#glow", uv=[0, 0, 4, 4], glow=True)]
    e.append(screen(-4.4, 4, 9.5, 8, 3.25))
    for x in (2.5, 11.5):
        e += [part((x, 13, -3.5), (x + 2, 15, -1.5)), glow((x + 0.25, 13.25, -3.65), (x + 1.75, 14.75, -3.5))]
    return e


LOOKS = {"freight": freight, "head": head, "steam": steam, "retro": retro, "plough": plough}


def switched(elements, on):
    """An: Anzeige im Fahrerplatz leuchtet. Aus: nichts leuchtet, helle Teile werden dunkel."""
    for e in elements:
        names = {f["texture"] for f in e["faces"].values()}
        if on and "#screen" in names:
            e["light_emission"] = 15
        if not on:
            e.pop("light_emission", None); e.pop("shade", None)
            for f in e["faces"].values():
                if f["texture"] == "#glow":
                    f["texture"] = "#head"
    return elements
