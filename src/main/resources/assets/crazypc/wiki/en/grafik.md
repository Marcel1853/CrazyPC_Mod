# gpu – Pixel Graphics
With a [graphics card](gpu) you paint single pixels. The graphics lie beneath the text – so you can mix both, e.g. a drawing with labels.

```lua
local w, h = gpu.getResolution()
gpu.clear()
gpu.fillRect(1, 1, w, 12, colors.blue)
gpu.drawLine(1, h, w, 1, colors.yellow)
gpu.drawCircle(w / 2, h / 2, 20, colors.red, true)
gpu.setPixel(5, 5, colors.white)
```
Coordinates start at 1, just like with text.

## Drawing functions
| Function | Effect |
|---|---|
| `clear([color])` | clear everything or fill with a color |
| `setPixel(x, y, color)`, `getPixel(x, y)` | single pixels |
| `fillRect(x, y, w, h, color)`, `drawRect(…)` | rectangle filled or as outline |
| `drawLine(x1, y1, x2, y2, color)` | line |
| `drawCircle(x, y, r, color[, filled])` | circle |
| `drawImage(x, y, {"0f0", "fff"}[, scale])` | small image: each digit (0–f) is a base color, space stays transparent |

## Painting on a monitor
```lua
gpu.bind("right")      -- from now on to the monitor on the right
gpu.clear(colors.black)
gpu.bind()             -- back to the own screen
```

## Colors per tier
| Tier | Colors |
|---|---|
| 1 | the 16 base colors from `colors` |
| 2 | plus `gpu.setPaletteColor(color, r, g, b)` and `gpu.resetPalette()` |
| 3 | 256 colors via `gpu.color(0–254)` |

> Tip: Every pixel costs computing time, power and a bit of heat. Only redraw what really changes – then even an animation runs smoothly.
