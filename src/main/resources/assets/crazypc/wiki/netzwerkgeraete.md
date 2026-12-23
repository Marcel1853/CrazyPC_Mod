# Switch, Router, Funkbrücke und Netzwerkspeicher
Mit diesen vier Geräten wird aus einzelnen Kabeln ein richtiges Netzwerk. Rechtsklick öffnet das Fenster.

@items crazypc:network_switch crazypc:network_router crazypc:network_bridge crazypc:network_storage

## Block oder Einschub
Du kannst jedes Gerät einfach hinstellen – oder damit auf ein [Server-Rack](server) klicken, dann steckt es als Einschub im Rack. Dort gelten alle Kabel, die am Rack hängen. Einstellungen und Festplatten bleiben beim Abbauen und Herausnehmen im Item.

## Switch
Verschiedene Kabelfarben sind normalerweise getrennt. Ein Switch verbindet alle Farben, die an ihm hängen, zu einem Netz. Im Fenster schaltest du jede Farbe einzeln an und aus.

## Router
Ein Router verbindet zwei Netze, die getrennt bleiben sollen. Lege jede Kabelfarbe auf **Seite A** oder **Seite B** und bestimme, was hinüber darf:

| Regel | Erlaubt |
|---|---|
| Nachrichten | Computer finden sich und schicken sich Nachrichten |
| Geräte | Monitore, Laufwerke und Lautsprecher der anderen Seite benutzen, Server über die [Server-Konsole](serverkonsole) steuern |
| Speicher | Netzwerkspeicher der anderen Seite erscheint als Ordner |

> Hinweis: Ein neuer Router lässt nichts durch, bis du die Kabel zugeordnet hast. Danach sind zuerst nur Nachrichten erlaubt.

## Funkbrücke
Zwei Funkbrücken verbinden zwei Kabelnetze ohne Kabel dazwischen, bis 128 Blöcke weit in derselben Dimension. Gib beiden denselben Code (1 bis 9999). Gleiche Kabelfarben finden zueinander. Hängt auf beiden Seiten nur ein Kabel, ist die Farbe egal.

> Achtung: Ein Code gehört genau zwei Brücken. Benutzt ihn in Reichweite noch eine dritte, sind alle getrennt.

## Netzwerkspeicher
Setze bis zu vier [Festplatten](speicher) ein. Alle Computer im Netz sehen sie zusammen als **einen** Ordner, zum Beispiel `/nas_0` – auch in der App Dateien. Jede Datei liegt ganz auf einer Platte: Nimmst du eine heraus, fehlen nur deren Dateien.

```lua
local f = fs.open("/nas_0/notiz.txt", "w")
f.write("Das können alle lesen")
f.close()
```

## Mit Lua steuern
Die Geräte heißen im Netz `switch_0`, `router_0`, `bridge_0` und `nas_0`. Farben heißen wie im Spiel auf Englisch, zum Beispiel `red` oder `lime`.

| Gerät | Methoden |
|---|---|
| alle | `isWorking()` |
| Switch | `getPorts()`, `setPort(farbe, an)` |
| Router | `getPorts()`, `setPort(farbe, "a"/"b"/"off")`, `getRules()`, `setRule("messages"/"devices"/"storage", erlaubt)` |
| Funkbrücke | `getCode()`, `setCode(code)`, `getDistance()` |
| Netzwerkspeicher | `getMountPath()`, `getFreeSpace()`, `getCapacity()` |

```lua
local sw = peripheral.find("network_switch")
sw.setPort("red", false)   -- rotes Kabel abschalten
```
