# Kraftwerke der Mod Powah
Ist die Mod **Powah** installiert, überwacht dein Computer ihren Reaktor, Öfen, Thermogeneratoren und Solarpanels.

## Verbinden
Stell den Computer direkt daneben oder führe ein Netzwerkkabel zu einem [Adapter](peripherie) am Kraftwerk. Beim Reaktor geht jeder Block, sobald er fertig gebaut ist.

| Gerät | Name in Lua |
|---|---|
| Reaktor | `powah_reactor` |
| Furnator, Magmator | `powah_furnator`, `powah_magmator` |
| Thermogenerator | `powah_thermo_generator` |
| Solarpanel | `powah_solar_generator` |
| irgendeins davon | `power_plant` |

## Befehle
| Funktion | Ergebnis |
|---|---|
| `getStatus()` | alle Werte auf einmal |
| `isRunning()`, `getGeneration()` | läuft es, und wie viel FE/t? |
| `getTemperature()`, `getFuel()` | Temperatur des Reaktors, Brennstoff in Prozent |
| `setActive(an)` | ein- oder ausschalten |
| `setAutoMode(an)` | Reaktor stoppt von selbst, wenn sein Speicher voll ist |

## Beispiel: Reaktor im Blick
```lua
local r = peripheral.find("powah_reactor")
while true do
  local s = r.getStatus()
  print((s.generation or 0) .. " FE/t, " .. (s.temperature or 0) .. " Grad")
  if (s.fuel or 0) < 10 then print("Brennstoff geht aus!") end
  sleep(5)
end
```

> Hinweis: Welche Werte `getStatus()` enthält, hängt vom Gerät ab. Fehlt einer, ist er `nil`. Ohne die Mod Powah gibt es diese Geräte nicht.
