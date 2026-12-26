# ui – Buttons and knobs
With `ui` you build real user interfaces: buttons, switches, knobs, sliders, lists and windows. Use them with the mouse in the [terminal](crazyos) or by touch on an advanced [monitor](monitor). Needs a [graphics card](gpu), looks best from tier 2.

```lua
local ui = require("ui")
local app = ui.new()            -- or ui.new("right") for a monitor

local text = app:label{x = 2, y = 2, w = 20, text = "Hello!"}
app:button{x = 2, y = 4, w = 10, h = 3, text = "Click", onClick = function(_, player)
  text:set{text = "Hello " .. player}
end}
app:knob{x = 15, y = 4, text = "Volume", value = 80, onChange = function(_, value)
  music.setVolume(value)
end}
app:run()
```
`x`, `y`, `w`, `h` count in character cells, just like text.

## Widgets
| Widget | Options | Reports |
|---|---|---|
| `label` | `text`, `color`, `align` | – |
| `button` | `text`, `color` | `onClick(button, player)` |
| `switch` | `text`, `value` | `onChange(switch, on)` |
| `knob` | `text`, `value`, `min`, `max`, `step` | `onChange(knob, value)` |
| `slider` | like `knob`, plus `vertical` | `onChange(slider, value)` |
| `list` | `items`, `selected` | `onSelect(list, number, text)` |
| `progress` | `value`, `max` (default 1) | – |
| `input` | `text`, `hint` | `onEnter(field, text)`, `onChange(field, text)` |

Change anything with `set`: `button:set{text = "New", disabled = true}`. `hidden = true` hides a widget.
Knobs and sliders also react to the mouse wheel, lists can be dragged or scrolled with the mouse wheel (on a monitor: sneak + mouse wheel).

## Windows
```lua
local f = app:window{x = 5, y = 3, w = 24, h = 8, title = "Settings"}
f:switch{x = 2, y = 2, text = "Light"}
```
Move windows by their title bar and close them with `x` (`onClose`). `f:close()` closes it, `f:open()` shows it again or brings it to the front; with `hidden = true` it starts closed. Everything that works in the app works inside them too.

## Running
| Function | Effect |
|---|---|
| `app:run()` | runs until `app:stop()` or Ctrl+T, then cleans up |
| `app:every(seconds, fn)` | calls `fn` regularly |
| `app:on(event, fn)` | reacts to other [events](ereignisse) |
| `app:event(…)`, `app:draw()` | for your own loop instead of `run` |

## Example: radio station
The program `radiosender` shows it all together: song list, volume, bass, treble and a send switch. It is not preinstalled – with a lot of luck you find it on a floppy disk, USB stick or HDD in the [data bunker](chunk_anker). Put the medium into a [drive](laufwerk) and start it:
```shell
disk/radiosender right
cp disk/radiosender.lua mystation.lua
```
Use the copy to customize it.

> Tip: The same widgets are in the [Blueprint editor](blueprint), in the category “Oberfläche” – no typing needed.
