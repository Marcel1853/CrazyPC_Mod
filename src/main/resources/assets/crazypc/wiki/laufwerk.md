# Laufwerk und Medien
Programme weitergeben, Spielstände sichern, Daten von Computer zu Computer tragen – dafür gibt es das Laufwerk mit Disketten und USB-Sticks.

@items crazypc:disk_drive crazypc:floppy_disk crazypc:usb_stick_1 crazypc:usb_stick_2 crazypc:usb_stick_3

Mehrere Medien auf einmal: [Disketten-Array und USB-Hub](mehrfachlaufwerke).

## Wie viel passt drauf?
| Medium | Größe |
|---|---|
| Diskette | 128 KB |
| USB-Stick, Stufe 1 | 512 KB |
| USB-Stick, Stufe 2 | 2 MB |
| USB-Stick, Stufe 3 | 8 MB |

Jeder größere USB-Stick wird aus dem kleineren gebaut. Auch **HDD, SSD und NVMe** passen hinein – so [ziehst du auf eine neue Festplatte um](speicher).

## Benutzen
- Mit dem Medium in der Hand **rechtsklicken** steckt es ein, mit leerer Hand wirfst du es aus.
- Am Block siehst du, was gerade steckt: die Diskette im Schlitz oder den Stick im Anschluss.
- Die Lampe leuchtet, solange etwas steckt, und **blinkt**, während gelesen oder geschrieben wird.
- Im Computer erscheint das Medium als Ordner `disk`.

## In Lua
```lua
local d = peripheral.find("drive")
print(d.getMediaType())   -- "floppy", "usb", "hdd" …
print(d.getCapacity())    -- Größe in Bytes
d.setDiskLabel("Spiele")
d.ejectDisk()
```
Außerdem gibt es `isDiskPresent`, `hasData`, `getDiskID`, `getDiskLabel` und `getMountPath`. Beim Einstecken und Auswerfen bekommen Programme die Ereignisse `disk` und `disk_eject`.

> Tipp: Liegt auf dem Medium eine `startup.lua`, startet sie automatisch mit – siehe [Autostart](autostart).
