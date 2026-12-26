# Lua in 5 Minuten
Lua ist eine kleine, freundliche Programmiersprache. Die wichtigsten Bausteine passen auf eine Seite.

## Werte merken
```lua
local name = "Alex"
local leben = 20
print(name .. " hat " .. leben .. " Herzen")
```
`local` legt eine Variable an, `..` hängt Texte zusammen.

## Entscheiden und wiederholen
```lua
for i = 1, 5 do
  if i % 2 == 0 then
    print(i .. " ist gerade")
  else
    print(i .. " ist ungerade")
  end
end
```

## Funktionen und Tabellen
```lua
local function verdoppeln(x)
  return x * 2
end

local kisten = {"Eisen", "Gold", "Diamant"}
for _, inhalt in ipairs(kisten) do
  print(inhalt .. ": " .. verdoppeln(#inhalt))
end
```

## Warten und Eingaben
- `sleep(1)` wartet eine Sekunde.
- `read()` liest eine Zeile von der Tastatur. Mit `read(nil, verlauf, vorschlaege)` gibt es Verlauf und Tab-Vorschläge.
- `os.date("%d.%m.%Y %H:%M")` liefert das echte Datum, `os.time()` die Uhrzeit in Minecraft.
- `os.pullEvent()` wartet auf ein [Ereignis](ereignisse) – etwa einen Tastendruck.

> Tipp: Im Terminal startet `lua` eine Konsole, in der du einzelne Zeilen sofort ausprobieren kannst.

Mehr zur Sprache findest du unter [Die Sprache Lua](sprache) und [Lua-Funktionen](funktionen).

Weiter geht es mit [term](term), [fs](fs), [Peripherie](peripherie) und [Redstone](redstone).
