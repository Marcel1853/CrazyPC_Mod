# Erweiterungsblock
Dem Computer gehen die Steckplätze aus? Der Erweiterungsblock hat Platz für sieben weitere Teile.

@items crazypc:expansion_unit

## Was hineinpasst
| Plätze | Teil | Wirkung |
|---|---|---|
| 2 | RAM | zählt zum Arbeitsspeicher dazu |
| 1 | Grafikkarte | mehr Monitore, mehr Pixel pro Tick und mehr [Hologramm](hologramm)-Teile |
| 2 | Soundkarte | mehr Lautsprecher und Subwoofer |
| 1 | HDD, SSD oder NVMe | zweites Laufwerk, im Computer der Ordner `/platte2` |
| 1 | Lüfter oder Kühlkörper | kühlt den Computer mit |

Mit drei [Soundkarten](soundkarte) der Stufe 3 spielt ein Computer auf 24 Boxen und 6 Subwoofern. Die Auflösung der [Grafik](gpu) bestimmt die beste Karte. Prozessor und Wasserkühler passen nicht hinein.

## So geht's
1. Stell den Block direkt neben den Computer oder verbinde beide mit einem [Netzwerkkabel](netzwerk). Ein Server im Rack braucht das Kabel.
2. Rechtsklick auf den Block und die Karten einsetzen.
3. Schalte den Computer ein. Lief er schon, starte ihn neu.

Leuchten die Karten, sind sie in Betrieb.

## Gut zu wissen
- **Ein Computer, ein Block:** Der Block gehört dem ersten Computer, der ihn beim Einschalten findet. Hängen mehrere am selben Netz, wechselst du im Fenster oben zum nächsten. Über eine Funkbrücke geht es nicht.
- **Erst ausschalten, dann tauschen:** Nimmst du im Betrieb eine Karte heraus oder trennst das Kabel, geht der Computer aus. Nur die Kühlung darfst du jederzeit wechseln.
- Strom und Wärme aller Karten trägt der Computer. Denk an gute [Kühlung](kuehlung).
- Die Dateien auf `/platte2` bleiben auf dem Laufwerk, auch wenn du es woanders einbaust.

## Für Programme
```lua
local e = peripheral.find("expansion")
print(e.getComputer(), e.isActive())
for _, teil in ipairs(e.getParts()) do print(teil) end
```
