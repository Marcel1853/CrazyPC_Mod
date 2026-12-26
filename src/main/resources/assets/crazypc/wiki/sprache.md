# Die Sprache Lua
Das große Nachschlagewerk zur Sprache. Für den schnellen Einstieg gibt es [Lua in 5 Minuten](lua), eine Liste aller Funktionen unter [Lua-Funktionen](funktionen).

CrazyPC versteht **Lua 5.2** und dazu einiges aus neueren Versionen. Ganz ausführlich, aber auf Englisch, ist das offizielle [Lua-Handbuch](https://www.lua.org/manual/5.2/). Ein gutes Lernbuch zum Mitlesen ist [Programming in Lua](https://www.lua.org/pil/contents.html).

## Arten von Werten
| Art | Beispiel | Bedeutung |
|---|---|---|
| `nil` | `nil` | nichts, kein Wert |
| `boolean` | `true`, `false` | ja oder nein |
| `number` | `42`, `3.14`, `0xFF`, `1e6` | jede Zahl, mit oder ohne Komma |
| `string` | `"Text"`, `'Text'` | Text |
| `table` | `{1, 2, 3}` | Liste oder Sammlung |
| `function` | `print` | Funktion |
| `thread` | | Koroutine |

`type(wert)` nennt die Art. In Bedingungen zählen nur `nil` und `false` als falsch. **Auch `0` und `""` gelten als wahr.**

## Variablen
```lua
local punkte = 10          -- gilt nur in diesem Block
local x, y = 3, 4          -- mehrere auf einmal
x, y = y, x                -- tauschen
rekord = 99                -- ohne local: überall sichtbar
local MAX <const> = 5      -- const zeigt: soll sich nicht ändern
print(x, y, rekord)
```
Nimm fast immer `local`. Das ist schneller, und Programme kommen sich nicht in die Quere.

## Kommentare und lange Texte
```lua
-- bis zum Ende der Zeile
--[[ über
     mehrere Zeilen ]]
local brief = [[
Erste Zeile
Zweite Zeile]]
print(brief)
print("Neue\nZeile, \"Anführungszeichen\"")
```

## Rechnen und vergleichen
| Zeichen | Bedeutung | Beispiel |
|---|---|---|
| `+` `-` `*` `/` | Grundrechenarten | `7 / 2` ist `3.5` |
| `//` | teilen und abrunden | `7 // 2` ist `3` |
| `%` | Rest | `7 % 3` ist `1` |
| `^` | hoch | `2 ^ 10` ist `1024` |
| `==` `~=` | gleich, ungleich | `1 ~= 2` ist `true` |
| `<` `<=` `>` `>=` | kleiner, größer | `"a" < "b"` ist `true` |
| `..` | Texte verbinden | `"a" .. 1` ist `"a1"` |
| `#` | Länge | `#"Hallo"` ist `5` |
| `and` `or` `not` | und, oder, nicht | `not true` ist `false` |
| `&` `~` `<<` `>>` | Bits: und, entweder oder, schieben | `1 << 4` ist `16` |

Das Zeichen für „Bits oder“ ist der senkrechte Strich, genau wie bei `bit32.bor`. Klammern helfen, wenn die Reihenfolge unklar ist.

Mit `and` und `or` gibst du kurz einen Ersatzwert an:
```lua
local name = nil
print(name or "Unbekannt")
local leben = 3
print(leben > 5 and "fit" or "verletzt")
```

## Entscheiden
```lua
local grad = 72
if grad > 90 then
  print("zu heiß")
elseif grad > 60 then
  print("warm")
else
  print("kühl")
end
```

## Schleifen
```lua
for i = 1, 3 do print(i) end            -- 1, 2, 3
for i = 10, 0, -5 do print(i) end       -- 10, 5, 0

local n = 3
while n > 0 do n = n - 1 end            -- solange es stimmt

repeat n = n + 1 until n == 5           -- bis es stimmt, mindestens einmal

for i = 1, 100 do
  if i == 4 then break end              -- Schleife verlassen
end
```

> Achtung: Eine Endlosschleife braucht eine Pause, zum Beispiel `sleep(0.05)` oder `os.pullEvent()`. Sonst rechnet der Computer ununterbrochen, braucht viel Strom und wird heiß.

## Funktionen
```lua
local function flaeche(breite, hoehe)
  hoehe = hoehe or breite               -- Ersatzwert, wenn nichts kommt
  return breite * hoehe, breite + hoehe -- mehrere Ergebnisse
end
print(flaeche(3, 4))
print((flaeche(5)))                     -- Klammern: nur das erste

local function summe(...)               -- beliebig viele Werte
  local s = 0
  for _, zahl in ipairs({...}) do s = s + zahl end
  return s, select("#", ...)            -- Summe und Anzahl
end
print(summe(1, 2, 3))
```
Funktionen sind normale Werte. Du kannst sie speichern und weitergeben, und sie merken sich die Variablen um sie herum:
```lua
local function zaehler()
  local stand = 0
  return function()
    stand = stand + 1
    return stand
  end
end
local klick = zaehler()
klick()
print(klick())
```

## Tabellen
Tabellen sind Listen und Sammlungen zugleich. **Listen beginnen bei 1.**
```lua
local liste = {"Eisen", "Gold"}
table.insert(liste, "Diamant")
print(liste[1], #liste)

local spieler = {name = "Alex", leben = 20}
spieler.leben = 18                      -- dasselbe wie spieler["leben"]
spieler.level = nil                     -- nil löscht einen Eintrag

for nummer, wert in ipairs(liste) do print(nummer, wert) end
for schluessel, wert in pairs(spieler) do print(schluessel, wert) end

table.sort(liste)
print(table.concat(liste, ", "))
table.sort(liste, function(a, b) return #a > #b end)   -- längste zuerst
print(liste[1])
```
`ipairs` geht Listen der Reihe nach durch und hört bei der ersten Lücke auf. `pairs` nimmt alles, aber **ohne feste Reihenfolge**. Eine Tabelle wird nie von selbst kopiert: Nach `b = a` zeigen beide auf dieselbe.

## Texte
```lua
local s = "CrazyPC"
print(#s, s:upper(), s:sub(1, 5), s:sub(-2))
print(string.format("%d Stück, %.2f FE, %s", 3, 1.5, "ok"))
print(("ab"):rep(3), tostring(5) .. "!", tonumber("12") + 1)
```

## Suchmuster
`find`, `match`, `gmatch` und `gsub` suchen mit Mustern:

| Muster | Passt auf |
|---|---|
| `.` | irgendein Zeichen |
| `%d` `%a` `%w` | Ziffer, Buchstabe, beides |
| `%s` `%p` | Leerzeichen, Satzzeichen |
| `[abc]` `[^abc]` | eins davon, keins davon |
| `+` `*` `-` | ein- oder mehrmals, beliebig oft, so kurz wie möglich |
| `?` | darf fehlen |
| `^` `$` | Anfang, Ende |
| `(…)` | diesen Teil zurückgeben |
| `%.` | das Zeichen selbst, hier ein Punkt |

```lua
print(("Tank: 75 %"):match("%d+"))
local schluessel, wert = ("farbe = rot"):match("(%w+)%s*=%s*(%w+)")
print(schluessel, wert)
for wort in ("eins zwei drei"):gmatch("%a+") do print(wort) end
print((("a-b-c"):gsub("-", "+")))
```

## Fehler abfangen
```lua
local ok, meldung = pcall(function()
  error("Kein Papier")
end)
print(ok, meldung)

local zahl = tonumber("abc")
if not zahl then print("Das war keine Zahl") end
```
`pcall` führt etwas aus und sagt dir, ob es geklappt hat. Mit `assert(wert, "Meldung")` brichst du ab, wenn etwas fehlt. Mit `error("Meldung", 0)` steht keine Zeilennummer davor.

## Eigene Bibliotheken
Speichere Funktionen, die du öfter brauchst, in einer eigenen Datei, zum Beispiel `/werkzeug.lua`:
```lua
local M = {}
function M.doppelt(x) return x * 2 end
return M
```
Danach holst du sie dir in jedem Programm mit `local werkzeug = require("werkzeug")` und rufst `werkzeug.doppelt(4)` auf.

## Metatabellen und Objekte
Mit einer Metatabelle bestimmst du, wie sich eine Tabelle verhält. So entstehen Objekte:
```lua
local Konto = {}
Konto.__index = Konto                    -- fehlt etwas, schau in Konto nach

function Konto.neu(name)
  return setmetatable({name = name, stand = 0}, Konto)
end
function Konto:einzahlen(betrag)         -- mit : gibt es automatisch self
  self.stand = self.stand + betrag
end
Konto.__tostring = function(k) return k.name .. ": " .. k.stand end
Konto.__add = function(a, b) return a.stand + b.stand end

local alex, steve = Konto.neu("Alex"), Konto.neu("Steve")
alex:einzahlen(50)
steve:einzahlen(20)
print(tostring(alex), alex + steve)
```
Möglich sind `__index`, `__newindex`, `__call`, `__tostring`, `__len`, `__concat`, `__eq`, `__lt`, `__le`, `__pairs`, `__metatable`, `__name` und alle Rechenzeichen, zum Beispiel `__add`, `__sub`, `__mul`, `__div`, `__idiv`, `__mod`, `__pow` und `__unm`.

## Koroutinen
Eine Koroutine ist eine Funktion, die Pause machen kann:
```lua
local co = coroutine.wrap(function()
  for i = 1, 3 do coroutine.yield(i * 10) end
end)
print(co(), co(), co())
```
Willst du mehrere Dinge gleichzeitig tun, ist `parallel.waitForAny(a, b)` meist einfacher. Mehr dazu unter [Ereignisse](ereignisse).

## Unterschiede zum normalen Lua
| Thema | Bei CrazyPC |
|---|---|
| Zahlen | nur eine Art; ganze Zahlen sind bis etwa 9 Billiarden genau |
| Textlänge | `#` zählt Zeichen statt Bytes, `#"ä"` ist `1`; Emojis zählen 2, genau zählt `unicode.len` |
| Zusätzlich aus Lua 5.3 und 5.4 | `//`, Bit-Zeichen, `<const>` (wird gelesen, aber nicht überwacht) |
| Nicht dabei | `goto`, `io`, `debug`, `utf8`, `os.execute` |
| Dateien | [fs](fs) statt `io` |
| Schriftzeichen | [unicode](malen) statt `utf8` |
| Größe | wie groß Tabellen und Texte werden dürfen, hängt vom [Arbeitsspeicher](ram) ab |

> Tipp: Im Internet findest du viele Lua-Beispiele. Meist laufen sie auch hier, solange sie `io`, `debug` und `goto` nicht brauchen.
