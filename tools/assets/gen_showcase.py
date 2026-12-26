"""Schreibt den Bauplan der Ausstellung (/crazypc showcase) nach data/crazypc/showcase.txt und ihre Schilder in beide lang-Dateien.
Aufruf im Projektordner: python3 tools/assets/gen_showcase.py
Gebaut wird relativ zum Eingang (0, 0, 0) nach Norden. Platzhalter füllt Showcase.java beim Bauen aus:
%P x y z% Blockposition, %D x y z% Mitte davon, %DRIVE:programm argument% / %DISK:programm% neue Datenträger, %OWNER%, %CARD%."""
import json, os, re
import showcase_dimensionen
import showcase_kuehlung
import showcase_rechenzentrum

RES = "src/main/resources/"
A = RES + "assets/crazypc/"
LANG = json.load(open(A + "lang/de_de.json", encoding="utf-8"))
nm = lambda b: next((k for k in ("block.crazypc." + b, "item.crazypc." + b) if k in LANG), None)
OW = "%OWNER%"
EN = {
    "Wasser oder Kühlflüssigkeit?": "Water or coolant?", "Kreislauf mit Wasser": "Loop with water", "Kreislauf mit Kühlflüssigkeit": "Loop with coolant", "Kühlflüssigkeit und Zutaten": "Coolant and ingredients", "Kühlvergleich": "Cooling comparison", "Gleicher Computer, gleiche Last, je ein Radiator": "Same computer, same load, one radiator each", "Leerer Tank: Kühlflüssigkeit in die Hand und anklicken": "Empty tank: hold coolant and click it",
    "Gegenstation im Nether": "Remote station in the Nether", "Gegenstation im End": "Remote station in the End", "Zurück zum Spawnpunkt": "Back to the spawn point", "Rechenzentrum": "Data center", "Leitstand": "Operations desk", "Pause, Normal oder Volllast antippen": "Tap pause, normal or full load", "Serverwand mit 16 Servern": "Server wall with 16 servers", "3 Pumpen": "3 pumps", "Tank mit Kühlflüssigkeit": "Tank with coolant", "3 lange Radiatoren": "3 long radiators", "Serverprogramm": "Server program",
    "Zwei Solarfelder (je 10×10) versorgen das Rechenzentrum": "Two solar fields (10×10 each) power the data center", "Powercells für die Nacht": "Power cells for the night", "Endersender": "Ender Transmitter", "Grüße in Nether und End schicken": "Send greetings to the Nether and the End", "Zum Mitnehmen": "To take along", "Computer für den Nether": "Computer for the Nether", "Computer für das End": "Computer for the End", "Netherportal": "Nether portal", "Endportal": "End portal", "Drüben steht eine Gegenstation mit Rückweg": "There is a remote station with a way back on the other side",
    "CrazyPC Ausstellung": "CrazyPC Showcase", "Links: Spiele   ·   Rechts: Programme\nGeradeaus: Technik, Eisenbahn, alle Blöcke und Teile": "Left: games   ·   Right: programs\nStraight ahead: machines, railroad, all blocks and parts", "Spiele": "Games", "Flattervogel": "Flutter Bird", "Antippen = flattern": "Tap = flap", "Vier gewinnt": "Four in a Row", "Spalte antippen, du hast Gelb": "Tap a column, you are yellow",
    "Drehender Würfel": "Spinning cube", "Antippen ändert die Drehung": "Tap to change the spin", "Apfelmännchen": "Mandelbrot set", "Antippen vergrößert, oben links zurück": "Tap to zoom in, top left to go back",
    "Klavier": "Piano", "Tasten antippen": "Tap the keys", "Programme zum Antippen": "Programs to tap", "Touch-Monitor": "Touch monitor", "Knopf antippen": "Tap the button",
    "Nachrichten links": "Messages left", "Grüße an den Computer rechts schicken": "Send greetings to the computer on the right", "Nachrichten rechts": "Messages right", "Verbunden über Switch und Netzwerkspeicher": "Connected by switch and network storage",
    "Chat-Roboter": "Chat robot", "Schreib in den Chat: !hilfe": "Write in the chat: !help", "Geheimschrift": "Secret writing", "Der Rechen-Beschleuniger verschlüsselt": "The accelerator encrypts",
    "Türen": "Doors", "Tür mit Kartenleser": "Door with card reader", "Testkarte aus dem Fass davorhalten": "Hold up the test card from the barrel", "Tür mit Nummernpad": "Door with keypad", "Code: 1234": "Code: 1234 (demo)",
    "Karten": "Cards", "Testkarte": "Test card", "Büro und Lager": "Office and storage", "Bilderdrucker": "Picture printer",
    "Motiv antippen, Bild unten herausnehmen": "Tap a picture, take it out of the printer", "Drucker 2 (Fax)": "Printer 2 (fax)", "Telefon 1": "Phone 1", "Telefon 2": "Phone 2", "Spieler-Lager": "Player locker",
    "Erst im Lager dein Inventar freigeben": "First share your inventory in the locker", "Papier und Farben": "Paper and dyes", "Messen und Schalten": "Measuring and switching", "Wetterstation": "Weather station",
    "Liest die Sensor-Station aus": "Reads the sensor station", "Stromanzeige": "Power display", "Liest den Stromzähler aus und schaltet ihn": "Reads and switches the power meter", "Verbraucher 1": "Consumer 1", "Verbraucher 2": "Consumer 2",
    "Fässer und Redstone": "Barrels and redstone", "Items per Item-Pipe und Mini-PC schieben, Lampe schalten": "Move items with item conduit and mini PC, switch the lamp", "Eisenbahn": "Railroad", "Leitstelle": "Control center",
    "Weiche stellen, Abfahrt geben, Runden zählen": "Set the switch, give departure, count laps", "Hinten: zwei Gleise mit Weiche   ·   Vorne: Bahnhof mit Halteschiene und Signal": "Back: two tracks with a switch   ·   Front: station with stop rail and signal",
    "Schienen": "Rails", "Rundfahrt": "Round trip", "Computer und Bildschirme": "Computers and screens", "Geräte": "Devices", "Netzwerk und Funk": "Network and radio", "Sendemast": "Radio mast tower", "Strom": "Power",
    "Kohle": "Coal", "Große Powercell (2×3)": "Large power cell (2×3)", "Solarfeld (4×4) lädt eine Powercell": "Solar field (4×4) charging a power cell", "Wasser und Kühlung": "Water and cooling",
    "Großer Tank (3×2×2)": "Large tank (3×2×2)", "Langer Radiator (3 Blöcke)": "Long radiator (3 blocks)", "Wasserleitung": "Water conduit", "Maschinen und Erze": "Machines and ores", "Material": "Materials",
    "Alle Teile (hinschauen zeigt den Namen)": "All parts (look at one to see its name)", "Leitungen und Fassaden": "Conduits and facades", "Netzwerk": "Network", "Wasser": "Water", "Items": "Item conduit", "Redstone": "Redstone conduit",
    "Vier im Bündel": "Four in one bundle", "ohne Fassade": "without facade", "Steinziegel": "Stone bricks", "Eichenholz": "Oak planks", "Glas": "Glass", "Leitungen": "Conduits",
    "Gummibaumholz": "Rubber wood", "Gummibäume": "Rubber trees", "Harz: Rechtsklick mit dem Zapfmesser": "Resin: right-click with the tapping knife", "Zapfmesser": "Tapping knife",
    "Alle Programme auf Diskette": "All programs on floppy disks", "Würfel": "Cube", "Laufwerk": "Disk drive", "Kartenleser": "Card reader", "Nummernpad": "Keypad"}
schilder = {}
S = "[facing=south]"
X0, Y, Z0 = 330, 0, 396          # der Eingang; alle Zahlen unten zählen von hier, der Boden liegt bei Y - 1
o, soll = [], {}
TAG = 'Tags:["crazypc_showcase"]'


def at(x, y, z):
    return " ".join("~" + (f"{round(v, 3):g}" if v else "") for v in (x - X0, y, z - Z0))


def tr(t):
    """Text als Übersetzungsschlüssel; fertige Schlüssel (Blocknamen) bleiben, wie sie sind."""
    if t in LANG:
        return t
    en = EN[t]
    key = "showcase.crazypc." + re.sub(r"[^a-z0-9]+", "_", en.lower()).strip("_")[:40]
    assert schilder.setdefault(key, (t, en)) == (t, en), key
    return key


def put(x, y, z, b, st="", nbt="", strict=False):
    b = b if ":" in b else "crazypc:" + b
    o.append(f"setblock {at(x, y, z)} {b}{st}{nbt}" + (" strict" if strict else ""))
    soll[x, y, z] = b


def fill(x0, y0, z0, x1, y1, z1, b):
    o.append(f"fill {at(x0, y0, z0)} {at(x1, y1, z1)} {b}")


def text(x, y, z, t, s=1.0, c="white"):
    o.append(f"summon text_display {at(x, y, z)} " + '{%s,billboard:"center",line_width:260,text:{translate:"%s",color:"%s"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[%sf,%sf,%sf]}}' % (TAG, tr(t), c, s, s, s))


def stand(reihe, ost, titel, farbe):
    """Boden, Rückwand mit Farbstreifen und Vordach; liefert linke Kante und die Reihe, in der die Geräte stehen."""
    x0, z0 = (335 if ost else 291), 282 + 14 * reihe
    x1 = x0 + 34
    fill(x0, Y - 1, z0, x1, Y - 1, z0 + 8, "polished_andesite")
    fill(x0, Y - 1, z0 + 8, x1, Y - 1, z0 + 8, farbe + "_concrete")
    fill(334 if ost else 326, Y - 1, z0 + 6, 334 if ost else 326, Y - 1, z0 + 8, "polished_andesite")
    fill(x0, Y, z0, x1, Y + 5, z0, "white_concrete")
    fill(x0, Y + 5, z0, x1, Y + 5, z0, farbe + "_concrete")
    fill(x0, Y + 6, z0, x1, Y + 6, z0 + 2, "smooth_quartz_slab[type=bottom]")
    for x in (x0, x1):
        fill(x, Y, z0, x, Y + 5, z0 + 2, "quartz_pillar")
    for x in range(x0 + 5, x1, 6):
        put(x, Y + 5, z0 + 1, "minecraft:sea_lantern")
        put(x, Y - 1, z0 + 7, "minecraft:sea_lantern")
    text((x0 + x1 + 1) / 2, Y + 7.3, z0 + 1.5, titel, 2.6, "gold")
    return x0, z0 + 2


def geraet(x, z, b, nbt="", strom=False, label=None, st=S, hoch=1.55):
    if strom:
        put(x, Y - 1, z, "creative_energy")
    put(x, Y, z, b, st, "{%s}" % nbt if nbt else "")
    text(x + .5, Y + hoch, z + .5, label or nm(b), .9)


def reihe(x0, z, liste, schritt):
    """Einfach nebeneinander; die Schilder stehen abwechselnd höher, damit sie sich nicht überdecken."""
    x = x0 + 17 - (len(liste) - 1) * schritt // 2
    for i, e in enumerate(liste):
        b, nbt, strom, st = (e + ("", False, S)[len(e) - 1:]) if isinstance(e, tuple) else (e, "", False, S)
        geraet(x, z, b, nbt, strom, st=st, hoch=1.55 + (i % 2) * .45)
        x += schritt


def pc_nbt(programm, gpu, kopf=""):
    return '{%sOn:1b,Energy:{energy:50000},Parts:[{id:"crazypc:cpu_3",count:1},{id:"crazypc:ram_2",count:1},{},{id:"crazypc:ssd",count:1,components:{"crazypc:drive_id":%%DRIVE:%s%%}},{id:"crazypc:fan",count:1},{id:"crazypc:fan",count:1},{id:"crazypc:gpu_%d",count:1},{}]}' % (kopf, programm, gpu)


def rechner(x, y, z, programm, gpu=2):
    """Fertig eingerichteter, laufender Computer mit einem Programm aus lua/demos auf der Festplatte."""
    assert os.path.exists(f"{RES}data/crazypc/lua/demos/{programm.split()[0]}.lua") or programm == "tuer"
    put(x, y - 1, z, "creative_energy")
    put(x, y, z, "computer", S, pc_nbt(programm, gpu))


def vorfuehrung(x, z, programm, titel, hilfe, neben=None, nbt="", gpu=2):
    """Computer mit großem Touch-Monitor darüber und auf Wunsch einem Gerät daneben."""
    rechner(x, Y, z, programm, gpu)
    if neben:
        put(x + 1, Y, z, neben, S, "{%s}" % nbt if nbt else "")
    for i in range(3):
        for y in (Y + 1, Y + 2):
            put(x + i, y, z, "advanced_expandable_monitor", S)
    text(x + 1.5, Y + 3.75, z + .6, titel, 1.3, "aqua")
    text(x + 1.5, Y + 3.25, z + .6, hilfe, .7)


ITEM_SLOT = 3        # fester Platz der Item-Pipe im Leitungsblock (ConduitGeometry.fixedSlot)


def kabel(x0, x1, z, art=1 << 14, y=Y):
    for x in range(x0, x1 + 1):
        put(x, y, z, "conduit", "", "{Types:%d}" % art)


def fass(x, z, titel, inhalt):
    put(x, Y, z, "minecraft:barrel", "[facing=up]")
    text(x + .5, Y + 1.55, z + .5, titel, .9)
    for i, n in enumerate(inhalt):
        o.append(f"item replace block {at(x, Y, z)} container.{i} with {n}")

# ---------------------------------------------------------------- Straße und Eingang
fill(327, Y - 1, 282, 333, Y - 1, 402, "smooth_stone")
for x in (326, 334):
    fill(x, Y - 1, 282, x, Y - 1, 402, "gray_concrete")
for z in range(284, 402, 7):
    put(330, Y - 1, z, "minecraft:sea_lantern")
for z in range(292, 400, 14):
    for x in (325, 335):
        put(x, Y, z, "minecraft:flowering_azalea")
for x in (325, 335):
    fill(x, Y, 398, x, Y + 6, 398, "quartz_pillar")
fill(325, Y + 7, 398, 335, Y + 7, 398, "purple_concrete")
for x in (327, 330, 333):
    put(x, Y + 6, 398, "minecraft:sea_lantern")
text(330.5, Y + 8.4, 398.5, "CrazyPC Ausstellung", 4, "light_purple")
text(330.5, Y + 4.4, 398.5, "Links: Spiele   ·   Rechts: Programme\nGeradeaus: Technik, Eisenbahn, alle Blöcke und Teile", 1.1)

# ---------------------------------------------------------------- 7: Spiele und Programme
x, z = stand(7, False, "Spiele", "purple")
vorfuehrung(x + 1, z, "flatter", "Flattervogel", "Antippen = flattern", "speaker")
vorfuehrung(x + 8, z, "viergewinnt", "Vier gewinnt", "Spalte antippen, du hast Gelb")
vorfuehrung(x + 15, z, "wuerfel", "Drehender Würfel", "Antippen ändert die Drehung")
vorfuehrung(x + 22, z, "apfel", "Apfelmännchen", "Antippen vergrößert, oben links zurück", gpu=3)
vorfuehrung(x + 29, z, "klavier", "Klavier", "Tasten antippen", "speaker")
x, z = stand(7, True, "Programme zum Antippen", "light_blue")
vorfuehrung(x + 1, z, "touch", "Touch-Monitor", "Knopf antippen")
vorfuehrung(x + 8, z, "nachrichten links", "Nachrichten links", "Grüße an den Computer rechts schicken")
vorfuehrung(x + 15, z, "nachrichten rechts", "Nachrichten rechts", "Verbunden über Switch und Netzwerkspeicher")
kabel(x + 8, x + 11, z - 1)
put(x + 12, Y - 1, z - 1, "creative_energy")
put(x + 12, Y, z - 1, "network_switch", S)
kabel(x + 13, x + 15, z - 1, 32)
put(x + 10, Y - 1, z, "creative_energy")
put(x + 10, Y, z, "network_storage", S, '{Items:[{Slot:0b,id:"crazypc:ssd",count:1}]}')
vorfuehrung(x + 22, z, "chatbot", "Chat-Roboter", "Schreib in den Chat: !hilfe", "chat_station", OW)
vorfuehrung(x + 29, z, "geheim", "Geheimschrift", "Der Rechen-Beschleuniger verschlüsselt", "accelerator", OW)

# ---------------------------------------------------------------- 6: Türen, Büro
x, z = stand(6, False, "Türen", "red")
karte = '{Cards:[{Id:%%CARD%%,Name:"Demo",Owner:""}],%s}' % OW
for m, b, nbt, titel, hilfe in ((x + 5, "card_reader", karte, "Tür mit Kartenleser", "Testkarte aus dem Fass davorhalten"), (x + 16, "keypad", '{Code:"1234",%s}' % OW, "Tür mit Nummernpad", "Code: 1234")):
    vorn = z + 2
    fill(m - 2, Y, z - 1, m + 2, Y + 3, vorn, "light_gray_concrete")
    fill(m - 1, Y, z - 1, m + 1, Y + 2, vorn - 1, "air")
    put(m, Y + 3, z, "minecraft:sea_lantern")
    put(m, Y, vorn, "minecraft:iron_door", "[half=lower,facing=south]", strict=True)
    put(m, Y + 1, vorn, "minecraft:iron_door", "[half=upper,facing=south]", strict=True)
    put(m, Y, z - 1, "minecraft:gold_block")
    put(m, Y + 1, z - 1, "minecraft:cake")
    rechner(m + 2, Y + 1, vorn + 1, "tuer")
    put(m + 1, Y + 1, vorn + 1, b, S, nbt)
    text(m + .5, Y + 4.7, vorn + .5, titel, 1.3, "aqua")
    text(m + .5, Y + 4.25, vorn + .5, hilfe, .8)
fass(x + 10, z + 4, "Karten", ['crazypc:keycard[custom_name={translate:"%s"},crazypc:card_id=%%CARD%%] 1' % tr("Testkarte") + '', "crazypc:keycard 16"])
geraet(x + 24, z, "security_block", OW, True)
geraet(x + 28, z, "card_reader", OW, label="Kartenleser")
geraet(x + 31, z, "keypad", OW, label="Nummernpad", hoch=2)
x, z = stand(6, True, "Büro und Lager", "orange")
tinte = "Inks:[I;0,0,0,0,96,0,0,0,0,0,0,96,0,0,96,96]"
vorfuehrung(x + 1, z, "druck", "Bilderdrucker", "Motiv antippen, Bild unten herausnehmen", "printer", '%s,%s,Items:[{Slot:0b,id:"minecraft:paper",count:64}]' % (OW, tinte))
kabel(x + 1, x + 20, z - 1)
geraet(x + 9, z, "printer", '%s,%s,Items:[{Slot:0b,id:"minecraft:paper",count:64}]' % (OW, tinte), label="Drucker 2 (Fax)")
geraet(x + 14, z, "phone", OW, label="Telefon 1")
geraet(x + 20, z, "phone", OW, label="Telefon 2")
vorfuehrung(x + 26, z, "lager", "Spieler-Lager", "Erst im Lager dein Inventar freigeben", "player_locker", '%s,Items:[{Slot:0b,id:"minecraft:torch",count:64},{Slot:1b,id:"minecraft:bread",count:64},{Slot:2b,id:"minecraft:rail",count:64},{Slot:3b,id:"minecraft:minecart",count:1}]' % OW)
fass(x + 31, z, "Papier und Farben", ["minecraft:paper 64"] + ["minecraft:%s_dye 16" % f for f in "black red yellow blue green lime orange pink purple cyan light_blue magenta gray light_gray brown".split()] + ["minecraft:item_frame 16", "crazypc:tablet 1"])

# ---------------------------------------------------------------- 5: Messen, Eisenbahn
x, z = stand(5, False, "Messen und Schalten", "lime")
vorfuehrung(x + 1, z, "wetter", "Wetterstation", "Liest die Sensor-Station aus", "sensor_station", OW)
vorfuehrung(x + 8, z, "strom", "Stromanzeige", "Liest den Stromzähler aus und schaltet ihn", "power_meter", OW)
put(x + 9, Y, z - 1, "creative_energy")
kabel(x + 9, x + 17, z + 1, 1 << 17)
geraet(x + 13, z, "ender_transmitter", st="", label="Verbraucher 1")
geraet(x + 17, z, "holo_console", label="Verbraucher 2", hoch=2)
vorfuehrung(x + 21, z, "faesser", "Fässer und Redstone", "Items per Item-Pipe und Mini-PC schieben, Lampe schalten")
kabel(x + 21, x + 29, z - 1, 1 << 5)       # Limette: Rot läge auf dem Platz der Item-Pipe
for d in (25, 27):
    put(x + d, Y, z + 1, "minecraft:barrel[facing=up]")
put(x + 29, Y, z + 1, "minecraft:redstone_lamp")
put(x + 29, Y, z, "adapter", S)
MINI = "{Types:%d,%%sConnectors:[{At:%d,Items:[{Slot:10b,id:\"crazypc:pipe_computer\",count:1}]}]}" % (1 << 18 | 1 << 5, ITEM_SLOT * 6 + 3)   # jedes Fass mit eigenem Mini-PC
put(x + 27, Y, z, "conduit", "", MINI % "")
put(x + 26, Y, z, "conduit", "", "{Types:%d}" % (1 << 18))
put(x + 25, Y, z, "conduit", "", MINI % "PipeManual:1b,")
o.append(f"item replace block {at(x + 25, Y, z + 1)} container.0 with minecraft:diamond 64")
put(x + 30, Y, z, "minecraft:smooth_stone")
put(x + 30, Y + 1, z, "minecraft:lever", "[face=floor,facing=south]")
x, z = stand(5, True, "Eisenbahn", "yellow")
vorfuehrung(x + 20, z, "bahn", "Leitstelle", "Weiche stellen, Abfahrt geben, Runden zählen")
kabel(x + 21, x + 28, z)
W, E, N, Q = x + 6, x + 30, z + 1, z + 5      # Kanten des Rundkurses
RAIL = lambda a, b, s: put(a, Y, b, "minecraft:rail", f"[shape={s}]", strict=True)
for a in range(W + 1, E):
    RAIL(a, N, "east_west")
    RAIL(a, Q, "east_west")
for b in range(N + 1, Q):
    RAIL(W, b, "north_south")
    RAIL(E, b, "north_south")
RAIL(W, N, "south_east"); RAIL(E, N, "south_west"); RAIL(W, Q, "north_east"); RAIL(E, Q, "north_west")
put(E - 2, Y, N, "rail_sensor", "[shape=east_west]", strict=True)
put(E - 6, Y, N, "rail_switch", "[facing=west,left=true,shape=east_west]", strict=True)
put(W + 5, Y, N, "rail_switch", "[facing=east,left=false,shape=east_west]", strict=True)
RAIL(E - 6, N + 1, "north_west"); RAIL(W + 5, N + 1, "north_east")
for a in range(W + 6, E - 6):
    RAIL(a, N + 1, "east_west")
for a, b in [(W + 10, N), (W + 11, N), (W + 10, N + 1), (W + 11, N + 1), (W + 6, Q), (W + 7, Q), (E - 6, Q), (E - 5, Q),
             (W + 2, N), (W + 3, N), (E - 5, N), (E - 4, N), (W + 12, Q), (W + 13, Q), (W, N + 2), (E, N + 2)]:   # dicht, leere Loren rollen schnell aus
    put(a, Y - 1, b, "minecraft:redstone_block")
    put(a, Y, b, "minecraft:powered_rail", "[powered=true,shape=%s]" % ("north_south" if a in (W, E) else "east_west"), strict=True)
put(W + 15, Y, Q, "rail_stop", "[shape=east_west,on=true]", strict=True)      # Bahnhof mit Signal, Leitung unter dem Gleis hindurch
put(W + 15, Y - 1, N - 1, "conduit", "", "{Types:16384}")
for b in range(N - 1, Q):
    put(W + 15, Y - 2, b, "conduit", "", "{Types:16384}")
put(W + 15, Y - 1, Q - 1, "conduit", "", "{Types:16384}")
put(W + 15, Y, Q - 1, "conduit", "", "{Types:16384}")
put(W + 16, Y, Q - 1, "rail_signal", "[facing=west]")      # in Fahrtrichtung hinter der Halteschiene
o.append(f'summon minecart {at(W + 6.5, Y + .1, Q + .5)} {{{TAG},Motion:[0.4d,0d,0d],CustomName:{{translate:"{tr("Rundfahrt")}"}}}}')
text(W + 12, Y + 1.1, N + 2.5, "Hinten: zwei Gleise mit Weiche   ·   Vorne: Bahnhof mit Halteschiene und Signal", .8)
fass(x + 2, z, "Schienen", ["crazypc:rail_switch 8", "crazypc:rail_sensor 8", "crazypc:rail_stop 8", "crazypc:rail_signal 8", "minecraft:rail 64", "minecraft:powered_rail 32", "minecraft:minecart 1", "minecraft:redstone_torch 16"])

# ---------------------------------------------------------------- 4 bis 3: Geräte
x, z = stand(4, False, "Computer und Bildschirme", "blue")
reihe(x, z, [(b, "", True) for b in ("computer", "advanced_computer", "tower", "creative_computer", "server_rack", "server_console", "holo_console")] + ["monitor", "advanced_monitor", "expandable_monitor", "advanced_expandable_monitor"], 3)
x, z = stand(4, True, "Geräte", "pink")
F = '{id:"crazypc:floppy_disk",count:1}'
for i, (b, nbt, strom) in enumerate((("keyboard", "", False), ("disk_drive", "Disk:" + F, False), ("floppy_array", "Disk0:%s,Disk1:%s" % (F, F), False), ("usb_hub", 'Disk0:{id:"crazypc:usb_stick_1",count:1}', False),
                                    ("speaker", "", False), ("subwoofer", "", False), ("radio", "Play:0b", True), ("chunk_anchor", "", True))):
    geraet(x + 2 + i * 3, z, b, nbt, strom, st=S, hoch=1.55 + (i % 2) * .45)
for i, b in enumerate(("shelf_speaker", "studio_monitor", "guitar_amp", "horn_speaker", "panel_speaker")):     # davor die kleinen Boxen
    geraet(x + 3 + i * 3, z + 4, b, st=S, hoch=1.35)
geraet(x + 19, z + 4, "soundbar", st=S, hoch=.8); put(x + 18, Y, z + 4, "soundbar", S); put(x + 20, Y, z + 4, "soundbar", S)
for a in (26, 27):                                                          # rechts die großen, sie verbinden sich beim Setzen
    put(x + a, Y, z, "stage_subwoofer", S)
    for y in (1, 2):
        put(x + a, Y + y, z, "stage_speaker", S)
text(x + 27, Y + 3.4, z + .5, nm("stage_speaker"), .9)
for a, b in ((29, "tower_speaker"), (31, "line_array")):
    for y in range(3):
        put(x + a, Y + y + (b == "line_array"), z, b, S)
    text(x + a + .5, Y + 3.4 + (b == "line_array") * .9, z + .5, nm(b), .9)
x, z = stand(3, False, "Netzwerk und Funk", "cyan")
reihe(x - 7, z, [("network_switch", "", True), ("network_router", "", True), "network_bridge", ("network_storage", 'Items:[{Slot:0b,id:"crazypc:ssd",count:1}]', True), "adapter", ("radio_modem", "", True), ("radio_antenna", "", True)], 3)
put(x + 21, Y - 1, z + 3, "creative_energy"); put(x + 21, Y, z + 3, "radio_mast")
for y in range(1, 9):
    put(x + 21, Y + y, z + 3, "radio_mast_segment")
put(x + 21, Y + 9, z + 3, "radio_mast_top"); text(x + 21.5, Y + 1.6, z + 4.6, "Sendemast", .9)
# Endersender mit Portalen zum Ausprobieren
vorfuehrung(x + 23, z, "ender", "Endersender", "Grüße in Nether und End schicken")
put(x + 24, Y - 1, z, "creative_energy"); put(x + 22, Y - 1, z, "creative_energy")
put(x + 22, Y, z, "chunk_anchor", "", "{Selected:%dL}" % (7 << 23))        # 3 Chunks: Sender bleibt an, wenn alle weg sind
put(x + 24, Y, z, "ender_transmitter", "", '{Fuel:"minecraft:blaze_rod=16=0;"}')        # sendet in den Nether …
put(x + 25, Y - 1, z, "creative_energy"); put(x + 25, Y, z, "ender_transmitter", "", '{Fuel:"minecraft:ender_pearl=16=0;"}')       # … und der zweite ins End
fass(x + 26, z, "Zum Mitnehmen", ['crazypc:computer[custom_name={translate:"%s"},block_entity_data=%s] 1' % (tr(n), pc_nbt("ender " + a, 1, 'id:"crazypc:computer",')) for n, a in (("Computer für den Nether", "Nether"), ("Computer für das End", "End"))]
     + ["crazypc:ender_transmitter 2", "crazypc:creative_energy 4", "crazypc:security_block 2", "crazypc:network_cable_blue 16", "minecraft:grass_block 32", "minecraft:ender_pearl 16", "minecraft:blaze_rod 16", "crazypc:dimension_shard 16", "crazypc:wrench 1", "minecraft:obsidian 14", "minecraft:flint_and_steel 1"])
for a in range(4):
    for y in range(-1, 4):
        if a in (0, 3) or y in (-1, 3):
            put(x + 27 + a, Y + y, z, "minecraft:obsidian")
fill(x + 28, Y, z, x + 29, Y + 2, z, "nether_portal[axis=x] strict")
text(x + 29, Y + 4.4, z + .5, "Netherportal", .9)
for a, b, f in ((0, 0, "south"), (1, 0, "south"), (2, 0, "south"), (0, 1, "east"), (2, 1, "west"), (0, 2, "north"), (1, 2, "north"), (2, 2, "north")):
    put(x + 31 + a, Y, z + 1 + b, "minecraft:end_portal_frame", "[facing=%s,eye=true]" % f)
put(x + 32, Y, z + 2, "minecraft:end_portal")
text(x + 32.5, Y + 2.2, z + 2.5, "Endportal", .9)
text(x + 32.5, Y + 1.7, z + 2.5, "Drüben steht eine Gegenstation mit Rückweg", .6)
x, z = stand(3, True, "Strom", "yellow")
geraet(x + 2, z, "creative_energy", st="")
geraet(x + 6, z, "generator", hoch=2); fass(x + 8, z, "Kohle", ["minecraft:coal 64"])
geraet(x + 11, z, "power_cell", "", True, st="")
put(x + 15, Y - 1, z, "creative_energy")
for y in range(3):
    for a in (15, 16):
        put(x + a, Y + y, z, "power_cell")
text(x + 16, Y + 3.5, z + .5, "Große Powercell (2×3)", .9)
geraet(x + 20, z, "power_meter", OW)
for a in range(4):
    for b in range(4):
        put(x + 25 + a, Y, z + b, "solar_panel")
put(x + 6, Y, z + 4, "minecraft:magma_block"); put(x + 8, Y, z + 4, "minecraft:magma_block"); put(x + 7, Y - 1, z + 4, "minecraft:magma_block"); put(x + 7, Y, z + 3, "minecraft:magma_block")
geraet(x + 7, z + 4, "heat_generator", hoch=2); geraet(x + 12, z + 4, "void_generator", hoch=2)
kabel(x + 29, x + 30, z, 1 << 17); put(x + 31, Y, z, "power_cell"); text(x + 28, Y + 1.7, z + 1, "Solarfeld (4×4) lädt eine Powercell", .9)

# ---------------------------------------------------------------- 2: Wasser, Maschinen
x, z = stand(2, False, "Wasser und Kühlung", "blue")
geraet(x + 2, z, "tank", "Water:9000", st="")
for y in range(2):
    for a in range(3):
        for b in range(2):
            put(x + 7 + a, Y + y, z + b, "tank", "", "{Water:%d}" % (16000 if y == 0 else 8000))
text(x + 8.5, Y + 2.6, z + 1, "Großer Tank (3×2×2)", .9)
geraet(x + 14, z, "pump", "", True)
geraet(x + 19, z, "radiator", st="")
for a in range(3):            # höchstens 3; setblock verbindet nicht von selbst
    put(x + 23 + a, Y, z, "radiator", "[axis=x,prev=%s,next=%s]" % (str(a > 0).lower(), str(a < 2).lower()), strict=True)
text(x + 24.5, Y + 1.7, z + .5, "Langer Radiator (3 Blöcke)", .9)
kabel(x + 29, x + 32, z, 1 << 16); text(x + 31, Y + 1.4, z + .5, "Wasserleitung", .9)
x, z = stand(2, True, "Maschinen und Erze", "brown")
for i, (b, w) in enumerate((("crusher", ["crazypc:raw_tin 64"]), ("press", ["minecraft:copper_ingot 64"]), ("extractor", ["crazypc:rubber_log 64"]), ("assembler", ["crazypc:circuit_board_1 64", "crazypc:microchip 64", "crazypc:solder 64"]))):
    geraet(x + 2 + i * 4, z, b, "", True, hoch=1.75)
    for k, n in enumerate(w):
        o.append(f"item replace block {at(x + 2 + i * 4, Y, z)} container.{k} with {n}")
fass(x + 18, z, "Material", ["crazypc:" + (n if " " in n else n + " 16") for n in "resin_knife 1,rubber_resin,rubber,raw_tin,raw_silver,tin_ingot,silver_ingot,tin_nugget,silver_nugget,iron_dust,copper_dust,gold_dust,tin_dust,silver_dust,coal_dust,quartz_dust,silicon,silicon_wafer,plastic_granulate,plastic_sheet,iron_plate,copper_wire,solder,small_parts,microchip,circuit_board_1,circuit_board_2".split(",")])
for i, b in enumerate(("tin_ore", "deepslate_tin_ore", "silver_ore", "deepslate_silver_ore")):
    geraet(x + 22 + i * 3, z, b, st="", hoch=1.5 + i % 2 * .45)

# ---------------------------------------------------------------- 1: Teile, Leitungen
bloecke = {f[:-5] for f in os.listdir(A + "blockstates")}
teile = [f[:-5] for f in os.listdir(A + "items") if f[:-5] not in bloecke and nm(f[:-5])]
FEST = "creative cpu ram gpu sound_card fan heatsink water_block coolant hdd ssd nvme floppy usb interface server_blade tablet keycard dimension_shard printout manual wrench facade pipe_computer conduit network_cable power_cable water_pipe item_pipe redstone".split()
teile.sort(key=lambda i: (next((k for k, f in enumerate(FEST) if i.startswith(f)), 99), i))
x, z = stand(1, False, "Alle Teile (hinschauen zeigt den Namen)", "green")
je = 33
for i, t in enumerate(teile):
    a, y = x + 1 + i % je, Y + 4 - i // je
    o.append(f'summon item_frame {at(a, y, z - 1)} {{block_pos:[I;%P {a - X0} {y} {z - 1 - Z0}%],Pos:[%D {a - X0} {y} {z - 1 - Z0}%],{TAG},Facing:3b,Fixed:1b,Invulnerable:1b,Item:{{id:"crazypc:{t}",count:1,components:{{"minecraft:custom_name":{{translate:"{nm(t)}",italic:false}}}}}}}}')
assert len(teile) <= je * 5, len(teile)
x, z = stand(1, True, "Leitungen und Fassaden", "light_gray")
for i, (k, l) in enumerate(((1 << 14, "Netzwerk"), (1 << 16, "Wasser"), (1 << 17, "Strom"), (1 << 18, "Items"), (1 << 19, "Redstone"), (1 << 14 | 1 << 16 | 1 << 17 | 1 << 18, "Vier im Bündel"))):
    kabel(x + 2 + i * 5, x + 4 + i * 5, z, k)
    text(x + 3.5 + i * 5, Y + 1.3 + i % 2 * .35, z + .5, l, .9)
for i, (f, l) in enumerate(((None, "ohne Fassade"), ("stone_bricks", "Steinziegel"), ("oak_planks", "Eichenholz"), ("glass", "Glas"))):
    for d in range(4):
        put(x + 3 + i * 7 + d, Y, z + 3, "conduit", "", "{Types:%d%s}" % (1 << 14 | 1 << 16 | 1 << 17, ',Facade:{id:"minecraft:%s"}' % f if f else ""))
    text(x + 5 + i * 7, Y + 1.4, z + 3.5, l, .9)
fass(x + 32, z, "Leitungen", ["crazypc:" + n for n in ("wrench 1", "network_cable_blue 64", "power_cable 64", "water_pipe 64", "item_pipe 64", "redstone_conduit 64", "facade 64", "pipe_computer 4", "conduit_upgrade_1 8", "conduit_upgrade_2 8", "conduit_upgrade_3 8")])

# ---------------------------------------------------------------- 0: Holz
x, z = stand(0, False, "Gummibaumholz", "brown")
reihe(x, z, [(b, "", False, st) for b, st in (("rubber_log", ""), ("rubber_wood", ""), ("stripped_rubber_log", ""), ("stripped_rubber_wood", ""), ("rubber_planks", ""), ("rubber_stairs", S), ("rubber_slab", ""), ("rubber_fence", ""), ("rubber_fence_gate", S), ("rubber_trapdoor", S), ("rubber_pressure_plate", ""))], 3)
fill(x + 8, Y, z + 4, x + 14, Y + 2, z + 4, "crazypc:rubber_planks")
put(x + 11, Y, z + 4, "rubber_door", "[half=lower,facing=south]", strict=True); put(x + 11, Y + 1, z + 4, "rubber_door", "[half=upper,facing=south]", strict=True)
put(x + 12, Y + 1, z + 5, "rubber_button", "[face=wall,facing=south]")
put(x + 9, Y + 1, z + 5, "rubber_wall_sign", S, '{front_text:{messages:[{text:""},{translate:"block.crazypc.rubber_planks"},{text:""},{text:""}]}}'); put(x + 14, Y + 1, z + 5, "rubber_shelf", S)
put(x + 18, Y, z + 4, "rubber_sign", "[rotation=0]")
put(x + 21, Y + 2, z + 4, "rubber_planks"); put(x + 21, Y + 1, z + 4, "rubber_hanging_sign", "[rotation=0,attached=false]")
put(x + 25, Y + 1, z + 3, "rubber_planks"); put(x + 25, Y + 1, z + 4, "rubber_wall_hanging_sign", "[facing=east]")
for a, n in ((28, "rubber_boat"), (31, "rubber_chest_boat")):
    o.append(f"summon crazypc:{n} {at(x + a, Y, z + 4)} {{{TAG},Rotation:[200f,0f]}}")
x, z = stand(0, True, "Gummibäume", "green")
fill(x + 1, Y - 1, z - 1, x + 33, Y - 1, z + 4, "grass_block")
for a in (5, 15, 30):
    o.append(f"place feature crazypc:rubber_tree {at(x + a, Y, z + 3)}")
put(x + 21, Y, z + 1, "rubber_log"); put(x + 21, Y + 1, z + 1, "rubber_log", "[facing=south,resin=full]")
text(x + 21.5, Y + 2.7, z + 1.5, "Harz: Rechtsklick mit dem Zapfmesser", .9)
fass(x + 23, z + 1, "Zapfmesser", ["crazypc:resin_knife 1", "crazypc:rubber_sapling 16", "minecraft:bone_meal 64"])
put(x + 25, Y, z + 4, "rubber_sapling")

showcase_rechenzentrum.bauen(Y, S, put, fill, text, kabel, stand, pc_nbt)
showcase_kuehlung.bauen(Y, S, put, fill, text, kabel, stand, fass)
showcase_dimensionen.bauen(tr, pc_nbt, RES + "data/crazypc/")

# ---------------------------------------------------------------- Disketten zum Mitnehmen
disketten = []
for n, l in ((("flatter", "Flattervogel"), ("viergewinnt", "Vier gewinnt"), ("wuerfel", "Würfel"), ("apfel", "Apfelmännchen"), ("chatbot", "Chat-Roboter"), ("geheim", "Geheimschrift"), ("wetter", "Wetterstation"), ("strom", "Stromanzeige"), ("druck", "Bilderdrucker"), ("lager", "Spieler-Lager"), ("bahn", "Leitstelle"), ("klavier", "Klavier"), ("touch", "Touch-Monitor"), ("ender", "Endersender"), ("rechenzentrum", "Leitstand"), ("arbeiter", "Serverprogramm"), ("vergleich", "Kühlvergleich"))):
    disketten.append('crazypc:floppy_disk[custom_name={translate:"%s"},crazypc:drive_id=%%DISK:%s%%] 1' % (tr(l), n))
fass(329, 390, "Alle Programme auf Diskette", disketten)
geraet(331, 390, "disk_drive", label="Laufwerk", hoch=2)
alt = [f"{RES}assets/crazypc/lang/{l}.json" for l in ("de_de", "en_us")]
for i, p in enumerate(alt):
    d = {k: v for k, v in json.load(open(p, encoding="utf-8")).items() if not k.startswith("showcase.crazypc.")}
    d.update({k: v[i] for k, v in schilder.items()})
    with open(p, "w", encoding="utf-8") as f:
        json.dump(d, f, ensure_ascii=False, indent=2)
        f.write("\n")
with open(RES + "data/crazypc/showcase.txt", "w", encoding="utf-8") as f:
    f.write("\n".join(o) + "\n")
gezeigt = {b[8:].split("[")[0] for b in soll.values() if b.startswith("crazypc:")}
xs, zs = [k[0] - X0 for k in soll], [k[2] - Z0 for k in soll]
print(len(o), "Befehle,", len(teile), "Teile, nicht gezeigt:", sorted(bloecke - gezeigt), "| x", min(xs), max(xs), "z", min(zs), max(zs), "y", max(k[1] for k in soll))
unbenutzt = set(EN) - {v[0] for v in schilder.values()}
assert not unbenutzt, unbenutzt
