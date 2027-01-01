# Railroad
Switches, track sensors, stop rails, signals and level crossings for ordinary rails and minecarts. Your program on the computer controls everything. For locomotives and timetables see [Electric Trains](zuege).

@items crazypc:rail_switch crazypc:rail_sensor crazypc:rail_stop crazypc:rail_signal crazypc:rail_crossing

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

## Level crossing
A barrier for roads that cross the track. Seen from the road, the arm goes to the left across the lane. Place two barriers for the two sides, each with its lights towards the road.

It closes on a **redstone signal** or when a **program** says so, and only opens when both are off. First it blinks and rings, then the arm lowers. When down, it stops players and animals. It needs no power. Right-click to set the length of the arm (1 to 6 blocks) and the bell.

- **Without a computer:** Minecraft's detector rail gives a signal while a train is on it. Place several in a row, from some way before to behind the crossing, and lead their signal to the barrier with redstone. With a lever or button it becomes a gate for yards and parking lots.
- **With a computer:** The track sensor gives no redstone signal, but your program can listen to it.

| Function | Effect |
|---|---|
| `close()`, `open()` | close, open; `open()` returns `false` if a redstone signal keeps it closed |
| `isClosed()`, `isDown()` | closed or closing, arm all the way down |
| `getLength()`, `setLength(blocks)` | length of the arm, 1 to 6 |
| `setBell(yes)` | bell on or off |

Place one track sensor before and one behind the crossing. The program counts along: as long as both have not seen the same number of carts, something is still in between. This works in both directions and with wagons too.
```lua
local barrier = peripheral.find("rail_crossing")
local a, b = peripheral.find("rail_sensor")
a.resetCount()
b.resetCount()
while true do
  os.pullEvent("rail_cart")
  if a.getCount() ~= b.getCount() then
    barrier.close()
  else
    barrier.open()
  end
end
```

> Note: The arm only blocks where there is air. It simply passes over rails and other blocks.
