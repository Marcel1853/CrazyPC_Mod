# Railroad
Switches, track sensors, stop rails and signals for ordinary rails and minecarts. Your program on the computer controls everything. For locomotives and timetables see [Electric Trains](zuege).

@items crazypc:rail_switch crazypc:rail_sensor crazypc:rail_stop crazypc:rail_signal

## Connecting
Each device stands next to the computer or hangs on a [network cable](leitungen). Without a program, minecarts simply roll through.

## Switch
Look in the direction of travel when you place it. From there the track goes straight on or to the branch. If there is already a rail on the left and none on the right, the branch points left.
- **Right-click:** show the position
- **Sneak + right-click:** move the branch to the other side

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

## Stop rail
A rail that stops minecarts and sends them off again. It brakes exactly in the middle. The bar is red when it stops minecarts and green when it lets them pass. It always lies flat, not on a slope.

| Function | Effect |
|---|---|
| `stop()` | stop every minecart from now on |
| `open()` | let minecarts pass, the waiting one moves on |
| `send(direction)` | send off only the waiting minecart, the next one stops again; `"north"`, `"east"`, `"south"` or `"west"`, without direction it continues as before |
| `isStopping()`, `isWaiting()` | does it stop, is a minecart waiting |
| `getCart()` | the waiting minecart, same values as in `getCarts()` |

A station with a five second stop:
```lua
local halt = peripheral.find("rail_stop")
halt.stop()
while true do
  os.pullEvent("rail_stopped")
  sleep(5)
  halt.send()
end
```

## Signal
A lamp next to the track that your program sets to red or green. It does not stop minecarts, the stop rail does that. The lamps face the approaching minecart. If there are tracks on both sides, the signal applies to the track on its left.

| Function | Effect |
|---|---|
| `setGreen(yes)`, `isGreen()` | `true` = green, `false` = red |
| `isOccupied()` | is a minecart in the section up to the next signal in the same direction? |
| `getLength()` | length of the section in rails, at most 512 |

This makes a minecart wait until the track ahead is free:
```lua
local halt = peripheral.find("rail_stop")
local signal = peripheral.find("rail_signal")
halt.stop()
while true do
  local free = not signal.isOccupied()
  signal.setGreen(free)
  if free then halt.send() end
  sleep(0.5)
end
```
For this, place the signal next to the stop rail.

> Note: The section ends where the world is not loaded. A [chunk anchor](chunk_anker) keeps long lines awake.
