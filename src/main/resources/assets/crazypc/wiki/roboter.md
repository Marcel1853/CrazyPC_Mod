# Roboter
Er fährt Block für Block, auch nach oben und unten, und ein Gesicht hat er auch. Du schreibst ein [Programm](lua), steckst es ein, und er macht genau das, was darin steht.

@items crazypc:robot crazypc:robot_battery crazypc:robot_radio crazypc:robot_chunks crazypc:robot_sensor

## Losfahren
1. Steck ein Speichermedium in ein [Laufwerk](laufwerk) neben einem [Computer](computer): Diskette, USB-Stick, HDD, SSD oder NVMe.
2. Tippe dort `edit disk/robot.lua` und schreib das Programm. Zum Beispiel:
```lua
print("Los geht's!")
robot.forward()
robot.turnRight()
```
3. Stell den Roboter hin und lade ihn auf. Ein [Stromkabel](stromnetz) oder eine Powercell direkt daneben genügt.
4. **Rechtsklick** öffnet sein Fenster. Steck das Medium unten links ein und drück **Start**.

Mit **Stopp** hält er an. Das passiert auch, wenn du das Medium herausnimmst. Prozessor und Arbeitsspeicher sind fest eingebaut, CrazyOS gibt es auf ihm nicht.

## Logs
Alles, was das Programm mit `print` ausgibt, steht in den Logs. Die letzte Zeile siehst du schon im Fenster, der Knopf **Logs** zeigt den Rest. Mit dem Mausrad blätterst du zurück. Eintippen kann man dort nichts.

Dein Programm kann weitere Tabs aufmachen, zusammen mit „Log“ sind es höchstens sechs:
```lua
local aktionen = robot.tab("Action Log")
for i = 1, 5 do
  if robot.forward() then
    aktionen.print("Block " .. i .. " geschafft")
  end
end
print("Fertig")
```
Ein Tab kann alles, was [term](term) kann, also auch Farben und feste Positionen: `aktionen.setTextColor(colors.lime)`. Er ist 52 Zeichen breit und 17 Zeilen hoch. Nach dem Programm bleiben die Logs bis zum nächsten Start stehen.

## Was wo hingehört
Links und rechts meint immer die Sicht des Roboters. Im Fenster siehst du ihn von oben, der Pfeil zeigt nach vorn.

| Platz | Was passt |
|---|---|
| links und rechts | Werkzeug oder Modul |
| hinten | Modul |
| unten links | Speichermedium mit `robot.lua` |
| rechts unten am Roboter | [Bauplan](drucker) |
| 16 Fächer | alles andere |

Das Werkzeug hängt sichtbar an seiner Seite. Module:

| Modul | Wirkung |
|---|---|
| Akku-Modul | 60.000 FE mehr Speicher je Modul |
| Funkmodul | Funk mit Computern, Tablets und anderen Robotern, 128 Blöcke weit je Modul |
| Chunk-Loader-Modul | hält 3 × 3 Chunks um ihn geladen, auch unterwegs |
| Sensor-Modul | findet Blöcke, Tiere und Monster |

## Fertige Programme
Steck ein Medium ins Laufwerk eines Computers und hol dir ein Programm darauf:

| Befehl | Was der Roboter dann macht |
|---|---|
| `roboter neu tunnel` | gräbt einen Gang, kommt zurück und leert sich in die Kiste |
| `roboter neu baum` | pflanzt Setzlinge, fällt die Bäume und legt das Holz in die Kiste |
| `roboter neu funk` | lässt sich fernsteuern und schickt Daten zurück |
| `roboter neu bau` | baut den eingesteckten Bauplan auf |

Beim Tunnel und bei der Baumfarm steht er mit dem Rücken direkt vor einer Kiste. Der Baum braucht vor ihm einen Block Erde. Oben in jeder Datei stehen die Einstellungen, zum Beispiel die Länge des Tunnels. Ändern darfst du natürlich alles.

> Die Baumfarm fällt gerade Stämme wie bei Birke und Fichte. Die Äste großer Eichen bleiben stehen.

## Strom
| Was | Kosten |
|---|---|
| ein Block | 40 FE |
| eine Drehung | 10 FE |
| einen Block abbauen oder zuschlagen | 60 FE |
| setzen, aufheben oder an die Kiste gehen | 10 FE |
| nach Bauplan setzen | 30 FE je Block |
| Blöcke suchen | 20 FE je Block Umkreis |
| Funkmodul | 5 FE/t je Modul |
| Chunk-Loader-Modul | 10 FE/t |

Dazu kommt ein wenig Strom, solange das Programm läuft. Voll geladen hat er 100.000 FE. Ist der Akku fast leer, wird sein Gesicht müde.

## Fahren
```lua
for i = 1, 5 do
  local ok, grund = robot.forward()
  if not ok then
    print(grund)
    break
  end
end
robot.turnRight()
```
Es gibt `forward`, `back`, `up`, `down`, `turnLeft` und `turnRight`. Alle warten, bis er angekommen ist. Geht es nicht, bekommst du `false` und den Grund. `robot.isFree("front")` fragt vorher nach, auch mit `"back"`, `"up"` und `"down"`.

Durch Gras und Wasser fährt er hindurch. Vor Blöcken, Spielern und Tieren hält er an, ebenso dort, wo die Welt nicht geladen ist.

## Abbauen und Setzen
```lua
robot.select(1)
while robot.dig() do
  robot.forward()
  robot.place("back")
end
```
`robot.dig()` baut den Block vor ihm ab, `robot.place()` setzt einen aus dem gewählten Fach. Beide nehmen auch `"back"`, `"up"` und `"down"`.

- Er nimmt von selbst das schnellere der beiden Werkzeuge. Das nutzt sich ab und geht irgendwann kaputt, Verzauberungen wirken wie bei dir.
- Fällt mit seinem Werkzeug nichts heraus, lässt er den Block stehen. Erde und Holz schafft er auch ohne.
- Was herausfällt, landet in seinen Fächern. Ist alles voll, bleibt es liegen.
- `robot.inspect()` sagt dir vorher, was da steht: `robot.inspect("up").name`.

## Kisten und Items
```lua
robot.select(1)
local n, grund = robot.put("front")
if n then print(n .. " Stück abgelegt") else print(grund) end
```
| Befehl | Was er macht |
|---|---|
| `robot.put("front", 16)` | legt bis zu 16 Stück aus dem gewählten Fach in die Kiste |
| `robot.take("up", 16)` | nimmt bis zu 16 Stück aus der Kiste |
| `robot.take("up", 16, "stone")` | nimmt nur Stein |
| `robot.drop()` | wirft das gewählte Fach vor sich auf den Boden |
| `robot.collect()` | hebt alles auf, was rundherum liegt |

Ohne Anzahl sind es bis zu 64. Alle liefern, wie viele es wirklich waren, sonst `false` und den Grund. Das geht auch mit Maschinen und anderen Lagern. Bei ihnen zählt wie bei [Leitungen](leitungen) die Seite, an der er steht.

## Zuschlagen
```lua
while true do
  if not robot.attack() then sleep(1) end
end
```
`robot.attack()` schlägt auf das Tier oder Monster vor ihm, auch mit `"back"`, `"up"` und `"down"`. Dafür braucht er links oder rechts ein Schwert oder eine Axt. Hat er beides, nimmt er, was pro Sekunde mehr Schaden macht. Nach dem Schlag holt er so lange aus wie du.

- Spieler, gezähmte Tiere und alles mit Namensschild lässt er in Ruhe.
- Die Waffe nutzt sich ab, die Beute kommt in seine Fächer.

## Fernsteuern
1. Steck dem Roboter ein **Funkmodul** ein und starte auf ihm das Programm `funk` (siehe oben).
2. Dein Computer braucht ein [Funkgerät](funk). Mit dem [Tablet](tablet) geht es dann auch unterwegs.
3. Tipp am Computer `roboter steuern`. Die Tasten stehen auf dem Bildschirm.

Gibt es mehrere Roboter, nimm die Nummer dazu: `roboter steuern 12`. Drückst du eine Taste, macht der Roboter **einen** Schritt und meldet, ob es geklappt hat.

Er hört nur auf Geräte mit deiner **Netz-ID**. Zusätzlich kannst du oben in der Datei einen Schlüssel eintragen und ihn am Computer dahinter schreiben: `roboter steuern 12 geheim`.

Die Reichweite zählt beim Sender. Damit der Roboter von weit weg antworten kann, braucht er mehrere Funkmodule, oder es steht eine Antenne dazwischen.

## Daten zurückschicken
`roboter status` fragt den Roboter nach Strom, vollen Fächern, Blickrichtung und Standort. Beim Fernsteuern meldet er sich außerdem von selbst, alle 10 Sekunden. Wie oft, stellst du oben in der Datei mit `melden` ein.

Den Standort kennt er nur mit [GPS](gps). Ein Computer muss dafür das Signal einer Station senden, sonst bleibt er unbekannt.

In eigenen Programmen schickst du, was du willst. Auf dem Roboter:
```lua
enet.open()
while true do
  enet.broadcast(robot.getStatus(), "standort")
  sleep(10)
end
```
Am Computer:
```lua
enet.open()
while true do
  local von, s = enet.receive("standort")
  print(von, s.energy, s.x, s.y, s.z)
end
```
Nachrichten, die beim Fahren oder Arbeiten ankommen, gehen nicht verloren. Dein Programm bekommt sie danach. Mehr dazu unter [enet](enet).

## Suchen
```lua
local erze = robot.scan(8, "#c:ores")
if erze and erze[1] then
  local e = erze[1]
  print(e.name, e.front, e.right, e.up)
end
```
Mit dem **Sensor-Modul** findet `robot.scan` Blöcke bis 8 weit, die nächsten zuerst. `front`, `right` und `up` sagen, wie viele Blöcke es nach vorn, rechts und oben sind, negative Zahlen zeigen in die andere Richtung. `robot.getEntities(16, "monster")` findet Monster, mit `"animal"` sind es Tiere und mit `"item"` herumliegende Items. Spieler verrät er nicht.

## Nach Bauplan bauen
1. [Druck einen Bauplan](drucker), nimm ihn in die Hand und setz das Hologramm mit Rechtsklick fest.
2. Stell eine Kiste mit dem Material neben den Bauplatz und den Roboter davor, mit dem Gesicht zur Kiste. Ein Stromkabel oder eine Powercell daneben lädt ihn zwischendurch auf.
3. Steck den Bauplan in den Roboter, auf den blauen Platz rechts unten. Wo was hingehört, steht auf dem Blatt.
4. Leg ihm mit `roboter neu bau` das Programm auf sein Medium und drück **Start**.

Das Programm ist mit Absicht einfach und langsam. Es baut Schicht für Schicht von unten nach oben und holt Nachschub aus der Kiste. Fehlt Material, lässt es die Blöcke aus und sagt am Ende, was gefehlt hat. Leg es nach und starte neu, dann holt es sie nach. Ist über einer Lücke schon etwas gebaut, versucht er es von den Seiten und von unten. Kommt er gar nicht heran, steht der Ort im Tab „Probleme“.

Schneller geht es mit einem eigenen Programm:
```lua
local plan = robot.getPlan()
print(plan.name, plan.width, plan.height, plan.length)
for _, b in ipairs(robot.getPlanLayer(1)) do
  print(b.x, b.z, b.displayName)
end
local ok, grund = robot.build("down")
if not ok then print(grund) end
```
- `robot.getPlan()` sagt auch, wo der Roboter gerade steht: `x`, `y` und `z` zählen im Bauplan ab 1. Nach Osten wird `x` größer, nach Süden `z`.
- `robot.getPlanLayer(1)` liefert, was in der untersten Schicht noch fehlt. In `items` steht das Material: `b.items["minecraft:stone"]`. Damit kannst du auch dein eigenes Lager anbinden.
- `robot.build("down")` setzt den Block, der dort hingehört, richtig gedreht und mit Material aus allen Fächern. Mit `robot.build("down", 2)` reicht er zwei Blöcke weit.

Er verbraucht echtes Material. Blöcke, die es nur im Kreativmodus gibt, lässt er aus.

## Unterwegs wach bleiben
Mit dem **Chunk-Loader-Modul** fährt er auch dort weiter, wo gerade kein Spieler ist. Es arbeitet nur, solange das Programm läuft und Strom da ist, und zählt wie ein Gerät zu deiner Grenze für Chunk-Loader. Ist sie erreicht, steht es in den Logs.

## Mit Blueprint
Im [Blueprint-Editor](blueprint) gibt es Bausteine für den Roboter und für Funk. Speichere den Plan auf dem Medium als `robot`, dann entsteht daraus die `robot.lua`.

## Wo er nicht darf
Der Roboter handelt im Namen dessen, der ihn hingestellt hat. Was du dort nicht darfst, darf er auch nicht:
- Geräte in einem fremden [geschützten Netz](sicherheit) abbauen
- im Spawnschutz des Servers arbeiten
- auf fremden Grundstücken bauen, abbauen, an Kisten gehen oder hineinfahren, wenn der Server eine Mod dafür hat

## Fächer und Steckplätze
```lua
robot.select(1)
local item = robot.getItem()
if item then print(item.displayName, item.count) end
robot.equip("left")
```
`robot.equip` tauscht das gewählte Fach mit einem Steckplatz: `"left"`, `"right"` oder `"back"`.

## Gesichter
Normalerweise sucht sich der Roboter sein Gesicht selbst aus. Du kannst es auch bestimmen:

| Name | Gesicht |
|---|---|
| `auto` | er entscheidet selbst |
| `normal` | bereit |
| `work` | bei der Arbeit |
| `tired` | müde |
| `error` | Fehler |
| `off` | dunkel |

```lua
robot.face("work")
```

## Eigene Gesichter
Ein eigenes Gesicht besteht aus Zeilen. Jedes Zeichen ist ein Punkt: `0` bis `f` sind die Farben wie beim [Malen](malen), ein Leerzeichen bleibt durchsichtig. Es passen **26 × 22 Punkte** hinein, kleinere Bilder landen in der Mitte.

```lua
local auf = {
  " 33      33 ",
  " 33      33 ",
  " 33      33 ",
  "            ",
  " 3        3 ",
  "  33333333  ",
}
local zu = {
  "            ",
  "            ",
  " 33      33 ",
  "            ",
  " 3        3 ",
  "  33333333  ",
}
while true do
  robot.face(auf)
  sleep(2)
  robot.face(zu)
  sleep(0.2)
end
```
Andere Farbtöne gibst du dahinter an: `robot.face(auf, {["3"] = 0xFF66CC})`. Auch ein Bild aus `paintutils.loadImage` funktioniert. Endet das Programm, vergisst der Roboter das eigene Gesicht.

## Gut zu wissen
- Nach dem Laden der Welt startet ein laufendes Programm wieder von vorn. Was es sich merken soll, schreibst du mit [fs](fs) auf das Medium.
- Bricht das Programm mit einem Fehler ab, zeigt er das Fehlergesicht. Der Grund steht in den Logs.
- Geräte neben dem Roboter erreicht dein Programm wie am Computer, siehe [Peripherie](peripherie).
- Fährt er aus dem geladenen Gebiet, bleibt er am Rand stehen. Dagegen hilft das Chunk-Loader-Modul oder ein [Chunk-Anker](chunk_anker).
- Beim Abbauen fällt alles heraus, was in ihm steckt.
