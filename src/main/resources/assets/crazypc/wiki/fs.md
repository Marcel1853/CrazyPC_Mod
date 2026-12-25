# fs – Dateien
Mit `fs` liest und schreibst du Dateien – für Einstellungen, Highscores oder Notizen.

## Schreiben und lesen
```lua
local f = fs.open("notiz.txt", "w")
f.writeLine("Einkaufen: Eisen, Kohle")
f.close()

local f = fs.open("notiz.txt", "r")
print(f.readAll())
f.close()
```
Statt `"w"` (überschreiben) gibt es `"a"` zum Anhängen.

## Weitere Funktionen
| Funktion | Wirkung |
|---|---|
| `list(pfad)` | Inhalt eines Ordners |
| `exists(pfad)`, `isDir(pfad)` | gibt es das, ist es ein Ordner? |
| `makeDir`, `delete`, `copy`, `move` | anlegen, löschen, kopieren, verschieben |
| `transfer(von, nach)` | alle Dateien auf einen anderen Datenträger, siehe [Festplatten](speicher) |
| `getSize(pfad)`, `getFreeSpace(pfad)` | Größe und freier Platz |
| `combine(a, b)`, `getName(pfad)` | Pfade bauen und zerlegen |

> Hinweis: Der Ordner `rom` enthält die mitgelieferten Programme und ist schreibgeschützt. Medien aus dem [Laufwerk](laufwerk) findest du unter `disk`.

## Einstellungen und JSON
```lua
settings.set("name", "Alex")
settings.save()
print(settings.get("name", "niemand"))

local daten = textutils.unserializeJSON('{"punkte": 12}')
print(daten.punkte)
```
`settings` merkt sich Werte über einen Neustart, sobald du `save()` aufrufst. `fs.find("*.lua")` sucht Dateien.
