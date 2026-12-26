# ui – Knöpfe und Regler
Mit `ui` baust du richtige Oberflächen: Knöpfe, Schalter, Drehregler, Schieber, Listen und Fenster. Bedient wird mit der Maus im [Terminal](crazyos) oder per Touch auf einem erweiterten [Monitor](monitor). Braucht eine [Grafikkarte](gpu), am schönsten ab Stufe 2.

```lua
local ui = require("ui")
local app = ui.new()            -- oder ui.new("right") für einen Monitor

local text = app:label{x = 2, y = 2, w = 20, text = "Hallo!"}
app:button{x = 2, y = 4, w = 10, h = 3, text = "Klick", onClick = function(_, spieler)
  text:set{text = "Hallo " .. spieler}
end}
app:knob{x = 15, y = 4, text = "Laut", value = 80, onChange = function(_, wert)
  music.setVolume(wert)
end}
app:run()
```
`x`, `y`, `w`, `h` zählen in Zeichenfeldern, wie beim Text.

## Bausteine
| Baustein | Angaben | Meldet |
|---|---|---|
| `label` | `text`, `color`, `align` | – |
| `button` | `text`, `color` | `onClick(knopf, spieler)` |
| `switch` | `text`, `value` | `onChange(schalter, an)` |
| `knob` | `text`, `value`, `min`, `max`, `step` | `onChange(regler, wert)` |
| `slider` | wie `knob`, dazu `vertical` | `onChange(schieber, wert)` |
| `list` | `items`, `selected` | `onSelect(liste, nummer, text)` |
| `progress` | `value`, `max` (sonst 1) | – |
| `input` | `text`, `hint` | `onEnter(feld, text)`, `onChange(feld, text)` |

Ändern kannst du alles mit `set`: `knopf:set{text = "Neu", disabled = true}`. Mit `hidden = true` verschwindet ein Baustein.
Drehregler und Schieber gehen auch mit dem Mausrad, Listen lassen sich ziehen oder mit dem Mausrad blättern (am Monitor: Schleichen + Mausrad).

## Fenster
```lua
local f = app:window{x = 5, y = 3, w = 24, h = 8, title = "Einstellungen"}
f:switch{x = 2, y = 2, text = "Licht"}
```
Fenster kannst du an der Titelzeile verschieben und mit `x` schließen (`onClose`). `f:close()` schließt es, `f:open()` zeigt es wieder oder holt es nach vorn; mit `hidden = true` ist es am Anfang zu. Darin geht alles, was auch in der App geht.

## Ablauf
| Funktion | Wirkung |
|---|---|
| `app:run()` | läuft bis `app:stop()` oder Strg+T und räumt danach auf |
| `app:every(sekunden, fn)` | ruft `fn` regelmäßig auf |
| `app:on(ereignis, fn)` | reagiert auf andere [Ereignisse](ereignisse) |
| `app:event(…)`, `app:draw()` | für eine eigene Schleife statt `run` |

## Beispiel: Radiosender
Das Programm `radiosender` zeigt alles zusammen: Liederliste, Lautstärke, Bass, Höhen und Sendeknopf. Es ist nicht vorinstalliert – mit sehr viel Glück findest du es auf einer Diskette, einem USB-Stick oder einer HDD im [Datenbunker](chunk_anker). Medium ins [Laufwerk](laufwerk) stecken und starten:
```shell
disk/radiosender right
cp disk/radiosender.lua meinsender.lua
```
Mit der Kopie kannst du es umbauen.

> Tipp: Dieselben Bausteine gibt es im [Blueprint-Editor](blueprint) in der Kategorie „Oberfläche“ – ganz ohne Tippen.
