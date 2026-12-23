# Monitore
Mit Monitoren zeigst du den Bildschirm deines Computers groß in der Welt – als Anzeigetafel, Uhr oder Spielautomat.

@items crazypc:monitor crazypc:advanced_monitor crazypc:expandable_monitor crazypc:advanced_expandable_monitor

## Vier Arten
| | Monitor | Erweiterter Monitor | Wandmonitor | Erweiterter Wandmonitor |
|---|---|---|---|---|
| Farben | Graustufen | farbig (mit [Grafikkarte](gpu)) | Graustufen | farbig (mit Grafikkarte) |
| Berühren | – | Rechtsklick → `monitor_touch` | – | Rechtsklick → `monitor_touch` |
| Zusammenstecken | nein | nein | ja | ja |

## Größer bauen
Stell gleiche **Wandmonitore** neben- und übereinander: Sie verbinden sich von selbst zu einem großen Bildschirm, bis zu **8 × 6 Blöcke**. Innen läuft das Glas durch, der Rahmen sitzt nur außen.
Einfache Monitore bleiben immer einzeln – praktisch, wenn mehrere Bildschirme direkt nebeneinander stehen sollen.

## Etwas anzeigen
Am schnellsten geht es im Terminal:
```shell
monitor right hallo
```
Oder direkt in Lua:
```lua
local m = peripheral.wrap("right")
m.setTextScale(2)
m.clear()
m.setCursorPos(1, 1)
m.write("Hallo!")
```
`setTextScale` nimmt Werte von 0,5 bis 5 in halben Schritten – größerer Text, weniger Zeichen.

## Berühren
Auf erweiterten Monitoren ist das Fadenkreuz dein Finger:
- **Rechtsklick** tippt, **Rechtsklick halten** und bewegen zieht.
- **Schleichen + Mausrad** scrollt.
Dein Programm bekommt dafür `monitor_touch`, `monitor_drag`, `monitor_up` und `monitor_scroll`, mit Zeichenfeld, genauem Pixel und Spielername. Fertige Knöpfe und Regler liefert [ui](ui).

> Hinweis: Ohne Grafikkarte kann ein Computer nur **einen** Monitor ansteuern. Mit Grafikkarte sind es 2, 4 oder 8 – je nach Stufe.
