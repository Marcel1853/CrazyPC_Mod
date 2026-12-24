# Stromzähler
Er misst, wie viel Strom durch eine Leitung läuft, und kann ihn begrenzen oder ganz abschalten.

@items crazypc:power_meter

## Anschließen
Der Strom läuft in Richtung der **grünen Pfeile**: hinten beim gelben Anschluss hinein, vorn beim grünen heraus.
1. Stell den Zähler zwischen zwei [Stromleitungen](stromnetz). Beide dürfen sich sonst nirgends berühren.
2. Verbinde ihn mit dem Computer: direkt daneben oder mit einem Netzwerkkabel.

Rechtsklick öffnet das Fenster: Verlauf der letzten Minute, gezählter Strom, Schalter und Grenze. Ein Gerät direkt vor dem grünen Anschluss bekommt seinen Strom auch ohne Leitung. Höchstens laufen **60.000 FE/t** hindurch.

## Befehle
| Funktion | Wirkung |
|---|---|
| `getFlow()` | Durchfluss in FE/t, jede Sekunde neu |
| `getTotal()`, `resetTotal()` | gezählter Strom in FE, Zähler auf 0 |
| `setLimit(menge)`, `getLimit()` | höchstens so viel FE/t; `nil` heißt keine Grenze |
| `setEnabled(an)`, `isEnabled()` | Strom durchlassen oder sperren |

```lua
local z = peripheral.find("power_meter")
z.setLimit(200)
while true do
  print(z.getFlow() .. " FE/t, zusammen " .. z.getTotal() .. " FE")
  sleep(5)
end
```
