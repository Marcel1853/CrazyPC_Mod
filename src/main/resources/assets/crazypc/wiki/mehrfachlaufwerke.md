# Disketten-Array und USB-Hub
Mehr Platz für Medien: Das **Disketten-Array** hat 5 Schächte für Disketten, der **USB-Hub** 4 Buchsen für USB-Sticks. Jedes Medium wird als eigene Disk eingehängt (`/disk`, `/disk2` …).

@items crazypc:floppy_array crazypc:usb_hub

## Bedienung
- Klicke mit einem Medium **genau auf den Schacht**, in den es soll. Ist er belegt, kommt es in den nächsten freien.
- Mit leerer Hand auf einen Schacht klicken wirft dieses Medium aus.
- Jeder Schacht hat eine eigene LED, die bei Zugriff blinkt.

## In Lua
Die Methoden kennst du vom [Laufwerk](laufwerk) – sie bekommen nur die Schachtnummer als erstes Argument.
```lua
local a = peripheral.find("drive_array")   -- USB-Hub: "usb_hub"
for i = 1, a.getSlotCount() do
  if a.isDiskPresent(i) then print(i, a.getMountPath(i), a.getDiskLabel(i)) end
end
```

| Methode | Ergebnis |
|---|---|
| `getSlotCount()` | Anzahl der Schächte |
| `isDiskPresent(n)` | steckt etwas in Schacht n? |
| `getDiskID(n)`, `getDiskLabel(n)` | Nummer und Name des Mediums |
| `getMediaType(n)`, `getCapacity(n)` | "floppy" oder "usb" und Größe in Byte |
| `getMountPath(n)` | Einhängepunkt, z. B. "disk2" |
| `ejectDisk(n)` | Medium auswerfen |

Ereignisse `disk` und `disk_eject` liefern zusätzlich die Schachtnummer.
