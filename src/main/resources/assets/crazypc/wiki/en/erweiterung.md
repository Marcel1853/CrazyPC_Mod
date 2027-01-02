# Expansion Unit
Is your computer running out of slots? The expansion unit has room for seven more parts.

@items crazypc:expansion_unit

## What fits
| Slots | Part | Effect |
|---|---|---|
| 2 | RAM | adds to the memory |
| 1 | Graphics card | more monitors, more pixels per tick and more [hologram](hologramm) parts |
| 2 | Sound card | more speakers and subwoofers |
| 1 | HDD, SSD or NVMe | second drive, the folder `/platte2` on the computer |
| 1 | Fan or heatsink | helps cool the computer |

With three tier 3 [sound cards](soundkarte) a computer plays on 24 speakers and 6 subwoofers. The best card decides the resolution of the [graphics](gpu). Processors and water blocks do not fit.

## How it works
1. Place the unit right next to the computer or connect both with a [network cable](netzwerk). A server in a rack needs the cable.
2. Right-click the unit and insert the cards.
3. Switch the computer on. If it was already running, restart it.

When the cards glow, they are in use.

## Good to know
- **One computer, one unit:** the unit belongs to the first computer that finds it when switching on. If there are several on the same network, switch to the next one at the top of the window. It does not work across a network bridge.
- **Switch off first, then swap:** if you take out a card or cut the cable while it is running, the computer turns off. Only the cooler can be changed at any time.
- The computer carries the power and heat of all cards. Mind good [cooling](kuehlung).
- Files on `/platte2` stay on the drive, even if you install it somewhere else.

## For programs
```lua
local e = peripheral.find("expansion")
print(e.getComputer(), e.isActive())
for _, part in ipairs(e.getParts()) do print(part) end
```
