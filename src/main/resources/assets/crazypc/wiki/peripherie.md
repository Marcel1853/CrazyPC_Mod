# Peripherie
Alles, was du neben den Computer stellst und er ansteuern kann, heißt Peripherie: [Monitore](monitor), [Laufwerke](laufwerk) und [Lautsprecher](lautsprecher). Geräte weiter weg schließt du über das [Netzwerk](netzwerk) an – sie heißen dann zum Beispiel `monitor_0` statt `top`.

## Wer hängt wo?
```lua
for _, seite in ipairs(peripheral.getNames()) do
  print(seite .. ": " .. peripheral.getType(seite))
end
```

## Ein Gerät benutzen
```lua
local mon = peripheral.wrap("top")
mon.write("Hallo von oben!")

local box = peripheral.find("speaker")
box.playNote("bell")
```

## Die Funktionen
| Funktion | Wirkung |
|---|---|
| `getNames()` | alle belegten Seiten und Geräte im Netzwerk |
| `getType(seite)` | z. B. `"monitor"`, `"drive"`, `"speaker"` |
| `wrap(seite)` | Tabelle mit den Funktionen des Geräts |
| `find(typ)` | das erste Gerät dieses Typs |
| `getMethods(seite)` | welche Funktionen das Gerät hat |
| `call(seite, name, …)` | eine Funktion direkt aufrufen |
