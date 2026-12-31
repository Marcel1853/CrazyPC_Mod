# Machines of the Mod Create
If the mod **Create** is installed, your computer reads its machines and controls them. Without Create only these commands are missing.

## Connecting
Place the computer right next to the machine, or run a network cable to an **adapter** with its probe facing the machine. The network cable alone doesn't read machines. Every machine has `getStatus()`, which returns all values at once.

```lua
local m = peripheral.find("create_kinetic")
for name, value in pairs(m.getStatus()) do print(name, value) end
```

## Rotation
| Name in Lua | Machines | Commands |
|---|---|---|
| `create_kinetic` | everything that rotates | `getSpeed()`, `isOverstressed()`, `getStress()`, `getStressCapacity()` |
| `create_motor` | rotation speed controller, creative motor | `setSpeed(number)`, `getTargetSpeed()` |
| `create_gearshift` | sequenced gearshift | `rotate(degrees, pace)`, `move(blocks, pace)`, `isBusy()` |
| `create_contraption` | bearings, pistons, rope pulley | `assemble()`, `disassemble()`, `isAssembled()` |
| `create_elevator` | elevator contact | `callElevator()` calls the elevator to this floor |

The pace is 1 or 2, negative numbers turn backwards.

## Settings
| Name in Lua | Machines | Commands |
|---|---|---|
| `create_filter` | funnels, saw, deployer … | `getFilter(side)`, `setFilter(item, amount, side)` |
| `create_setting` | everything with a value box | `getValue()`, `setValue(value)`, `getOptions()` |
| `create_threshold` | threshold switch | `setRange(off, on, inverted)` |
| `create_lever` | analog lever | `setSignal(0 to 15)` |

`setFilter()` without an item clears the filter. The computer never touches filter items. `setValue` takes a number or a name from `getOptions()`.

## Displays
| Name in Lua | Block | Commands |
|---|---|---|
| `create_nixie` | nixie tube | `setText(text)` for the whole row |
| `create_board` | display board | `setText(line, text, color)`, `clear()`, `getSize()` |

The display board only flips while it gets rotation at medium speed (30 RPM or more).

## Trains
| Name in Lua | Block | Commands |
|---|---|---|
| `create_station` | station | `sendTrain(destination)`, `setSchedule(stops, loop)`, `assembleTrain()`, `disassembleTrain()`, `isTrainPresent()`, `getTrainName()`, `getStationName()`, `setStationName(name)` |
| `create_signal` | train signal | `getSignal()`, `setRed(on)` |
| `create_observer` | track observer | `isTrainPassing()`, `getTrainName()` |

```lua
local s = peripheral.find("create_station")
s.setSchedule({ {station = "Mine", wait = 20}, "Storage" }, true)
```
The train must be at the station and needs a conductor. The computer never replaces a schedule that a player has put in.

## Storage and packages
| Name in Lua | Block | Commands |
|---|---|---|
| `create_stock` | stock ticker | `getStock(item)`, `request(item, amount, address)` |
| `create_packager` | packager | `getStock(item)`, `makePackage(address)` |

`getStock()` without an item returns a list with `name` and `count`.

## Boiler and blaze burner
`create_boiler` and `create_burner` show level, heat, water and the number of steam engines in `getStatus()`, plus the flame and the remaining burn time in seconds.

> Note: In the [Blueprint editor](blueprint) the matching nodes are called “Create: …”. This page is only for Minecraft 1.21.1.
