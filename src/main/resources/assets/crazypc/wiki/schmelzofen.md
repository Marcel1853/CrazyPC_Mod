# Schmelzofen
Der Schmelzofen schmilzt mehrere Erze oder Staubhaufen **gleichzeitig**. Er ist ein Würfel aus 2 × 2 × 2 Blöcken, und es gibt ihn in drei Stufen.

@items crazypc:smelter_core_1 crazypc:smelter_core_2 crazypc:smelter_core_3

| Stufe | Reihen | Je Stück | Braucht |
|---|---|---|---|
| 1 | 2 | 10 s | Kohle |
| 2 | 4 | 5 s | 20 FE/t je Reihe |
| 3 | 6 | 3 s | 30 FE/t je Reihe |

- **Stufe 1** schmilzt alles aus dem normalen Ofen. Statt Kohle geht jeder andere Brennstoff.
- **Stufe 2 und 3** schmelzen dazu alles aus dem Schmelzofen von Minecraft, auch **Titan**.

Titan dauert doppelt so lang. Mehr Barren aus einem Erz gibt es hier nicht, dafür ist das [Mahlwerk](maschinen) da.

## Aufbauen
1. Setz den **Ofenkern** nach unten vorn, egal ob links oder rechts. Die Vorderseite zeigt zu dir.
2. Ergänze sieben Blöcke derselben Stufe: **Ofenwände** und **einen Ofen-Anschluss**, egal an welcher Stelle.
3. Sobald alles steht, wird daraus der fertige Ofen. Ein Rechtsklick auf irgendeinen Block öffnet das Fenster.

Stufe 1 läuft auch ohne Anschluss, dann mit acht Blöcken aus einem Kern und sieben Wänden. Fehlt etwas, sagt dir ein Rechtsklick auf den Kern, was.

@items crazypc:smelter_wall_1 crazypc:smelter_port_1 crazypc:smelter_wall_2 crazypc:smelter_port_2 crazypc:smelter_wall_3 crazypc:smelter_port_3

Die Blöcke der nächsten Stufe baust du aus denen der vorigen.

## Ein Anschluss für alles
Der Ofen-Anschluss nimmt das ganze Bündel aus vier [Leitungen](leitungen), von jeder Seite:
- **Strom** für Stufe 2 und 3.
- **Items**: füllt die Reihen und bei Stufe 1 den Brennstoff, holt Fertiges heraus.
- **Redstone**: schaltet den Ofen an und aus.
- **Netzwerk**: Computer lesen alles aus.

In die Item- und die Redstone-Leitung passt auch der **Mini-PC**. Trichter dürfen außerdem direkt an den Ofenkern.

> Ein Rechtsklick öffnet das Fenster. Zum Ansetzen einer Leitung schleichst du.

## Hitze
Stufe 2 und 3 müssen erst **aufheizen**, das dauert 30 und 40 Sekunden und kostet zusätzlich 100 und 150 FE/t. Danach brauchen sie nur noch Strom für die Reihen. Ohne Arbeit kühlen sie langsam ab. Kurze Pausen machen nichts, erst unter 80 % der Hitze muss der Ofen neu aufheizen.

Stufe 1 schmilzt sofort. Ein Stück Kohle reicht wie im normalen Ofen für acht Stücke, und ohne Arbeit brennt nichts weg.

> Tipp: Ein [Wärmegenerator](umgebungsstrom) daneben macht aus der Hitze Strom, der Ofen wird dabei aber kälter. Ein Plus bringt das nur bei Stufe 1.

## Knöpfe im Fenster
- **Verteilen** legt alles gleichmäßig in die Reihen, aber nicht vor fremde Barren.
- **Ein und aus** schaltet den Ofen.
- **Fackel**: Ein Redstone-Signal hält den Ofen an, oder er läuft nur mit Signal, oder Redstone ist egal.

## Upgrades
Von jeder Sorte passen vier hinein, jedes wirkt einzeln.

| Upgrade | Stufe | Wirkung |
|---|---|---|
| Tempo | 1, 2, 3 | 50 % schneller |
| Brennstoff | 1 | 15 % weniger Brennstoff |
| Strom | 2, 3 | 15 % weniger Strom |
| Dämmung | 3 | heizt 50 % schneller auf und bleibt länger heiß |

@items crazypc:machine_upgrade_speed crazypc:smelter_upgrade_fuel crazypc:machine_upgrade_eco crazypc:smelter_upgrade_insulation

## Im Programm
```lua
local ofen = peripheral.find("smelter")
print(ofen.getStatus(), ofen.getTemperature() .. " °C")
for i, reihe in ipairs(ofen.getRows()) do
  if reihe.input then
    print(i, reihe.input.name)
  end
end
```
- `setEnabled(false)` schaltet ihn aus, `setRedstoneMode("start")` stellt Redstone um (`"stop"`, `"start"`, `"ignore"`).
- `getFuel()` zeigt den Brennstoff und wie viele Sekunden das Feuer noch brennt.
- Das Ereignis `smelter` meldet jeden neuen Zustand, zum Beispiel `"no_power"` oder `"idle"`.
