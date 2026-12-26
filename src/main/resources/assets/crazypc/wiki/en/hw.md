# hw – Hardware
With `hw` a program asks how the computer is doing right now – perfect for your own status displays.

```lua
print(("CPU %.0f %%, %.1f °C"):format(hw.getCpuUsage(), hw.getTemperature()))
print(("Power: %d / %d FE"):format(hw.getEnergy(), hw.getEnergyCapacity()))
```

## All functions
| Function | Returns |
|---|---|
| `getCpuUsage()`, `getCpuSpeed()` | load in percent (0–100) and speed |
| `getRamUsed()`, `getRamTotal()`, `getRamUsage()` | memory |
| `getStorageType()` | `"hdd"`, `"ssd"` or `"nvme"` |
| `getTemperature()`, `getMaxTemperature()` | temperature in °C |
| `getEnergy()`, `getEnergyCapacity()`, `getEnergyUsage()` | power |
| `getDeviceEnergyUsage()` | share of the connected devices (monitors, drives …) in FE/t |
| `isHeatEnabled()`, `isEnergyEnabled()` | are heat and power switched on? |
| `getParts()` | table of all installed parts; `expansion` lists the cards in the [expansion unit](erweiterung) |
