# Holograms
Show shapes, text and small blocks in mid-air. A program of yours decides what you see.

@items crazypc:holo_table crazypc:holo_projector

## Two devices
| | Hologram Table | Hologram Projector |
|---|---|---|
| Size | 0.5 to 1 block | 1 to 16 blocks |
| Distance to the device | fixed | 0 to 12 blocks |
| Place | floor | floor, wall or ceiling |
| Power from the computer | 2 FE/t | 3 FE/t plus 1 FE/t per block of size |

## Graphics card
Without a [graphics card](gpu) in the computer the hologram stays dark. Every card handles a certain number of parts, shared by all holograms on this computer:

| Card | Parts |
|---|---|
| Tier 1 | 100 |
| Tier 2 | 250 |
| Tier 3 | 500 |

- Every cube, ball, line, text and block is **one part**.
- Every device counts as at least 10 parts, even if it is almost empty.
- Above **size 8** every part counts **twice**.

If that is not enough, put a second card into the [expansion unit](erweiterung): both add up. The window of the device shows how much is in use.

## Connecting it
1. Put the device right next to the computer or connect it with a [network conduit](leitungen).
2. Once the computer runs, a cube is spinning: everything is ready.
3. Start a program that draws something.

Right-click opens the window: on and off, size, distance, rotation and clear. When the computer turns off, the hologram disappears.

## Floor, wall and ceiling
The projector shines away from the surface you put it on: up from the floor, down from the ceiling, forward from a wall. Writing and shapes always stay upright, your programs work the same everywhere.
- On the **ceiling** you need as much space below it as the hologram is large.
- On a **wall** it floats at the height of the projector, so put it high enough.

## Your first hologram
```lua
local h = peripheral.find("hologram")
h.clear()
h.box(0, 3, 0, 6, 6, 6, colors.orange, true)
h.ball(0, 9, 0, 3, colors.cyan)
h.text(0, 14, 0, "Hello!", colors.white)
h.setSpin(30)
```

## The space
You draw in **16 × 16 × 16 cells**, no matter how large the hologram is set.
- `x` and `z` go from **-8 to 8**, the middle is 0.
- `y` goes from **0** (bottom) to **16** (top).
- Seen from the **front** of the device, `x = 8` is on the right and `z = 8` is at the front.
- The position is always the **center** of a shape.

Anything further out moves to the edge.

## Drawing
| Function | Effect |
|---|---|
| `box(x, y, z, width, height, depth[, color, filled])` | cuboid, only the edges without `filled` |
| `ball(x, y, z, radius[, color, filled])` | ball, at most 32 |
| `line(x1, y1, z1, x2, y2, z2[, color])` | line |
| `text(x, y, z, text[, color, size])` | writing, at most 64 characters; always faces the viewer |
| `block(x, y, z, name[, size])` | small block, e.g. `"minecraft:stone"` |

Every function returns a **number** that you use to change the part later. Colors come from `colors` or freely as `0xRRGGBB`. No more than 256 parts fit in.

## Changing
| Function | Effect |
|---|---|
| `move(number, x, y, z)` | move |
| `setColor(number, color)`, `setText(number, text)` | recolor, change the writing |
| `remove(number)`, `clear()` | remove one, remove everything |
| `hold()`, `show()` | collect changes and show them at once, so nothing flickers |
| `getCount()` | number of parts and the maximum per device |
| `getLoad()` | what the graphics cards are drawing and what they can handle |

## Settings
| Function | Effect |
|---|---|
| `setSize(blocks)`, `getSize()` | size; `getSize` also returns the maximum |
| `setHeight(blocks)`, `getHeight()` | distance to the device, projector only |
| `setSpin(degrees)`, `getSpin()` | rotation in degrees per second, 0 = stands still |
| `setOn(on)`, `isOn()` | switch on and off |

## Moving things
```lua
local h = peripheral.find("hologram")
h.clear()
local moon = h.ball(6, 8, 0, 1, colors.white, true)
h.ball(0, 8, 0, 3, colors.blue, true)
while true do
  local t = os.clock()
  h.move(moon, math.cos(t) * 6, 8, math.sin(t) * 6)
  sleep(0.05)
end
```

The [Blueprint editor](blueprint) has nodes for this, they start with “Hologram”.

## Ready-made examples
A clock, a solar system and live readings are [on GitHub](https://github.com/Marcel1853/CrazyPC_Mod/tree/master/examples/hologram). Get them in the terminal like this:
```shell
import Marcel1853/CrazyPC_Mod/examples/hologram/sonne.lua
sonne
```
Or use the **Import** button in the **Files** app with the same address, see [commands](programme).
