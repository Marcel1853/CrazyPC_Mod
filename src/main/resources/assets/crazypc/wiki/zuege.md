# Elektrische Züge (Beta)
Eine Lok mit Akku, die Loren zieht. Du fährst selbst oder lässt dein Programm fahren.

@items crazypc:locomotive crazypc:auto_locomotive crazypc:wagon crazypc:coupler crazypc:station_rail crazypc:electric_rail crazypc:fast_rail crazypc:train_control crazypc:cart_loader crazypc:cart_unloader

> Hinweis: Die Züge sind noch **Beta** und können sich ändern. Wer sie nicht möchte, schaltet sie in den [Einstellungen](einstellungen) unter „Züge (Beta)“ ab.

## Der erste Zug
1. Lege Schienen und stelle die **Lok** darauf. Vorn ist, wohin du schaust.
2. Stelle **Waggons** oder Loren direkt dahinter, ohne Lücke.
3. Klicke mit der **Kupplung** auf die Lok. Bis zu 12 Wagen hängen dann fest zusammen.
4. Steig ein: **W** fährt vorwärts, **S** bremst und fährt rückwärts. Ohne Taste rollt der Zug langsam aus.

Schleichen + Rechtsklick mit der Kupplung trennt den Zug: auf der Lok alles, auf einer Lore ab dieser Lore. Schleichen + Rechtsklick mit leerer Hand auf die Lok zeigt Tempo und Akku. Baust du die Lok ab, bleiben Name und Akku im Item.

## Aussehen wählen
Loks und Waggons gibt es in sechs Formen. Nimm das Item in die Hand und mach einen **Rechtsklick in die Luft**: Im Fenster klickst du eine Form an oder drückst 1 bis 6. Ohne Fenster geht es mit **Schleichen + Mausrad**. Danach stellst du das Fahrzeug wie gewohnt auf die Schiene. Beim Abbauen bleibt die Form im Item.

| Lok | Waggon dazu |
|---|---|
| Kasten | Kastenwagen |
| Güterlok | Containerwagen |
| Pritschenlok | Flachwagen |
| Dampflok | Kohlewagen |
| Retro-Diesel | Personenwagen |
| Schneepflug | Dienstwagen |

Alle Loks fahren gleich schnell, und du darfst alles mischen.

## Waggons
Jeder Waggon hat den Laderaum einer großen Kiste, Rechtsklick öffnet ihn. Im **Personenwagen** sitzen zwei Leute: Rechtsklick steigt ein, Schleichen + Rechtsklick öffnet dort den Laderaum. Normale Loren und Kistenloren kannst du weiter anhängen.

## Strom
Der Akku fasst 200.000 FE. Mehr Loren und mehr Tempo brauchen mehr Strom. Geladen wird auf der **Bahnhofsschiene**, an sie schließt du ein Stromkabel an.

Reicht eine **Stromschiene** ohne Lücke bis zu einer Bahnhofsschiene mit Strom, lädt die Lok auch während der Fahrt, bis 256 Schienen weit. Die **Schnellfahrschiene** kann das auch und erlaubt 12 statt 6 Blöcke je Sekunde (43 statt 22 km/h). Auf normalen Schienen fährt die Lok nur mit Akku.

## Bahnhof
Rechtsklick auf die Bahnhofsschiene: Hier gibst du dem Bahnhof einen Namen. Die Lok hält mit ihrer Mitte genau auf dieser Schiene. Bahnhofsschienen liegen immer eben.

## Zugleitstelle
Rechtsklick öffnet das Fenster: Zug wählen, Ziel wählen, losfahren. Du siehst nur deine eigenen Loks, in derselben Dimension und solange sie geladen sind. Neben dem Computer oder am [Netzwerkkabel](leitungen) steuert sie dein Programm.

| Funktion | Wirkung |
|---|---|
| `getTrains()`, `getTrain(zug)` | Loks mit `name`, `x`, `y`, `z`, `speed`, `energy`, `state`, `station`, `target`, `wagons` |
| `getStations()` | Bahnhöfe mit `name`, `x`, `y`, `z`, `energy` und `train` |
| `sendTo(zug, bahnhof, prozent)` | zum Bahnhof fahren, Tempo 5 bis 100 Prozent |
| `drive(zug, "forward", prozent)` | losfahren, bis das Gleis endet; `"back"` = rückwärts |
| `stop(zug)` | anhalten und Fahrplan löschen |
| `setTimetable(zug, liste)` | Fahrplan, der sich immer wiederholt |
| `shuttle(zug, sekunden, prozent)` | alle Bahnhöfe abfahren |
| `send(zug, text)` | Nachricht an das Programm der Automatik-Lok |
| `couple(zug)`, `uncouple(zug, behalten)` | an- und abkuppeln |
| `setName(zug, name)` | Lok umbenennen |

Hast du nur eine Lok, darf `zug` auch `nil` sein. Fürs Ausprobieren reicht das Programm `zug`: `zug nach Mine`, `zug plan`, `zug stop`.

## Die Automatik-Lok
Sie hat keinen Sitz und fährt **von allein**, sobald sie Strom hat: Sie hält an jedem Bahnhof, wartet kurz, fährt weiter und dreht am Gleisende um. Rechtsklick öffnet ihr Fenster. Dort stellst du den Halt je Bahnhof ein, kuppelst Loren an, hältst sie an oder öffnest das Programm.

### Selbst programmieren
1. Schreibe an einem Computer ein Programm und speichere es als `train.lua` auf ein Speichermedium.
2. Stecke es im Fenster **Programm öffnen** in die Lok und drücke **Start**.
3. Unter **Logs** siehst du, was dein Programm ausgibt.

Ab dem Start fährt nur noch dein Programm:
```lua
train.couple()
while true do
  train.goTo("Mine")
  repeat
    sleep(1)
    local ladung, voll = train.getCargo()
    print("Voll zu " .. voll .. " %")
  until voll == 100
  train.goTo("Lager", 50)
  sleep(20)
end
```

| Funktion | Wirkung |
|---|---|
| `train.goTo(bahnhof, prozent)` | hinfahren und auf die Ankunft warten; sonst `false` und der Grund |
| `train.drive(prozent)`, `train.stop()` | fahren, bis das Gleis endet; minus = rückwärts |
| `train.shuttle(sekunden, prozent)` | alle Bahnhöfe abfahren |
| `train.setTimetable(liste, prozent)` | Fahrplan wie bei der Zugleitstelle |
| `train.getInfo()` | alles auf einmal, wie `getTrain()` |
| `train.getState()`, `getStation()`, `getTarget()`, `getEnergy()` | einzelne Werte |
| `train.getStations()` | alle Bahnhöfe |
| `train.getCargo()` | Ladung aller Loren und wie voll sie sind, in Prozent |
| `train.couple()`, `train.uncouple(behalten)` | an- und abkuppeln |
| `train.setName(name)`, `train.tab(name)` | umbenennen, weiterer Tab in den Logs |
| `train.send(text)` | Nachricht an deine Zugleitstellen |

Lok und Computer reden über die Zugleitstelle: `train.send(text)` löst dort `train_message` mit Zug und Text aus, `send(zug, text)` an der Zugleitstelle löst `train_message` mit dem Text auf der Lok aus. Bricht das Programm mit einem Fehler ab, hält die Lok an.

## Fahrplan
Dieser Zug pendelt zwischen Mine und Lager:
```lua
local z = peripheral.find("train_control")
z.setTimetable("Kohlezug", {
  {station = "Mine", wait = "full"},
  {station = "Lager", wait = "empty"},
})
```
`wait` ist eine Zahl in Sekunden, `"full"` (alle Kistenloren voll) oder `"empty"` (alle leer). Der Fahrplan steckt in der Lok und läuft auch weiter, wenn der Computer aus ist.

## Weichen und Hindernisse
Die Lok sucht keinen Weg. Sie folgt dem Gleis, wie die [Weichen](eisenbahn) stehen: **Weiche falsch, Zug falsch.** Endet das Gleis, dreht sie einmal um. Kommt ihr Ziel auch dort nicht, meldet sie `train_stuck` und bleibt stehen.

- Vor fremden Loren und Zügen auf dem Gleis bremst sie rechtzeitig.
- An einer [Halteschiene](eisenbahn), die anhält, wartet sie auf `send()`.
- [Signale](eisenbahn) sind nur eine Anzeige.

| Ereignis | Werte |
|---|---|
| `train_arrived` | Zug, Bahnhof |
| `train_departed` | Zug, Bahnhof, nur mit Fahrplan |
| `train_stuck` | Zug, Ziel |
| `train_message` | Zug, Text |

## Belader und Entlader
Beide stehen neben dem Gleis, die Rutsche zeigt zur Kistenlore oder zum Waggon. Steht einer davor, räumen sie bis zu 40 Items je Sekunde um. Der **Belader** füllt die Lore aus seinem Vorrat, der **Entlader** leert sie. Trichter und [Item-Pipe](leitungen) passen an beide. Mit `setEnabled(false)` schaltet ein Programm sie ab.

Die erste Lore steht etwa anderthalb Blöcke hinter der Lok, jede weitere anderthalb Blöcke dahinter. Bei Waggons sind es jeweils knapp zwei Blöcke, gemessen von Mitte zu Mitte.

## Weite Strecken
In nicht geladenen Gebieten steht der Zug still. Steckst du ein **Chunk-Loader-Modul** (vom [Roboter](roboter)) mit Rechtsklick in die Lok, hält sie genau die Chunks geladen, in denen der Zug gerade ist, dazu das kurze Stück Gleis direkt vor ihm. Der Rest der Strecke bleibt entladen, Pflanzen und Monster ruhen auch beim Zug. Das gilt, solange die Lok unterwegs ist oder ihr eigenes Programm läuft. Das zählt zu deiner Grenze für Chunk-Loader.
