# Sensor-Station
Wetter, Tageszeit, Spieler, Tiere und Erze: Die Station sagt deinem Computer, was um sie herum los ist.

@items crazypc:sensor_station

Rechtsklick öffnet das Fenster: Es zeigt die Messwerte, dort stellst du auch den Umkreis für Spieler ein.

## Wetter und Umgebung
| Funktion | Ergebnis |
|---|---|
| `getWeather()` | `"clear"`, `"rain"` oder `"thunder"` |
| `getTime()`, `isDay()` | Tageszeit von 0 bis 23999, ist es hell? |
| `getMoon()` | Mondphase als Name und Nummer |
| `getBiome()`, `getDimension()` | Biom und Welt |
| `getLight()` | Licht von Lampen und vom Himmel |

## Wer ist da?
- `getPlayers([umkreis])` liefert `{name, x, y, z, distance}` je Spieler, gezählt ab der Station.
- `getEntities([umkreis][, art])` liefert Tiere, Monster und Items. Die Art ist `"animal"`, `"monster"`, `"item"` oder ein Name wie `"minecraft:cow"`.
- `setWatchRange(umkreis)` stellt ein, ab wann die Ereignisse `player_enter` und `player_leave` kommen. Am Anfang sind es 16 Blöcke.

```lua
while true do
  local ereignis, spieler = os.pullEvent()
  if ereignis == "player_enter" then print(spieler .. " ist da") end
  if ereignis == "player_leave" then print(spieler .. " ist weg") end
end
```

> Hinweis: Die Station sieht höchstens 64 Blöcke weit. Unsichtbare Spieler und Zuschauer bemerkt sie nicht.

## Blöcke suchen
```lua
local s = peripheral.find("sensor_station")
local erze, anzahl = s.scan(8, "#c:ores")
print(anzahl .. " Erze gefunden")
if erze[1] then print(erze[1].name, erze[1].x, erze[1].y, erze[1].z) end
```
Der Umkreis geht bis **10 Blöcke**, die nächsten Treffer stehen vorn. Danach braucht die Station 3 Sekunden Pause und verbraucht so lange mehr Strom: 10 FE/t für jeden Block Umkreis. Statt `#c:ores` geht auch ein einzelner Block wie `"minecraft:diamond_ore"`.
