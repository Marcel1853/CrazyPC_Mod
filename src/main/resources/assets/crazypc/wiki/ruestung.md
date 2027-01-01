# Technik-Rüstung
Ein Computer zum Anziehen. Sie funktioniert sofort, programmieren musst du nichts. Wer will, steckt aber eine NVMe mit einem eigenen [Programm](lua) hinein.

@items crazypc:visor_helmet crazypc:screen_helmet crazypc:suit_chestplate crazypc:suit_leggings crazypc:suit_boots crazypc:suit_charger

## Bauen und laden
1. Baue [Titan](rohstoffe) ab und fertige daraus Panzerplatten im Montageautomaten.
2. Werte an der Werkbank eine **Netherit-Rüstung** Teil für Teil auf. Verzauberungen und Name bleiben erhalten.
3. Stell dich auf die **Rüstungs-Ladestation**. Sie braucht ein [Stromkabel](stromnetz). Auf einem Rüstungsständer lädt die Rüstung dort auch.

Der Akku sitzt in der Brustplatte und versorgt alle Teile. Geladen schützt die Rüstung besser als Netherit, leer nur wie Eisen. **Kaputt geht sie nie**, der Balken am Item zeigt den Strom. Mit geladenem Akku fangen die Stiefel jeden Sturz ab.

## Zwei Helme
Beide können dasselbe. Der Bildschirmhelm ist ein Visierhelm mit Helm-Bildschirm davor und zeigt den anderen zusätzlich ein Gesicht. Von allein ist es wütend im Kampf, ängstlich bei wenig Leben und müde bei fast leerem Akku.

Mit **H** klappst du Visier oder Bildschirm hoch. Akku, Schild und Warnungen siehst du nur, wenn alles zu ist.

## Module
@items crazypc:suit_night crazypc:suit_warner crazypc:suit_scanner crazypc:suit_magnet crazypc:suit_shield crazypc:suit_speed crazypc:suit_jump crazypc:suit_locker minecraft:elytra

Nimm das Modul im Inventar in die Hand und mach einen **Rechtsklick** auf das Rüstungsteil. Ein Rechtsklick mit leerer Hand holt es wieder heraus.

| Modul | Teil | Wirkung |
|---|---|---|
| Nachtsicht | Helm | im Dunkeln sehen, bei geschlossenem Visier |
| Monster-Warner | Helm | zeigt Zahl, Entfernung und Richtung der Monster bis 16 Blöcke |
| Erz-Sensor | Helm | zeigt Erze bis 12 Blöcke weit durch die Wände |
| Magnet | Brustplatte | zieht Items aus 7 Blöcken heran, beim Schleichen nicht |
| Schild | Brustplatte | fängt bis zu fünf Herzen ab, lädt nach 5 ruhigen Sekunden nach |
| Elytra | Brustplatte | gleiten wie gewohnt, die Flügel klappen aus dem Rücken |
| Tempo | Hose | 30 % schneller laufen, einen Block hochsteigen |
| Lager-Verbindung | Hose | öffnet dein [Spieler-Lager](lager) von unterwegs |
| Sprungkraft | Stiefel | zwei Blöcke hoch springen |

- Der **Erz-Sensor** braucht Empfang von einer [GPS-Bodenstation](gps), sonst steht dort „Kein GPS“.
- Mit der **Lager-Verbindung** machst du zuerst einen Rechtsklick auf dein Lager. Es muss in derselben Welt liegen und geladen sein, etwa durch einen [Chunk-Anker](chunk_anker).
- Die **Elytra** ist die echte aus Minecraft. Sie trägt dich auch mit leerem Akku. Raketen gehen wie immer.

## Tasten
In den Minecraft-Einstellungen unter „CrazyPC-Rüstung“ legst du fest, welche Taste ein Modul schaltet. Bis auf das Visier ist anfangs nichts belegt. Dort findest du auch sechs freie Tasten für eigene Programme.

## Programm auf NVMe
Nur eine **NVMe** passt in die Brustplatte, alles andere ist zu langsam. Sie kommt genauso per Rechtsklick hinein wie ein Modul.
1. Steck die NVMe in ein [Laufwerk](laufwerk) am Computer und tippe `edit disk/suit.lua`.
2. Schreib dein Programm, zum Beispiel:
```lua
while true do
  local leben, voll = suit.getHealth()
  suit.setBar(1, "Leben " .. math.ceil(leben), leben / voll, colors.red)
  sleep(0.5)
end
```
3. NVMe in die Brustplatte stecken, anziehen, fertig. Es startet von selbst.

| Befehl | Was er tut |
|---|---|
| `suit.setLine(1, "Text", colors.lime)` | Zeile im Visier, 1 bis 10 |
| `suit.setBar(1, "Text", 0.5)` | Zeile mit Balken, 0 bis 1 |
| `suit.panel("uhr", "topright", -6, 6)` | eigenes Feld, bis zu 8; hat auch `setLine`, `setBar`, `clear`, `remove` |
| `suit.hide("health", "food", "armor")` | Anzeigen von Minecraft ausblenden |
| `suit.show()` | alles wieder einblenden |
| `suit.setFace("heart")` | Gesicht wählen, Namen liefert `suit.getFaces()` |
| `suit.setModule("night", false)` | Modul schalten |
| `suit.scan()` | Erze suchen |
| `suit.getEnergy()` | Strom im Akku |

Ausblenden geht mit `health`, `food`, `armor`, `air`, `experience`, `hotbar` und `battery`. Endet das Programm, geht das Visier auf oder ist der Akku leer, kommt alles von selbst zurück.

Auf Tasten und Treffer wartest du mit [Ereignissen](ereignisse):
```lua
while true do
  local ereignis, wert = os.pullEvent()
  if ereignis == "suit_key" and wert == 1 then
    suit.setFace("happy")
  elseif ereignis == "suit_hurt" then
    suit.setFace("scared")
  end
end
```

Eigene Gesichter dürfen sich bewegen: `suit.playFace` nimmt bis zu 16 Bilder aus Textzeilen. Wie das geht, zeigt das Beispiel `suit_gesichter`. Im Kreativ-Inventar liegen vier fertige NVMes: Übersicht, eigene Anzeige, Gesichter und eine völlig sinnlose Disko.

## Strom
| Was | Kosten |
|---|---|
| Akku | 1.000.000 FE |
| je getragenem Teil | 1 FE/t |
| laufendes Programm | 4 FE/t |
| Nachtsicht, Magnet | je 2 FE/t |
| Warner, Schild, Sprungkraft | je 1 FE/t |
| Tempo | 4 FE/t |
| Gleiten | 10 FE/t |
| je Schildpunkt | 2.000 FE |
| Erze suchen | 10.000 FE |
| Lager öffnen | 1.000 FE |
| je Schadenspunkt | 400 FE |
| je Block weicher Landung | 300 FE |

> Der Besitzer eines Servers kann einzelne Module in den [Einstellungen](einstellungen) sperren.
