# Switch, Router, Funkbrücke und Netzwerkspeicher
Mit diesen vier Geräten wird aus einzelnen Netzwerkleitungen ein richtiges Netzwerk. Rechtsklick öffnet das Fenster.

@items crazypc:network_switch crazypc:network_router crazypc:network_bridge crazypc:network_storage

## Block oder Einschub
Du kannst jedes Gerät einfach hinstellen – oder damit auf ein [Server-Rack](server) klicken, dann steckt es als Einschub im Rack. Dort gelten alle Leitungen, die am Rack hängen. Einstellungen und Festplatten bleiben beim Abbauen und Herausnehmen im Item.

## Strom
| Gerät | Verbrauch |
|---|---|
| Switch | 5 FE/t |
| Router | 10 FE/t |
| Funkbrücke | 10 FE/t (beide Seiten) |
| Sicherheitsblock | 5 FE/t |
| Netzwerkspeicher | 5 FE/t, dazu je HDD 3, je NVMe 2 und je SSD 1 FE/t |

Schließe den Block an eine [Stromleitung](stromnetz) an; im Server-Rack kommt der Strom aus dem Rack. Ohne Strom leiten Switch und Router nichts weiter, eine Funkbrücke verbindet nicht, und der Ordner des Netzwerkspeichers ist leer. Die Dateien bleiben auf den Platten und sind mit Strom wieder da. Jedes Netz für sich läuft weiter. Nur die Farbe wechseln geht auch ohne Strom mit dem [Farbadapter](netzwerk).

## Switch
Verschiedene Leitungsfarben sind normalerweise getrennt. Ein Switch verbindet alle Farben, die an ihm hängen, zu einem Netz. Im Fenster schaltest du jede Farbe einzeln an und aus.

## Router
Ein Router verbindet zwei Netze, die getrennt bleiben sollen. Lege jede Leitungsfarbe auf **Seite A** oder **Seite B** und bestimme, was hinüber darf:

| Regel | Erlaubt |
|---|---|
| Nachrichten | Computer finden sich und schicken sich Nachrichten |
| Geräte | Monitore, Laufwerke und Lautsprecher der anderen Seite benutzen, Server über die [Server-Konsole](serverkonsole) steuern |
| Speicher | Netzwerkspeicher der anderen Seite erscheint als Ordner |

> Hinweis: Ein neuer Router lässt nichts durch, bis du die Leitungen zugeordnet hast. Danach sind zuerst nur Nachrichten erlaubt.

## Funkbrücke
Zwei Funkbrücken verbinden zwei Netze ohne Leitung dazwischen, bis 128 Blöcke weit in derselben Dimension. Gib beiden denselben Code (1 bis 9999). Gleiche Leitungsfarben finden zueinander. Hängt auf beiden Seiten nur eine Leitung, ist die Farbe egal.

> Achtung: Ein Code gehört genau zwei Brücken. Benutzt ihn in Reichweite noch eine dritte, sind alle getrennt.

**Privat machen:** Eine neue Funkbrücke ist öffentlich – wer den Code kennt, kann sich verbinden. Rechtsklick mit einem **Diamanten** macht sie privat (auch im Fenster möglich). Dann koppelt sie nur noch mit Brücken, die du selbst gesetzt hast, und nur du öffnest und baust sie ab. Machst du sie wieder öffentlich, kommt der Diamant zurück.

## Sicherheitsblock
Wer die Geräte in deinem Netz benutzen darf, regelt der Sicherheitsblock. Er hat eine [eigene Seite](sicherheit).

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
| die vier Netzwerkgeräte | `isWorking()`, `isPowered()`, `getEnergyUsage()` |
| Switch | `getPorts()`, `setPort(farbe, an)` |
| Router | `getPorts()`, `setPort(farbe, "a"/"b"/"off")`, `getRules()`, `setRule("messages"/"devices"/"storage", erlaubt)` |
| Funkbrücke | `getCode()`, `setCode(code)`, `getDistance()` |
| Netzwerkspeicher | `getMountPath()`, `getFreeSpace()`, `getCapacity()` |

```lua
local sw = peripheral.find("network_switch")
sw.setPort("red", false)   -- rote Leitung abschalten
```
