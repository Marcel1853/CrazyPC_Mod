# term – Screen
With `term` you write and paint on the screen – or on a [monitor](monitor) if you redirect the output.

## A colorful hello
```lua
term.clear()
term.setCursorPos(1, 1)
term.setTextColor(colors.lime)
print("Green!")
term.setTextColor(colors.white)
```

## The most important functions
| Function | Effect |
|---|---|
| `write(text)` | text at the cursor position |
| `clear()`, `clearLine()` | clear screen or line |
| `setCursorPos(x, y)`, `getCursorPos()` | set and query the cursor |
| `getSize()` | width and height in characters |
| `setTextColor(c)`, `setBackgroundColor(c)` | colors |
| `scroll(n)` | shift the content |
| `isColor()` | are colors possible? |
| `redirect(target)` | redirect output, e.g. to a monitor |

> Note: Real colors only exist with a [graphics card](gpu). Without one they appear as grayscale – your program still runs.

## Windows and images
```lua
local w = window.create(term.current(), 5, 3, 20, 6)
w.setBackgroundColor(colors.blue)
w.clear()
w.write("My window")
paintutils.drawBox(2, 2, 26, 9, colors.lime)
```
A window remembers its content. `setVisible(false)` and `setVisible(true)` hide and show it, and after `term.redirect(w)` even `print` writes into it.
