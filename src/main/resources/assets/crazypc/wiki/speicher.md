# Festplatten
Auf der Festplatte liegen alle Dateien deines Computers – Programme, Notizen, Spielstände.

@items crazypc:hdd crazypc:ssd crazypc:nvme

## Welche passt zu dir?
| Art | Größe | Tempo | Besonderheit |
|---|---|---|---|
| HDD | 2 MB | langsam | viel Platz für wenig Geld |
| SSD | 1 MB | schnell | kühl und sparsam |
| NVMe-SSD | 4 MB | am schnellsten | wird warm |

> Tipp: Die Dateien bleiben auf dem Bauteil. Baust du die Festplatte in einen anderen Computer, nimmst du alles mit.

Jedes Laufwerk hat eine eigene Nummer. Sie steht beim Einschalten neben der Computer-Nummer, im Befehl `id` und beim Laufwerk, wenn du mit der Maus darauf zeigst. In Programmen liefert sie `os.getDriveID()`. Im Weltordner liegen die Dateien unter `crazypc/drives/<Nummer>`.

## Umzug auf eine neue Festplatte
1. Stell ein [Laufwerk](laufwerk) neben den Computer und steck die **neue** Festplatte mit Rechtsklick hinein.
2. Tippe im Terminal `clone`. Oder klick in der App **Dateien** auf den Ordner `disk` und dann auf **Alles hierher kopieren**.
3. Schalte den Computer aus, bau die neue Festplatte ein und schalte ihn wieder an.

Die alte Festplatte bleibt, wie sie ist. Reicht der Platz auf der neuen nicht, wird nichts kopiert, und du erfährst, wie viel fehlt. Das passiert leicht von HDD zu SSD, denn die SSD ist kleiner. So ziehst du auch von einer Diskette um: `clone /disk /`.

Für den Austausch zwischendurch gibt es außerdem [Disketten und USB-Sticks](laufwerk).
