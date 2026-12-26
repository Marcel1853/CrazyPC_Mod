# hw – Hardware
Mit `hw` fragt ein Programm ab, wie es dem Computer gerade geht – perfekt für eigene Statusanzeigen.

```lua
print(("CPU %.0f %%, %.1f °C"):format(hw.getCpuUsage(), hw.getTemperature()))
print(("Strom: %d / %d FE"):format(hw.getEnergy(), hw.getEnergyCapacity()))
```

## Alle Funktionen
| Funktion | Liefert |
|---|---|
| `getCpuUsage()`, `getCpuSpeed()` | Auslastung in Prozent (0–100) und Tempo |
| `getRamUsed()`, `getRamTotal()`, `getRamUsage()` | Arbeitsspeicher |
| `getStorageType()` | `"hdd"`, `"ssd"` oder `"nvme"` |
| `getTemperature()`, `getMaxTemperature()` | Temperatur in °C |
| `getEnergy()`, `getEnergyCapacity()`, `getEnergyUsage()` | Strom |
| `getDeviceEnergyUsage()` | Anteil der angeschlossenen Geräte (Monitore, Laufwerke …) in FE/t |
| `isHeatEnabled()`, `isEnergyEnabled()` | sind Hitze und Strom eingeschaltet? |
| `getParts()` | Tabelle mit allen eingebauten Teilen; `expansion` listet die Karten im [Erweiterungsblock](erweiterung) |
