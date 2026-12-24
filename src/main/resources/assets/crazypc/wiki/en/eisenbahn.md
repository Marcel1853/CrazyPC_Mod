# Railroad
Switches, track sensors and signals for ordinary rails and minecarts. Operate them by hand, with redstone or from a computer.

@items crazypc:rail_switch crazypc:rail_sensor crazypc:rail_signal

## Connecting
Each device stands next to the computer or hangs on a [network cable](leitungen). They also work without a computer.

## Switch
Look in the direction of travel when you place it. From there the track goes straight on or to the branch. If there is already a rail on the left and none on the right, the branch points left.
- **Right-click:** change over
- **Sneak + right-click:** move the branch to the other side
- **Redstone on:** branch, **off:** straight

The light on the motor is green for straight and violet for the branch. Minecarts coming from behind always pass, whatever the switch is set to. While a minecart is on it, the switch stays locked and changes afterwards.

| Function | Effect |
|---|---|
| `setBranch(yes)` | `true` = branch, `false` = straight |
| `toggle()` | change over |
| `isBranch()`, `isOccupied()` | position, is a minecart on it |

## Track sensor
A rail that recognizes and counts minecarts. Right-click shows the counter. Name your minecarts on an anvil and your program will recognize them.

| Function | Effect |
|---|---|
| `getCarts()` | list with `id`, `name`, `kind`, `direction`, `speed`, plus `player` and `items` |
| `isOccupied()` | is a minecart on it? |
| `getCount()`, `resetCount()` | read the counter, set it to 0 |

This program sends every minecart named "Coal" to the branch:
```lua
local switch = peripheral.find("rail_switch")
while true do
  local _, id, name = os.pullEvent("rail_cart")
  switch.setBranch(name == "Coal")
end
```
Place the track sensor a few rails before the switch so that it changes in time.

## Signal
Place it right next to a rail with the lamps facing the approaching minecart. If there are tracks on both sides, it applies to the track on its left.
- **Red** holds minecarts on the rail next to the signal. **Green** lets them continue at their old speed.
- **Right-click** cycles between automatic, always red and always green.
- **Redstone** switches it to red.

In automatic mode it is green only if there is no minecart up to the next signal in the same direction. That way no minecart ever runs into another. It does not stop minecarts going the other way.

| Function | Effect |
|---|---|
| `setMode(mode)`, `getMode()` | `"auto"`, `"red"` or `"green"` |
| `isGreen()` | is it green? |
| `isOccupied()`, `isWaiting()` | minecart in the section, minecart waiting in front |
| `getLength()` | length of the section in rails, at most 512 |

> Note: The section ends where the world is not loaded. A [chunk anchor](chunk_anker) keeps long lines awake.
