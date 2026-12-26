# Festplatten
Auf der Festplatte liegen alle Dateien deines Computers – Programme, Notizen, Spielstände.

@items crazypc:hdd crazypc:ssd crazypc:nvme

## Welche passt zu dir?
| Art | Größe | Tempo | Hochfahren | Besonderheit |
|---|---|---|---|---|
| HDD | 2 MB | langsam | 6 Sekunden | viel Platz für wenig Geld, rattert beim Start |
| SSD | 1 MB | schnell | 2,5 Sekunden | kühl, sparsam und lautlos |
| NVMe-SSD | 4 MB | am schnellsten | 1,5 Sekunden | lautlos, wird warm |

Ohne Festplatte startet der Computer auch von einer Diskette mit `startup.lua`. Das dauert 8 Sekunden. Was du beim Hochfahren tippst, kommt danach in der Shell an. Schreibtisch, Startseite und Kommandozentrale zeigen dabei einen eigenen Startbildschirm, „Klassisch“ fährt im Terminal hoch. In den Einstellungen der Mod schaltet `bootTime` die Wartezeit ab.

> Hinweis: Ganz selten, im Schnitt einmal in 6 Stunden Laufzeit, stürzt ein Computer mit **HDD** ab. Er zeigt einen blauen Bildschirm und startet nach 10 Sekunden von selbst neu. Gespeicherte Dateien bleiben heil, `startup.lua` läuft wieder an. SSD und NVMe stürzen nicht ab. Wer gerade danebensteht, bekommt dafür einen Erfolg. Abschalten: `hddCrashes = false`.

> Tipp: Die Dateien bleiben auf dem Bauteil. Baust du die Festplatte in einen anderen Computer, nimmst du alles mit.

Jedes Laufwerk hat eine eigene Nummer. Sie steht beim Einschalten neben der Computer-Nummer, im Befehl `id` und beim Laufwerk, wenn du mit der Maus darauf zeigst. In Programmen liefert sie `os.getDriveID()`. Im Weltordner liegen die Dateien unter `crazypc/drives/<Nummer>`.

## Umzug auf eine neue Festplatte
1. Stell ein [Laufwerk](laufwerk) neben den Computer und steck die **neue** Festplatte mit Rechtsklick hinein.
2. Tippe im Terminal `clone`. Oder klick in der App **Dateien** auf den Ordner `disk` und dann auf **Alles hierher kopieren**.
3. Schalte den Computer aus, bau die neue Festplatte ein und schalte ihn wieder an.

Die alte Festplatte bleibt, wie sie ist. Reicht der Platz auf der neuen nicht, wird nichts kopiert, und du erfährst, wie viel fehlt. Das passiert leicht von HDD zu SSD, denn die SSD ist kleiner. So ziehst du auch von einer Diskette um: `clone /disk /`.

Für den Austausch zwischendurch gibt es außerdem [Disketten und USB-Sticks](laufwerk).
