# Power Plants of the Mod Powah
If the mod **Powah** is installed, your computer monitors its reactor, furnators, magmators, thermo generators and solar panels.

## Connecting
Place the computer right next to it, or run a network cable to an [adapter](peripherie) at the power plant. For the reactor any block works once it is completely built.

| Device | Name in Lua |
|---|---|
| Reactor | `powah_reactor` |
| Furnator, magmator | `powah_furnator`, `powah_magmator` |
| Thermo generator | `powah_thermo_generator` |
| Solar panel | `powah_solar_generator` |
| any of them | `power_plant` |

## Commands
| Function | Result |
|---|---|
| `getStatus()` | all values at once |
| `isRunning()`, `getGeneration()` | is it running, and how many FE/t? |
| `getTemperature()`, `getFuel()` | temperature of the reactor, fuel in percent |
| `setActive(on)` | switch on or off |
| `setAutoMode(on)` | reactor stops on its own when its storage is full |

## Example: watching the reactor
```lua
local r = peripheral.find("powah_reactor")
while true do
  local s = r.getStatus()
  print((s.generation or 0) .. " FE/t, " .. (s.temperature or 0) .. " degrees")
  if (s.fuel or 0) < 10 then print("Fuel is running low!") end
  sleep(5)
end
```

> Note: Which values `getStatus()` contains depends on the device. A missing one is `nil`. Without the mod Powah these devices don't exist.
