"""Neues Design: Server-Rack mit vier Einschüben (Texturen + Blockmodelle).

Aufruf: python3 design_rack.py <src/main/resources>
Erzeugt models/block/server_rack_v2/{frame, side_*, joint_*, cap_*, ports, blade_0..3[_on], preview_0..3}.json.
Racks verbinden sich über- und nebeneinander (bis 3 × 3) zu einer Serverwand, die im Netz als ein Server zählt.
Die Einschübe liegen auf denselben Höhen wie bisher (ServerRackBlock.bayAt), damit die Teile, die
client/ServerRackModel dazuzeichnet, weiter passen. preview_N zeigt diese Teile nur für die Ansicht in Blockbench.

Neu: Lochblech-Seiten, Alu-Schienen mit Rasterlöchern vorn, oben Wasser-Schnellkupplungen (blau = Zulauf,
rot = Rücklauf) und eine Netzwerkbuchse – so sieht man, wo Wasser und Netz angeschlossen werden.
"""
import sys

from model_kit import box, with_face, write_model, save_tex
from pixel import *

RES = sys.argv[1]
B = "crazypc:block/server_rack_v2_"
RED = [(70, 14, 18), (120, 26, 32), (180, 44, 52), (230, 72, 80), (250, 140, 146), (255, 210, 212)]
BAYS = [(15 - 3.5 * (i + 1), 15 - 3.5 * i) for i in range(4)]       # (unten, oben) je Einschub, oben = 0


def side():
    """Lochblech: Graphit mit versetzten Löchern, Rahmen ringsum."""
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=71)
    for y in range(3, 29, 3):
        for x in range(3 + (y // 3) % 2, 29, 3):
            px(img, x, y, GRAPHITE[0]); px(img, x + 1, y, GRAPHITE[0])
            px(img, x, y + 1, GRAPHITE[0]); px(img, x + 1, y + 1, GRAPHITE[4])
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    return img


def post():
    """Rack-Schiene: gebürstetes Alu mit quadratischen Rasterlöchern."""
    img = new()
    material(img, 0, 0, 31, 31, ALU, base=2, seed=72)
    for y in range(1, 32, 4):
        for x in (6, 22):
            rect(img, x, y, x + 3, y + 1, GRAPHITE[0])
            rect(img, x, y + 2, x + 3, y + 2, ALU[4])
    return img


def top():
    """Deckel: Lüftungsgitter vorn, hinten Platz für die Anschlüsse, Akzentstreifen."""
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=2, seed=73)
    bevel(img, 0, 0, 31, 31, GRAPHITE)
    vent_slots(img, 4, 3, 27, 14, GRAPHITE, step=2)
    accent(img, 3, 28, 17, BLUE[3], VIOLET[3])
    return img


def back():
    """Rückwand innen: zwei große Lüfter, dunkel."""
    img = new()
    material(img, 0, 0, 31, 31, GRAPHITE, base=1, seed=74)
    for cy in (8, 23):
        for y in range(32):
            for x in range(32):
                d = ((x + 0.5 - 16) ** 2 + (y + 0.5 - cy) ** 2) ** 0.5
                if d <= 6.5:
                    c = GRAPHITE[0] if (x + y) % 3 else GRAPHITE[3]
                    if d <= 2:
                        c = GRAPHITE[3]
                    px(img, x, y, c)
    return img


def blade_front(on):
    """Einschub-Ohren (nur Zeilen 0–7 genutzt): Spalten 0–7 Griff-Ohr, Spalten 24–31 LED-Ohr."""
    img = new()
    material(img, 0, 0, 31, 31, ALU, base=2, seed=75)
    bevel(img, 0, 0, 7, 7, ALU)
    bevel(img, 24, 0, 31, 7, ALU)
    rect(img, 3, 1, 4, 6, ALU[0]); rect(img, 4, 2, 4, 5, ALU[4])        # Griffschlitz
    for i, ramp in enumerate((GREEN, BLUE, VIOLET)):
        c = ramp[4] if on else GRAPHITE[3]
        rect(img, 27, 1 + i * 2, 28, 1 + i * 2, c)
    return img


def pcb():
    img = new()
    rect(img, 0, 0, 31, 31, (16, 40, 32))
    for y in range(2, 32, 5):
        rect(img, 1, y, 30, y, (30, 80, 58))
    for x in range(3, 32, 7):
        rect(img, x, 0, x, 31, (24, 64, 48))
    return img


def frame_model():
    """Rahmen in Teilen, damit Racks über- und nebeneinander (bis 3 × 3) zu einer Serverwand verschmelzen:
    frame                     immer: Rückwand, Schienen, Trennbleche
    side_west / side_east     Seitenwand, wenn dort kein Rack steht – sonst joint_west / joint_east (dünnes Blech)
    cap_top / cap_bottom      Deckel bzw. Boden, wenn darüber/darunter kein Rack steht – sonst joint_top / joint_bottom
    ports                     Wasser-Kupplungen und Netzwerkbuchse, nur einmal je Wand (auf dem Steuer-Rack)"""
    t = {"side": B + "side", "post": B + "post", "top": B + "top", "back": B + "back", "inner": B + "inner",
         "blue": B + "blue", "red": B + "red"}
    core = [
        with_face(box((0, 0, 14.5), (16, 16, 16), "#side", only=("north", "south")), "north", "#back"),   # Rückwand
        box((0, 0, 0), (1.75, 16, 1), "#post", only=("north", "south", "west", "east")),        # Schienen
        box((14.25, 0, 0), (16, 16, 1), "#post", only=("north", "south", "west", "east")),
    ]
    for y0, _ in BAYS[:-1]:                                                                      # Trennbleche
        core.append(box((1, y0 - 0.25, 1), (15, y0 + 0.25, 14.5), "#inner"))
    write_model(RES, "server_rack_v2/frame", t, core, particle=B + "side")
    write_model(RES, "server_rack_v2/side_west", t, [box((0, 0, 1), (1, 16, 14.5), "#side", only=("west", "east"))])
    write_model(RES, "server_rack_v2/side_east", t, [box((15, 0, 1), (16, 16, 14.5), "#side", only=("west", "east"))])
    write_model(RES, "server_rack_v2/joint_west", t, [box((0, 0, 1), (0.25, 16, 14.5), "#inner", only=("east",))])
    write_model(RES, "server_rack_v2/joint_east", t, [box((15.75, 0, 1), (16, 16, 14.5), "#inner", only=("west",))])

    write_model(RES, "server_rack_v2/cap_top", t, [
        with_face(box((0, 15, 1), (16, 16, 16), "#side"), "up", "#top"),                         # Deckel
        box((0, 15, 0), (16, 16, 1), "#post", only=("north", "up", "west", "east")),             # Querschiene oben
    ])
    ports = []
    for x, col in ((3, "#blue"), (6, "#red")):                                                    # Wasser-Kupplungen
        ports += [box((x, 16, 11.5), (x + 2, 16.75, 13.5), "#post", uv=[0, 0, 4, 2]),
                  box((x + 0.5, 16.75, 12), (x + 1.5, 17.5, 13), col)]
    ports += [box((10, 16, 11.75), (13, 16.6, 13.25), "#inner"),                                 # Netzwerkbuchse
              box((10.5, 16.6, 12.25), (12.5, 16.65, 12.75), "#blue", only=("up",), glow=True)]
    write_model(RES, "server_rack_v2/ports", t, ports)
    write_model(RES, "server_rack_v2/cap_bottom", t, [
        with_face(box((0, 0, 1), (16, 1, 16), "#side"), "up", "#inner"),                         # Boden
        box((0, 0, 0), (16, 1, 1), "#post", only=("north", "down", "west", "east")),             # Querschiene unten
    ])
    # einzelnes Rack (Item-Ansicht und solange Racks noch nicht verbunden werden): alle Außenteile zusammen
    single = core + [box((0, 0, 1), (1, 16, 14.5), "#side", only=("west", "east")),
                     box((15, 0, 1), (16, 16, 14.5), "#side", only=("west", "east")),
                     with_face(box((0, 15, 1), (16, 16, 16), "#side"), "up", "#top"),
                     box((0, 15, 0), (16, 16, 1), "#post", only=("north", "up", "west", "east")),
                     with_face(box((0, 0, 1), (16, 1, 16), "#side"), "up", "#inner"),
                     box((0, 0, 0), (16, 1, 1), "#post", only=("north", "down", "west", "east"))] + ports
    write_model(RES, "server_rack_v2/single", t, single, particle=B + "side")
    write_model(RES, "server_rack_v2/joint_top", t, [box((1, 15.5, 1), (15, 16, 14.5), "#inner")])
    write_model(RES, "server_rack_v2/joint_bottom", t, [box((1, 0, 1), (15, 0.5, 14.5), "#inner")])


def blade_models():
    for bay, (y0, y1) in enumerate(BAYS):
        lo, hi = y0 + 0.25, y1 - 0.25
        for on in (False, True):
            t = {"front": B + ("blade_on" if on else "blade"), "pcb": B + "pcb", "inner": B + "inner"}
            e = [
                with_face(box((1.25, lo, 1), (14.75, y0 + 0.5, 14), "#inner"), "up", "#pcb"),          # Platine
                # schmale Ohren: links (Sicht Spieler) LEDs, rechts Griff – dazwischen offen, die Teile sind sichtbar
                with_face(box((12.25, lo, 0.25), (14.25, hi, 1), "#inner"), "north", "#front", (12, 0, 16, 4)),
                with_face(box((1.75, lo, 0.25), (3.75, hi, 1), "#inner"), "north", "#front", (0, 0, 4, 4)),
                box((3.75, lo, 0.5), (12.25, y0 + 0.75, 1), "#inner"),                                 # Frontkante
            ]
            write_model(RES, f"server_rack_v2/blade_{bay}" + ("_on" if on else ""), t, e)
        # Vorschau der Teile (wie ServerRackModel sie zeichnet, ohne Stufenfarbe)
        b = y0 + 0.5
        p = "#parts"
        pv = [box((9.3, b, 3.5), (11.9, b + 0.3, 6.5), p, uv=[8, 0, 11, 3])]
        pv += [box((8.4 - i * 0.55, b, 2.5), (8.75 - i * 0.55, b + 2.5, 9), p, uv=[0, 0, 8, 2.5]) for i in range(4)]
        pv.append(with_face(box((3.9, b + 0.2, 1.8), (6.6, b + 1.9, 11.5), p, uv=[0, 5, 8, 7]), "north", p, (0, 3, 8, 5)))
        pv.append(box((9.3, b, 10.8), (11.9, b + 1.6, 13.2), p, uv=[0, 7, 4, 10]))
        pv.append(box((9.4, b + 0.3, 7.3), (11.8, b + 2.6, 10.0), p, uv=[11, 0, 16, 3]))
        write_model(RES, f"server_rack_v2/preview_{bay}", {"parts": "crazypc:block/server_parts"}, pv)


def solid(ramp):
    img = new()
    material(img, 0, 0, 31, 31, ramp, base=3, seed=76)
    return img


save_tex(RES, side(), "server_rack_v2_side")
save_tex(RES, post(), "server_rack_v2_post")
save_tex(RES, top(), "server_rack_v2_top")
save_tex(RES, back(), "server_rack_v2_back")
save_tex(RES, solid(GRAPHITE), "server_rack_v2_inner")
save_tex(RES, solid(BLUE), "server_rack_v2_blue")
save_tex(RES, solid(RED), "server_rack_v2_red")
save_tex(RES, blade_front(False), "server_rack_v2_blade")
save_tex(RES, blade_front(True), "server_rack_v2_blade_on")
save_tex(RES, pcb(), "server_rack_v2_pcb")
frame_model()
blade_models()
print("Rack-Entwurf fertig")
