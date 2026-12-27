# GPS-Bodenstation
Mit einer GPS-Station wissen deine Computer und dein [Tablet](tablet), **wo sie gerade sind**. Die Station ist ein großer Bau: 7 × 7 Blöcke Boden, ein Mast und oben eine Schüssel, die sich dreht.

## Bauplan als Hologramm
Drück einen Knopf, schau auf den Boden und mach einen **Rechtsklick**. Dann steht der Bauplan durchsichtig in der Welt und du baust ihn nach. Nur du siehst ihn. Rot heißt: Hier steht ein falscher Block im Weg.

@plan gps

- **Schritt für Schritt** zeigt immer nur die nächste Ebene und schreibt dir auf, was noch fehlt.
- **Alles auf einmal** zeigt die ganze Station.
- Schleichen + Rechtsklick bricht das Hinstellen ab.

## Bauteile
| Bauteil | Anzahl | Wo |
|---|---|---|
| GPS-Fundament | 48 | Boden, 7 × 7 Blöcke |
| GPS-Anschlussblock | 1 | im Boden, **egal wo** |
| GPS-Steuerpult | 1 | auf dem Boden, **egal wo** Platz ist |
| Atomuhr | 1 | auf der Mitte des Bodens |
| Signalverstärker | 1 oder 2 | über der Atomuhr |
| Stromschiene | 7 | über dem zweiten Verstärker |
| GPS-Mastteil | 52 | vier Beine und drei Ringe Querstreben |
| Drehkopf | 1 | oben auf der Stromschiene |
| Schüsselsegment | 37 | eine Ebene über dem Drehkopf |

@items crazypc:gps_foundation crazypc:gps_port crazypc:gps_console crazypc:gps_clock crazypc:gps_amplifier crazypc:gps_rail crazypc:gps_mast crazypc:gps_head crazypc:gps_segment

An den stehenden Mastteilen kannst du **hochklettern**.

> Tipp: Signalverstärker und Stromschienen stapeln sich von selbst. Mach einen Rechtsklick irgendwo auf die Säule oder auf den Mast daneben, dann kommt das nächste Stück oben drauf und ist gleich richtig gedreht. Baust du nur einen Verstärker ein, kommt auf den freien Platz eine achte Stromschiene.

## Strom und Daten
Beides läuft nur über den **Anschlussblock**. Er ersetzt ein beliebiges Fundament, auch an der Ecke, und nimmt [Leitungen](leitungen) von jeder Seite an: seitlich, von oben und von unten.

| Zustand | Strom |
|---|---|
| Atomuhr wärmt auf (5 Minuten, mit zwei Verstärkern 2½) | 300 FE/t |
| Station läuft | 120 FE/t + 40 je Verstärker |

Fällt der Strom aus, kühlt die Atomuhr wieder ab. Über der Schüssel muss der **Himmel frei** sein, nur in Nether und End ist das egal. Solange die Station Strom hat, bleibt ihr Gebiet geladen.

## Senden
Die Station selbst funkt nicht. Sie gibt ihr Signal über das Datenkabel an einen Computer, und der sendet es:
1. Verbinde den Anschlussblock mit einem **Datenkabel** mit einem [Computer](computer).
2. Stell an den Computer ein [Funkgerät](funk), zum Beispiel einen Funkmast.
3. Tipp am Computer `gps senden`. Das Programm zeigt alle Stationen am Kabel und sendet, solange es läuft.

Mit `gps senden autostart` startet es von selbst, sobald der Computer angeht.

Mehrere Stationen dürfen am selben Computer hängen, oder jede bekommt ihren eigenen. Der Computer muss in einem geladenen Gebiet stehen. Direkt neben der Station ist das immer so, weiter weg hilft ein [Chunk-Anker](chunk_anker).

## Reichweite und Genauigkeit
Das Signal reicht durch die **ganze Welt**, egal welches Funkgerät am Computer steht. **Nether und End** zählen einzeln: Willst du dort auch GPS haben, baust du dort eigene Stationen. Je mehr Stationen du empfängst, desto genauer wird die Position:

| Empfangene Stationen | Genauigkeit |
|---|---|
| 1 | bis 50 Blöcke daneben |
| 2 | bis 10 Blöcke daneben |
| 3 oder mehr | auf den Block genau |

## Wer empfängt es?
Es zählt die **Netz-ID** des Funkgeräts, das sendet. Deine Funkgeräte haben von selbst deine eigene. Dann empfangen es:
- dein Tablet,
- Computer und [Roboter](roboter) mit einem Funkgerät derselben Netz-ID,
- der Computer am Kabel, auch ohne zu senden.

Steht am sendenden Funkgerät „Netz für alle öffnen“, empfängt es jeder, auch ohne Funkgerät.

## Im Programm
```lua
local x, y, z, genau = gps.locate()
if x then
  print("Ich bin bei " .. x .. " " .. y .. " " .. z)
  print("Höchstens " .. genau .. " Blöcke daneben")
else
  print("Kein Empfang")
end
```
Im [Blueprint-Editor](blueprint) heißt der Baustein **Position (GPS)**. Mit dem Tablet in der Hand steht deine Position über der Schnellleiste.

`gps` allein zeigt die Position im Terminal. Selbst senden: `gps.broadcast(true)`.

Ein Computer am Anschlussblock kann die Station auch überwachen:
```lua
local s = peripheral.find("gps_station")
print(s.getStatus(), s.getWarmth() .. " %")
for block, n in pairs(s.getMissing()) do print(n, block) end
```
