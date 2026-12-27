# Roboter
Er fährt Block für Block, auch nach oben und unten, und ein Gesicht hat er auch. Du schreibst ein [Programm](lua), steckst es ein, und er macht genau das, was darin steht.

@items crazypc:robot crazypc:robot_battery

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
| 16 Fächer | alles andere |

Das Werkzeug hängt sichtbar an seiner Seite. Module:

| Modul | Wirkung |
|---|---|
| Akku-Modul | 60.000 FE mehr Speicher je Modul |

> Noch in Arbeit: Mit dem Werkzeug abbauen kann der Roboter noch nicht. Das kommt als Nächstes, danach weitere Module.

## Strom
| Was | Kosten |
|---|---|
| ein Block | 40 FE |
| eine Drehung | 10 FE |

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
- Fährt er aus dem geladenen Gebiet, bleibt er am Rand stehen. Ein [Chunk-Anker](chunk_anker) hält das Gebiet wach.
- Beim Abbauen fällt alles heraus, was in ihm steckt.
