# Eisenbahn
Weichen, Gleismelder, Halteschienen, Signale und Bahnübergänge für ganz normale Schienen und Loren. Alles steuert dein Programm am Computer. Für Lok und Fahrplan siehe [Elektrische Züge](zuege).

@items crazypc:rail_switch crazypc:rail_sensor crazypc:rail_stop crazypc:rail_signal crazypc:rail_crossing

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

## Bahnübergang
Eine Schranke für Straßen, die das Gleis kreuzen. Von der Straße aus gesehen geht der Balken nach links über die Fahrbahn. Für beide Seiten stellst du zwei Schranken auf, jede mit den Lampen zur Straße.

Sie schließt bei einem **Redstone-Signal** oder wenn ein **Programm** es sagt, und öffnet erst, wenn beides aus ist. Erst blinkt und läutet sie, dann senkt sich der Balken. Unten hält er Spieler und Tiere auf. Strom braucht sie nicht. Rechtsklick stellt die Länge des Balkens (1 bis 6 Blöcke) und die Glocke ein.

- **Ohne Computer:** Minecrafts Sensorschiene gibt ein Signal, solange ein Zug darauf steht. Lege mehrere hintereinander, von ein Stück vor bis hinter den Übergang, und führe ihr Signal mit Redstone zur Schranke. Mit Hebel oder Knopf wird sie zur Schranke für Hof und Parkplatz.
- **Mit Computer:** Der Gleismelder gibt kein Redstone-Signal ab, aber dein Programm kann auf ihn hören.

| Funktion | Wirkung |
|---|---|
| `close()`, `open()` | schließen, öffnen; `open()` liefert `false`, wenn ein Redstone-Signal sie zuhält |
| `isClosed()`, `isDown()` | geschlossen oder schließt gerade, Balken ganz unten |
| `getLength()`, `setLength(blöcke)` | Länge des Balkens, 1 bis 6 |
| `setBell(ja)` | Glocke an oder aus |

Lege einen Gleismelder vor und einen hinter den Übergang. Das Programm zählt mit: Solange an beiden nicht gleich viele Wagen vorbei sind, ist noch etwas dazwischen. Das klappt in beide Richtungen und auch mit Waggons.
```lua
local schranke = peripheral.find("rail_crossing")
local a, b = peripheral.find("rail_sensor")
a.resetCount()
b.resetCount()
while true do
  os.pullEvent("rail_cart")
  if a.getCount() ~= b.getCount() then
    schranke.close()
  else
    schranke.open()
  end
end
```

> Hinweis: Der Balken sperrt nur dort, wo Luft ist. Über Schienen und anderen Blöcken geht er einfach hinweg.
