# Hologramme
Zeig Formen, Texte und kleine Blöcke frei in der Luft. Was zu sehen ist, bestimmst du mit einem Programm.

@items crazypc:holo_table crazypc:holo_projector

## Zwei Geräte
| | Hologramm-Tisch | Hologramm-Beamer |
|---|---|---|
| Größe | 0,5 bis 1 Block | 1 bis 16 Blöcke |
| Abstand zum Gerät | fest | 0 bis 12 Blöcke |
| Platz | Boden | Boden, Wand oder Decke |
| Strom vom Computer | 2 FE/t | 3 FE/t und 1 FE/t je Block Größe |

## Grafikkarte
Ohne [Grafikkarte](gpu) im Computer bleibt das Hologramm dunkel. Jede Karte schafft eine bestimmte Zahl an Teilen, zusammen für alle Hologramme an diesem Computer:

| Karte | Teile |
|---|---|
| Stufe 1 | 100 |
| Stufe 2 | 250 |
| Stufe 3 | 500 |

- Jeder Würfel, jede Kugel, jede Linie, jeder Text und jeder Block ist **ein Teil**.
- Jedes Gerät zählt mindestens 10 Teile, auch wenn es fast leer ist.
- Über **Größe 8** zählt jedes Teil **doppelt**.

Reicht es nicht, steck eine zweite Karte in den [Erweiterungsblock](erweiterung): Beide zählen zusammen. Im Fenster des Geräts siehst du, wie viel schon belegt ist.

## Anschließen
1. Stell das Gerät direkt neben den Computer oder verbinde es mit einer [Netzwerkleitung](leitungen).
2. Läuft der Computer, dreht sich ein Würfel: Alles ist bereit.
3. Starte ein Programm, das etwas zeichnet.

Rechtsklick öffnet das Fenster: an und aus, Größe, Abstand, Drehung und Leeren. Geht der Computer aus, verschwindet das Hologramm.

## Boden, Wand und Decke
Der Beamer strahlt von der Fläche weg, an die du ihn setzt: vom Boden nach oben, von der Decke nach unten, von der Wand nach vorn. Schrift und Formen stehen dabei immer richtig herum, deine Programme laufen überall gleich.
- An der **Decke** brauchst du darunter so viel Platz, wie das Hologramm groß ist.
- An der **Wand** schwebt es auf der Höhe des Beamers, häng ihn also hoch genug.

## Das erste Hologramm
```lua
local h = peripheral.find("hologram")
h.clear()
h.box(0, 3, 0, 6, 6, 6, colors.orange, true)
h.ball(0, 9, 0, 3, colors.cyan)
h.text(0, 14, 0, "Hallo!", colors.white)
h.setSpin(30)
```

## Der Raum
Gezeichnet wird in **16 × 16 × 16 Feldern**, egal wie groß das Hologramm eingestellt ist.
- `x` und `z` gehen von **-8 bis 8**, die Mitte ist 0.
- `y` geht von **0** (unten) bis **16** (oben).
- Von der **Vorderseite** des Geräts aus gesehen ist `x = 8` rechts und `z = 8` vorn.
- Angegeben ist immer die **Mitte** einer Form.

Was weiter draußen liegt, rutscht an den Rand.

## Zeichnen
| Funktion | Wirkung |
|---|---|
| `box(x, y, z, breite, höhe, tiefe[, farbe, gefüllt])` | Quader, ohne `gefüllt` nur die Kanten |
| `ball(x, y, z, radius[, farbe, gefüllt])` | Kugel, höchstens 32 |
| `line(x1, y1, z1, x2, y2, z2[, farbe])` | Linie |
| `text(x, y, z, text[, farbe, größe])` | Schrift, höchstens 64 Zeichen; schaut immer zum Betrachter |
| `block(x, y, z, name[, größe])` | kleiner Block, z. B. `"minecraft:stone"` |

Jede Funktion liefert eine **Nummer**, damit änderst du das Teil später. Farben kommen aus `colors` oder frei als `0xRRGGBB`. Mehr als 256 Teile passen nicht hinein.

## Ändern
| Funktion | Wirkung |
|---|---|
| `move(nummer, x, y, z)` | verschieben |
| `setColor(nummer, farbe)`, `setText(nummer, text)` | umfärben, Schrift ändern |
| `remove(nummer)`, `clear()` | eins entfernen, alles entfernen |
| `hold()`, `show()` | Änderungen sammeln und auf einmal zeigen, dann flackert nichts |
| `getCount()` | Zahl der Teile und die Höchstzahl je Gerät |
| `getLoad()` | was die Grafikkarten gerade zeichnen und was sie schaffen |

## Einstellen
| Funktion | Wirkung |
|---|---|
| `setSize(blöcke)`, `getSize()` | Größe; `getSize` nennt auch die Höchstgröße |
| `setHeight(blöcke)`, `getHeight()` | Abstand zum Gerät, nur beim Beamer |
| `setSpin(grad)`, `getSpin()` | Drehung in Grad je Sekunde, 0 = steht still |
| `setOn(an)`, `isOn()` | ein- und ausschalten |

## Bewegen
```lua
local h = peripheral.find("hologram")
h.clear()
local mond = h.ball(6, 8, 0, 1, colors.white, true)
h.ball(0, 8, 0, 3, colors.blue, true)
while true do
  local t = os.clock()
  h.move(mond, math.cos(t) * 6, 8, math.sin(t) * 6)
  sleep(0.05)
end
```

Im [Blueprint-Editor](blueprint) gibt es dafür Bausteine, die mit „Hologramm“ beginnen.

## Fertige Beispiele
Uhr, Sonnensystem und Messwerte liegen [auf GitHub](https://github.com/Marcel1853/CrazyPC_Mod/tree/master/examples/hologram). Im Terminal holst du sie so:
```shell
import Marcel1853/CrazyPC_Mod/examples/hologram/sonne.lua
sonne
```
Oder in der App **Dateien** mit dem Knopf **Importieren** und derselben Adresse, siehe [Befehle](programme).
