# broadcast – Daten und Bilder über Funk
Schickt Texte, Tabellen und sogar bewegte Bilder auf einer Frequenz von 1 bis 99. Jeder in Reichweite kann mithören. Dafür braucht der Computer ein [Funkgerät](funk).

## Senden und empfangen
```lua
broadcast.send(42, "Hallo Welt!")
```
Am anderen Computer:
```lua
local daten, signal = broadcast.receive(42)
print(daten, signal)
```

| Funktion | Bedeutung |
|---|---|
| `send(frequenz, daten)` | sendet; liefert `true` oder `false` und den Grund |
| `receive([frequenz][, sekunden])` | wartet auf eine Sendung; liefert Daten, Signal (0–1), Absender und Frequenz, nach Ablauf `nil` |
| `open(frequenz)` / `close([frequenz])` | abhören ein / aus (höchstens 8 gleichzeitig) |
| `isOpen(frequenz)` | wird sie abgehört? |
| `getBandwidth()` | Bytes pro Sekunde deines Funkgeräts |
| `getSize(daten)` | so viele Bytes braucht diese Sendung |

Jede Sendung löst das [Ereignis](ereignisse) `broadcast_message` aus: Frequenz, Daten, Signal, Absender.

## Bandbreite
Je besser das Funkgerät, desto mehr geht durch. Ist die Leitung noch belegt, wartet `send` von selbst. Eine Sendung darf höchstens 16 384 Bytes groß sein.

| Gerät | Bytes pro Sekunde |
|---|---|
| Funkmodul | 4 096 |
| Funkantenne | 16 384 |
| Sendemast | 32 768 |
| Ender-Sender | 65 536 |

## Rauschen
Bis zur **halben Reichweite** kommt alles sauber an. Danach wird das Signal schwächer: Zeichen werden vertauscht, und manche Sendungen fehlen ganz. Zahlen kommen heil an, wenn die Sendung ankommt. Ein Relais dazwischen frischt das Signal auf.

> Tipp: Etwas Wichtiges? Schick es mehrmals oder nimm [enet](enet), dort rauscht nichts.

## Bilder
Ein Bild ist eine Tabelle aus Zeilen, wie bei `gpu.drawImage`. Jedes Zeichen kostet ein Byte:
```lua
broadcast.send(42, {"0ff0", "f00f", "0ff0"})
```
```lua
local bild = broadcast.receive(42)
gpu.drawImage(1, 1, bild, 8)   -- 8-fach vergrößert
```
Schickst du viele Bilder hintereinander, wird ein Film daraus. Das Programm `tv` macht genau das:
```shell
tv senden 42
tv 42
```
Mit `tv 42 right` läuft das Bild auf einem [Monitor](monitor). Eigene Filme sind Textdateien: Bildzeilen, dann eine Leerzeile, dann das nächste Bild. Kopiere `/rom/programs/tv.lua` und bau es um.

> [Musik](music) und Bilder dürfen dieselbe Frequenz benutzen – so wird ein Fernsehsender daraus.
