"""Neues Design: Industriepumpe (Texturen + Blockmodelle).

Aufruf: python3 design_pump.py <src/main/resources>
Erzeugt models/block/pump_v2/{off,on}.json. Aufbau (Achse quer, West–Ost):
  Grundrahmen aus zwei Stahlträgern mit Warnstreifen
  Elektromotor (Ost) mit Kühlrippen, Lüfterhaube und Klemmenkasten mit Betriebslampe
  Kupplungsschutz zwischen Motor und Pumpe
  Spiralgehäuse (West, blau lackiert) mit Saugstutzen zur Seite und Druckstutzen nach oben – beide mit Flansch
  Manometer am Druckstutzen; im Betrieb steht die Nadel im grünen Bereich und die Lampe leuchtet
Runde Teile werden aus zwei bis drei gekreuzten Quadern gestuft.
"""
import sys

from model_kit import box, with_face, write_model, save_tex

RES = sys.argv[1]
B = "crazypc:block/pump_v2_"
from pump_textures import *


def circle_uv(e, sides, cy, cz, r, tex):
    """Runde Seitentextur (Kreis über 0–16) auf einen gestuften Quader legen, passend zu seiner Größe."""
    hy = (e["to"][1] - e["from"][1]) / 2
    hz = (e["to"][2] - e["from"][2]) / 2
    for s in sides:
        with_face(e, s, tex, (8 - 8 * hz / r, 8 - 8 * hy / r, 8 + 8 * hz / r, 8 + 8 * hy / r))
    return e


def rod_x(x0, x1, cy, cz, r, tex, steps=(1.0, 0.72)):
    """Zylinder entlang x, gestuft: je Stufe ein Quader in y und einer in z (wirkt achteckig)."""
    out = []
    for k in steps:
        out.append(box((x0, cy - r * k, cz - r), (x1, cy + r * k, cz + r), tex))
        out.append(box((x0, cy - r, cz - r * k), (x1, cy + r, cz + r * k), tex))
    return out[1:] if len(steps) == 1 else out


def rod_y(y0, y1, cx, cz, r, tex):
    return [box((cx - r, y0, cz - r * 0.72), (cx + r, y1, cz + r * 0.72), tex),
            box((cx - r * 0.72, y0, cz - r), (cx + r * 0.72, y1, cz + r), tex)]


def model(on):
    t = {"paint": B + "paint", "ribs": B + "ribs", "steel": B + "steel", "flange": B + "flange",
         "skid": B + "skid", "grill": B + "grill", "gauge": B + "gauge" + ("_on" if on else ""),
         "lamp": B + "lamp" + ("_on" if on else ""), "tbox": B + "tbox", "plate": B + "nameplate",
         "volute": B + "volute", "endshield": B + "endshield"}
    cy, cz = 6.5, 8
    e = [
        # Grundrahmen: zwei Längsträger + Querplatte
        box((0.5, 0, 2), (15.5, 1.5, 4), "#skid"), box((0.5, 0, 12), (15.5, 1.5, 14), "#skid"),
        box((1, 0.25, 4), (15, 1, 12), "#steel"),
        # Motorfüße
        box((8.5, 1.5, 3.5), (10, 3, 12.5), "#steel"), box((13, 1.5, 3.5), (14.5, 3, 12.5), "#steel"),
    ]
    motor = rod_x(8, 14.5, cy, cz, 4.0, "#ribs")                                   # Motor mit Typenschild vorn
    for m in motor[:3]:                                                             # drei Quader liegen vorn bündig
        with_face(m, "north", "#plate")
    e += motor
    for x0 in (7.5, 14.5):                                                          # Lagerschilde
        e += [circle_uv(b, ("west", "east"), cy, cz, 4.4, "#endshield") for b in rod_x(x0, x0 + 0.5, cy, cz, 4.4, "#steel")]
    e.append(with_face(box((15, cy - 3.25, cz - 3.25), (15.75, cy + 3.25, cz + 3.25), "#steel"), "east", "#grill"))
    e += [with_face(with_face(box((10, 10.5, 6), (13.5, 12.5, 10), "#paint"), "north", "#tbox"), "up", "#tbox"),                          # Klemmenkasten
          box((12.25, 12.5, 6.5), (13.25, 13.25, 7.5), "#lamp", glow=on)]          # Betriebslampe
    e += rod_x(6, 7.5, cy, cz, 2.5, "#steel")                                      # Kupplungsschutz
    e += [circle_uv(b, ("west", "east"), cy, cz, 5.0, "#volute")                   # Spiralgehäuse (flache Scheibe)
          for b in rod_x(2, 5.25, cy, cz, 5.0, "#paint", steps=(1.0, 0.72, 0.42))]
    e += rod_x(5.25, 6, cy, cz, 4.4, "#steel")                                     # verschraubter Deckel
    e += rod_x(1.5, 2, cy, cz, 3.5, "#steel")                                      # Saugseite
    e += rod_x(0.75, 1.75, cy, cz, 2.5, "#paint")                                  # Saugstutzen
    e.append(with_face(box((0, cy - 3, cz - 3), (0.75, cy + 3, cz + 3), "#steel"), "west", "#flange"))
    e += rod_y(11, 15, 4, cz, 1.75, "#paint")                                     # Druckstutzen
    e.append(with_face(box((1.25, 15, cz - 2.75), (6.75, 16, cz + 2.75), "#steel"), "up", "#flange"))
    # Manometer am Druckstutzen, Blick nach vorn
    e += [box((3.75, 13, 5.5), (4.25, 13.5, 6.5), "#steel"),
          with_face(box((2.75, 12, 4.75), (5.25, 14.5, 5.5), "#steel"), "north", "#gauge")]
    write_model(RES, "pump_v2/" + ("on" if on else "off"), t, e, particle=B + "paint")


save_tex(RES, tex_paint(), "pump_v2_paint")
save_tex(RES, tex_tbox(), "pump_v2_tbox")
save_tex(RES, tex_nameplate(), "pump_v2_nameplate")
save_tex(RES, tex_volute(), "pump_v2_volute")
save_tex(RES, tex_endshield(), "pump_v2_endshield")
save_tex(RES, tex_ribs(), "pump_v2_ribs")
save_tex(RES, tex_steel(), "pump_v2_steel")
save_tex(RES, tex_flange(), "pump_v2_flange")
save_tex(RES, tex_skid(), "pump_v2_skid")
save_tex(RES, tex_grill(), "pump_v2_grill")
for on in (False, True):
    save_tex(RES, tex_gauge(on), "pump_v2_gauge" + ("_on" if on else ""))
    save_tex(RES, tex_lamp(on), "pump_v2_lamp" + ("_on" if on else ""))
    model(on)
print("Pumpen-Entwurf fertig")
