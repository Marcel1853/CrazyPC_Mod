# Eisenbahn
Weichen, Gleismelder, Halteschienen und Signale für ganz normale Schienen und Loren. Alles steuert dein Programm am Computer. Für Lok und Fahrplan siehe [Elektrische Züge](zuege).

@items crazypc:rail_switch crazypc:rail_sensor crazypc:rail_stop crazypc:rail_signal

## Anschließen
Jedes Gerät steht neben dem Computer oder hängt am [Netzwerkkabel](leitungen). Ohne Programm rollen die Loren einfach durch.

## Weiche
Beim Hinlegen schaust du in Fahrtrichtung. Von dort geht es geradeaus oder auf den Abzweig. Liegt links schon eine Schiene und rechts keine, zeigt der Abzweig nach links.
- **Rechtsklick:** Stellung anzeigen
- **Schleichen + Rechtsklick:** Abzweig auf die andere Seite

Die Leuchte am Motor ist grün für geradeaus und violett für den Abzweig. Loren von hinten fahren immer durch, egal wie die Weiche steht. Solange eine Lore darauf ist, bleibt die Weiche verriegelt und stellt sich erst danach um.

| Funktion | Wirkung |
|---|---|
| `setBranch(ja)` | `true` = Abzweig, `false` = geradeaus |
| `toggle()` | umstellen |
| `isBranch()`, `isOccupied()` | Stellung, steht eine Lore darauf |

## Gleismelder
Eine Schiene, die Loren erkennt und zählt. Rechtsklick zeigt den Zähler. Gib deinen Loren am Amboss einen Namen, dann erkennt das Programm sie wieder.

| Funktion | Wirkung |
|---|---|
| `getCarts()` | Liste mit `id`, `name`, `kind`, `direction`, `speed`, dazu `player` und `items` |
| `isOccupied()` | steht eine Lore darauf? |
| `getCount()`, `resetCount()` | Zähler lesen, auf 0 setzen |

Dieses Programm schickt jede Lore namens „Kohle“ auf den Abzweig:
```lua
local weiche = peripheral.find("rail_switch")
while true do
  local _, id, name = os.pullEvent("rail_cart")
  weiche.setBranch(name == "Kohle")
end
```
Lege den Gleismelder ein paar Schienen vor die Weiche, damit sie rechtzeitig umstellt.

## Halteschiene
Eine Schiene, die Loren anhält und wieder losschickt. Sie bremst genau in der Mitte. Der Balken ist rot, wenn sie anhält, und grün, wenn sie Loren durchlässt. Sie liegt immer eben, nicht am Hang.

| Funktion | Wirkung |
|---|---|
| `stop()` | ab jetzt jede Lore anhalten |
| `open()` | Loren durchlassen, die wartende fährt weiter |
| `send(richtung)` | nur die wartende Lore losschicken, die nächste hält wieder; `"north"`, `"east"`, `"south"` oder `"west"`, ohne Richtung wie vorher weiter |
| `isStopping()`, `isWaiting()` | hält sie an, wartet eine Lore |
| `getCart()` | die wartende Lore, gleiche Werte wie bei `getCarts()` |

Ein Bahnhof mit fünf Sekunden Aufenthalt:
```lua
local halt = peripheral.find("rail_stop")
halt.stop()
while true do
  os.pullEvent("rail_stopped")
  sleep(5)
  halt.send()
end
```

## Signal
Eine Lampe neben dem Gleis, die dein Programm auf Rot oder Grün stellt. Sie hält keine Lore an, das macht die Halteschiene. Die Lampen zeigen zur ankommenden Lore. Liegen links und rechts Gleise, gilt das Signal für das Gleis links davon.

| Funktion | Wirkung |
|---|---|
| `setGreen(ja)`, `isGreen()` | `true` = grün, `false` = rot |
| `isOccupied()` | ist eine Lore im Abschnitt bis zum nächsten Signal in gleicher Richtung? |
| `getLength()` | Länge des Abschnitts in Schienen, höchstens 512 |

So wartet eine Lore, bis die Strecke vor ihr frei ist:
```lua
local halt = peripheral.find("rail_stop")
local signal = peripheral.find("rail_signal")
halt.stop()
while true do
  local frei = not signal.isOccupied()
  signal.setGreen(frei)
  if frei then halt.send() end
  sleep(0.5)
end
```
Stelle dafür das Signal neben die Halteschiene.

> Hinweis: Der Abschnitt endet dort, wo die Welt nicht geladen ist. Ein [Chunk-Anker](chunk_anker) hält lange Strecken wach.
