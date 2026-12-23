# Monitors
Monitors show your computer's screen big in the world – as a display board, clock or arcade machine.

@items crazypc:monitor crazypc:advanced_monitor crazypc:expandable_monitor crazypc:advanced_expandable_monitor

## Four kinds
| | Monitor | Advanced Monitor | Wall Monitor | Advanced Wall Monitor |
|---|---|---|---|---|
| Colors | grayscale | color (with [graphics card](gpu)) | grayscale | color (with graphics card) |
| Touch | – | right-click → `monitor_touch` | – | right-click → `monitor_touch` |
| Combine | no | no | yes | yes |

## Building bigger
Place matching **wall monitors** next to and on top of each other: they join by themselves into one big screen, up to **8 × 6 blocks**. The glass runs through inside, the frame sits only on the outside.
Simple monitors always stay single – handy when several screens should stand right next to each other.

## Showing something
The quickest way is the terminal:
```shell
monitor right hello
```
Or directly in Lua:
```lua
local m = peripheral.wrap("right")
m.setTextScale(2)
m.clear()
m.setCursorPos(1, 1)
m.write("Hello!")
```
`setTextScale` takes values from 0.5 to 5 in half steps – bigger text, fewer characters.

## Touch
On advanced monitors the crosshair is your finger:
- **Right-click** taps, **holding right-click** and moving drags.
- **Sneak + mouse wheel** scrolls.
Your program gets `monitor_touch`, `monitor_drag`, `monitor_up` and `monitor_scroll`, with the character cell, the exact pixel and the player name. Ready-made buttons and knobs come with [ui](ui).

> Note: Without a graphics card a computer can drive only **one** monitor. With a graphics card it's 2, 4 or 8 – depending on the tier.
