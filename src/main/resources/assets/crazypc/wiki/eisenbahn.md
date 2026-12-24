# Eisenbahn
Weichen, Gleismelder und Signale für ganz normale Schienen und Loren. Stellen kannst du sie von Hand, mit Redstone oder am Computer.

@items crazypc:rail_switch crazypc:rail_sensor crazypc:rail_signal

## Anschließen
Jedes Gerät steht neben dem Computer oder hängt am [Netzwerkkabel](leitungen). Ohne Computer funktionieren sie auch.

## Weiche
Beim Hinlegen schaust du in Fahrtrichtung. Von dort geht es geradeaus oder auf den Abzweig. Liegt links schon eine Schiene und rechts keine, zeigt der Abzweig nach links.
- **Rechtsklick:** umstellen
- **Schleichen + Rechtsklick:** Abzweig auf die andere Seite
- **Redstone an:** Abzweig, **aus:** geradeaus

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

## Signal
Stelle es direkt neben eine Schiene, die Lampen zeigen zur ankommenden Lore. Liegen links und rechts Gleise, gilt es für das Gleis links davon.
- **Rot** hält Loren auf der Schiene neben dem Signal fest. **Grün** lässt sie mit ihrem alten Tempo weiterfahren.
- **Rechtsklick** wechselt zwischen automatisch, immer rot und immer grün.
- **Redstone** schaltet es auf Rot.

Automatisch ist es nur grün, wenn bis zum nächsten Signal in gleicher Richtung keine Lore steht. So fährt nie eine Lore auf die andere auf. Loren in Gegenrichtung hält es nicht an.

| Funktion | Wirkung |
|---|---|
| `setMode(modus)`, `getMode()` | `"auto"`, `"red"` oder `"green"` |
| `isGreen()` | ist es grün? |
| `isOccupied()`, `isWaiting()` | Lore im Abschnitt, Lore wartet davor |
| `getLength()` | Länge des Abschnitts in Schienen, höchstens 512 |

> Hinweis: Der Abschnitt endet dort, wo die Welt nicht geladen ist. Ein [Chunk-Anker](chunk_anker) hält lange Strecken wach.
