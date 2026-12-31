# Maschinen der Mod Create
Ist die Mod **Create** installiert, liest dein Computer ihre Maschinen aus und steuert sie. Ohne Create fehlen nur diese Befehle.

## Verbinden
Stell den Computer direkt neben die Maschine oder führe ein Netzwerkkabel zu einem **Adapter**, dessen Messkopf zur Maschine zeigt. Das Netzwerkkabel allein liest keine Maschine. `getStatus()` gibt es bei jeder Maschine, es liefert alle Werte auf einmal.

```lua
local m = peripheral.find("create_kinetic")
for name, wert in pairs(m.getStatus()) do print(name, wert) end
```

## Drehkraft
| Name in Lua | Maschinen | Befehle |
|---|---|---|
| `create_kinetic` | alles, was sich dreht | `getSpeed()`, `isOverstressed()`, `getStress()`, `getStressCapacity()` |
| `create_motor` | Rotationsgeschwindigkeitsregler, Kreativer Motor | `setSpeed(zahl)`, `getTargetSpeed()` |
| `create_gearshift` | Sequenzielle Gangschaltung | `rotate(grad, tempo)`, `move(blöcke, tempo)`, `isBusy()` |
| `create_contraption` | Mechanisches Lager, Kolben, Flaschenzug | `assemble()`, `disassemble()`, `isAssembled()` |
| `create_elevator` | Aufzugskontakt | `callElevator()` ruft den Aufzug auf diese Etage |

Tempo ist 1 oder 2, negative Zahlen drehen rückwärts.

## Einstellen
| Name in Lua | Maschinen | Befehle |
|---|---|---|
| `create_filter` | Schleuse, Säge, Einsatzgerät … | `getFilter(seite)`, `setFilter(item, anzahl, seite)` |
| `create_setting` | alles mit Einstellfeld | `getValue()`, `setValue(wert)`, `getOptions()` |
| `create_threshold` | Schwellwert-Schalter | `setRange(aus, an, umgekehrt)` |
| `create_lever` | Analoger Hebel | `setSignal(0 bis 15)` |

`setFilter()` ohne Gegenstand leert den Filter. Filterkarten fasst der Computer nicht an. `setValue` nimmt eine Zahl oder einen Namen aus `getOptions()`.

## Anzeigen
| Name in Lua | Block | Befehle |
|---|---|---|
| `create_nixie` | Nixie-Röhre | `setText(text)` für die ganze Reihe |
| `create_board` | Anzeigetafel | `setText(zeile, text, farbe)`, `clear()`, `getSize()` |

Die Anzeigetafel blättert nur um, wenn sie Drehkraft mit mittlerem Tempo bekommt (ab 30 U/min).

## Züge
| Name in Lua | Block | Befehle |
|---|---|---|
| `create_station` | Bahnhof | `sendTrain(ziel)`, `setSchedule(halte, wiederholen)`, `assembleTrain()`, `disassembleTrain()`, `isTrainPresent()`, `getTrainName()`, `getStationName()`, `setStationName(name)` |
| `create_signal` | Zugsignal | `getSignal()`, `setRed(an)` |
| `create_observer` | Zugbeobachter | `isTrainPassing()`, `getTrainName()` |

```lua
local b = peripheral.find("create_station")
b.setSchedule({ {station = "Mine", wait = 20}, "Lager" }, true)
```
Der Zug muss im Bahnhof stehen und braucht einen Lokführer. Einen Fahrplan, den ein Spieler eingelegt hat, überschreibt der Computer nicht.

## Lager und Pakete
| Name in Lua | Block | Befehle |
|---|---|---|
| `create_stock` | Lagerticker | `getStock(item)`, `request(item, anzahl, adresse)` |
| `create_packager` | Verpacker | `getStock(item)`, `makePackage(adresse)` |

`getStock()` ohne Gegenstand gibt eine Liste mit `name` und `count` zurück.

## Kessel und Lohenbrenner
`create_boiler` und `create_burner` zeigen in `getStatus()` Stufe, Wärme, Wasser und Zahl der Dampfmaschinen, dazu Flamme und Restbrenndauer in Sekunden.

> Hinweis: Im [Blueprint-Editor](blueprint) heißen die passenden Punkte „Create: …“. Diese Seite gilt nur für Minecraft 1.21.1.
