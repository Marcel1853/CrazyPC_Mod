# Printer and Fax
Prints text and images on paper. Put the printout into an item frame or stick it to a wall.

@items crazypc:printer crazypc:printout

## Printing
Insert **paper** and **ink**: ink sacs or dye, one lasts for 8 pages. Connect the printer to the computer, right next to it or with a [network cable](leitungen). Hoppers and item pipes can fill it too.

| Command | Effect |
|---|---|
| `drucken <file> [copies]` | prints text or an image (`.img`) |
| `faxen <number> <file>` | sends it to another printer |

You draw images in the [Paint](malen) app, which also has a print button.

## Hanging it up
Right-click a wall with the printout to stick it there. Another right-click turns it, hitting it takes it down. It also fits into an item frame.

## Fax
Every printer has its own **fax number**, shown at the top of its window. Put a printout into the scanner, type the number and click **Fax**. **Copy** makes copies.

Two printers reach each other if they share a network with a running computer, or if the computers at both ends are connected by [radio](funk). If you don't want faxes, turn them off in the window.

## With a program
```lua
local p = peripheral.find("printer")
p.printText("Stock: 64 iron", "List")
p.print{image = image.load("image.img"), title = "Map", copies = 2}
p.fax(101, "Please refill coal")
```

| Function | Effect |
|---|---|
| `print{text, image, title, copies, size, color}` | prints a page; `size` 1 to 4, `color` e.g. `colors.red` |
| `printText(text[, title, copies])` | text, long texts on several pages |
| `printImage(image[, title, copies])` | image, at most 128 × 128 dots |
| `printScreen([title, copies])` | what your program has drawn with [gpu](grafik) |
| `fax(number[, text, title])` | send a fax, without text the sheet in the scanner |
| `copy([count])` | copy the sheet in the scanner |
| `getPaper()`, `getInk()`, `getQueue()`, `getState()`, `getNumber()` | supplies, queue, state, fax number |

When everything is printed, the event `printed` arrives. When a fax arrives, it reports `fax` with number and title.
