# Power Meter
It measures how much power runs through a line and can limit it or switch it off.

@items crazypc:power_meter

## Connecting
Power runs in the direction of the **green arrows**: in at the yellow connector at the back, out at the green one at the front.
1. Place the meter between two [power conduits](stromnetz). They must not touch each other anywhere else.
2. Connect it to the computer: right next to it or with a network cable.

Right-click opens the window: the last minute as a graph, counted power, switch and limit. A device directly in front of the green connector gets its power without a conduit, too. At most **60,000 FE/t** run through.

## Commands
| Function | Effect |
|---|---|
| `getFlow()` | flow in FE/t, updated every second |
| `getTotal()`, `resetTotal()` | counted power in FE, counter to 0 |
| `setLimit(amount)`, `getLimit()` | at most this many FE/t; `nil` means no limit |
| `setEnabled(on)`, `isEnabled()` | let power through or block it |

```lua
local m = peripheral.find("power_meter")
m.setLimit(200)
while true do
  print(m.getFlow() .. " FE/t, total " .. m.getTotal() .. " FE")
  sleep(5)
end
```
